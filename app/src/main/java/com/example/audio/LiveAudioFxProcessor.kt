package com.example.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.AudioLatencyMode
import com.example.model.DiatonicHarmonyMapper
import com.example.model.HarmonyInterval
import com.example.model.HarmonyMode
import com.example.model.LiveAudioFxState
import com.example.model.LiveFxTelemetry
import com.example.model.ProcessingQuality
import com.example.model.VocalSeparationQuality
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Plug-in interface for offline vocal separation.
 * Defaults to [BandSplitMidSideVocalSeparator] for zero-download, low-latency real-time
 * execution on mid-range Android devices (e.g., Samsung Galaxy A06).
 */
interface OfflineVocalSeparator {
    fun configure(sampleRate: Int)
    fun reset()
    fun separate(
        left: Float,
        right: Float,
        quality: VocalSeparationQuality,
        outStems: FloatArray // [vocalL, vocalR, instL, instR]
    )
}

/**
 * Real-time Media3 AudioProcessor for SonicFlow's LIVE AUDIO FX engine.
 *
 * Operates 100% offline inside ExoPlayer's DefaultAudioSink chain without restarting playback:
 * 1. Lock-free pre-FX mono tap for [MusicalKeyDetector].
 * 2. Offline band-split Mid/Side + center-coherence Vocal Separator (Vocal Only & Both modes).
 * 3. Multi-voice pitch-tracked diatonic Harmony Pitch Shifter (Vocal, Full Music, Both).
 * 4. Master output volume & anti-clipping safety soft-limiter.
 */
@OptIn(UnstableApi::class)
class LiveAudioFxProcessor(
    private val vocalSeparator: OfflineVocalSeparator = BandSplitMidSideVocalSeparator()
) : BaseAudioProcessor() {

    @Volatile
    private var targetState: LiveAudioFxState = LiveAudioFxState()

    private var sampleRate = 44100
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT

    @Volatile
    var activeSampleRate: Int = 44100
        private set

    // Lock-free mono ring buffer for offline musical key detection (8192 samples ~= 185ms @ 44.1kHz)
    private val keyTapSize = 8192
    private val keyTapRing = FloatArray(keyTapSize)
    @Volatile
    private var keyTapWritePos = 0
    val keyDetectorSubscribers = AtomicInteger(0)

    // Live audio telemetry for UI visual meters (updated per buffer, lock-free)
    @Volatile
    private var telemetryInput = 0f
    @Volatile
    private var telemetryVocal = 0f
    @Volatile
    private var telemetryHarmony = 0f

    // Smoothed parameters (zipper-free live transitions)
    private var curHarmonyMix = 0f
    private var curHarmonyVol = 0.72f
    private var curInstHarmMix = 0f
    private var curInstHarmVol = 0.48f
    private var curOutputVol = 1.0f

    // Pre-allocated harmony pitch shifter voices (zero audio-thread allocations)
    private val primaryVoicesL = Array(3) { OverlapAddPitchShifter() }
    private val primaryVoicesR = Array(3) { OverlapAddPitchShifter() }
    private val instVoicesL = Array(2) { OverlapAddPitchShifter() }
    private val instVoicesR = Array(2) { OverlapAddPitchShifter() }
    private val targetSemitones = FloatArray(3)
    private val resolvedIntervalsScratch = Array(3) { HarmonyInterval.THIRD }
    private var activeVoiceCount = 0

    // Real-time YIN vocal pitch tracker + dry-path latency alignment + warm vocal harmony filters
    private val pitchTracker = RealtimeVocalPitchTracker()
    private val dryVocalDelay = StereoDelayLine()
    private val dryInstDelay = StereoDelayLine()
    private val shifterFeedHp = MonoBiquad()
    private val shifterFeedLp = MonoBiquad()
    private val harmonyWarmHpL = MonoBiquad()
    private val harmonyWarmHpR = MonoBiquad()
    private val harmonyWarmLpL = MonoBiquad()
    private val harmonyWarmLpR = MonoBiquad()
    private val humanStaggerBuf0 = FloatArray(1024)
    private val humanStaggerBuf1 = FloatArray(1024)
    private var humanStaggerIdx = 0
    private var humanStaggerSamples0 = 280
    private var humanStaggerSamples1 = 560
    private var humanLfoPhase0 = 0.0
    private var humanLfoPhase1 = 0.0
    private var curWindowSamples = 1764
    private var smoothedVoicingDuck = 1f

    // Scratch arrays (audio thread only)
    private val stemScratch = FloatArray(4)

    private var lastLatencyMode: AudioLatencyMode? = null
    private var separatorActive = false

    fun updateState(state: LiveAudioFxState) {
        targetState = state
    }

    fun getTelemetry(): LiveFxTelemetry = LiveFxTelemetry(
        inputLevel = telemetryInput,
        vocalLevel = telemetryVocal,
        harmonyLevel = telemetryHarmony
    )

    fun copyLatestKeyTapSamples(dest: FloatArray): Int {
        val len = dest.size.coerceAtMost(keyTapSize)
        val writePos = keyTapWritePos
        var readPos = (writePos - len + keyTapSize) % keyTapSize
        for (i in 0 until len) {
            val s = keyTapRing[readPos]
            dest[i] = if (s.isFinite()) s else 0f
            readPos = (readPos + 1) % keyTapSize
        }
        return len
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            return AudioFormat.NOT_SET
        }
        if (inputAudioFormat.channelCount !in 1..8) {
            return AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate.coerceIn(8000, 384000)
        activeSampleRate = sampleRate
        channelCount = inputAudioFormat.channelCount
        encoding = inputAudioFormat.encoding

        vocalSeparator.configure(sampleRate)
        val winSamples = windowSamplesFor(targetState.latencyMode, sampleRate)
        curWindowSamples = winSamples
        for (v in 0 until 3) {
            primaryVoicesL[v].configure(sampleRate, winSamples)
            primaryVoicesR[v].configure(sampleRate, winSamples)
        }
        for (v in 0 until 2) {
            instVoicesL[v].configure(sampleRate, winSamples)
            instVoicesR[v].configure(sampleRate, winSamples)
        }
        pitchTracker.configure(sampleRate)
        val alignDelay = (winSamples / 2 + 2).coerceIn(64, 4095)
        dryVocalDelay.setDelaySamples(alignDelay)
        dryInstDelay.setDelaySamples(alignDelay)
        shifterFeedHp.setHighPass(sampleRate.toFloat(), 210f, 0.707f)
        shifterFeedLp.setLowPass(sampleRate.toFloat(), 4200f.coerceAtMost(sampleRate * 0.42f), 0.707f)
        harmonyWarmHpL.setHighPass(sampleRate.toFloat(), 150f, 0.707f)
        harmonyWarmHpR.setHighPass(sampleRate.toFloat(), 150f, 0.707f)
        harmonyWarmLpL.setLowPass(sampleRate.toFloat(), 3900f.coerceAtMost(sampleRate * 0.42f), 0.707f)
        harmonyWarmLpR.setLowPass(sampleRate.toFloat(), 3900f.coerceAtMost(sampleRate * 0.42f), 0.707f)
        humanStaggerSamples0 = (sampleRate * 0.006f).roundToInt().coerceIn(32, 960)
        humanStaggerSamples1 = (sampleRate * 0.013f).roundToInt().coerceIn(64, 960)
        lastLatencyMode = targetState.latencyMode
        resetInternalBuffers()
        return inputAudioFormat
    }

    private fun windowSamplesFor(mode: AudioLatencyMode, sr: Int): Int {
        return ((sr * mode.windowMs) / 1000f).roundToInt().coerceIn(512, 4096)
    }

    private fun resetInternalBuffers() {
        vocalSeparator.reset()
        primaryVoicesL.forEach { it.reset() }
        primaryVoicesR.forEach { it.reset() }
        instVoicesL.forEach { it.reset() }
        instVoicesR.forEach { it.reset() }
        pitchTracker.reset()
        dryVocalDelay.reset()
        dryInstDelay.reset()
        shifterFeedHp.reset()
        shifterFeedLp.reset()
        harmonyWarmHpL.reset()
        harmonyWarmHpR.reset()
        harmonyWarmLpL.reset()
        harmonyWarmLpR.reset()
        humanStaggerBuf0.fill(0f)
        humanStaggerBuf1.fill(0f)
        humanStaggerIdx = 0
        humanLfoPhase0 = 0.0
        humanLfoPhase1 = 0.0
        smoothedVoicingDuck = 1f
        telemetryInput = 0f
        telemetryVocal = 0f
        telemetryHarmony = 0f
    }

    override fun onFlush() {
        resetInternalBuffers()
    }

    override fun onReset() {
        resetInternalBuffers()
        keyTapRing.fill(0f)
        keyTapWritePos = 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = (bytesPerSample * channelCount).coerceAtLeast(bytesPerSample)
        val frameCount = remaining / frameBytes
        if (frameCount <= 0) return

        val validBytes = frameCount * frameBytes
        val outputBuffer = replaceOutputBuffer(validBytes)
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        val state = targetState
        val tapKey = keyDetectorSubscribers.get() > 0
        var tapPos = keyTapWritePos

        // Fast bypass when all Live FX are disabled and smoothers have settled
        val fastBypass = !state.harmonyEnabled &&
            abs(state.outputVolume - 1.0f) < 0.005f &&
            curHarmonyMix < 0.001f &&
            curInstHarmMix < 0.001f &&
            abs(curOutputVol - 1.0f) < 0.005f

        if (fastBypass) {
            if (separatorActive) {
                vocalSeparator.reset()
                separatorActive = false
            }
            val startPos = inputBuffer.position()
            if (tapKey || telemetryInput > 0.005f || frameCount > 0) {
                var inSq = 0f
                val extraChannels = (channelCount - 2).coerceAtLeast(0)
                val step = if (tapKey) 1 else 4
                var f = 0
                while (f < frameCount) {
                    val left = readSampleNormalized(inputBuffer)
                    val right = if (channelCount >= 2) readSampleNormalized(inputBuffer) else left
                    for (c in 0 until extraChannels) {
                        readSampleNormalized(inputBuffer)
                    }
                    val mono = (left + right) * 0.5f
                    inSq += mono * mono
                    if (tapKey) {
                        keyTapRing[tapPos] = mono
                        tapPos = (tapPos + 1) % keyTapSize
                    }
                    f += step
                    if (step > 1 && f < frameCount) {
                        val skipBytes = (step - 1) * frameBytes
                        if (inputBuffer.remaining() >= skipBytes) {
                            inputBuffer.position(inputBuffer.position() + skipBytes)
                        } else {
                            break
                        }
                    }
                }
                if (tapKey) keyTapWritePos = tapPos
                val sampled = ((frameCount + step - 1) / step).coerceAtLeast(1)
                val rms = sqrt(inSq / sampled).coerceIn(0f, 1f)
                telemetryInput = telemetryInput * 0.6f + rms * 0.4f
            }
            // Bit-exact zero-conversion copy of valid input PCM bytes to output
            val savedLimit = inputBuffer.limit()
            inputBuffer.position(startPos)
            inputBuffer.limit(startPos + validBytes)
            outputBuffer.put(inputBuffer)
            inputBuffer.limit(savedLimit)
            telemetryVocal *= 0.7f
            telemetryHarmony *= 0.7f
            outputBuffer.flip()
            return
        }

        // Dynamic reconfiguration if user changes latency or quality live
        if (state.latencyMode != lastLatencyMode) {
            val winSamples = windowSamplesFor(state.latencyMode, sampleRate)
            curWindowSamples = winSamples
            val alignDelay = (winSamples / 2 + 2).coerceIn(64, 4095)
            dryVocalDelay.setDelaySamples(alignDelay)
            dryInstDelay.setDelaySamples(alignDelay)
            for (v in 0 until 3) {
                primaryVoicesL[v].setWindowSamples(winSamples)
                primaryVoicesR[v].setWindowSamples(winSamples)
            }
            for (v in 0 until 2) {
                instVoicesL[v].setWindowSamples(winSamples)
                instVoicesR[v].setWindowSamples(winSamples)
            }
            lastLatencyMode = state.latencyMode
        }

        // Resolve active harmony voicings without allocations
        val maxVoices = if (state.processingQuality == ProcessingQuality.LOW) 2 else 3
        val selected = state.selectedIntervals
        var vCount = 0
        for (interval in HarmonyInterval.entries) {
            if (interval in selected && vCount < maxVoices) {
                resolvedIntervalsScratch[vCount++] = interval
            }
        }
        if (vCount == 0) {
            resolvedIntervalsScratch[0] = HarmonyInterval.THIRD
            vCount = 1
        }
        activeVoiceCount = vCount
        val activeKey = state.activeKey
        val activeScale = state.activeScale
        updateDiatonicHarmonyTargets(activeKey, activeScale)

        val needSeparator = state.requiresVocalSeparation
        if (needSeparator && !separatorActive) {
            vocalSeparator.reset()
            separatorActive = true
        } else if (!needSeparator && separatorActive) {
            vocalSeparator.reset()
            separatorActive = false
        }

        val tHarmonyMix = if (state.harmonyEnabled) state.harmonyIntensity.coerceIn(0f, 1f) else 0f
        val tHarmonyVol = state.harmonyVolume.coerceIn(0f, 1.3f)
        val tInstHarmMix = if (state.harmonyEnabled && state.harmonyMode == HarmonyMode.BOTH) {
            state.instrumentalHarmonyIntensity.coerceIn(0f, 1f)
        } else 0f
        val tInstHarmVol = state.instrumentalHarmonyVolume.coerceIn(0f, 1.3f)
        val tOutputVol = state.outputVolume.coerceIn(0.2f, 1.5f)

        val smooth = 0.004f
        val extraChannels = (channelCount - 2).coerceAtLeast(0)
        val voiceNorm = if (activeVoiceCount > 0) 1f / sqrt(activeVoiceCount.toFloat()) else 1f
        val instVoiceCount = activeVoiceCount.coerceAtMost(2)
        val instVoiceNorm = if (instVoiceCount > 0) 1f / sqrt(instVoiceCount.toFloat()) else 1f

        var inSq = 0f
        var vocalSq = 0f
        var harmonySq = 0f

        for (f in 0 until frameCount) {
            curHarmonyMix += (tHarmonyMix - curHarmonyMix) * smooth
            curHarmonyVol += (tHarmonyVol - curHarmonyVol) * smooth
            curInstHarmMix += (tInstHarmMix - curInstHarmMix) * smooth
            curInstHarmVol += (tInstHarmVol - curInstHarmVol) * smooth
            curOutputVol += (tOutputVol - curOutputVol) * smooth

            val inL = readSampleNormalized(inputBuffer)
            val inR = if (channelCount >= 2) readSampleNormalized(inputBuffer) else inL
            val preMono = (inL + inR) * 0.5f
            inSq += preMono * preMono

            if (tapKey) {
                keyTapRing[tapPos] = preMono
                tapPos = (tapPos + 1) % keyTapSize
            }

            var outL = inL
            var outR = inR

            // Optional Vocal / Instrumental stem separation (lazy, only active when needed)
            var vocalL = inL
            var vocalR = inR
            var instL = 0f
            var instR = 0f
            if (needSeparator) {
                vocalSeparator.separate(inL, inR, state.vocalSeparationQuality, stemScratch)
                vocalL = stemScratch[0]
                vocalR = stemScratch[1]
                instL = stemScratch[2]
                instR = stemScratch[3]
                val vm = (vocalL + vocalR) * 0.5f
                vocalSq += vm * vm
            }

            // Stage 1: Real-Time Diatonic Scale-Locked Harmony Engine
            if (curHarmonyMix > 0.001f && activeVoiceCount > 0) {
                // Feed pitch tracker continuously from vocal stem (or mono mix in Full Music mode)
                val trackerSignal = if (needSeparator) (vocalL + vocalR) * 0.5f else preMono
                pitchTracker.feed(trackerSignal)
                if ((f and 127) == 0) {
                    updateDiatonicHarmonyTargets(activeKey, activeScale)
                }

                // Gently duck harmony during unvoiced percussion hits so drums aren't pitched
                val targetDuck = if (state.harmonyMode == HarmonyMode.VOCAL_ONLY) {
                    val conf = pitchTracker.voicingConfidence()
                    if (conf >= 0.25f) (0.30f + 0.70f * conf).coerceIn(0.30f, 1f) else 0.22f
                } else {
                    1f
                }
                smoothedVoicingDuck += (targetDuck - smoothedVoicingDuck) * 0.008f

                when (state.harmonyMode) {
                    HarmonyMode.FULL_MUSIC -> {
                        dryInstDelay.push(inL, inR)
                        val alignedInL = dryInstDelay.delayedL
                        val alignedInR = dryInstDelay.delayedR

                        var hL = 0f
                        var hR = 0f
                        for (v in 0 until activeVoiceCount) {
                            hL += primaryVoicesL[v].process(inL)
                            hR += primaryVoicesR[v].process(inR)
                        }
                        val wetGain = voiceNorm * curHarmonyMix * curHarmonyVol
                        hL = harmonyWarmLpL.process(harmonyWarmHpL.process(hL * wetGain))
                        hR = harmonyWarmLpR.process(harmonyWarmHpR.process(hR * wetGain))
                        val dryKeep = 1.0f - curHarmonyMix * 0.14f
                        outL = alignedInL * dryKeep + hL
                        outR = alignedInR * dryKeep + hR
                        val hm = (hL + hR) * 0.5f
                        harmonySq += hm * hm
                    }

                    HarmonyMode.VOCAL_ONLY -> {
                        // Delay dry stems to match pitch-shifter latency -> phase-coherent blend
                        dryVocalDelay.push(vocalL, vocalR)
                        dryInstDelay.push(instL, instR)
                        val alignedVocalL = dryVocalDelay.delayedL
                        val alignedVocalR = dryVocalDelay.delayedR
                        val alignedInstL = dryInstDelay.delayedL
                        val alignedInstR = dryInstDelay.delayedR

                        // Focus pitch-shifter input on core sung vocal range (210Hz - 4.2kHz)
                        val vMono = shifterFeedLp.process(shifterFeedHp.process((vocalL + vocalR) * 0.5f))
                        humanLfoPhase0 += (2.0 * PI * 0.37) / sampleRate
                        humanLfoPhase1 += (2.0 * PI * 0.51) / sampleRate
                        if (humanLfoPhase0 >= 2.0 * PI) humanLfoPhase0 -= 2.0 * PI
                        if (humanLfoPhase1 >= 2.0 * PI) humanLfoPhase1 -= 2.0 * PI

                        var harmL = 0f
                        var harmR = 0f
                        for (v in 0 until activeVoiceCount) {
                            val shifted = primaryVoicesL[v].process(vMono)
                            // Natural human choir micro-timing stagger (0ms / ~6ms / ~13ms)
                            val humanized = when (v) {
                                0 -> {
                                    humanStaggerBuf0[humanStaggerIdx] = shifted
                                    humanStaggerBuf0[(humanStaggerIdx - humanStaggerSamples0) and 1023]
                                }
                                1 -> {
                                    humanStaggerBuf1[humanStaggerIdx] = shifted
                                    humanStaggerBuf1[(humanStaggerIdx - humanStaggerSamples1) and 1023]
                                }
                                else -> shifted
                            }
                            // Pan voices left / right / center so harmonies wrap naturally around lead vocal
                            val panL = when {
                                activeVoiceCount == 1 -> 0.55f
                                v == 0 -> 0.66f
                                v == 1 -> 0.34f
                                else -> 0.50f
                            }
                            val panR = 1.0f - panL
                            harmL += humanized * panL * 1.414f
                            harmR += humanized * panR * 1.414f
                        }
                        humanStaggerIdx = (humanStaggerIdx + 1) and 1023

                        val wetGain = voiceNorm * curHarmonyMix * curHarmonyVol * smoothedVoicingDuck
                        val warmHarmL = harmonyWarmLpL.process(harmonyWarmHpL.process(harmL * wetGain))
                        val warmHarmR = harmonyWarmLpR.process(harmonyWarmHpR.process(harmR * wetGain))

                        outL = alignedInstL + alignedVocalL + warmHarmL
                        outR = alignedInstR + alignedVocalR + warmHarmR
                        val hm = (warmHarmL + warmHarmR) * 0.5f
                        harmonySq += hm * hm
                    }

                    HarmonyMode.BOTH -> {
                        dryVocalDelay.push(vocalL, vocalR)
                        dryInstDelay.push(instL, instR)
                        val alignedVocalL = dryVocalDelay.delayedL
                        val alignedVocalR = dryVocalDelay.delayedR
                        val alignedInstL = dryInstDelay.delayedL
                        val alignedInstR = dryInstDelay.delayedR

                        val vMono = (vocalL + vocalR) * 0.5f
                        var harmL = 0f
                        var harmR = 0f
                        for (v in 0 until activeVoiceCount) {
                            val shifted = primaryVoicesL[v].process(vMono)
                            val panL = when {
                                activeVoiceCount == 1 -> 0.55f
                                v == 0 -> 0.66f
                                v == 1 -> 0.34f
                                else -> 0.50f
                            }
                            val panR = 1.0f - panL
                            harmL += shifted * panL * 1.414f
                            harmR += shifted * panR * 1.414f
                        }
                        val wetGain = voiceNorm * curHarmonyMix * curHarmonyVol
                        val warmHarmL = harmonyWarmLpL.process(harmonyWarmHpL.process(harmL * wetGain))
                        val warmHarmR = harmonyWarmLpR.process(harmonyWarmHpR.process(harmR * wetGain))
                        val harmVocalL = alignedVocalL + warmHarmL
                        val harmVocalR = alignedVocalR + warmHarmR

                        var hInstL = 0f
                        var hInstR = 0f
                        if (curInstHarmMix > 0.001f && instVoiceCount > 0) {
                            for (v in 0 until instVoiceCount) {
                                hInstL += instVoicesL[v].process(instL)
                                hInstR += instVoicesR[v].process(instR)
                            }
                            hInstL *= instVoiceNorm * curInstHarmMix * curInstHarmVol
                            hInstR *= instVoiceNorm * curInstHarmMix * curInstHarmVol
                        }
                        val harmInstL = alignedInstL * (1f - curInstHarmMix * 0.14f) + hInstL
                        val harmInstR = alignedInstR * (1f - curInstHarmMix * 0.14f) + hInstR

                        outL = harmVocalL + harmInstL
                        outR = harmVocalR + harmInstR
                        val hm = (warmHarmL + warmHarmR + hInstL + hInstR) * 0.5f
                        harmonySq += hm * hm
                    }
                }
            }

            // Stage 2: Output Volume & Soft Safety Limiter
            outL *= curOutputVol
            outR *= curOutputVol
            if (!outL.isFinite()) outL = 0f
            if (!outR.isFinite()) outR = 0f
            outL = softLimit(outL)
            outR = softLimit(outR)

            writeSampleNormalized(outputBuffer, outL)
            if (channelCount >= 2) {
                writeSampleNormalized(outputBuffer, outR)
            }
            for (c in 0 until extraChannels) {
                writeSampleNormalized(outputBuffer, readSampleNormalized(inputBuffer))
            }
        }

        if (tapKey) keyTapWritePos = tapPos

        // Update UI visual feedback meters
        val invFrames = 1f / frameCount.coerceAtLeast(1)
        telemetryInput = telemetryInput * 0.55f + (sqrt(inSq * invFrames) * 1.8f).coerceIn(0f, 1f) * 0.45f
        telemetryVocal = telemetryVocal * 0.55f + (sqrt(vocalSq * invFrames) * 2.0f).coerceIn(0f, 1f) * 0.45f
        telemetryHarmony = telemetryHarmony * 0.55f + (sqrt(harmonySq * invFrames) * 2.2f).coerceIn(0f, 1f) * 0.45f

        outputBuffer.flip()
    }

    private fun updateDiatonicHarmonyTargets(
        key: com.example.model.MusicalKey,
        scale: com.example.model.MusicalScale
    ) {
        val detectedHz = pitchTracker.currentPitchHz()
        val detectedMidi = if (detectedHz != null && detectedHz > 60f) {
            DiatonicHarmonyMapper.hzToMidi(detectedHz)
        } else {
            null
        }
        for (i in 0 until activeVoiceCount) {
            val interval = resolvedIntervalsScratch[i]
            val baseSemi = if (detectedMidi != null) {
                DiatonicHarmonyMapper.diatonicShiftSemitones(detectedMidi, key, scale, interval)
            } else {
                interval.semitonesFor(scale)
            }
            // Subtle ±4-cent human vibrato drift between harmony voices for natural choir warmth
            val humanDrift = when (i) {
                0 -> sin(humanLfoPhase0).toFloat() * 0.04f
                1 -> sin(humanLfoPhase1).toFloat() * -0.04f
                else -> 0f
            }
            val semi = baseSemi + humanDrift
            targetSemitones[i] = semi
            val ratio = 2.0.pow(semi / 12.0).toFloat()
            primaryVoicesL[i].setTargetRatio(ratio)
            primaryVoicesR[i].setTargetRatio(ratio)
            if (i < 2) {
                instVoicesL[i].setTargetRatio(ratio)
                instVoicesR[i].setTargetRatio(ratio)
            }
        }
    }

    private fun softLimit(x: Float): Float {
        val absX = abs(x)
        return if (absX <= 0.85f) {
            x
        } else {
            val excess = absX - 0.85f
            val limited = 0.85f + 0.14f * tanh((excess * 5.0).toDouble()).toFloat()
            if (x >= 0f) limited else -limited
        }
    }

    private fun readSampleNormalized(buffer: ByteBuffer): Float {
        val raw = if (encoding == C.ENCODING_PCM_FLOAT) {
            buffer.float
        } else {
            buffer.short / 32768.0f
        }
        return if (raw.isFinite()) raw else 0f
    }

    private fun writeSampleNormalized(buffer: ByteBuffer, sample: Float) {
        val safe = if (sample.isFinite()) sample.coerceIn(-1f, 1f) else 0f
        if (encoding == C.ENCODING_PCM_FLOAT) {
            buffer.putFloat(safe)
        } else {
            val s = (safe * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
            buffer.putShort(s)
        }
    }
}

/**
 * Click-free, zero-allocation dual-tap Hanning-windowed overlap-add real-time pitch shifter.
 */
internal class OverlapAddPitchShifter {
    private val bufSize = 8192
    private val bufMask = bufSize - 1
    private val ring = FloatArray(bufSize)
    private var writeIdx = 0

    private var windowSamples = 1764
    private var phase = 0.0
    private var currentRatio = 1.0f
    private var targetRatio = 1.0f

    fun configure(sampleRate: Int, winSamples: Int) {
        windowSamples = winSamples.coerceIn(512, bufSize / 2 - 64)
        reset()
    }

    fun setWindowSamples(winSamples: Int) {
        windowSamples = winSamples.coerceIn(512, bufSize / 2 - 64)
    }

    fun setTargetRatio(ratio: Float) {
        targetRatio = ratio.coerceIn(0.45f, 2.2f)
    }

    fun reset() {
        ring.fill(0f)
        writeIdx = 0
        phase = 0.0
        currentRatio = targetRatio
    }

    fun process(input: Float): Float {
        ring[writeIdx] = input
        currentRatio += (targetRatio - currentRatio) * 0.003f

        val win = windowSamples.toDouble()
        val delta = (1.0 - currentRatio.toDouble()) / win
        phase += delta
        if (phase >= 1.0) phase -= floor(phase)
        if (phase < 0.0) phase += 1.0 - floor(phase)

        val p1 = phase
        val p2 = if (p1 >= 0.5) p1 - 0.5 else p1 + 0.5

        val delay1 = p1 * win + 2.0
        val delay2 = p2 * win + 2.0

        val s1 = readFractional(delay1)
        val s2 = readFractional(delay2)

        val w1 = (0.5 * (1.0 - cos(2.0 * PI * p1))).toFloat()
        val w2 = (0.5 * (1.0 - cos(2.0 * PI * p2))).toFloat()

        writeIdx = (writeIdx + 1) and bufMask
        return s1 * w1 + s2 * w2
    }

    private fun readFractional(delaySamples: Double): Float {
        val intDelay = delaySamples.toInt()
        val frac = (delaySamples - intDelay).toFloat()
        val i0 = (writeIdx - intDelay) and bufMask
        val i1 = (i0 - 1) and bufMask
        return ring[i0] * (1f - frac) + ring[i1] * frac
    }
}

/**
 * Real-time offline Band-Split Mid/Side + Center-Coherence Vocal Separator.
 * Preserves sub-bass (<180Hz) and high air/cymbals (>5.8kHz) cleanly in the instrumental bus,
 * and isolates center-panned vocal energy in the 180Hz-5.8kHz vocal band with phase-exact
 * residual reconstruction (vocal + inst == original).
 */
internal class BandSplitMidSideVocalSeparator : OfflineVocalSeparator {
    private var sampleRate = 44100

    private val hp1L = MonoBiquad()
    private val hp1R = MonoBiquad()
    private val hp2L = MonoBiquad()
    private val hp2R = MonoBiquad()
    private val lp1L = MonoBiquad()
    private val lp1R = MonoBiquad()
    private val lp2L = MonoBiquad()
    private val lp2R = MonoBiquad()

    private var midEnv = 0f
    private var sideEnv = 0f

    override fun configure(sampleRate: Int) {
        this.sampleRate = sampleRate.coerceIn(8000, 384000)
        val fs = this.sampleRate.toFloat()
        hp1L.setHighPass(fs, 185f, 0.707f)
        hp1R.setHighPass(fs, 185f, 0.707f)
        hp2L.setHighPass(fs, 185f, 0.707f)
        hp2R.setHighPass(fs, 185f, 0.707f)

        lp1L.setLowPass(fs, 5600f, 0.707f)
        lp1R.setLowPass(fs, 5600f, 0.707f)
        lp2L.setLowPass(fs, 5600f, 0.707f)
        lp2R.setLowPass(fs, 5600f, 0.707f)
        reset()
    }

    override fun reset() {
        hp1L.reset(); hp1R.reset(); hp2L.reset(); hp2R.reset()
        lp1L.reset(); lp1R.reset(); lp2L.reset(); lp2R.reset()
        midEnv = 0f
        sideEnv = 0f
    }

    override fun separate(
        left: Float,
        right: Float,
        quality: VocalSeparationQuality,
        outStems: FloatArray
    ) {
        var bandL = lp1L.process(hp1L.process(left))
        var bandR = lp1R.process(hp1R.process(right))

        if (quality == VocalSeparationQuality.CLEAN) {
            bandL = lp2L.process(hp2L.process(bandL))
            bandR = lp2R.process(hp2R.process(bandR))
        }

        val mid = (bandL + bandR) * 0.5f
        val side = (bandL - bandR) * 0.5f

        val absMid = abs(mid)
        val absSide = abs(side)
        midEnv = midEnv * 0.965f + absMid * 0.035f
        sideEnv = sideEnv * 0.965f + absSide * 0.035f

        val mask = when (quality) {
            VocalSeparationQuality.FAST -> {
                val denom = midEnv + sideEnv * 1.25f + 1e-5f
                (midEnv / denom).coerceIn(0f, 1f)
            }
            VocalSeparationQuality.BALANCED -> {
                val raw = (midEnv / (midEnv + sideEnv * 1.65f + 1e-5f)).coerceIn(0f, 1f)
                // Smooth soft-knee suppression of wide stereo instruments
                (raw * raw * (3f - 2f * raw)).coerceIn(0f, 1f)
            }
            VocalSeparationQuality.CLEAN -> {
                val raw = ((midEnv - sideEnv * 0.55f) / (midEnv + sideEnv * 1.45f + 1e-5f)).coerceIn(0f, 1f)
                (raw * raw * (3f - 2f * raw)).coerceIn(0f, 1f)
            }
        }

        val vocal = mid * mask
        outStems[0] = vocal
        outStems[1] = vocal
        outStems[2] = left - vocal
        outStems[3] = right - vocal
    }
}

/**
 * Lightweight mono 2nd-order Biquad filter (Transposed Direct Form II) for vocal separation & harmony filters.
 */
internal class MonoBiquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun reset() {
        z1 = 0f
        z2 = 0f
    }

    fun process(x: Float): Float {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        if (!y.isFinite()) {
            z1 = 0f
            z2 = 0f
            return 0f
        }
        return y
    }

    fun setLowPass(fs: Float, fc: Float, q: Float) {
        val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        if (abs(a0) < 1e-9) return
        b0 = (((1.0 - cosW0) * 0.5) / a0).toFloat()
        b1 = ((1.0 - cosW0) / a0).toFloat()
        b2 = (((1.0 - cosW0) * 0.5) / a0).toFloat()
        a1 = ((-2.0 * cosW0) / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    fun setHighPass(fs: Float, fc: Float, q: Float) {
        val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        if (abs(a0) < 1e-9) return
        b0 = (((1.0 + cosW0) * 0.5) / a0).toFloat()
        b1 = (-(1.0 + cosW0) / a0).toFloat()
        b2 = (((1.0 + cosW0) * 0.5) / a0).toFloat()
        a1 = ((-2.0 * cosW0) / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    fun setBandPass(fs: Float, fc: Float, q: Float) {
        val w0 = 2.0 * PI * fc.coerceIn(25f, fs * 0.44f) / fs
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        if (abs(a0) < 1e-9) return
        b0 = (alpha / a0).toFloat()
        b1 = 0f
        b2 = (-alpha / a0).toFloat()
        a1 = ((-2.0 * cosW0) / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }
}

/**
 * Zero-allocation stereo delay line used to align the dry vocal/instrumental path
 * with the pitch-shifter's window group delay so harmonies blend without comb-filtering.
 */
internal class StereoDelayLine {
    private val bufSize = 4096
    private val mask = bufSize - 1
    private val bufL = FloatArray(bufSize)
    private val bufR = FloatArray(bufSize)
    private var writeIdx = 0
    private var delaySamples = 882

    var delayedL: Float = 0f
        private set
    var delayedR: Float = 0f
        private set

    fun setDelaySamples(samples: Int) {
        delaySamples = samples.coerceIn(1, bufSize - 2)
    }

    fun reset() {
        bufL.fill(0f)
        bufR.fill(0f)
        writeIdx = 0
        delayedL = 0f
        delayedR = 0f
    }

    fun push(inL: Float, inR: Float) {
        bufL[writeIdx] = inL
        bufR[writeIdx] = inR
        val readIdx = (writeIdx - delaySamples) and mask
        delayedL = bufL[readIdx]
        delayedR = bufR[readIdx]
        writeIdx = (writeIdx + 1) and mask
    }
}

/**
 * Lightweight zero-allocation YIN fundamental pitch & voicing confidence estimator.
 * Tracks the active melody pitch (75 Hz - 850 Hz) in real time so harmonies stay strictly
 * diatonic to the song's key and gently duck during unvoiced percussion hits.
 */
internal class RealtimeVocalPitchTracker {
    private val ringSize = 2048
    private val ringMask = ringSize - 1
    private val ring = FloatArray(ringSize)
    private val diffBuf = FloatArray(800)
    private val cmndfBuf = FloatArray(800)

    private var sampleRate = 44100
    private var writeIdx = 0
    private var filled = 0
    private var hopCounter = 0
    private val hopSize = 256
    private val winLen = 512

    @Volatile
    private var smoothedHz = 0f
    @Volatile
    private var confidence = 0f
    private var hasLock = false

    fun configure(sr: Int) {
        sampleRate = sr.coerceIn(8000, 384000)
        reset()
    }

    fun reset() {
        ring.fill(0f)
        diffBuf.fill(0f)
        cmndfBuf.fill(0f)
        writeIdx = 0
        filled = 0
        hopCounter = 0
        smoothedHz = 0f
        confidence = 0f
        hasLock = false
    }

    fun currentPitchHz(): Float? = if (hasLock && smoothedHz > 60f) smoothedHz else null

    fun voicingConfidence(): Float = confidence

    fun feed(sample: Float) {
        ring[writeIdx] = sample
        writeIdx = (writeIdx + 1) and ringMask
        if (filled < ringSize) filled++
        hopCounter++
        if (hopCounter >= hopSize) {
            hopCounter = 0
            if (filled >= 1300) {
                analyzeLatest()
            }
        }
    }

    private fun analyzeLatest() {
        val sr = sampleRate
        val minLag = (sr / 850).coerceIn(16, 200)
        val maxLag = (sr / 75).coerceIn(minLag + 8, diffBuf.size - 2)

        // Check signal energy before pitch search
        var energySum = 0f
        for (i in 0 until winLen step 2) {
            val idx = (writeIdx - 1 - i) and ringMask
            val s = ring[idx]
            energySum += s * s
        }
        val rms = sqrt(energySum / (winLen / 2))
        if (rms < 0.008f) {
            confidence *= 0.80f
            if (confidence < 0.12f) {
                hasLock = false
            }
            return
        }

        // YIN squared-difference function (subsampled by 2 in window for low CPU)
        cmndfBuf[0] = 1f
        var runningSum = 0f
        for (tau in 1..maxLag) {
            var d = 0f
            for (i in 0 until winLen step 2) {
                val a = ring[(writeIdx - 1 - i) and ringMask]
                val b = ring[(writeIdx - 1 - i - tau) and ringMask]
                val delta = a - b
                d += delta * delta
            }
            diffBuf[tau] = d
            runningSum += d
            cmndfBuf[tau] = if (runningSum > 1e-8f) (d * tau) / runningSum else 1f
        }

        // First minimum below threshold, or global minimum across vocal pitch range
        var bestTau = -1
        var minVal = Float.MAX_VALUE
        var tau = minLag
        while (tau < maxLag) {
            val v = cmndfBuf[tau]
            if (v < 0.22f) {
                while (tau + 1 < maxLag && cmndfBuf[tau + 1] < cmndfBuf[tau]) {
                    tau++
                }
                bestTau = tau
                minVal = cmndfBuf[tau]
                break
            }
            if (v < minVal) {
                minVal = v
                bestTau = tau
            }
            tau++
        }

        if (bestTau <= 0) {
            confidence *= 0.85f
            return
        }

        val frameConfidence = (1f - minVal).coerceIn(0f, 1f)
        confidence = confidence * 0.65f + frameConfidence * 0.35f

        if (frameConfidence >= 0.48f) {
            // Parabolic sub-sample refinement
            val prev = cmndfBuf[(bestTau - 1).coerceAtLeast(1)]
            val cur = cmndfBuf[bestTau]
            val next = cmndfBuf[(bestTau + 1).coerceAtMost(maxLag)]
            val denom = 2f * (2f * cur - prev - next)
            val offset = if (abs(denom) > 1e-6f) ((prev - next) / denom).coerceIn(-0.5f, 0.5f) else 0f
            val refinedTau = (bestTau + offset).coerceAtLeast(minLag.toFloat())
            val hz = (sr / refinedTau).coerceIn(70f, 880f)

            if (!hasLock || smoothedHz <= 60f) {
                smoothedHz = hz
                hasLock = true
            } else {
                // Guard against momentary octave double/half flips unless confidence is very strong
                val ratio = hz / smoothedHz
                val isOctaveFlip = abs(ratio - 2.0f) < 0.14f || abs(ratio - 0.5f) < 0.08f
                if (!isOctaveFlip || frameConfidence > 0.85f) {
                    smoothedHz = smoothedHz * 0.55f + hz * 0.45f
                }
            }
        }
    }
}

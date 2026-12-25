package com.example.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessorChain
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.AudioEffectsState
import com.example.model.ReverbMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Custom Media3 [AudioProcessorChain] integrating [VelvetDspAudioProcessor] seamlessly
 * into ExoPlayer's [androidx.media3.exoplayer.audio.DefaultAudioSink] pipeline.
 *
 * - When speed and pitch are linked (equal), [VelvetDspAudioProcessor] performs smooth
 *   4-point Catmull-Rom varispeed resampling directly in real time while [SonicAudioProcessor]
 *   stays bypassed (avoiding time-stretch artifacts and double speed scaling).
 * - When speed and pitch are unlinked (unequal), [SonicAudioProcessor] performs independent
 *   time/pitch scaling upstream of [VelvetDspAudioProcessor]'s EQ, bass boost, reverb, and limiter.
 */
@OptIn(UnstableApi::class)
class VelvetAudioProcessorChain(
    private val dspProcessor: VelvetDspAudioProcessor,
    private val liveAudioFxProcessor: LiveAudioFxProcessor? = null
) : AudioProcessorChain {

    private val sonicAudioProcessor = SonicAudioProcessor()
    private val processors: Array<AudioProcessor> = if (liveAudioFxProcessor != null) {
        arrayOf(sonicAudioProcessor, liveAudioFxProcessor, dspProcessor)
    } else {
        arrayOf(sonicAudioProcessor, dspProcessor)
    }

    @Volatile
    private var useSonicTimeStretch = false

    override fun getAudioProcessors(): Array<AudioProcessor> = processors

    override fun applyPlaybackParameters(playbackParameters: PlaybackParameters): PlaybackParameters {
        val speed = playbackParameters.speed.coerceIn(0.50f, 1.50f)
        val pitch = playbackParameters.pitch.coerceIn(0.50f, 1.50f)
        val pitchLinked = abs(speed - pitch) < 0.005f

        if (pitchLinked) {
            useSonicTimeStretch = false
            sonicAudioProcessor.setSpeed(1.0f)
            sonicAudioProcessor.setPitch(1.0f)
            dspProcessor.setChainVarispeed(speed)
        } else {
            useSonicTimeStretch = true
            dspProcessor.setChainVarispeed(1.0f)
            sonicAudioProcessor.setSpeed(speed)
            sonicAudioProcessor.setPitch(pitch)
        }
        return PlaybackParameters(speed, pitch)
    }

    override fun applySkipSilenceEnabled(skipSilenceEnabled: Boolean): Boolean = false

    override fun getMediaDuration(playoutDuration: Long): Long {
        return if (useSonicTimeStretch) {
            sonicAudioProcessor.getMediaDuration(playoutDuration)
        } else {
            dspProcessor.getMediaDuration(playoutDuration)
        }
    }

    override fun getSkippedOutputFrameCount(): Long = 0L
}

/**
 * Real-time stereo PCM DSP processor for SonicFlow.
 * Implements:
 * 1. Pitch-Linked Varispeed Resampling (4-point Catmull-Rom cubic interpolation with smooth rate slewing)
 * 2. 5-Band Stereo Equalizer (60Hz Low-Shelf, 230Hz, 910Hz, 3.6kHz Peaking, 14kHz High-Shelf) + Preamp
 * 3. Bass Boost (2nd-order Biquad Low-Shelf @ 85Hz + Sub warmth @ 165Hz)
 * 4. Hardcore (Aggressive Low-Shelf + Resonant Sub Punch @ 62Hz + Mid Scoop @ 460Hz + High Attack Shelf @ 5.2kHz + Soft Saturation)
 * 5. Lo-Fi (Vintage Low-Pass + Warmth High-Pass + Cozy Mid Bump + Tape Saturation + Subtle Wow/Flutter)
 * 6. Stereo Freeverb-style Algorithmic Reverb with Room / Studio / Hall / Ambient modes
 * 7. Master Safety Limiter / Soft-Clipper
 * 8. Lock-free Post-DSP PCM ring-buffer tap for the real-time FFT visualizer
 */
@OptIn(UnstableApi::class)
class VelvetDspAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var targetState: AudioEffectsState = AudioEffectsState()

    @Volatile
    private var chainManagedSpeed: Float? = null

    @Volatile
    var activeVarispeed: Float = 1.0f
        private set

    // Smoothed parameter values (prevent clicks/zipper noise during live slider drags)
    private var curVarispeed = 1.0f
    private var curPreampLinear = 1f
    private val curEqDb = FloatArray(5)
    private var curBassGain = 0f
    private var curHardcoreAmt = 0f
    private var curHardcoreDrive = 0f
    private var curLofiAmt = 0f
    private var curReverbMix = 0f
    private var curReverbMode = ReverbMode.STUDIO
    private var curLimiterEnabled = true

    private var sampleRate = 44100
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT

    // Pitch-linked varispeed resampler state
    private var varispeedCursor = 0.0
    private var histChannels: Array<FloatArray> = Array(2) { FloatArray(4) }
    private var inChannels: Array<FloatArray> = Array(2) { FloatArray(0) }
    private var inCapacity = 0

    // 5-band Graphic EQ Biquads
    private val eqBands = Array(5) { StereoBiquad() }
    private val lastEqDb = FloatArray(5) { Float.NaN }

    // Biquad states [L, R]
    private val bassShelf = StereoBiquad()
    private val bassWarmth = StereoBiquad()
    private val hcSubShelf = StereoBiquad()
    private val hcPunchPeak = StereoBiquad()
    private val hcMidScoop = StereoBiquad()
    private val hcHighShelf = StereoBiquad()

    // Lo-Fi Biquads + Tape Flutter buffer
    private val lofiHighPass = StereoBiquad()
    private val lofiLowPass = StereoBiquad()
    private val lofiWarmMid = StereoBiquad()
    private var lofiDelaySize = 256
    private var lofiDelayL = FloatArray(256)
    private var lofiDelayR = FloatArray(256)
    private var lofiWriteIdx = 0
    private var lofiLfoPhase = 0.0

    private var lastBassDb = Float.NaN
    private var lastHcAmt = Float.NaN
    private var lastHcDrive = Float.NaN
    private var lastLofiAmt = Float.NaN

    // Freeverb stereo delay buffers
    private val combDelaysL = intArrayOf(1116, 1188, 1277, 1356)
    private val combDelaysR = intArrayOf(1139, 1211, 1300, 1379)
    private val allPassDelaysL = intArrayOf(556, 441)
    private val allPassDelaysR = intArrayOf(579, 464)

    private var combBufL: Array<FloatArray> = emptyArray()
    private var combBufR: Array<FloatArray> = emptyArray()
    private var combIdxL = IntArray(4)
    private var combIdxR = IntArray(4)
    private var combFilterStoreL = FloatArray(4)
    private var combFilterStoreR = FloatArray(4)

    private var allPassBufL: Array<FloatArray> = emptyArray()
    private var allPassBufR: Array<FloatArray> = emptyArray()
    private var allPassIdxL = IntArray(2)
    private var allPassIdxR = IntArray(2)

    // Visualizer lock-free mono PCM ring buffer
    private val visualizerTapSize = 1024
    private val visualizerRing = FloatArray(visualizerTapSize)
    @Volatile
    private var visualizerWritePos = 0
    val visualizerSubscribers = AtomicInteger(0)

    @Volatile
    var activeSampleRate: Int = 44100
        private set

    fun updateEffectsState(state: AudioEffectsState) {
        targetState = state
        if (chainManagedSpeed == null) {
            activeVarispeed = resolveTargetVarispeed(state, null)
        }
    }

    fun setChainVarispeed(speed: Float?) {
        chainManagedSpeed = speed
        activeVarispeed = resolveTargetVarispeed(targetState, speed)
    }

    fun getMediaDuration(playoutDuration: Long): Long {
        val speed = activeVarispeed.coerceIn(0.50f, 1.50f)
        return if (abs(speed - 1.0f) < 0.0005f) {
            playoutDuration
        } else {
            (playoutDuration.toDouble() * speed.toDouble()).toLong()
        }
    }

    private fun resolveTargetVarispeed(state: AudioEffectsState, managed: Float?): Float {
        if (managed != null) {
            return managed.coerceIn(0.50f, 1.50f)
        }
        if (!state.masterEnabled) return 1.0f
        return if (abs(state.speed - state.pitch) < 0.005f || state.pitchLinkedToSpeed) {
            state.speed.coerceIn(0.50f, 1.50f)
        } else {
            1.0f
        }
    }

    fun copyLatestVisualizerSamples(dest: FloatArray): Int {
        val len = dest.size.coerceAtMost(visualizerTapSize)
        val writePos = visualizerWritePos
        var readPos = (writePos - len + visualizerTapSize) % visualizerTapSize
        for (i in 0 until len) {
            val s = visualizerRing[readPos]
            dest[i] = if (s.isFinite()) s else 0f
            readPos = (readPos + 1) % visualizerTapSize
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

        histChannels = Array(channelCount) { FloatArray(4) }
        inChannels = Array(channelCount) { FloatArray(0) }
        inCapacity = 0
        varispeedCursor = 0.0
        curVarispeed = resolveTargetVarispeed(targetState, chainManagedSpeed)
        activeVarispeed = curVarispeed

        allocateBuffers(sampleRate)
        resetFilterStates()
        lastEqDb.fill(Float.NaN)
        lastBassDb = Float.NaN
        lastHcAmt = Float.NaN
        lastHcDrive = Float.NaN
        lastLofiAmt = Float.NaN
        return inputAudioFormat
    }

    private fun allocateBuffers(sr: Int) {
        val scale = sr / 44100.0
        combBufL = Array(4) { i -> FloatArray((combDelaysL[i] * scale).toInt().coerceAtLeast(64)) }
        combBufR = Array(4) { i -> FloatArray((combDelaysR[i] * scale).toInt().coerceAtLeast(64)) }
        allPassBufL = Array(2) { i -> FloatArray((allPassDelaysL[i] * scale).toInt().coerceAtLeast(32)) }
        allPassBufR = Array(2) { i -> FloatArray((allPassDelaysR[i] * scale).toInt().coerceAtLeast(32)) }
        combIdxL = IntArray(4)
        combIdxR = IntArray(4)
        combFilterStoreL = FloatArray(4)
        combFilterStoreR = FloatArray(4)
        allPassIdxL = IntArray(2)
        allPassIdxR = IntArray(2)

        lofiDelaySize = (sr * 0.012).toInt().coerceIn(128, 4096)
        lofiDelayL = FloatArray(lofiDelaySize)
        lofiDelayR = FloatArray(lofiDelaySize)
        lofiWriteIdx = 0
        lofiLfoPhase = 0.0
    }

    private fun resetFilterStates() {
        eqBands.forEach { it.reset() }
        bassShelf.reset()
        bassWarmth.reset()
        hcSubShelf.reset()
        hcPunchPeak.reset()
        hcMidScoop.reset()
        hcHighShelf.reset()
        lofiHighPass.reset()
        lofiLowPass.reset()
        lofiWarmMid.reset()
        lofiDelayL.fill(0f)
        lofiDelayR.fill(0f)
        lofiWriteIdx = 0
        for (ch in histChannels) ch.fill(0f)
        varispeedCursor = 0.0
        for (buf in combBufL) buf.fill(0f)
        for (buf in combBufR) buf.fill(0f)
        for (buf in allPassBufL) buf.fill(0f)
        for (buf in allPassBufR) buf.fill(0f)
        combIdxL.fill(0)
        combIdxR.fill(0)
        combFilterStoreL.fill(0f)
        combFilterStoreR.fill(0f)
        allPassIdxL.fill(0)
        allPassIdxR.fill(0)
    }

    override fun onFlush() {
        resetFilterStates()
        val state = targetState
        val masterOn = state.masterEnabled
        curVarispeed = resolveTargetVarispeed(state, chainManagedSpeed)
        activeVarispeed = curVarispeed
        curReverbMix = if (masterOn && state.reverbEnabled) state.reverbIntensity.coerceIn(0f, 1f) else 0f
        curBassGain = if (masterOn && state.bassBoostEnabled) state.bassIntensity.coerceIn(0f, 1f) else 0f
        curHardcoreAmt = if (masterOn && state.hardcoreEnabled) state.hardcoreIntensity.coerceIn(0f, 1f) else 0f
        curHardcoreDrive = if (masterOn && state.hardcoreEnabled) state.hardcoreDrive.coerceIn(0f, 1f) else 0f
        curLofiAmt = if (masterOn && state.lofiEnabled) state.lofiIntensity.coerceIn(0f, 1f) else 0f
        curReverbMode = state.reverbMode
    }

    override fun onReset() {
        resetFilterStates()
        visualizerRing.fill(0f)
        visualizerWritePos = 0
        curVarispeed = 1.0f
    }

    override fun onQueueEndOfStream() {
        if (varispeedCursor < 0.0 && channelCount > 0) {
            val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
            val frameBytes = (bytesPerSample * channelCount).coerceAtLeast(bytesPerSample)
            val maxTailFrames = 8
            val outputBuffer = replaceOutputBuffer(maxTailFrames * frameBytes)
            outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

            val tapVisualizer = visualizerSubscribers.get() > 0
            var ringPos = visualizerWritePos
            val lfoInc = (2.0 * PI * 0.55) / sampleRate.toDouble()
            val extraChannels = (channelCount - 2).coerceAtLeast(0)
            var outFrames = 0

            while (varispeedCursor < 0.0 && outFrames < maxTailFrames) {
                val i = floor(varispeedCursor).toInt()
                val t = (varispeedCursor - i).toFloat()
                val left = interpolateHistoryOnly(0, i, t)
                val right = if (channelCount >= 2) interpolateHistoryOnly(1, i, t) else left
                val extra0 = if (extraChannels > 0) interpolateHistoryOnly(2, i, t) else 0f

                val processed = processStereoFrame(left, right, lfoInc)
                val pLeft = processed.first
                val pRight = processed.second

                if (tapVisualizer) {
                    visualizerRing[ringPos] = (pLeft + pRight) * 0.5f
                    ringPos = (ringPos + 1) % visualizerTapSize
                }

                writeSampleNormalized(outputBuffer, pLeft)
                if (channelCount >= 2) writeSampleNormalized(outputBuffer, pRight)
                for (c in 0 until extraChannels) {
                    writeSampleNormalized(outputBuffer, if (c == 0) extra0 else interpolateHistoryOnly(2 + c, i, t))
                }

                varispeedCursor += curVarispeed.coerceAtLeast(0.50f).toDouble()
                outFrames++
            }
            if (tapVisualizer) visualizerWritePos = ringPos
            varispeedCursor = 0.0
            outputBuffer.flip()
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = (bytesPerSample * channelCount).coerceAtLeast(bytesPerSample)
        val frameCount = remaining / frameBytes
        if (frameCount <= 0) return

        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        val state = targetState
        val masterOn = state.masterEnabled
        val tVarispeed = resolveTargetVarispeed(state, chainManagedSpeed)
        activeVarispeed = tVarispeed

        val eqOn = masterOn && state.eqEnabled
        val tPreamp = if (eqOn) {
            10.0.pow((state.eqPreampDb.coerceIn(-6f, 6f) / 20.0)).toFloat()
        } else 1f
        val targetEq = FloatArray(5) { idx ->
            if (eqOn) state.eqBandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) else 0f
        }
        val tBass = if (masterOn && state.bassBoostEnabled) state.bassIntensity.coerceIn(0f, 1f) else 0f
        val tHardcore = if (masterOn && state.hardcoreEnabled) state.hardcoreIntensity.coerceIn(0f, 1f) else 0f
        val tDrive = if (masterOn && state.hardcoreEnabled) state.hardcoreDrive.coerceIn(0f, 1f) else 0f
        val tLofi = if (masterOn && state.lofiEnabled) state.lofiIntensity.coerceIn(0f, 1f) else 0f
        val tReverb = if (masterOn && state.reverbEnabled) state.reverbIntensity.coerceIn(0f, 1f) else 0f
        curReverbMode = state.reverbMode
        curLimiterEnabled = state.limiterEnabled

        val tapVisualizer = visualizerSubscribers.get() > 0
        var ringPos = visualizerWritePos
        val smooth = 0.0025f
        val extraChannels = (channelCount - 2).coerceAtLeast(0)
        val lfoInc = (2.0 * PI * 0.55) / sampleRate.toDouble()

        val needsResampling = abs(tVarispeed - 1.0f) >= 0.0005f ||
            abs(curVarispeed - 1.0f) >= 0.0005f ||
            abs(varispeedCursor) >= 1e-6

        if (!needsResampling) {
            // Fast 1:1 path (zero resampling latency) while maintaining 4-sample tail history
            val validBytes = frameCount * frameBytes
            val outputBuffer = replaceOutputBuffer(validBytes)
            outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
            val tailStart = (frameCount - 4).coerceAtLeast(0)

            for (f in 0 until frameCount) {
                curPreampLinear += (tPreamp - curPreampLinear) * smooth
                for (b in 0 until 5) {
                    curEqDb[b] += (targetEq[b] - curEqDb[b]) * smooth
                }
                curBassGain += (tBass - curBassGain) * smooth
                curHardcoreAmt += (tHardcore - curHardcoreAmt) * smooth
                curHardcoreDrive += (tDrive - curHardcoreDrive) * smooth
                curLofiAmt += (tLofi - curLofiAmt) * smooth
                curReverbMix += (tReverb - curReverbMix) * smooth

                if (f and 31 == 0) {
                    updateCoefficientsIfNeeded()
                }

                val leftIn = readSampleNormalized(inputBuffer)
                val rightIn = if (channelCount >= 2) readSampleNormalized(inputBuffer) else leftIn

                if (f >= tailStart) {
                    val slot = f - tailStart + (4 - (frameCount - tailStart))
                    if (frameCount < 4) {
                        shiftHistAndAppend(0, leftIn)
                        if (channelCount >= 2) shiftHistAndAppend(1, rightIn)
                    } else {
                        histChannels[0][slot] = leftIn
                        if (channelCount >= 2) histChannels[1][slot] = rightIn
                    }
                }

                var extra0 = 0f
                for (c in 0 until extraChannels) {
                    val s = readSampleNormalized(inputBuffer)
                    if (c == 0) extra0 = s
                    if (f >= tailStart) {
                        if (frameCount < 4) {
                            shiftHistAndAppend(2 + c, s)
                        } else {
                            val slot = f - tailStart
                            histChannels[2 + c][slot] = s
                        }
                    }
                }

                val processed = processStereoFrame(leftIn, rightIn, lfoInc)
                val left = processed.first
                val right = processed.second

                if (tapVisualizer) {
                    visualizerRing[ringPos] = (left + right) * 0.5f
                    ringPos = (ringPos + 1) % visualizerTapSize
                }

                writeSampleNormalized(outputBuffer, left)
                if (channelCount >= 2) {
                    writeSampleNormalized(outputBuffer, right)
                }
                for (c in 0 until extraChannels) {
                    writeSampleNormalized(outputBuffer, extra0)
                }
            }

            if (tapVisualizer) visualizerWritePos = ringPos
            outputBuffer.flip()
            return
        }

        // Pitch-Linked Varispeed Resampling Path (4-point Catmull-Rom Cubic Interpolation)
        ensureInCapacity(frameCount)
        for (f in 0 until frameCount) {
            for (ch in 0 until channelCount) {
                inChannels[ch][f] = readSampleNormalized(inputBuffer)
            }
        }

        val minSpeed = minOf(curVarispeed, tVarispeed, 0.50f).coerceAtLeast(0.45f)
        val span = (frameCount - 2.0) - varispeedCursor
        val maxOutFrames = if (span <= 0.0) 4 else (ceil(span / minSpeed).toInt() + 8)
        val outputBuffer = replaceOutputBuffer(maxOutFrames * frameBytes)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        var outFrameIdx = 0
        while (floor(varispeedCursor).toInt() + 2 < frameCount && outFrameIdx < maxOutFrames) {
            curVarispeed += (tVarispeed - curVarispeed) * 0.004f
            curPreampLinear += (tPreamp - curPreampLinear) * smooth
            for (b in 0 until 5) {
                curEqDb[b] += (targetEq[b] - curEqDb[b]) * smooth
            }
            curBassGain += (tBass - curBassGain) * smooth
            curHardcoreAmt += (tHardcore - curHardcoreAmt) * smooth
            curHardcoreDrive += (tDrive - curHardcoreDrive) * smooth
            curLofiAmt += (tLofi - curLofiAmt) * smooth
            curReverbMix += (tReverb - curReverbMix) * smooth

            if (outFrameIdx and 31 == 0) {
                updateCoefficientsIfNeeded()
            }

            val i = floor(varispeedCursor).toInt()
            val t = (varispeedCursor - i).toFloat()

            val leftIn = catmullRomSample(0, i, t)
            val rightIn = if (channelCount >= 2) catmullRomSample(1, i, t) else leftIn

            val processed = processStereoFrame(leftIn, rightIn, lfoInc)
            val left = processed.first
            val right = processed.second

            if (tapVisualizer) {
                visualizerRing[ringPos] = (left + right) * 0.5f
                ringPos = (ringPos + 1) % visualizerTapSize
            }

            writeSampleNormalized(outputBuffer, left)
            if (channelCount >= 2) {
                writeSampleNormalized(outputBuffer, right)
            }
            for (c in 0 until extraChannels) {
                writeSampleNormalized(outputBuffer, catmullRomSample(2 + c, i, t))
            }

            varispeedCursor += curVarispeed.coerceIn(0.45f, 1.55f).toDouble()
            outFrameIdx++
        }

        // Preserve final 4 samples across buffer boundary for seamless continuity
        for (ch in 0 until channelCount) {
            val s0 = sampleAt(ch, frameCount - 4)
            val s1 = sampleAt(ch, frameCount - 3)
            val s2 = sampleAt(ch, frameCount - 2)
            val s3 = sampleAt(ch, frameCount - 1)
            val hist = histChannels[ch]
            hist[0] = s0; hist[1] = s1; hist[2] = s2; hist[3] = s3
        }
        varispeedCursor -= frameCount.toDouble()

        if (tapVisualizer) visualizerWritePos = ringPos
        outputBuffer.flip()
    }

    private fun processStereoFrame(
        inLeft: Float,
        inRight: Float,
        lfoInc: Double
    ): Pair<Float, Float> {
        var left = inLeft
        var right = inRight

        // 1. 5-Band Stereo Equalizer + Preamp
        val eqActive = abs(curPreampLinear - 1f) > 0.003f ||
            curEqDb.any { abs(it) > 0.05f }
        if (eqActive) {
            left *= curPreampLinear
            right *= curPreampLinear
            for (b in 0 until 5) {
                if (abs(curEqDb[b]) > 0.05f) {
                    left = eqBands[b].processLeft(left)
                    right = eqBands[b].processRight(right)
                }
            }
        }

        // 2. Bass Boost DSP
        if (curBassGain > 0.002f) {
            left = bassShelf.processLeft(left)
            right = bassShelf.processRight(right)
            left = bassWarmth.processLeft(left)
            right = bassWarmth.processRight(right)
        }

        // 3. Hardcore DSP (Aggressive multi-band EQ + analog soft-clipping punch)
        if (curHardcoreAmt > 0.002f) {
            left = hcSubShelf.processLeft(left)
            right = hcSubShelf.processRight(right)
            left = hcPunchPeak.processLeft(left)
            right = hcPunchPeak.processRight(right)
            left = hcMidScoop.processLeft(left)
            right = hcMidScoop.processRight(right)
            left = hcHighShelf.processLeft(left)
            right = hcHighShelf.processRight(right)

            val drive = 1.0f + curHardcoreAmt * (1.2f + curHardcoreDrive * 1.4f)
            val norm = tanh(drive.toDouble()).toFloat().coerceAtLeast(0.001f)
            val satL = tanh((left * drive).toDouble()).toFloat() / norm
            val satR = tanh((right * drive).toDouble()).toFloat() / norm
            val satMix = (0.35f + curHardcoreDrive * 0.45f) * curHardcoreAmt
            left = left * (1f - satMix) + satL * satMix
            right = right * (1f - satMix) + satR * satMix
        }

        // 4. Lo-Fi DSP (Warm vintage cassette filtering + subtle tape saturation & wow/flutter)
        if (curLofiAmt > 0.002f && lofiDelaySize >= 64) {
            val dryL = left
            val dryR = right

            var lfL = lofiHighPass.processLeft(dryL)
            var lfR = lofiHighPass.processRight(dryR)
            lfL = lofiLowPass.processLeft(lfL)
            lfR = lofiLowPass.processRight(lfR)
            lfL = lofiWarmMid.processLeft(lfL)
            lfR = lofiWarmMid.processRight(lfR)

            val tapeDrive = 1.15f + curLofiAmt * 0.85f
            val tapeNorm = tanh(tapeDrive.toDouble()).toFloat().coerceAtLeast(0.001f)
            lfL = tanh((lfL * tapeDrive).toDouble()).toFloat() / tapeNorm
            lfR = tanh((lfR * tapeDrive).toDouble()).toFloat() / tapeNorm

            lofiDelayL[lofiWriteIdx] = lfL
            lofiDelayR[lofiWriteIdx] = lfR
            lofiLfoPhase += lfoInc
            if (lofiLfoPhase > 2.0 * PI) lofiLfoPhase -= 2.0 * PI

            val modSamples = (1.0 + sin(lofiLfoPhase)) * (curLofiAmt * (sampleRate * 0.0012)) + 2.0
            val delaySamples = modSamples.toFloat().coerceIn(1f, (lofiDelaySize - 3).toFloat())
            val flutterL = readFractionalDelay(lofiDelayL, lofiWriteIdx, delaySamples, lofiDelaySize)
            val flutterR = readFractionalDelay(lofiDelayR, lofiWriteIdx, delaySamples + 0.7f, lofiDelaySize)
            lofiWriteIdx = (lofiWriteIdx + 1) % lofiDelaySize

            val lofiProcessedL = lfL * 0.65f + flutterL * 0.35f
            val lofiProcessedR = lfR * 0.65f + flutterR * 0.35f
            val mix = curLofiAmt.coerceIn(0f, 1f)
            left = dryL * (1f - mix) + lofiProcessedL * mix
            right = dryR * (1f - mix) + lofiProcessedR * mix
        }

        // 5. Stereo Freeverb-style Algorithmic Reverb (Room / Studio / Hall / Ambient)
        if (curReverbMix > 0.002f && combBufL.size == 4) {
            val mode = curReverbMode
            val feedback = (mode.feedbackBase + curReverbMix * 0.14f).coerceIn(0.42f, 0.93f)
            val damp = mode.damping
            val wet = curReverbMix * (0.34f + mode.stereoWidth * 0.35f)
            val dry = 1.0f - curReverbMix * 0.16f

            val inMono = (left + right) * 0.5f * 0.28f
            var outL = 0f
            var outR = 0f

            for (i in 0 until 4) {
                val bufL = combBufL[i]
                val idxL = combIdxL[i]
                val delayedL = bufL[idxL]
                combFilterStoreL[i] = delayedL * (1f - damp) + combFilterStoreL[i] * damp
                bufL[idxL] = inMono + combFilterStoreL[i] * feedback
                combIdxL[i] = (idxL + 1) % bufL.size
                outL += delayedL

                val bufR = combBufR[i]
                val idxR = combIdxR[i]
                val delayedR = bufR[idxR]
                combFilterStoreR[i] = delayedR * (1f - damp) + combFilterStoreR[i] * damp
                bufR[idxR] = inMono + combFilterStoreR[i] * feedback
                combIdxR[i] = (idxR + 1) % bufR.size
                outR += delayedR
            }

            for (i in 0 until 2) {
                val apL = allPassBufL[i]
                val idxL = allPassIdxL[i]
                val bufOutL = apL[idxL]
                apL[idxL] = outL + bufOutL * 0.5f
                outL = bufOutL - outL
                allPassIdxL[i] = (idxL + 1) % apL.size

                val apR = allPassBufR[i]
                val idxR = allPassIdxR[i]
                val bufOutR = apR[idxR]
                apR[idxR] = outR + bufOutR * 0.5f
                outR = bufOutR - outR
                allPassIdxR[i] = (idxR + 1) % apR.size
            }

            val cross = (1f - mode.stereoWidth * 0.6f).coerceIn(0.60f, 0.92f)
            val crossSide = 1f - cross
            val wetL = outL * cross + outR * crossSide
            val wetR = outR * cross + outL * crossSide
            left = left * dry + wetL * wet
            right = right * dry + wetR * wet
        }

        // 6. Master Anti-Clipping Safety Limiter + Headroom Compensation
        val boostHeadroom = 1.0f / (1.0f + curBassGain * 0.25f + curHardcoreAmt * 0.32f)
        left *= boostHeadroom
        right *= boostHeadroom

        if (!left.isFinite()) left = 0f
        if (!right.isFinite()) right = 0f

        if (curLimiterEnabled) {
            left = softLimit(left)
            right = softLimit(right)
        } else {
            left = left.coerceIn(-1f, 1f)
            right = right.coerceIn(-1f, 1f)
        }

        return left to right
    }

    private fun ensureInCapacity(frames: Int) {
        if (frames > inCapacity || inChannels.size != channelCount) {
            val newCap = maxOf(frames, inCapacity * 2, 2048)
            inChannels = Array(channelCount) { FloatArray(newCap) }
            inCapacity = newCap
        }
    }

    private fun shiftHistAndAppend(ch: Int, sample: Float) {
        val hist = histChannels[ch]
        hist[0] = hist[1]
        hist[1] = hist[2]
        hist[2] = hist[3]
        hist[3] = sample
    }

    private fun sampleAt(ch: Int, idx: Int): Float {
        return if (idx >= 0) {
            inChannels[ch][idx]
        } else {
            histChannels[ch][(idx + 4).coerceIn(0, 3)]
        }
    }

    private fun catmullRomSample(ch: Int, i: Int, t: Float): Float {
        val y0 = sampleAt(ch, i - 1)
        val y1 = sampleAt(ch, i)
        val y2 = sampleAt(ch, i + 1)
        val y3 = sampleAt(ch, i + 2)
        return catmullRom(y0, y1, y2, y3, t)
    }

    private fun interpolateHistoryOnly(ch: Int, i: Int, t: Float): Float {
        fun histAt(idx: Int): Float = if (idx < 0) histChannels[ch][(idx + 4).coerceIn(0, 3)] else 0f
        return catmullRom(histAt(i - 1), histAt(i), histAt(i + 1), histAt(i + 2), t)
    }

    private fun catmullRom(y0: Float, y1: Float, y2: Float, y3: Float, t: Float): Float {
        val t2 = t * t
        val t3 = t2 * t
        return 0.5f * (
            (2f * y1) +
                (-y0 + y2) * t +
                (2f * y0 - 5f * y1 + 4f * y2 - y3) * t2 +
                (-y0 + 3f * y1 - 3f * y2 + y3) * t3
            )
    }

    private fun readFractionalDelay(buffer: FloatArray, writeIdx: Int, delaySamples: Float, size: Int): Float {
        val intDelay = delaySamples.toInt()
        val frac = delaySamples - intDelay
        val idx0 = (writeIdx - intDelay + size) % size
        val idx1 = (idx0 - 1 + size) % size
        return buffer[idx0] * (1f - frac) + buffer[idx1] * frac
    }

    private fun softLimit(x: Float): Float {
        val absX = abs(x)
        return if (absX <= 0.82f) {
            x
        } else {
            val excess = absX - 0.82f
            val limited = 0.82f + 0.17f * tanh((excess * 4.5f).toDouble()).toFloat()
            if (x >= 0f) limited else -limited
        }
    }

    private fun updateCoefficientsIfNeeded() {
        val fs = sampleRate.toFloat()
        for (b in 0 until 5) {
            val db = curEqDb[b]
            if (abs(db - lastEqDb[b]) > 0.08f || lastEqDb[b].isNaN()) {
                lastEqDb[b] = db
                when (b) {
                    0 -> eqBands[0].setLowShelf(fs, 60f, 0.707f, db)
                    1 -> eqBands[1].setPeaking(fs, 230f, 1.0f, db)
                    2 -> eqBands[2].setPeaking(fs, 910f, 1.0f, db)
                    3 -> eqBands[3].setPeaking(fs, 3600f, 1.0f, db)
                    4 -> eqBands[4].setHighShelf(fs, 14000f, 0.707f, db)
                }
            }
        }

        val bassDb = curBassGain * 10.5f
        if (abs(bassDb - lastBassDb) > 0.08f || lastBassDb.isNaN()) {
            lastBassDb = bassDb
            bassShelf.setLowShelf(fs, 85f, 0.707f, bassDb)
            bassWarmth.setLowShelf(fs, 165f, 0.707f, bassDb * 0.28f)
        }

        if (abs(curHardcoreAmt - lastHcAmt) > 0.01f ||
            abs(curHardcoreDrive - lastHcDrive) > 0.01f ||
            lastHcAmt.isNaN()
        ) {
            lastHcAmt = curHardcoreAmt
            lastHcDrive = curHardcoreDrive
            val amt = curHardcoreAmt
            hcSubShelf.setLowShelf(fs, 95f, 0.75f, amt * 10.0f)
            hcPunchPeak.setPeaking(fs, 62f, 1.35f, amt * 5.0f)
            hcMidScoop.setPeaking(fs, 460f, 1.0f, -amt * (2.5f + curHardcoreDrive * 2.0f))
            hcHighShelf.setHighShelf(fs, 5200f, 0.707f, amt * (4.0f + curHardcoreDrive * 3.0f))
        }

        if (abs(curLofiAmt - lastLofiAmt) > 0.01f || lastLofiAmt.isNaN()) {
            lastLofiAmt = curLofiAmt
            val amt = curLofiAmt.coerceIn(0f, 1f)
            val lpFreq = 6200f - amt * 3400f
            val hpFreq = 65f + amt * 55f
            lofiHighPass.setHighPass(fs, hpFreq, 0.707f)
            lofiLowPass.setLowPass(fs, lpFreq, 0.72f)
            lofiWarmMid.setPeaking(fs, 380f, 0.9f, amt * 3.2f)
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

    private class StereoBiquad {
        private var b0 = 1.0f
        private var b1 = 0.0f
        private var b2 = 0.0f
        private var a1 = 0.0f
        private var a2 = 0.0f

        private var z1L = 0.0f
        private var z2L = 0.0f
        private var z1R = 0.0f
        private var z2R = 0.0f

        fun reset() {
            z1L = 0f; z2L = 0f; z1R = 0f; z2R = 0f
        }

        fun processLeft(x: Float): Float {
            val y = b0 * x + z1L
            z1L = b1 * x - a1 * y + z2L
            z2L = b2 * x - a2 * y
            if (!y.isFinite()) {
                z1L = 0f; z2L = 0f
                return 0f
            }
            return y
        }

        fun processRight(x: Float): Float {
            val y = b0 * x + z1R
            z1R = b1 * x - a1 * y + z2R
            z2R = b2 * x - a2 * y
            if (!y.isFinite()) {
                z1R = 0f; z2R = 0f
                return 0f
            }
            return y
        }

        fun setLowShelf(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
            if (abs(a0) < 1e-9) return
            b0 = ((a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0).toFloat()
            b1 = ((2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0).toFloat()
            b2 = ((a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0).toFloat()
            a1 = ((-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0).toFloat()
            a2 = (((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0).toFloat()
        }

        fun setHighShelf(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
            if (abs(a0) < 1e-9) return
            b0 = ((a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0).toFloat()
            b1 = ((-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0).toFloat()
            b2 = ((a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0).toFloat()
            a1 = ((2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0).toFloat()
            a2 = (((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0).toFloat()
        }

        fun setPeaking(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val a0 = 1.0 + alpha / a
            if (abs(a0) < 1e-9) return
            b0 = ((1.0 + alpha * a) / a0).toFloat()
            b1 = ((-2.0 * cosW0) / a0).toFloat()
            b2 = ((1.0 - alpha * a) / a0).toFloat()
            a1 = ((-2.0 * cosW0) / a0).toFloat()
            a2 = ((1.0 - alpha / a) / a0).toFloat()
        }

        fun setLowPass(fs: Float, fc: Float, q: Float) {
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val a0 = 1.0 + alpha
            if (abs(a0) < 1e-9) return
            b0 = (((1.0 - cosW0) / 2.0) / a0).toFloat()
            b1 = ((1.0 - cosW0) / a0).toFloat()
            b2 = (((1.0 - cosW0) / 2.0) / a0).toFloat()
            a1 = ((-2.0 * cosW0) / a0).toFloat()
            a2 = ((1.0 - alpha) / a0).toFloat()
        }

        fun setHighPass(fs: Float, fc: Float, q: Float) {
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val a0 = 1.0 + alpha
            if (abs(a0) < 1e-9) return
            b0 = (((1.0 + cosW0) / 2.0) / a0).toFloat()
            b1 = (-(1.0 + cosW0) / a0).toFloat()
            b2 = (((1.0 + cosW0) / 2.0) / a0).toFloat()
            a1 = ((-2.0 * cosW0) / a0).toFloat()
            a2 = ((1.0 - alpha) / a0).toFloat()
        }
    }
}

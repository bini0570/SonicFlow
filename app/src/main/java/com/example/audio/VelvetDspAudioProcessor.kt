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
import com.example.model.DspTelemetry
import com.example.model.EQ_BAND_COUNT
import com.example.model.EQ_BAND_FREQS_HZ
import com.example.model.ReverbMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

internal fun Float.safeCoerceIn(minVal: Float, maxVal: Float, fallback: Float = minVal): Float {
    val safe = if (isFinite()) this else fallback
    return safe.coerceIn(minVal, maxVal)
}

/**
 * Custom Media3 [AudioProcessorChain] routing Nexora's 4-stage audiophile float DSP pipeline
 * seamlessly inside ExoPlayer's [androidx.media3.exoplayer.audio.DefaultAudioSink].
 *
 * Linked Slowed varispeed runs natively inside [VelvetDspAudioProcessor] using 4-point
 * Catmull-Rom cubic interpolation so pitch lowers smoothly without metallic time-stretch artifacts.
 */
@OptIn(UnstableApi::class)
class VelvetAudioProcessorChain(
    private val dspProcessor: VelvetDspAudioProcessor
) : AudioProcessorChain {

    private val sonicAudioProcessor = SonicAudioProcessor()
    private val processors: Array<AudioProcessor> = arrayOf(sonicAudioProcessor, dspProcessor)

    @Volatile
    private var useSonicTimeStretch = false

    override fun getAudioProcessors(): Array<AudioProcessor> = processors

    override fun applyPlaybackParameters(playbackParameters: PlaybackParameters): PlaybackParameters {
        val speed = playbackParameters.speed.safeCoerceIn(0.20f, 2.00f, 1.00f)
        val pitch = playbackParameters.pitch.safeCoerceIn(0.20f, 2.00f, speed)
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
 * Studio-grade real-time stereo PCM DSP processor for Nexora:
 * 1. Pitch-Linked Slowed Varispeed Resampling (4-point Catmull-Rom cubic interpolation, 0.50x..1.00x)
 * 2. 10-Band 64-bit Double Precision Stereo RBJ Biquad Equalizer (32Hz..16kHz) + Preamp
 * 3. Bass Boost (64-bit Low-Shelf @ 82Hz + Punch Warmth Peaking @ 150Hz)
 * 4. Stereo Freeverb Algorithmic Reverb (Room, Hall, Ambient, Deep Space) with pre-delay ring buffer
 * 5. Always-on Smooth Soft-Knee Stereo-Linked Peak Limiter + TPDF Dither (prevents clipping on combined FX)
 * 6. Lock-free telemetry and post-DSP visualizer ring buffer tap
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

    // Smoothed parameter values (eliminates zipper noise & clicks on live slider drags)
    private var curVarispeed = 1.0f
    private var curPreampLinear = 1.0f
    private val curEqDb = FloatArray(EQ_BAND_COUNT)
    private val targetEqDb = FloatArray(EQ_BAND_COUNT)
    private var curBassGain = 0f
    private var curReverbMix = 0f
    private var curReverbMode = ReverbMode.ROOM
    private var curPreDelaySamples = 530f

    private var smoothCoeff = 0.0025f
    private var varispeedSmoothCoeff = 0.004f
    private var hasActiveEq = false

    private var outSampleL = 0f
    private var outSampleR = 0f

    private var sampleRate = 44100
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT

    // Pitch-linked varispeed resampler state
    private var varispeedCursor = 0.0
    private var histChannels: Array<FloatArray> = Array(2) { FloatArray(4) }
    private var inChannels: Array<FloatArray> = Array(2) { FloatArray(0) }
    private var inCapacity = 0

    // 10-band Equalizer (64-bit Double accumulators prevent low-freq quantization noise)
    private val eqBands = Array(EQ_BAND_COUNT) { StereoBiquad() }
    private val lastEqDb = FloatArray(EQ_BAND_COUNT) { Float.NaN }

    // Bass Boost Biquads
    private val bassShelf = StereoBiquad()
    private val bassWarmth = StereoBiquad()
    private var lastBassDb = Float.NaN
    private var bassFiltersDirty = false

    // Stereo Pre-Delay ring buffer for Reverb (up to 100ms)
    private var preDelayMaxSize = 4800
    private var preDelayBufL = FloatArray(preDelayMaxSize)
    private var preDelayBufR = FloatArray(preDelayMaxSize)
    private var preDelayWriteIdx = 0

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

    // Smooth Soft-Knee Stereo-Linked Master Limiter (always active safety protection)
    private val limitThreshold = 0.86f
    private val limitCeiling = 0.985f
    private var limiterAttackCoeff = 0.985f
    private var limiterReleaseCoeff = 0.9997f
    private var limiterGain = 1.0f

    // Minimal-CPU fast LCG PRNG for TPDF dither when quantizing to 16-bit PCM
    private var ditherState = 0x12345678

    // Per-block telemetry accumulators (audio thread only)
    private var blockPeakL = 0f
    private var blockPeakR = 0f
    private var blockSumSq = 0.0
    private var blockFrameCount = 0
    private var blockMinLimiterGain = 1.0f
    private var blockClippingGuard = false
    private var smoothedPeakL = 0f
    private var smoothedPeakR = 0f
    private var smoothedRms = 0f

    private val telemetryPeakLeftDbBits = AtomicInteger(SILENT_DB.toRawBits())
    private val telemetryPeakRightDbBits = AtomicInteger(SILENT_DB.toRawBits())
    private val telemetryRmsDbBits = AtomicInteger(SILENT_DB.toRawBits())
    private val telemetryGainReductionDbBits = AtomicInteger(0f.toRawBits())
    private val telemetryClippingGuardActive = AtomicBoolean(false)

    // Post-DSP visualizer ring buffer (read lock-free by FFT analyzer)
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

    fun getTelemetry(): DspTelemetry {
        return DspTelemetry(
            peakLeftDb = Float.fromBits(telemetryPeakLeftDbBits.get()),
            peakRightDb = Float.fromBits(telemetryPeakRightDbBits.get()),
            rmsDb = Float.fromBits(telemetryRmsDbBits.get()),
            gainReductionDb = Float.fromBits(telemetryGainReductionDbBits.get()),
            isClippingGuardActive = telemetryClippingGuardActive.get()
        )
    }

    fun getMediaDuration(playoutDuration: Long): Long {
        val speed = activeVarispeed.safeCoerceIn(0.20f, 2.00f, 1.00f)
        return if (abs(speed - 1.0f) < 0.0005f) {
            playoutDuration
        } else {
            (playoutDuration.toDouble() * speed.toDouble()).toLong()
        }
    }

    private fun resolveTargetVarispeed(state: AudioEffectsState, managed: Float?): Float {
        if (managed != null) {
            return managed.safeCoerceIn(0.20f, 2.00f, 1.00f)
        }
        return state.effectiveSpeed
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
        if (inputAudioFormat.channelCount !in 1..8 || inputAudioFormat.sampleRate <= 0) {
            return AudioFormat.NOT_SET
        }

        sampleRate = inputAudioFormat.sampleRate.coerceIn(8000, 384000)
        activeSampleRate = sampleRate
        channelCount = inputAudioFormat.channelCount
        encoding = inputAudioFormat.encoding

        val srD = sampleRate.toDouble()
        smoothCoeff = (1.0 - exp(-1.0 / (0.008 * srD))).toFloat().coerceIn(0.0005f, 0.05f)
        varispeedSmoothCoeff = (1.0 - exp(-1.0 / (0.0055 * srD))).toFloat().coerceIn(0.0008f, 0.08f)
        limiterAttackCoeff = exp(-1.0 / (0.0015 * srD)).toFloat().coerceIn(0.5f, 0.9995f)
        limiterReleaseCoeff = exp(-1.0 / (0.090 * srD)).toFloat().coerceIn(0.9f, 0.99995f)

        histChannels = Array(channelCount) { FloatArray(4) }
        inChannels = Array(channelCount) { FloatArray(0) }
        inCapacity = 0
        varispeedCursor = 0.0
        curVarispeed = resolveTargetVarispeed(targetState, chainManagedSpeed)
        activeVarispeed = curVarispeed

        allocateBuffers(sampleRate)
        resetFilterStates()
        invalidateCoefficientCache()
        resetTelemetry()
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

        preDelayMaxSize = (sr * 0.110).toInt().coerceIn(256, 44000)
        preDelayBufL = FloatArray(preDelayMaxSize)
        preDelayBufR = FloatArray(preDelayMaxSize)
        preDelayWriteIdx = 0
        curPreDelaySamples = (targetState.reverbMode.preDelayMs * 0.001f * sr)
            .safeCoerceIn(1f, (preDelayMaxSize - 3).toFloat(), 530f)
    }

    private fun invalidateCoefficientCache() {
        lastEqDb.fill(Float.NaN)
        lastBassDb = Float.NaN
    }

    private fun resetFilterStates() {
        for (i in 0 until EQ_BAND_COUNT) eqBands[i].reset()
        bassShelf.reset()
        bassWarmth.reset()
        bassFiltersDirty = false
        preDelayBufL.fill(0f)
        preDelayBufR.fill(0f)
        preDelayWriteIdx = 0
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
        limiterGain = 1.0f
    }

    private fun resetTelemetry() {
        blockPeakL = 0f
        blockPeakR = 0f
        blockSumSq = 0.0
        blockFrameCount = 0
        blockMinLimiterGain = 1.0f
        blockClippingGuard = false
        smoothedPeakL = 0f
        smoothedPeakR = 0f
        smoothedRms = 0f
        telemetryPeakLeftDbBits.set(SILENT_DB.toRawBits())
        telemetryPeakRightDbBits.set(SILENT_DB.toRawBits())
        telemetryRmsDbBits.set(SILENT_DB.toRawBits())
        telemetryGainReductionDbBits.set(0f.toRawBits())
        telemetryClippingGuardActive.set(false)
    }

    override fun onFlush() {
        resetFilterStates()
        resetTelemetry()
        val state = targetState
        val masterOn = state.masterEnabled
        curVarispeed = resolveTargetVarispeed(state, chainManagedSpeed)
        activeVarispeed = curVarispeed

        val eqOn = masterOn && state.eqEnabled
        curPreampLinear = if (eqOn) {
            10.0.pow((state.eqPreampDb.safeCoerceIn(-6f, 6f, 0f) / 20.0)).toFloat()
        } else 1.0f
        val rawBands = state.eqBandsDb
        for (i in 0 until EQ_BAND_COUNT) {
            val rawDb = if (i < rawBands.size) rawBands[i] else 0f
            curEqDb[i] = if (eqOn && rawDb.isFinite()) rawDb.coerceIn(-12f, 12f) else 0f
        }

        curBassGain = if (masterOn && state.bassBoostEnabled) state.bassIntensity.safeCoerceIn(0f, 1f, 0.60f) else 0f
        curReverbMix = if (masterOn && state.reverbEnabled) state.reverbIntensity.safeCoerceIn(0f, 1f, 0.50f) else 0f
        curReverbMode = state.reverbMode
        curPreDelaySamples = (state.reverbMode.preDelayMs * 0.001f * sampleRate)
            .safeCoerceIn(1f, (preDelayMaxSize - 3).toFloat(), 530f)

        invalidateCoefficientCache()
        updateCoefficientsIfNeeded()
    }

    override fun onReset() {
        resetFilterStates()
        resetTelemetry()
        visualizerRing.fill(0f)
        visualizerWritePos = 0
        curVarispeed = 1.0f
        curPreampLinear = 1.0f
        curEqDb.fill(0f)
        curBassGain = 0f
        curReverbMix = 0f
        hasActiveEq = false
        invalidateCoefficientCache()
    }

    override fun onQueueEndOfStream() {
        if (varispeedCursor < 0.0 && varispeedCursor.isFinite() && channelCount > 0) {
            val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
            val frameBytes = (bytesPerSample * channelCount).coerceAtLeast(bytesPerSample)
            val maxTailFrames = 8
            val outputBuffer = replaceOutputBuffer(maxTailFrames * frameBytes)
            outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

            val tapVisualizer = visualizerSubscribers.get() > 0
            var ringPos = visualizerWritePos
            val extraChannels = (channelCount - 2).coerceAtLeast(0)
            var outFrames = 0

            while (varispeedCursor < 0.0 && outFrames < maxTailFrames) {
                val i = floor(varispeedCursor).toInt()
                val t = (varispeedCursor - i).toFloat()
                val left = interpolateHistoryOnly(0, i, t)
                val right = if (channelCount >= 2) interpolateHistoryOnly(1, i, t) else left
                val extra0 = if (extraChannels > 0) interpolateHistoryOnly(2, i, t) else 0f

                processStereoFrame(left, right)
                val pLeft = outSampleL
                val pRight = outSampleR

                if (tapVisualizer) {
                    visualizerRing[ringPos] = (pLeft + pRight) * 0.5f
                    ringPos = (ringPos + 1) % visualizerTapSize
                }

                writeSampleNormalized(outputBuffer, pLeft)
                if (channelCount >= 2) writeSampleNormalized(outputBuffer, pRight)
                for (c in 0 until extraChannels) {
                    writeSampleNormalized(
                        outputBuffer,
                        if (c == 0) extra0 else interpolateHistoryOnly(2 + c, i, t)
                    )
                }

                varispeedCursor += curVarispeed.safeCoerceIn(0.20f, 2.00f, 1.00f).toDouble()
                outFrames++
            }
            if (tapVisualizer) visualizerWritePos = ringPos
            flushBlockTelemetry()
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
        if (frameCount <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        val state = targetState
        val masterOn = state.masterEnabled
        val tVarispeed = resolveTargetVarispeed(state, chainManagedSpeed)
        activeVarispeed = tVarispeed

        val eqOn = masterOn && state.eqEnabled
        val tPreamp = if (eqOn) {
            10.0.pow((state.eqPreampDb.safeCoerceIn(-6f, 6f, 0f) / 20.0)).toFloat()
        } else 1.0f
        val rawBands = state.eqBandsDb
        for (idx in 0 until EQ_BAND_COUNT) {
            val rawDb = if (idx < rawBands.size) rawBands[idx] else 0f
            targetEqDb[idx] = if (eqOn && rawDb.isFinite()) rawDb.coerceIn(-12f, 12f) else 0f
        }

        val tBass = if (masterOn && state.bassBoostEnabled) state.bassIntensity.safeCoerceIn(0f, 1f, 0.60f) else 0f
        val tReverb = if (masterOn && state.reverbEnabled) state.reverbIntensity.safeCoerceIn(0f, 1f, 0.50f) else 0f
        val mode = state.reverbMode
        curReverbMode = mode
        val tPreDelaySamples = (mode.preDelayMs * 0.001f * sampleRate)
            .safeCoerceIn(1f, (preDelayMaxSize - 3).toFloat(), 530f)

        val tapVisualizer = visualizerSubscribers.get() > 0
        var ringPos = visualizerWritePos
        val smooth = smoothCoeff
        val vSmooth = varispeedSmoothCoeff
        val extraChannels = (channelCount - 2).coerceAtLeast(0)

        if (!varispeedCursor.isFinite()) varispeedCursor = 0.0
        val needsResampling = abs(tVarispeed - 1.0f) >= 0.0005f ||
            abs(curVarispeed - 1.0f) >= 0.0005f ||
            abs(varispeedCursor) >= 1e-6

        if (!needsResampling) {
            val validBytes = frameCount * frameBytes
            val outputBuffer = replaceOutputBuffer(validBytes)
            outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
            val tailStart = (frameCount - 4).coerceAtLeast(0)

            for (f in 0 until frameCount) {
                slewParameters(tPreamp, tBass, tReverb, tPreDelaySamples, smooth)
                if ((f and 31) == 0) {
                    updateCoefficientsIfNeeded()
                }

                val leftIn = readSampleNormalized(inputBuffer)
                val rightIn = if (channelCount >= 2) readSampleNormalized(inputBuffer) else leftIn

                if (f >= tailStart) {
                    if (frameCount < 4) {
                        shiftHistAndAppend(0, leftIn)
                        if (channelCount >= 2) shiftHistAndAppend(1, rightIn)
                    } else {
                        val slot = (f - tailStart).coerceIn(0, 3)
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
                            val slot = (f - tailStart).coerceIn(0, 3)
                            histChannels[2 + c][slot] = s
                        }
                    }
                }

                processStereoFrame(leftIn, rightIn)
                val left = outSampleL
                val right = outSampleR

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

            if (inputBuffer.hasRemaining()) inputBuffer.position(inputBuffer.limit())
            if (tapVisualizer) visualizerWritePos = ringPos
            flushBlockTelemetry()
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
        if (inputBuffer.hasRemaining()) inputBuffer.position(inputBuffer.limit())

        val minSpeed = minOf(curVarispeed, tVarispeed).safeCoerceIn(0.20f, 2.00f, 0.20f)
        val span = (frameCount - 2.0) - varispeedCursor
        val maxOutFrames = if (span <= 0.0) 8 else (ceil(span / minSpeed).toInt() + 12)
        val outputBuffer = replaceOutputBuffer(maxOutFrames * frameBytes)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        var outFrameIdx = 0
        while (floor(varispeedCursor).toInt() + 2 < frameCount && outFrameIdx < maxOutFrames) {
            curVarispeed = (curVarispeed + (tVarispeed - curVarispeed) * vSmooth).safeCoerceIn(0.20f, 2.00f, tVarispeed)
            slewParameters(tPreamp, tBass, tReverb, tPreDelaySamples, smooth)
            if ((outFrameIdx and 31) == 0) {
                updateCoefficientsIfNeeded()
            }

            val i = floor(varispeedCursor).toInt()
            val t = (varispeedCursor - i).toFloat()

            val leftIn = catmullRomSample(0, i, t, frameCount)
            val rightIn = if (channelCount >= 2) catmullRomSample(1, i, t, frameCount) else leftIn

            processStereoFrame(leftIn, rightIn)
            val left = outSampleL
            val right = outSampleR

            if (tapVisualizer) {
                visualizerRing[ringPos] = (left + right) * 0.5f
                ringPos = (ringPos + 1) % visualizerTapSize
            }

            writeSampleNormalized(outputBuffer, left)
            if (channelCount >= 2) {
                writeSampleNormalized(outputBuffer, right)
            }
            for (c in 0 until extraChannels) {
                writeSampleNormalized(outputBuffer, catmullRomSample(2 + c, i, t, frameCount))
            }

            varispeedCursor += curVarispeed.safeCoerceIn(0.20f, 2.00f, 1.00f).toDouble()
            outFrameIdx++
        }

        for (ch in 0 until channelCount) {
            val s0 = sampleAt(ch, frameCount - 4, frameCount)
            val s1 = sampleAt(ch, frameCount - 3, frameCount)
            val s2 = sampleAt(ch, frameCount - 2, frameCount)
            val s3 = sampleAt(ch, frameCount - 1, frameCount)
            val hist = histChannels[ch]
            hist[0] = s0; hist[1] = s1; hist[2] = s2; hist[3] = s3
        }
        varispeedCursor -= frameCount.toDouble()

        if (tapVisualizer) visualizerWritePos = ringPos
        flushBlockTelemetry()
        outputBuffer.flip()
    }

    private fun slewParameters(
        tPreamp: Float,
        tBass: Float,
        tReverb: Float,
        tPreDelaySamples: Float,
        smooth: Float
    ) {
        curPreampLinear += (tPreamp - curPreampLinear) * smooth
        for (b in 0 until EQ_BAND_COUNT) {
            curEqDb[b] += (targetEqDb[b] - curEqDb[b]) * smooth
        }
        curBassGain += (tBass - curBassGain) * smooth
        curReverbMix += (tReverb - curReverbMix) * smooth
        curPreDelaySamples += (tPreDelaySamples - curPreDelaySamples) * (smooth * 0.5f)
    }

    private fun processStereoFrame(inLeft: Float, inRight: Float) {
        var left = if (inLeft.isFinite()) inLeft else 0f
        var right = if (inRight.isFinite()) inRight else 0f

        // 1. 10-Band 64-bit Stereo RBJ Biquad Equalizer + Preamp
        if (hasActiveEq) {
            left *= curPreampLinear
            right *= curPreampLinear
            for (b in 0 until EQ_BAND_COUNT) {
                if (abs(curEqDb[b]) > 0.04f) {
                    left = eqBands[b].processLeft(left)
                    right = eqBands[b].processRight(right)
                }
            }
        }

        // 2. Bass Boost DSP (Low-Shelf @ 92Hz + Punch Warmth @ 130Hz)
        if (curBassGain > 0.002f) {
            bassFiltersDirty = true
            left = bassShelf.processLeft(left)
            right = bassShelf.processRight(right)
            left = bassWarmth.processLeft(left)
            right = bassWarmth.processRight(right)
        } else if (bassFiltersDirty) {
            bassShelf.reset()
            bassWarmth.reset()
            bassFiltersDirty = false
        }

        // 3. Stereo Freeverb Algorithmic Reverb (Room, Hall, Ambient, Deep Space)
        if (curReverbMix > 0.002f && combBufL.size == 4 && preDelayMaxSize >= 64) {
            val mode = curReverbMode
            val feedback = (mode.feedbackBase + curReverbMix * 0.08f).coerceIn(0.42f, 0.96f)
            val damp = mode.damping
            val wet = curReverbMix * (0.34f + mode.stereoWidth * 0.36f)
            val dry = 1.0f - curReverbMix * 0.16f

            preDelayBufL[preDelayWriteIdx] = left
            preDelayBufR[preDelayWriteIdx] = right
            val delayedInL = readFractionalDelay(preDelayBufL, preDelayWriteIdx, curPreDelaySamples, preDelayMaxSize)
            val delayedInR = readFractionalDelay(preDelayBufR, preDelayWriteIdx, curPreDelaySamples, preDelayMaxSize)
            preDelayWriteIdx = (preDelayWriteIdx + 1) % preDelayMaxSize

            val inCombL = (delayedInL * 0.82f + delayedInR * 0.18f) * 0.25f
            val inCombR = (delayedInR * 0.82f + delayedInL * 0.18f) * 0.25f

            var outL = 0f
            var outR = 0f

            for (i in 0 until 4) {
                val bufL = combBufL[i]
                val idxL = combIdxL[i]
                val delayedL = bufL[idxL]
                combFilterStoreL[i] = delayedL * (1f - damp) + combFilterStoreL[i] * damp
                bufL[idxL] = inCombL + combFilterStoreL[i] * feedback
                combIdxL[i] = (idxL + 1) % bufL.size
                outL += delayedL

                val bufR = combBufR[i]
                val idxR = combIdxR[i]
                val delayedR = bufR[idxR]
                combFilterStoreR[i] = delayedR * (1f - damp) + combFilterStoreR[i] * damp
                bufR[idxR] = inCombR + combFilterStoreR[i] * feedback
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

            val cross = (1f - mode.stereoWidth * 0.55f).coerceIn(0.55f, 0.92f)
            val crossSide = 1f - cross
            val wetL = outL * cross + outR * crossSide
            val wetR = outR * cross + outL * crossSide
            left = left * dry + wetL * wet
            right = right * dry + wetR * wet
        }

        // 4. Subtle headroom compensation + Always-On Soft-Knee Peak Limiter
        val boostHeadroom = 1.0f / (1.0f + curBassGain * 0.07f)
        left *= boostHeadroom
        right *= boostHeadroom

        if (!left.isFinite()) left = 0f
        if (!right.isFinite()) right = 0f

        val rawPeak = maxOf(abs(left), abs(right))
        val desiredGain = if (rawPeak > limitThreshold) {
            val over = rawPeak - limitThreshold
            val knee = limitCeiling - limitThreshold
            val targetPeak = limitThreshold + knee * tanh((over / (knee * 1.4f)).toDouble()).toFloat()
            (targetPeak / rawPeak).coerceIn(0.05f, 1.0f)
        } else {
            1.0f
        }
        val envCoeff = if (desiredGain < limiterGain) limiterAttackCoeff else limiterReleaseCoeff
        limiterGain = desiredGain + (limiterGain - desiredGain) * envCoeff
        left *= limiterGain
        right *= limiterGain

        val excessL = abs(left) - limitCeiling
        if (excessL > 0f) {
            val capped = limitCeiling + (0.996f - limitCeiling) * tanh((excessL * 60f).toDouble()).toFloat()
            left = if (left >= 0f) capped else -capped
        }
        val excessR = abs(right) - limitCeiling
        if (excessR > 0f) {
            val capped = limitCeiling + (0.996f - limitCeiling) * tanh((excessR * 60f).toDouble()).toFloat()
            right = if (right >= 0f) capped else -capped
        }

        if (limiterGain < blockMinLimiterGain) blockMinLimiterGain = limiterGain
        if (limiterGain < 0.96f || rawPeak > limitThreshold) blockClippingGuard = true

        if (!left.isFinite()) left = 0f
        if (!right.isFinite()) right = 0f

        // 5. Real-time post-DSP telemetry
        val absL = abs(left)
        val absR = abs(right)
        if (absL > blockPeakL) blockPeakL = absL
        if (absR > blockPeakR) blockPeakR = absR
        blockSumSq += 0.5 * (left * left + right * right).toDouble()
        blockFrameCount++

        outSampleL = left
        outSampleR = right
    }

    private fun flushBlockTelemetry() {
        if (blockFrameCount <= 0) return
        val blockRms = sqrt(blockSumSq / blockFrameCount.toDouble()).toFloat()

        smoothedPeakL = if (blockPeakL >= smoothedPeakL) blockPeakL else smoothedPeakL * 0.80f + blockPeakL * 0.20f
        smoothedPeakR = if (blockPeakR >= smoothedPeakR) blockPeakR else smoothedPeakR * 0.80f + blockPeakR * 0.20f
        smoothedRms = if (blockRms >= smoothedRms) smoothedRms * 0.35f + blockRms * 0.65f else smoothedRms * 0.82f + blockRms * 0.18f

        val peakLDb = ampToDb(smoothedPeakL)
        val peakRDb = ampToDb(smoothedPeakR)
        val rmsDb = ampToDb(smoothedRms)
        val grDb = if (blockMinLimiterGain < 0.9995f) {
            (-20.0 * log10(blockMinLimiterGain.coerceIn(0.05f, 1.0f).toDouble())).toFloat().coerceIn(0f, 24f)
        } else 0f

        telemetryPeakLeftDbBits.set(peakLDb.toRawBits())
        telemetryPeakRightDbBits.set(peakRDb.toRawBits())
        telemetryRmsDbBits.set(rmsDb.toRawBits())
        telemetryGainReductionDbBits.set(grDb.toRawBits())
        telemetryClippingGuardActive.set(blockClippingGuard)

        blockPeakL = 0f
        blockPeakR = 0f
        blockSumSq = 0.0
        blockFrameCount = 0
        blockMinLimiterGain = 1.0f
        blockClippingGuard = false
    }

    private fun ampToDb(amp: Float): Float {
        if (!amp.isFinite() || amp <= 0.001f) return SILENT_DB
        return (20.0 * log10(amp.toDouble())).toFloat().coerceIn(SILENT_DB, 0f)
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

    private fun sampleAt(ch: Int, idx: Int, frameCount: Int): Float {
        return when {
            idx >= frameCount -> inChannels[ch][frameCount - 1]
            idx >= 0 -> inChannels[ch][idx]
            else -> histChannels[ch][(idx + 4).coerceIn(0, 3)]
        }
    }

    private fun catmullRomSample(ch: Int, i: Int, t: Float, frameCount: Int): Float {
        val y0 = sampleAt(ch, i - 1, frameCount)
        val y1 = sampleAt(ch, i, frameCount)
        val y2 = sampleAt(ch, i + 1, frameCount)
        val y3 = sampleAt(ch, i + 2, frameCount)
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
        val intDelay = delaySamples.toInt().coerceIn(0, size - 2)
        val frac = (delaySamples - intDelay).coerceIn(0f, 1f)
        val idx0 = (writeIdx - intDelay + size) % size
        val idx1 = (idx0 - 1 + size) % size
        return buffer[idx0] * (1f - frac) + buffer[idx1] * frac
    }

    private fun updateCoefficientsIfNeeded() {
        val fs = sampleRate.toFloat()

        var anyEqActive = abs(curPreampLinear - 1f) > 0.003f
        for (b in 0 until EQ_BAND_COUNT) {
            val db = curEqDb[b]
            if (abs(db) > 0.04f) anyEqActive = true
            if (abs(db - lastEqDb[b]) > 0.06f || lastEqDb[b].isNaN()) {
                lastEqDb[b] = db
                val freq = EQ_BAND_FREQS_HZ[b]
                when (b) {
                    0 -> eqBands[b].setLowShelf(fs, freq, 0.707f, db)
                    EQ_BAND_COUNT - 1 -> eqBands[b].setHighShelf(fs, freq, 0.707f, db)
                    else -> eqBands[b].setPeaking(fs, freq, 1.41f, db)
                }
            }
        }
        hasActiveEq = anyEqActive

        val bassDb = curBassGain * 13.5f
        if (abs(bassDb - lastBassDb) > 0.06f || lastBassDb.isNaN()) {
            lastBassDb = bassDb
            bassShelf.setLowShelf(fs, 92f, 0.707f, bassDb)
            bassWarmth.setPeaking(fs, 130f, 0.85f, bassDb * 0.48f)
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

    private fun nextDitherLcg(): Float {
        ditherState = ditherState * 1664525 + 1013904223
        val r1 = ((ditherState ushr 16) and 0xFFFF) / 65535.0f
        ditherState = ditherState * 1664525 + 1013904223
        val r2 = ((ditherState ushr 16) and 0xFFFF) / 65535.0f
        return (r1 - r2) * (1.0f / 32768.0f)
    }

    private fun writeSampleNormalized(buffer: ByteBuffer, sample: Float) {
        val safe = if (sample.isFinite()) sample.coerceIn(-1f, 1f) else 0f
        if (encoding == C.ENCODING_PCM_FLOAT) {
            buffer.putFloat(safe)
        } else {
            val dithered = (safe + nextDitherLcg()).coerceIn(-1f, 1f)
            val s = (dithered * 32767.0f).toInt().coerceIn(-32768, 32767).toShort()
            buffer.putShort(s)
        }
    }

    /**
     * 64-bit Double precision RBJ Biquad Direct Form II Transposed filter with
     * denormal flushing and NaN self-recovery (ideal for 32Hz/64Hz sub-bass clarity).
     */
    private class StereoBiquad {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0

        private var z1L = 0.0
        private var z2L = 0.0
        private var z1R = 0.0
        private var z2R = 0.0

        fun reset() {
            z1L = 0.0; z2L = 0.0; z1R = 0.0; z2R = 0.0
        }

        fun processLeft(x: Float): Float {
            val xd = x.toDouble()
            val y = b0 * xd + z1L
            z1L = flushDenormal(b1 * xd - a1 * y + z2L)
            z2L = flushDenormal(b2 * xd - a2 * y)
            if (!y.isFinite()) {
                z1L = 0.0; z2L = 0.0
                return 0f
            }
            return y.toFloat()
        }

        fun processRight(x: Float): Float {
            val xd = x.toDouble()
            val y = b0 * xd + z1R
            z1R = flushDenormal(b1 * xd - a1 * y + z2R)
            z2R = flushDenormal(b2 * xd - a2 * y)
            if (!y.isFinite()) {
                z1R = 0.0; z2R = 0.0
                return 0f
            }
            return y.toFloat()
        }

        private fun flushDenormal(v: Double): Double = if (abs(v) < 1e-18 || !v.isFinite()) 0.0 else v

        fun setLowShelf(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb.toDouble() / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
            if (abs(a0) < 1e-9 || !a0.isFinite()) return
            b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0
            b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
            b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0
            a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
            a2 = ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
        }

        fun setHighShelf(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb.toDouble() / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
            if (abs(a0) < 1e-9 || !a0.isFinite()) return
            b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0
            b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
            b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0
            a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
            a2 = ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
        }

        fun setPeaking(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb.toDouble() / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val a0 = 1.0 + alpha / a
            if (abs(a0) < 1e-9 || !a0.isFinite()) return
            b0 = (1.0 + alpha * a) / a0
            b1 = (-2.0 * cosW0) / a0
            b2 = (1.0 - alpha * a) / a0
            a1 = (-2.0 * cosW0) / a0
            a2 = (1.0 - alpha / a) / a0
        }
    }

    companion object {
        private const val SILENT_DB = -60f
    }
}

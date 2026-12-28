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
import com.example.model.normalizeEqBands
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

/**
 * Custom Media3 [AudioProcessorChain] integrating [VelvetDspAudioProcessor] seamlessly
 * into ExoPlayer's [androidx.media3.exoplayer.audio.DefaultAudioSink] pipeline.
 *
 * - When speed and pitch are linked (equal), [VelvetDspAudioProcessor] performs smooth
 *   4-point Catmull-Rom varispeed resampling directly in real time while [SonicAudioProcessor]
 *   stays bypassed (avoiding time-stretch artifacts and double speed scaling).
 * - When speed and pitch are unlinked (unequal), [SonicAudioProcessor] performs independent
 *   time/pitch scaling upstream of [VelvetDspAudioProcessor]'s audiophile DSP chain.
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
 * Studio-grade real-time stereo PCM DSP processor for SonicFlow.
 * Implements:
 * 1. Pitch-Linked Varispeed Resampling (4-point Catmull-Rom cubic interpolation with smooth rate slewing)
 * 2. 10-Band Stereo RBJ Biquad Equalizer (31Hz Low-Shelf, 63Hz..8kHz Peaking Q=1.41, 16kHz High-Shelf) + Preamp
 * 3. Bass Boost (Low-Shelf @ 82Hz + Punch Warmth Peaking @ 150Hz)
 * 4. Vocal Clarity / Exciter (Presence Peaking @ 3.2kHz + Airy High-Shelf @ 9.5kHz + subtle harmonic sheen)
 * 5. Hardcore (Sub-Shelf + Punch + Mid Scoop + Attack High-Shelf + musical soft saturation)
 * 6. Lo-Fi (Vintage HP/LP + Cozy Mid + Tape Saturation + Subtle Wow/Flutter)
 * 7. Mid/Side Stereo Widener (0x..2x) with phase-safe 120Hz 1st-order HPF on the Side channel
 * 8. Stereo Freeverb-style Algorithmic Reverb with stereo pre-delay ring buffer ([ReverbMode.preDelayMs])
 * 9. Smooth Soft-Knee Stereo-Linked Master Limiter with attack/release envelope follower
 * 10. Lock-free real-time [DspTelemetry] and post-DSP PCM ring-buffer tap for the FFT visualizer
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

    // Smoothed parameter values (prevent clicks/zipper noise during live slider drags & bypass toggles)
    private var curVarispeed = 1.0f
    private var curPreampLinear = 1f
    private val curEqDb = FloatArray(EQ_BAND_COUNT)
    private val targetEqDb = FloatArray(EQ_BAND_COUNT)
    private var curBassGain = 0f
    private var curStereoWidth = 1.0f
    private var curClarityAmt = 0f
    private var curHardcoreAmt = 0f
    private var curHardcoreDrive = 0f
    private var curLofiAmt = 0f
    private var curReverbMix = 0f
    private var curReverbMode = ReverbMode.STUDIO
    private var curPreDelaySamples = 882f
    private var curLimiterEnabled = true

    // Cached per-block control values (reduces per-sample transcendental calls)
    private var smoothCoeff = 0.0025f
    private var varispeedSmoothCoeff = 0.004f
    private var hasActiveEq = false
    private var hcDriveCoeff = 1.0f
    private var hcDriveNorm = 0.7616f
    private var hcSatMix = 0f
    private var lofiTapeDrive = 1.15f
    private var lofiTapeNorm = 0.8178f
    private var claritySheenDrive = 1.0f
    private var claritySheenNorm = 0.7616f
    private var clarityHarmMix = 0f

    // Reusable stereo frame output slots (zero per-sample Pair boxing)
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

    // 10-band Graphic EQ Biquads
    private val eqBands = Array(EQ_BAND_COUNT) { StereoBiquad() }
    private val lastEqDb = FloatArray(EQ_BAND_COUNT) { Float.NaN }

    // Bass Boost Biquads
    private val bassShelf = StereoBiquad()
    private val bassWarmth = StereoBiquad()

    // Vocal Clarity / Exciter Biquads
    private val clarityPresence = StereoBiquad()
    private val clarityAir = StereoBiquad()

    // Mid/Side Stereo Widener 1st-order 120Hz High-Pass state on Side channel
    private var sideHpCoeff = 0.9832f
    private var sideHpX = 0f
    private var sideHpY = 0f

    // Hardcore Biquads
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
    private var lastClarityAmt = Float.NaN
    private var lastHcAmt = Float.NaN
    private var lastHcDrive = Float.NaN
    private var lastLofiAmt = Float.NaN

    // Stereo Pre-Delay ring buffer for Reverb
    private var preDelayMaxSize = 3528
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

    // Smooth Soft-Knee Stereo-Linked Master Limiter
    private val limitThreshold = 0.86f
    private val limitCeiling = 0.985f
    private var limiterAttackCoeff = 0.985f
    private var limiterReleaseCoeff = 0.9997f
    private var limiterGain = 1.0f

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

    // Lock-free atomic telemetry snapshot (read by UI thread)
    private val telemetryPeakLeftDbBits = AtomicInteger(SILENT_DB.toRawBits())
    private val telemetryPeakRightDbBits = AtomicInteger(SILENT_DB.toRawBits())
    private val telemetryRmsDbBits = AtomicInteger(SILENT_DB.toRawBits())
    private val telemetryGainReductionDbBits = AtomicInteger(0f.toRawBits())
    private val telemetryClippingGuardActive = AtomicBoolean(false)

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

        // Sample-rate-aware slewing and envelope time constants
        val srD = sampleRate.toDouble()
        smoothCoeff = (1.0 - exp(-1.0 / (0.008 * srD))).toFloat().coerceIn(0.0005f, 0.05f)
        varispeedSmoothCoeff = (1.0 - exp(-1.0 / (0.0055 * srD))).toFloat().coerceIn(0.0008f, 0.08f)
        // 1st-order RC high-pass at 120Hz for phase-safe side channel widening
        sideHpCoeff = (1.0 / (1.0 + (2.0 * PI * 120.0) / srD)).toFloat().coerceIn(0.5f, 0.999f)
        // Soft-knee limiter: fast 1.5ms attack, silky 90ms release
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

        preDelayMaxSize = (sr * 0.080).toInt().coerceIn(256, 32768)
        preDelayBufL = FloatArray(preDelayMaxSize)
        preDelayBufR = FloatArray(preDelayMaxSize)
        preDelayWriteIdx = 0
        curPreDelaySamples = (targetState.reverbMode.preDelayMs * 0.001f * sr)
            .coerceIn(1f, (preDelayMaxSize - 3).toFloat())

        lofiDelaySize = (sr * 0.012).toInt().coerceIn(128, 4096)
        lofiDelayL = FloatArray(lofiDelaySize)
        lofiDelayR = FloatArray(lofiDelaySize)
        lofiWriteIdx = 0
        lofiLfoPhase = 0.0
    }

    private fun invalidateCoefficientCache() {
        lastEqDb.fill(Float.NaN)
        lastBassDb = Float.NaN
        lastClarityAmt = Float.NaN
        lastHcAmt = Float.NaN
        lastHcDrive = Float.NaN
        lastLofiAmt = Float.NaN
    }

    private fun resetFilterStates() {
        for (i in 0 until EQ_BAND_COUNT) eqBands[i].reset()
        bassShelf.reset()
        bassWarmth.reset()
        clarityPresence.reset()
        clarityAir.reset()
        sideHpX = 0f
        sideHpY = 0f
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
            10.0.pow((state.eqPreampDb.coerceIn(-6f, 6f) / 20.0)).toFloat()
        } else 1f
        val eqList = if (state.eqBandsDb.size == EQ_BAND_COUNT) {
            state.eqBandsDb
        } else {
            normalizeEqBands(state.eqBandsDb)
        }
        for (i in 0 until EQ_BAND_COUNT) {
            curEqDb[i] = if (eqOn) eqList[i].coerceIn(-12f, 12f) else 0f
        }

        curBassGain = if (masterOn && state.bassBoostEnabled) state.bassIntensity.coerceIn(0f, 1f) else 0f
        curStereoWidth = if (masterOn && state.stereoWidenerEnabled) state.stereoWidth.coerceIn(0f, 2f) else 1.0f
        curClarityAmt = if (masterOn && state.clarityEnabled) state.clarityIntensity.coerceIn(0f, 1f) else 0f
        curHardcoreAmt = if (masterOn && state.hardcoreEnabled) state.hardcoreIntensity.coerceIn(0f, 1f) else 0f
        curHardcoreDrive = if (masterOn && state.hardcoreEnabled) state.hardcoreDrive.coerceIn(0f, 1f) else 0f
        curLofiAmt = if (masterOn && state.lofiEnabled) state.lofiIntensity.coerceIn(0f, 1f) else 0f
        curReverbMix = if (masterOn && state.reverbEnabled) state.reverbIntensity.coerceIn(0f, 1f) else 0f
        curReverbMode = state.reverbMode
        curPreDelaySamples = (state.reverbMode.preDelayMs * 0.001f * sampleRate)
            .coerceIn(1f, (preDelayMaxSize - 3).toFloat())
        curLimiterEnabled = state.limiterEnabled
        invalidateCoefficientCache()
        updateCoefficientsIfNeeded()
    }

    override fun onReset() {
        resetFilterStates()
        resetTelemetry()
        visualizerRing.fill(0f)
        visualizerWritePos = 0
        curVarispeed = 1.0f
        curPreampLinear = 1f
        curEqDb.fill(0f)
        curBassGain = 0f
        curStereoWidth = 1.0f
        curClarityAmt = 0f
        curHardcoreAmt = 0f
        curHardcoreDrive = 0f
        curLofiAmt = 0f
        curReverbMix = 0f
        hasActiveEq = false
        invalidateCoefficientCache()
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

                processStereoFrame(left, right, lfoInc)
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

                varispeedCursor += curVarispeed.coerceAtLeast(0.50f).toDouble()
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
        val eqList = if (state.eqBandsDb.size == EQ_BAND_COUNT) {
            state.eqBandsDb
        } else {
            normalizeEqBands(state.eqBandsDb)
        }
        for (idx in 0 until EQ_BAND_COUNT) {
            targetEqDb[idx] = if (eqOn) eqList[idx].coerceIn(-12f, 12f) else 0f
        }

        val tBass = if (masterOn && state.bassBoostEnabled) state.bassIntensity.coerceIn(0f, 1f) else 0f
        val tWidth = if (masterOn && state.stereoWidenerEnabled) state.stereoWidth.coerceIn(0f, 2f) else 1.0f
        val tClarity = if (masterOn && state.clarityEnabled) state.clarityIntensity.coerceIn(0f, 1f) else 0f
        val tHardcore = if (masterOn && state.hardcoreEnabled) state.hardcoreIntensity.coerceIn(0f, 1f) else 0f
        val tDrive = if (masterOn && state.hardcoreEnabled) state.hardcoreDrive.coerceIn(0f, 1f) else 0f
        val tLofi = if (masterOn && state.lofiEnabled) state.lofiIntensity.coerceIn(0f, 1f) else 0f
        val tReverb = if (masterOn && state.reverbEnabled) state.reverbIntensity.coerceIn(0f, 1f) else 0f
        val mode = state.reverbMode
        curReverbMode = mode
        val tPreDelaySamples = (mode.preDelayMs * 0.001f * sampleRate)
            .coerceIn(1f, (preDelayMaxSize - 3).toFloat())
        curLimiterEnabled = state.limiterEnabled

        val tapVisualizer = visualizerSubscribers.get() > 0
        var ringPos = visualizerWritePos
        val smooth = smoothCoeff
        val vSmooth = varispeedSmoothCoeff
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
                slewParameters(tPreamp, tBass, tWidth, tClarity, tHardcore, tDrive, tLofi, tReverb, tPreDelaySamples, smooth)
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

                processStereoFrame(leftIn, rightIn, lfoInc)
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

        val minSpeed = minOf(curVarispeed, tVarispeed, 0.50f).coerceAtLeast(0.45f)
        val span = (frameCount - 2.0) - varispeedCursor
        val maxOutFrames = if (span <= 0.0) 4 else (ceil(span / minSpeed).toInt() + 8)
        val outputBuffer = replaceOutputBuffer(maxOutFrames * frameBytes)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        var outFrameIdx = 0
        while (floor(varispeedCursor).toInt() + 2 < frameCount && outFrameIdx < maxOutFrames) {
            curVarispeed += (tVarispeed - curVarispeed) * vSmooth
            slewParameters(tPreamp, tBass, tWidth, tClarity, tHardcore, tDrive, tLofi, tReverb, tPreDelaySamples, smooth)
            if (outFrameIdx and 31 == 0) {
                updateCoefficientsIfNeeded()
            }

            val i = floor(varispeedCursor).toInt()
            val t = (varispeedCursor - i).toFloat()

            val leftIn = catmullRomSample(0, i, t)
            val rightIn = if (channelCount >= 2) catmullRomSample(1, i, t) else leftIn

            processStereoFrame(leftIn, rightIn, lfoInc)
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
        flushBlockTelemetry()
        outputBuffer.flip()
    }

    private fun slewParameters(
        tPreamp: Float,
        tBass: Float,
        tWidth: Float,
        tClarity: Float,
        tHardcore: Float,
        tDrive: Float,
        tLofi: Float,
        tReverb: Float,
        tPreDelaySamples: Float,
        smooth: Float
    ) {
        curPreampLinear += (tPreamp - curPreampLinear) * smooth
        for (b in 0 until EQ_BAND_COUNT) {
            curEqDb[b] += (targetEqDb[b] - curEqDb[b]) * smooth
        }
        curBassGain += (tBass - curBassGain) * smooth
        curStereoWidth += (tWidth - curStereoWidth) * smooth
        curClarityAmt += (tClarity - curClarityAmt) * smooth
        curHardcoreAmt += (tHardcore - curHardcoreAmt) * smooth
        curHardcoreDrive += (tDrive - curHardcoreDrive) * smooth
        curLofiAmt += (tLofi - curLofiAmt) * smooth
        curReverbMix += (tReverb - curReverbMix) * smooth
        curPreDelaySamples += (tPreDelaySamples - curPreDelaySamples) * (smooth * 0.5f)
    }

    private fun processStereoFrame(
        inLeft: Float,
        inRight: Float,
        lfoInc: Double
    ) {
        var left = inLeft
        var right = inRight

        // 1. 10-Band Stereo RBJ Biquad Equalizer + Preamp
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

        // 2. Bass Boost DSP (Low-Shelf @ 82Hz + Punch Warmth @ 150Hz)
        if (curBassGain > 0.002f) {
            left = bassShelf.processLeft(left)
            right = bassShelf.processRight(right)
            left = bassWarmth.processLeft(left)
            right = bassWarmth.processRight(right)
        }

        // 3. Vocal Clarity / Exciter (Presence @ 3.2kHz + Air @ 9.5kHz + subtle harmonic sheen)
        if (curClarityAmt > 0.002f) {
            var clL = clarityPresence.processLeft(left)
            var clR = clarityPresence.processRight(right)
            clL = clarityAir.processLeft(clL)
            clR = clarityAir.processRight(clR)

            val harmL = tanh((clL * claritySheenDrive).toDouble()).toFloat() / claritySheenNorm
            val harmR = tanh((clR * claritySheenDrive).toDouble()).toFloat() / claritySheenNorm
            left = clL * (1f - clarityHarmMix) + harmL * clarityHarmMix
            right = clR * (1f - clarityHarmMix) + harmR * clarityHarmMix
        }

        // 4. Hardcore DSP (Aggressive multi-band EQ + musical soft saturation)
        if (curHardcoreAmt > 0.002f) {
            left = hcSubShelf.processLeft(left)
            right = hcSubShelf.processRight(right)
            left = hcPunchPeak.processLeft(left)
            right = hcPunchPeak.processRight(right)
            left = hcMidScoop.processLeft(left)
            right = hcMidScoop.processRight(right)
            left = hcHighShelf.processLeft(left)
            right = hcHighShelf.processRight(right)

            val satL = tanh((left * hcDriveCoeff).toDouble()).toFloat() / hcDriveNorm
            val satR = tanh((right * hcDriveCoeff).toDouble()).toFloat() / hcDriveNorm
            left = left * (1f - hcSatMix) + satL * hcSatMix
            right = right * (1f - hcSatMix) + satR * hcSatMix
        }

        // 5. Lo-Fi DSP (Warm vintage cassette filtering + subtle tape saturation & wow/flutter)
        if (curLofiAmt > 0.002f && lofiDelaySize >= 64) {
            val dryL = left
            val dryR = right

            var lfL = lofiHighPass.processLeft(dryL)
            var lfR = lofiHighPass.processRight(dryR)
            lfL = lofiLowPass.processLeft(lfL)
            lfR = lofiLowPass.processRight(lfR)
            lfL = lofiWarmMid.processLeft(lfL)
            lfR = lofiWarmMid.processRight(lfR)

            lfL = tanh((lfL * lofiTapeDrive).toDouble()).toFloat() / lofiTapeNorm
            lfR = tanh((lfR * lofiTapeDrive).toDouble()).toFloat() / lofiTapeNorm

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

        // 6. Mid/Side Stereo Widener with phase-safe 120Hz high-pass on Side channel
        if (abs(curStereoWidth - 1.0f) > 0.002f && channelCount >= 2) {
            val mid = (left + right) * 0.5f
            val side = (left - right) * 0.5f

            var sideHp = sideHpCoeff * (sideHpY + side - sideHpX)
            sideHpX = side
            if (!sideHp.isFinite()) {
                sideHp = 0f
                sideHpX = 0f
            }
            sideHpY = sideHp

            val sideOut = if (curStereoWidth >= 1.0f) {
                // Keep sub-120Hz energy strictly phase-coherent & centered while widening mids/highs
                val sideLow = side - sideHp
                sideLow + sideHp * curStereoWidth
            } else {
                // Narrowing cleanly towards mono
                side * curStereoWidth
            }
            left = mid + sideOut
            right = mid - sideOut
        } else {
            // Keep HPF tracking zero when bypassed
            sideHpX = 0f
            sideHpY = 0f
        }

        // 7. Stereo Freeverb-style Algorithmic Reverb with Stereo Pre-Delay Ring Buffer
        if (curReverbMix > 0.002f && combBufL.size == 4 && preDelayMaxSize >= 64) {
            val mode = curReverbMode
            val feedback = (mode.feedbackBase + curReverbMix * 0.14f).coerceIn(0.42f, 0.93f)
            val damp = mode.damping
            val wet = curReverbMix * (0.34f + mode.stereoWidth * 0.35f)
            val dry = 1.0f - curReverbMix * 0.16f

            // Write dry stereo input into pre-delay ring buffer & read delayed tap
            preDelayBufL[preDelayWriteIdx] = left
            preDelayBufR[preDelayWriteIdx] = right
            val delayedInL = readFractionalDelay(preDelayBufL, preDelayWriteIdx, curPreDelaySamples, preDelayMaxSize)
            val delayedInR = readFractionalDelay(preDelayBufR, preDelayWriteIdx, curPreDelaySamples, preDelayMaxSize)
            preDelayWriteIdx = (preDelayWriteIdx + 1) % preDelayMaxSize

            // Gentle cross-feed keeps reverb lush and spacious without collapsing stereo image
            val inCombL = (delayedInL * 0.82f + delayedInR * 0.18f) * 0.27f
            val inCombR = (delayedInR * 0.82f + delayedInL * 0.18f) * 0.27f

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

            val cross = (1f - mode.stereoWidth * 0.55f).coerceIn(0.62f, 0.92f)
            val crossSide = 1f - cross
            val wetL = outL * cross + outR * crossSide
            val wetR = outR * cross + outL * crossSide
            left = left * dry + wetL * wet
            right = right * dry + wetR * wet
        }

        // 8. Headroom compensation + Smooth Soft-Knee Stereo-Linked Master Limiter
        val boostHeadroom = 1.0f / (1.0f + curBassGain * 0.22f + curHardcoreAmt * 0.28f + curClarityAmt * 0.08f)
        left *= boostHeadroom
        right *= boostHeadroom

        if (!left.isFinite()) left = 0f
        if (!right.isFinite()) right = 0f

        val rawPeak = maxOf(abs(left), abs(right))
        if (curLimiterEnabled) {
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

            // Transparent residual soft cap protects fast initial attack transients without brickwalling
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
        } else {
            limiterGain += (1.0f - limiterGain) * limiterReleaseCoeff
            if (rawPeak > 0.995f) blockClippingGuard = true
            left = left.coerceIn(-1f, 1f)
            right = right.coerceIn(-1f, 1f)
        }

        if (!left.isFinite()) left = 0f
        if (!right.isFinite()) right = 0f

        // 9. Accumulate real-time post-DSP telemetry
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

        // Smooth meter ballistics: instant attack, silky release across blocks
        smoothedPeakL = if (blockPeakL >= smoothedPeakL) blockPeakL else smoothedPeakL * 0.80f + blockPeakL * 0.20f
        smoothedPeakR = if (blockPeakR >= smoothedPeakR) blockPeakR else smoothedPeakR * 0.80f + blockPeakR * 0.20f
        smoothedRms = if (blockRms >= smoothedRms) smoothedRms * 0.35f + blockRms * 0.65f else smoothedRms * 0.82f + blockRms * 0.18f

        val peakLDb = ampToDb(smoothedPeakL)
        val peakRDb = ampToDb(smoothedPeakR)
        val rmsDb = ampToDb(smoothedRms)
        val grDb = if (blockMinLimiterGain < 0.9995f) {
            (-20.0 * log10(blockMinLimiterGain.coerceIn(0.05f, 1.0f).toDouble())).toFloat().coerceIn(0f, 24f)
        } else {
            0f
        }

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

    private fun updateCoefficientsIfNeeded() {
        val fs = sampleRate.toFloat()

        // 10-band Graphic EQ RBJ biquad updates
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

        // Bass Boost: Low-Shelf @ 82Hz + Punch Warmth Peaking @ 150Hz
        val bassDb = curBassGain * 10.5f
        if (abs(bassDb - lastBassDb) > 0.06f || lastBassDb.isNaN()) {
            lastBassDb = bassDb
            bassShelf.setLowShelf(fs, 82f, 0.707f, bassDb)
            bassWarmth.setPeaking(fs, 150f, 0.85f, bassDb * 0.30f)
        }

        // Vocal Clarity / Exciter: Presence @ 3.2kHz + Air High-Shelf @ 9.5kHz + harmonic sheen cache
        if (abs(curClarityAmt - lastClarityAmt) > 0.008f || lastClarityAmt.isNaN()) {
            lastClarityAmt = curClarityAmt
            val amt = curClarityAmt
            clarityPresence.setPeaking(fs, 3200f, 1.15f, amt * 4.5f)
            clarityAir.setHighShelf(fs, 9500f, 0.707f, amt * 4.0f)
            claritySheenDrive = 1.0f + amt * 0.85f
            claritySheenNorm = tanh(claritySheenDrive.toDouble()).toFloat().coerceAtLeast(0.001f)
            clarityHarmMix = amt * 0.16f
        }

        // Hardcore multi-band shaping & saturation drive cache
        if (abs(curHardcoreAmt - lastHcAmt) > 0.008f ||
            abs(curHardcoreDrive - lastHcDrive) > 0.008f ||
            lastHcAmt.isNaN()
        ) {
            lastHcAmt = curHardcoreAmt
            lastHcDrive = curHardcoreDrive
            val amt = curHardcoreAmt
            hcSubShelf.setLowShelf(fs, 95f, 0.75f, amt * 10.0f)
            hcPunchPeak.setPeaking(fs, 62f, 1.35f, amt * 5.0f)
            hcMidScoop.setPeaking(fs, 460f, 1.0f, -amt * (2.5f + curHardcoreDrive * 2.0f))
            hcHighShelf.setHighShelf(fs, 5200f, 0.707f, amt * (4.0f + curHardcoreDrive * 3.0f))
            hcDriveCoeff = 1.0f + amt * (1.2f + curHardcoreDrive * 1.4f)
            hcDriveNorm = tanh(hcDriveCoeff.toDouble()).toFloat().coerceAtLeast(0.001f)
            hcSatMix = (0.35f + curHardcoreDrive * 0.45f) * amt
        }

        // Lo-Fi vintage band-limiting & tape saturation drive cache
        if (abs(curLofiAmt - lastLofiAmt) > 0.008f || lastLofiAmt.isNaN()) {
            lastLofiAmt = curLofiAmt
            val amt = curLofiAmt.coerceIn(0f, 1f)
            val lpFreq = 6200f - amt * 3400f
            val hpFreq = 65f + amt * 55f
            lofiHighPass.setHighPass(fs, hpFreq, 0.707f)
            lofiLowPass.setLowPass(fs, lpFreq, 0.72f)
            lofiWarmMid.setPeaking(fs, 380f, 0.9f, amt * 3.2f)
            lofiTapeDrive = 1.15f + amt * 0.85f
            lofiTapeNorm = tanh(lofiTapeDrive.toDouble()).toFloat().coerceAtLeast(0.001f)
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

    companion object {
        private const val SILENT_DB = -60f
    }
}

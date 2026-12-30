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
import com.example.model.StudioEffectsState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Linked varispeed chain for the Studio editor.
 * Routes SonicAudioProcessor first with pitch locked to speed,
 * followed by [StudioDspProcessor] for Bass Boost, Deep Bass, Echo, Reverb, and limiting.
 */
@OptIn(UnstableApi::class)
class StudioAudioProcessorChain(
    private val studioDsp: StudioDspProcessor
) : AudioProcessorChain {

    private val sonicProcessor = SonicAudioProcessor()
    private val processors: Array<AudioProcessor> = arrayOf(sonicProcessor, studioDsp)

    override fun getAudioProcessors(): Array<AudioProcessor> = processors

    override fun applyPlaybackParameters(playbackParameters: PlaybackParameters): PlaybackParameters {
        val speed = playbackParameters.speed.safeCoerceIn(0.40f, 1.80f, 1.00f)
        val linkedPitch = speed
        sonicProcessor.setSpeed(speed)
        sonicProcessor.setPitch(linkedPitch)
        return PlaybackParameters(speed, linkedPitch)
    }

    override fun applySkipSilenceEnabled(skipSilenceEnabled: Boolean): Boolean = false

    override fun getMediaDuration(playoutDuration: Long): Long =
        sonicProcessor.getMediaDuration(playoutDuration)

    override fun getSkippedOutputFrameCount(): Long = 0L
}

/**
 * Standalone reusable DSP kernel shared by BOTH real-time ExoPlayer Studio preview
 * and offline WAV audio rendering so the exported file matches the preview exactly.
 */
class StudioDspKernel(initialSampleRate: Int = 44100) {
    private var sampleRate = initialSampleRate.coerceIn(8000, 192000)

    private var smoothCoeff = 0.003f
    private var curBass = 0f
    private var curDeepBass = 0f
    private var curEcho = 0f
    private var curReverb = 0f

    private var lastBassDb = Float.NaN
    private var lastDeepBassDb = Float.NaN

    // Bass Boost (90Hz shelf + 160Hz punch)
    private val bassShelf = BiquadPair()
    private val bassPunch = BiquadPair()

    // Deep Bass (52Hz sub-bass shelf + 68Hz sub weight)
    private val subShelf = BiquadPair()
    private val subWeight = BiquadPair()

    // Stereo ping-pong Echo delay lines (~340ms L / ~460ms R)
    private var echoBufL = FloatArray(1)
    private var echoBufR = FloatArray(1)
    private var echoIdxL = 0
    private var echoIdxR = 0
    private var echoFilterL = 0f
    private var echoFilterR = 0f

    // Stereo Freeverb Reverb
    private var preDelayBufL = FloatArray(1)
    private var preDelayBufR = FloatArray(1)
    private var preDelayIdx = 0
    private var preDelaySamples = 1200

    private val combDelaysL = intArrayOf(1116, 1188, 1277, 1356)
    private val combDelaysR = intArrayOf(1139, 1211, 1300, 1379)
    private val allPassDelaysL = intArrayOf(556, 441)
    private val allPassDelaysR = intArrayOf(579, 464)

    private var combBufL: Array<FloatArray> = emptyArray()
    private var combBufR: Array<FloatArray> = emptyArray()
    private var combIdxL = IntArray(4)
    private var combIdxR = IntArray(4)
    private var combStoreL = FloatArray(4)
    private var combStoreR = FloatArray(4)

    private var apBufL: Array<FloatArray> = emptyArray()
    private var apBufR: Array<FloatArray> = emptyArray()
    private var apIdxL = IntArray(2)
    private var apIdxR = IntArray(2)
    private var echoBuffersDirty = false
    private var reverbBuffersDirty = false

    // Soft-knee peak limiter
    private val limitThreshold = 0.86f
    private val limitCeiling = 0.985f
    private var attackCoeff = 0.985f
    private var releaseCoeff = 0.9997f
    private var limiterGain = 1.0f

    var outL: Float = 0f
        private set
    var outR: Float = 0f
        private set

    init {
        configure(sampleRate)
    }

    fun configure(sr: Int) {
        sampleRate = sr.coerceIn(8000, 192000)
        val srD = sampleRate.toDouble()
        smoothCoeff = (1.0 - exp(-1.0 / (0.010 * srD))).toFloat().coerceIn(0.0005f, 0.05f)
        attackCoeff = exp(-1.0 / (0.0015 * srD)).toFloat().coerceIn(0.5f, 0.9995f)
        releaseCoeff = exp(-1.0 / (0.090 * srD)).toFloat().coerceIn(0.9f, 0.99995f)

        val echoLenL = (sampleRate * 0.340).toInt().coerceAtLeast(256)
        val echoLenR = (sampleRate * 0.460).toInt().coerceAtLeast(256)
        echoBufL = FloatArray(echoLenL)
        echoBufR = FloatArray(echoLenR)

        preDelaySamples = (sampleRate * 0.032).toInt().coerceAtLeast(64)
        preDelayBufL = FloatArray(preDelaySamples + 16)
        preDelayBufR = FloatArray(preDelaySamples + 16)

        val scale = sampleRate / 44100.0
        combBufL = Array(4) { i -> FloatArray((combDelaysL[i] * scale).toInt().coerceAtLeast(64)) }
        combBufR = Array(4) { i -> FloatArray((combDelaysR[i] * scale).toInt().coerceAtLeast(64)) }
        apBufL = Array(2) { i -> FloatArray((allPassDelaysL[i] * scale).toInt().coerceAtLeast(32)) }
        apBufR = Array(2) { i -> FloatArray((allPassDelaysR[i] * scale).toInt().coerceAtLeast(32)) }

        reset()
    }

    fun reset(snapState: StudioEffectsState? = null) {
        bassShelf.reset()
        bassPunch.reset()
        subShelf.reset()
        subWeight.reset()

        echoBufL.fill(0f)
        echoBufR.fill(0f)
        echoIdxL = 0
        echoIdxR = 0
        echoFilterL = 0f
        echoFilterR = 0f

        preDelayBufL.fill(0f)
        preDelayBufR.fill(0f)
        preDelayIdx = 0

        for (b in combBufL) b.fill(0f)
        for (b in combBufR) b.fill(0f)
        for (b in apBufL) b.fill(0f)
        for (b in apBufR) b.fill(0f)
        combIdxL.fill(0)
        combIdxR.fill(0)
        combStoreL.fill(0f)
        combStoreR.fill(0f)
        apIdxL.fill(0)
        apIdxR.fill(0)
        echoBuffersDirty = false
        reverbBuffersDirty = false

        limiterGain = 1.0f
        lastBassDb = Float.NaN
        lastDeepBassDb = Float.NaN

        if (snapState != null) {
            curBass = snapState.bassBoost.safeCoerceIn(0f, 1f, 0f)
            curDeepBass = snapState.deepBass.safeCoerceIn(0f, 1f, 0f)
            curEcho = snapState.echo.safeCoerceIn(0f, 1f, 0f)
            curReverb = snapState.reverb.safeCoerceIn(0f, 1f, 0f)
            updateFiltersIfNeeded()
        } else {
            curBass = 0f
            curDeepBass = 0f
            curEcho = 0f
            curReverb = 0f
        }
    }

    fun processFrame(
        inLeft: Float,
        inRight: Float,
        target: StudioEffectsState,
        frameIndex: Int,
        snapImmediate: Boolean = false
    ) {
        val tBass = target.bassBoost.safeCoerceIn(0f, 1f, 0f)
        val tDeep = target.deepBass.safeCoerceIn(0f, 1f, 0f)
        val tEcho = target.echo.safeCoerceIn(0f, 1f, 0f)
        val tReverb = target.reverb.safeCoerceIn(0f, 1f, 0f)

        if (snapImmediate) {
            curBass = tBass
            curDeepBass = tDeep
            curEcho = tEcho
            curReverb = tReverb
        } else {
            curBass += (tBass - curBass) * smoothCoeff
            curDeepBass += (tDeep - curDeepBass) * smoothCoeff
            curEcho += (tEcho - curEcho) * smoothCoeff
            curReverb += (tReverb - curReverb) * smoothCoeff
        }

        if ((frameIndex and 31) == 0 || snapImmediate && frameIndex == 0) {
            updateFiltersIfNeeded()
        }

        var left = if (inLeft.isFinite()) inLeft else 0f
        var right = if (inRight.isFinite()) inRight else 0f

        // 1. Bass Boost (90Hz shelf + 160Hz punch)
        if (curBass > 0.002f) {
            left = bassShelf.processL(left)
            right = bassShelf.processR(right)
            left = bassPunch.processL(left)
            right = bassPunch.processR(right)
        }

        // 2. Deep Bass (52Hz sub-bass shelf + 68Hz sub weight)
        if (curDeepBass > 0.002f) {
            left = subShelf.processL(left)
            right = subShelf.processR(right)
            left = subWeight.processL(left)
            right = subWeight.processR(right)
        }

        // 3. Stereo Ping-Pong Echo
        if (curEcho > 0.002f && echoBufL.size > 1 && echoBufR.size > 1) {
            echoBuffersDirty = true
            val delayedL = echoBufL[echoIdxL]
            val delayedR = echoBufR[echoIdxR]

            // Gentle low-pass damping so repeats sound warm and analog
            echoFilterL = delayedL * 0.65f + echoFilterL * 0.35f
            echoFilterR = delayedR * 0.65f + echoFilterR * 0.35f

            val feedback = (0.28f + curEcho * 0.32f).coerceIn(0.20f, 0.60f)
            echoBufL[echoIdxL] = left * 0.85f + echoFilterR * feedback
            echoBufR[echoIdxR] = right * 0.85f + echoFilterL * feedback

            echoIdxL = (echoIdxL + 1) % echoBufL.size
            echoIdxR = (echoIdxR + 1) % echoBufR.size

            val wet = curEcho * 0.56f
            left += echoFilterL * wet
            right += echoFilterR * wet
        } else if (echoBuffersDirty && tEcho <= 0.002f) {
            echoBufL.fill(0f)
            echoBufR.fill(0f)
            echoIdxL = 0
            echoIdxR = 0
            echoFilterL = 0f
            echoFilterR = 0f
            echoBuffersDirty = false
        }

        // 4. Stereo Freeverb Reverb
        if (curReverb > 0.002f && combBufL.size == 4 && preDelayBufL.size > 2) {
            reverbBuffersDirty = true
            val feedback = (0.76f + curReverb * 0.16f).coerceIn(0.65f, 0.93f)
            val damp = (0.34f - curReverb * 0.22f).coerceIn(0.10f, 0.40f)
            val wet = curReverb * 0.64f
            val dry = 1.0f - curReverb * 0.18f

            val readIdx = (preDelayIdx - preDelaySamples + preDelayBufL.size) % preDelayBufL.size
            val delayedInL = preDelayBufL[readIdx]
            val delayedInR = preDelayBufR[readIdx]
            preDelayBufL[preDelayIdx] = left
            preDelayBufR[preDelayIdx] = right
            preDelayIdx = (preDelayIdx + 1) % preDelayBufL.size

            val inCombL = (delayedInL * 0.80f + delayedInR * 0.20f) * 0.16f
            val inCombR = (delayedInR * 0.80f + delayedInL * 0.20f) * 0.16f

            var rvL = 0f
            var rvR = 0f

            for (i in 0 until 4) {
                val bL = combBufL[i]
                val iL = combIdxL[i]
                val dL = bL[iL]
                combStoreL[i] = dL * (1f - damp) + combStoreL[i] * damp
                bL[iL] = inCombL + combStoreL[i] * feedback
                combIdxL[i] = (iL + 1) % bL.size
                rvL += dL

                val bR = combBufR[i]
                val iR = combIdxR[i]
                val dR = bR[iR]
                combStoreR[i] = dR * (1f - damp) + combStoreR[i] * damp
                bR[iR] = inCombR + combStoreR[i] * feedback
                combIdxR[i] = (iR + 1) % bR.size
                rvR += dR
            }

            for (i in 0 until 2) {
                val aL = apBufL[i]
                val idxL = apIdxL[i]
                val boL = aL[idxL]
                aL[idxL] = rvL + boL * 0.5f
                rvL = boL - rvL
                apIdxL[i] = (idxL + 1) % aL.size

                val aR = apBufR[i]
                val idxR = apIdxR[i]
                val boR = aR[idxR]
                aR[idxR] = rvR + boR * 0.5f
                rvR = boR - rvR
                apIdxR[i] = (idxR + 1) % aR.size
            }

            val wetL = rvL * 0.72f + rvR * 0.28f
            val wetR = rvR * 0.72f + rvL * 0.28f
            left = left * dry + wetL * wet
            right = right * dry + wetR * wet
        } else if (reverbBuffersDirty && tReverb <= 0.002f) {
            preDelayBufL.fill(0f)
            preDelayBufR.fill(0f)
            preDelayIdx = 0
            for (b in combBufL) b.fill(0f)
            for (b in combBufR) b.fill(0f)
            for (b in apBufL) b.fill(0f)
            for (b in apBufR) b.fill(0f)
            combIdxL.fill(0)
            combIdxR.fill(0)
            combStoreL.fill(0f)
            combStoreR.fill(0f)
            apIdxL.fill(0)
            apIdxR.fill(0)
            reverbBuffersDirty = false
        }

        // 5. Headroom compensation + Soft-knee stereo peak limiter
        val headroom = 1.0f / (1.0f + curBass * 0.07f + curDeepBass * 0.09f)
        left *= headroom
        right *= headroom

        val peak = maxOf(abs(left), abs(right))
        val targetGain = if (peak > limitThreshold) {
            val over = peak - limitThreshold
            val knee = limitCeiling - limitThreshold
            val capped = limitThreshold + knee * tanh((over / (knee * 1.35f)).toDouble()).toFloat()
            (capped / peak).coerceIn(0.05f, 1.0f)
        } else {
            1.0f
        }
        val coeff = if (targetGain < limiterGain) attackCoeff else releaseCoeff
        limiterGain = targetGain + (limiterGain - targetGain) * coeff
        left *= limiterGain
        right *= limiterGain

        outL = if (left.isFinite()) left.coerceIn(-0.996f, 0.996f) else 0f
        outR = if (right.isFinite()) right.coerceIn(-0.996f, 0.996f) else 0f
    }

    private fun updateFiltersIfNeeded() {
        val fs = sampleRate.toFloat()
        val bassDb = curBass * 12.5f
        if (abs(bassDb - lastBassDb) > 0.06f || lastBassDb.isNaN()) {
            lastBassDb = bassDb
            bassShelf.setLowShelf(fs, 94f, 0.707f, bassDb)
            bassPunch.setPeaking(fs, 135f, 0.88f, bassDb * 0.45f)
        }
        val deepDb = curDeepBass * 14.0f
        if (abs(deepDb - lastDeepBassDb) > 0.06f || lastDeepBassDb.isNaN()) {
            lastDeepBassDb = deepDb
            subShelf.setLowShelf(fs, 56f, 0.74f, deepDb)
            subWeight.setPeaking(fs, 74f, 1.10f, deepDb * 0.45f)
        }
    }

    private class BiquadPair {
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

        fun processL(x: Float): Float {
            val xd = x.toDouble()
            val y = b0 * xd + z1L
            z1L = flush(b1 * xd - a1 * y + z2L)
            z2L = flush(b2 * xd - a2 * y)
            return if (y.isFinite()) y.toFloat() else { z1L = 0.0; z2L = 0.0; 0f }
        }

        fun processR(x: Float): Float {
            val xd = x.toDouble()
            val y = b0 * xd + z1R
            z1R = flush(b1 * xd - a1 * y + z2R)
            z2R = flush(b2 * xd - a2 * y)
            return if (y.isFinite()) y.toFloat() else { z1R = 0.0; z2R = 0.0; 0f }
        }

        private fun flush(v: Double) = if (abs(v) < 1e-18 || !v.isFinite()) 0.0 else v

        fun setLowShelf(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb.toDouble() / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val alpha = sin(w0) / (2.0 * q)
            val ts = 2.0 * sqrt(a) * alpha
            val a0 = (a + 1.0) + (a - 1.0) * cosW0 + ts
            if (abs(a0) < 1e-9 || !a0.isFinite()) return
            b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + ts)) / a0
            b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0
            b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - ts)) / a0
            a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0
            a2 = ((a + 1.0) + (a - 1.0) * cosW0 - ts) / a0
        }

        fun setPeaking(fs: Float, fc: Float, q: Float, gainDb: Float) {
            val a = 10.0.pow(gainDb.toDouble() / 40.0)
            val w0 = 2.0 * PI * fc.coerceIn(20f, fs * 0.44f) / fs
            val cosW0 = cos(w0)
            val alpha = sin(w0) / (2.0 * q)
            val a0 = 1.0 + alpha / a
            if (abs(a0) < 1e-9 || !a0.isFinite()) return
            b0 = (1.0 + alpha * a) / a0
            b1 = (-2.0 * cosW0) / a0
            b2 = (1.0 - alpha * a) / a0
            a1 = (-2.0 * cosW0) / a0
            a2 = (1.0 - alpha / a) / a0
        }
    }
}

/**
 * Media3 AudioProcessor wrapping [StudioDspKernel] for real-time Studio playback preview.
 */
@OptIn(UnstableApi::class)
class StudioDspProcessor : BaseAudioProcessor() {

    @Volatile
    private var effectsState: StudioEffectsState = StudioEffectsState()

    private val kernel = StudioDspKernel(44100)
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT
    private var frameCounter = 0

    fun updateEffects(state: StudioEffectsState) {
        effectsState = state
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
        channelCount = inputAudioFormat.channelCount
        encoding = inputAudioFormat.encoding
        kernel.configure(inputAudioFormat.sampleRate)
        frameCounter = 0
        return inputAudioFormat
    }

    override fun onFlush() {
        kernel.reset(effectsState)
        frameCounter = 0
    }

    override fun onReset() {
        kernel.reset()
        frameCounter = 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = bytesPerSample * channelCount
        val frameCount = remaining / frameBytes
        if (frameCount <= 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }

        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        val outputBuffer = replaceOutputBuffer(frameCount * frameBytes)
        outputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        val target = effectsState
        val extra = (channelCount - 2).coerceAtLeast(0)

        for (f in 0 until frameCount) {
            val lIn = readSample(inputBuffer)
            val rIn = if (channelCount >= 2) readSample(inputBuffer) else lIn
            for (c in 0 until extra) readSample(inputBuffer)

            kernel.processFrame(lIn, rIn, target, frameCounter++)

            writeSample(outputBuffer, kernel.outL)
            if (channelCount >= 2) writeSample(outputBuffer, kernel.outR)
            for (c in 0 until extra) writeSample(outputBuffer, (kernel.outL + kernel.outR) * 0.5f)
        }
        if (inputBuffer.hasRemaining()) inputBuffer.position(inputBuffer.limit())
        outputBuffer.flip()
    }

    private fun readSample(buffer: ByteBuffer): Float =
        if (encoding == C.ENCODING_PCM_FLOAT) buffer.float else buffer.short / 32768.0f

    private fun writeSample(buffer: ByteBuffer, value: Float) {
        val safe = if (value.isFinite()) value.coerceIn(-1f, 1f) else 0f
        if (encoding == C.ENCODING_PCM_FLOAT) {
            buffer.putFloat(safe)
        } else {
            buffer.putShort((safe * 32767.0f).toInt().coerceIn(-32768, 32767).toShort())
        }
    }
}

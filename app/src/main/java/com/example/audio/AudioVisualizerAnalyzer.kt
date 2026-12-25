package com.example.audio

import com.example.model.VisualizerFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes real-time 512-point Radix-2 FFT spectrum, logarithmic 48-band energy,
 * waveform snapshot, and sub-band energies from the actual post-DSP PCM buffer.
 * Zero allocations during per-frame analysis.
 */
class AudioVisualizerAnalyzer(
    private val dspProcessor: VelvetDspAudioProcessor
) {
    private val fftSize = 512
    private val bandCount = 48
    private val waveformCount = 96

    private val pcmScratch = FloatArray(fftSize)
    private val real = FloatArray(fftSize)
    private val imag = FloatArray(fftSize)
    private val hannWindow = FloatArray(fftSize) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
    }

    private val smoothedSpectrum = FloatArray(bandCount)
    private val smoothedWaveform = FloatArray(waveformCount)
    private var smoothedBass = 0f
    private var smoothedMid = 0f
    private var smoothedHigh = 0f
    private var smoothedRms = 0f

    // Precomputed bit-reversal & trig tables for 512-pt FFT
    private val bitReverse = IntArray(fftSize)
    private val cosTable = FloatArray(fftSize / 2)
    private val sinTable = FloatArray(fftSize / 2)

    init {
        val bits = 9 // log2(512)
        for (i in 0 until fftSize) {
            var rev = 0
            var x = i
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x shr 1
            }
            bitReverse[i] = rev
        }
        for (i in 0 until fftSize / 2) {
            val angle = -2.0 * PI * i / fftSize
            cosTable[i] = cos(angle).toFloat()
            sinTable[i] = sin(angle).toFloat()
        }
    }

    fun sampleFrame(isPlaying: Boolean, sensitivity: Float): VisualizerFrame {
        if (!isPlaying) {
            var anyNonZero = false
            for (i in 0 until bandCount) {
                smoothedSpectrum[i] *= 0.84f
                if (smoothedSpectrum[i] > 0.004f) anyNonZero = true else smoothedSpectrum[i] = 0f
            }
            for (i in 0 until waveformCount) {
                smoothedWaveform[i] *= 0.80f
            }
            smoothedBass *= 0.84f
            smoothedMid *= 0.84f
            smoothedHigh *= 0.84f
            smoothedRms *= 0.84f
            if (!anyNonZero && smoothedRms < 0.004f) {
                return VisualizerFrame.EMPTY
            }
            return VisualizerFrame(
                spectrum = smoothedSpectrum.copyOf(),
                waveform = smoothedWaveform.copyOf(),
                bassEnergy = smoothedBass,
                midEnergy = smoothedMid,
                highEnergy = smoothedHigh,
                rms = smoothedRms,
                timestampMs = System.currentTimeMillis()
            )
        }

        val count = dspProcessor.copyLatestVisualizerSamples(pcmScratch)
        if (count < fftSize) {
            return VisualizerFrame.EMPTY
        }

        // Compute RMS + Waveform + Windowed input for FFT
        var sumSq = 0f
        for (i in 0 until fftSize) {
            val s = pcmScratch[i]
            sumSq += s * s
            val revIdx = bitReverse[i]
            real[revIdx] = s * hannWindow[i]
            imag[revIdx] = 0f
        }
        val rawRms = sqrt(sumSq / fftSize) * sensitivity * 1.8f

        val step = fftSize / waveformCount
        for (i in 0 until waveformCount) {
            val targetWave = (pcmScratch[i * step] * sensitivity * 1.15f).coerceIn(-1f, 1f)
            smoothedWaveform[i] = smoothedWaveform[i] * 0.45f + targetWave * 0.55f
        }

        // In-place Cooley-Tukey Radix-2 FFT
        var halfSize = 1
        while (halfSize < fftSize) {
            val tableStep = fftSize / (2 * halfSize)
            var i = 0
            while (i < fftSize) {
                var k = 0
                for (j in i until i + halfSize) {
                    val tReal = real[j + halfSize] * cosTable[k] - imag[j + halfSize] * sinTable[k]
                    val tImag = real[j + halfSize] * sinTable[k] + imag[j + halfSize] * cosTable[k]
                    real[j + halfSize] = real[j] - tReal
                    imag[j + halfSize] = imag[j] - tImag
                    real[j] += tReal
                    imag[j] += tImag
                    k += tableStep
                }
                i += halfSize * 2
            }
            halfSize *= 2
        }

        val sr = dspProcessor.activeSampleRate.toFloat().coerceAtLeast(16000f)
        val nyquist = sr * 0.5f
        val maxBin = fftSize / 2 - 1
        val minFreq = 32f
        val maxFreq = 14000f.coerceAtMost(nyquist * 0.9f)
        val logRatio = ln((maxFreq / minFreq).toDouble())

        var bassAccum = 0f
        var midAccum = 0f
        var highAccum = 0f

        for (b in 0 until bandCount) {
            val frac0 = b.toDouble() / bandCount
            val frac1 = (b + 1).toDouble() / bandCount
            val f0 = minFreq * kotlin.math.exp(logRatio * frac0)
            val f1 = minFreq * kotlin.math.exp(logRatio * frac1)

            val bin0 = ((f0 * fftSize) / sr).toInt().coerceIn(1, maxBin)
            val bin1 = ((f1 * fftSize) / sr).toInt().coerceIn(bin0, maxBin)

            var magSum = 0f
            val bins = (bin1 - bin0 + 1).coerceAtLeast(1)
            for (bin in bin0..bin1) {
                val re = real[bin]
                val im = imag[bin]
                magSum += sqrt(re * re + im * im)
            }

            // Normalize and apply perceptual log scaling + high-frequency tilt
            val avgMag = magSum / bins
            val tilt = 1.0f + (b.toFloat() / bandCount) * 1.35f
            val scaled = (ln(1.0 + avgMag * 0.55 * sensitivity * tilt) / 3.4).toFloat().coerceIn(0f, 1f)

            // Fast attack, smooth exponential decay
            val prev = smoothedSpectrum[b]
            smoothedSpectrum[b] = if (scaled > prev) {
                prev * 0.35f + scaled * 0.65f
            } else {
                prev * 0.78f + scaled * 0.22f
            }

            when {
                b < 10 -> bassAccum += smoothedSpectrum[b]
                b < 30 -> midAccum += smoothedSpectrum[b]
                else -> highAccum += smoothedSpectrum[b]
            }
        }

        val targetBass = (bassAccum / 10f).coerceIn(0f, 1f)
        val targetMid = (midAccum / 20f).coerceIn(0f, 1f)
        val targetHigh = (highAccum / 18f).coerceIn(0f, 1f)

        smoothedBass = smoothedBass * 0.55f + targetBass * 0.45f
        smoothedMid = smoothedMid * 0.60f + targetMid * 0.40f
        smoothedHigh = smoothedHigh * 0.60f + targetHigh * 0.40f
        smoothedRms = smoothedRms * 0.50f + rawRms.coerceIn(0f, 1f) * 0.50f

        return VisualizerFrame(
            spectrum = smoothedSpectrum.copyOf(),
            waveform = smoothedWaveform.copyOf(),
            bassEnergy = smoothedBass,
            midEnergy = smoothedMid,
            highEnergy = smoothedHigh,
            rms = smoothedRms,
            timestampMs = System.currentTimeMillis()
        )
    }
}

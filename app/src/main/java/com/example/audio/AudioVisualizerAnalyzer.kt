package com.example.audio

import com.example.model.VisualizerFrame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes real-time 512-point Radix-2 FFT spectrum, logarithmic 48-band energy,
 * peak-hold markers with crisp hang + smooth gravity decay, waveform snapshot,
 * and sub-band energies from the actual post-DSP PCM buffer.
 * Zero allocations during per-frame FFT math (only array copies when emitting [VisualizerFrame]).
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
    private val peakHold = FloatArray(bandCount)
    private val peakHoldFrames = IntArray(bandCount)
    private val peakVelocity = FloatArray(bandCount)
    private val smoothedWaveform = FloatArray(waveformCount)
    private var smoothedBass = 0f
    private var smoothedMid = 0f
    private var smoothedHigh = 0f
    private var smoothedRms = 0f

    // Precomputed bit-reversal & trig tables for 512-pt FFT
    private val bitReverse = IntArray(fftSize)
    private val cosTable = FloatArray(fftSize / 2)
    private val sinTable = FloatArray(fftSize / 2)

    // Precomputed logarithmic band bin tables (rebuilt only when sample rate changes)
    private var cachedSampleRate = -1f
    private val bandBinStart = IntArray(bandCount)
    private val bandBinEnd = IntArray(bandCount)
    private val bandTilt = FloatArray(bandCount) { b ->
        1.0f + (b.toFloat() / bandCount) * 1.35f
    }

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

    private fun ensureBandTables(sampleRate: Float) {
        if (!sampleRate.isFinite() || sampleRate <= 0f) return
        if (sampleRate == cachedSampleRate) return
        cachedSampleRate = sampleRate
        val nyquist = sampleRate * 0.5f
        val maxBin = fftSize / 2 - 1
        val minFreq = 32f
        val maxFreq = 14000f.coerceAtMost(nyquist * 0.9f).coerceAtLeast(minFreq * 1.5f)
        val logRatio = ln((maxFreq / minFreq).toDouble())

        for (b in 0 until bandCount) {
            val frac0 = b.toDouble() / bandCount
            val frac1 = (b + 1).toDouble() / bandCount
            val f0 = minFreq * exp(logRatio * frac0)
            val f1 = minFreq * exp(logRatio * frac1)
            val bin0 = ((f0 * fftSize) / sampleRate).toInt().coerceIn(1, maxBin)
            val bin1 = ((f1 * fftSize) / sampleRate).toInt().coerceIn(bin0, maxBin)
            bandBinStart[b] = bin0
            bandBinEnd[b] = bin1
        }
    }

    fun sampleFrame(isPlaying: Boolean, sensitivity: Float = 1.2f): VisualizerFrame {
        val safeSensitivity = if (sensitivity.isFinite()) sensitivity.coerceIn(0.4f, 2.5f) else 1.2f
        if (!isPlaying) {
            var anyNonZero = false
            for (i in 0 until bandCount) {
                smoothedSpectrum[i] *= 0.85f
                if (smoothedSpectrum[i] > 0.004f) {
                    anyNonZero = true
                } else {
                    smoothedSpectrum[i] = 0f
                }

                peakHoldFrames[i] = 0
                if (peakHold[i] > smoothedSpectrum[i]) {
                    val vel = (peakVelocity[i] + 0.0024f).coerceAtMost(0.036f)
                    peakVelocity[i] = vel
                    peakHold[i] = (peakHold[i] - vel).coerceAtLeast(smoothedSpectrum[i])
                } else {
                    peakHold[i] = smoothedSpectrum[i]
                    peakVelocity[i] = 0f
                }
                if (peakHold[i] > 0.004f) {
                    anyNonZero = true
                } else {
                    peakHold[i] = 0f
                }
            }
            for (i in 0 until waveformCount) {
                smoothedWaveform[i] *= 0.80f
            }
            smoothedBass *= 0.85f
            smoothedMid *= 0.85f
            smoothedHigh *= 0.85f
            smoothedRms *= 0.85f
            if (!anyNonZero && smoothedRms < 0.004f) {
                return VisualizerFrame.EMPTY
            }
            return VisualizerFrame(
                spectrum = smoothedSpectrum.copyOf(),
                peakHold = peakHold.copyOf(),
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
            val raw = pcmScratch[i]
            val s = if (raw.isFinite()) raw else 0f
            pcmScratch[i] = s
            sumSq += s * s
            val revIdx = bitReverse[i]
            real[revIdx] = s * hannWindow[i]
            imag[revIdx] = 0f
        }
        val rawRms = sqrt(sumSq / fftSize) * safeSensitivity * 1.85f

        val step = fftSize / waveformCount
        for (i in 0 until waveformCount) {
            val targetWave = (pcmScratch[i * step] * safeSensitivity * 1.15f).coerceIn(-1f, 1f)
            smoothedWaveform[i] = smoothedWaveform[i] * 0.42f + targetWave * 0.58f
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
        ensureBandTables(sr)

        var bassAccum = 0f
        var midAccum = 0f
        var highAccum = 0f

        for (b in 0 until bandCount) {
            val bin0 = bandBinStart[b]
            val bin1 = bandBinEnd[b]
            val bins = (bin1 - bin0 + 1).coerceAtLeast(1)

            var magSum = 0f
            for (bin in bin0..bin1) {
                val re = real[bin]
                val im = imag[bin]
                magSum += sqrt(re * re + im * im)
            }

            // Normalize and apply perceptual log scaling + high-frequency tilt
            val avgMag = magSum / bins
            val scaled = (ln(1.0 + avgMag * 0.58 * safeSensitivity * bandTilt[b]) / 3.35).toFloat().coerceIn(0f, 1f)

            // Crisp fast attack, velvety musical exponential decay
            val prev = smoothedSpectrum[b]
            val value = if (scaled > prev) {
                prev * 0.24f + scaled * 0.76f
            } else {
                prev * 0.82f + scaled * 0.18f
            }
            smoothedSpectrum[b] = value

            // Peak-hold marker with brief crisp hang followed by smooth gravity drop
            val curPeak = peakHold[b]
            if (value >= curPeak) {
                peakHold[b] = value
                peakHoldFrames[b] = PEAK_HOLD_FRAMES
                peakVelocity[b] = 0f
            } else if (peakHoldFrames[b] > 0) {
                peakHoldFrames[b]--
            } else {
                val vel = (peakVelocity[b] + PEAK_GRAVITY).coerceAtMost(PEAK_MAX_FALL_SPEED)
                peakVelocity[b] = vel
                val fallen = (curPeak - vel).coerceAtLeast(value)
                peakHold[b] = fallen
                if (fallen <= value) {
                    peakVelocity[b] = 0f
                }
            }

            when {
                b < 10 -> bassAccum += value
                b < 30 -> midAccum += value
                else -> highAccum += value
            }
        }

        val targetBass = (bassAccum / 10f).coerceIn(0f, 1f)
        val targetMid = (midAccum / 20f).coerceIn(0f, 1f)
        val targetHigh = (highAccum / 18f).coerceIn(0f, 1f)

        smoothedBass = if (targetBass > smoothedBass) {
            smoothedBass * 0.35f + targetBass * 0.65f
        } else {
            smoothedBass * 0.78f + targetBass * 0.22f
        }
        smoothedMid = if (targetMid > smoothedMid) {
            smoothedMid * 0.40f + targetMid * 0.60f
        } else {
            smoothedMid * 0.80f + targetMid * 0.20f
        }
        smoothedHigh = if (targetHigh > smoothedHigh) {
            smoothedHigh * 0.40f + targetHigh * 0.60f
        } else {
            smoothedHigh * 0.80f + targetHigh * 0.20f
        }
        val clampedRms = rawRms.coerceIn(0f, 1f)
        smoothedRms = if (clampedRms > smoothedRms) {
            smoothedRms * 0.35f + clampedRms * 0.65f
        } else {
            smoothedRms * 0.78f + clampedRms * 0.22f
        }

        return VisualizerFrame(
            spectrum = smoothedSpectrum.copyOf(),
            peakHold = peakHold.copyOf(),
            waveform = smoothedWaveform.copyOf(),
            bassEnergy = smoothedBass,
            midEnergy = smoothedMid,
            highEnergy = smoothedHigh,
            rms = smoothedRms,
            timestampMs = System.currentTimeMillis()
        )
    }

    companion object {
        private const val PEAK_HOLD_FRAMES = 14
        private const val PEAK_GRAVITY = 0.0022f
        private const val PEAK_MAX_FALL_SPEED = 0.032f
    }
}

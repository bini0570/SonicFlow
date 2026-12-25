package com.example.audio

import com.example.model.DetectedKeyInfo
import com.example.model.MusicalKey
import com.example.model.MusicalScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 100% offline, real-time musical key & scale estimator (all 12 keys x Major/Minor).
 *
 * Uses a pre-allocated 4096-point Radix-2 FFT to compute a 12-bin chromagram (C..B)
 * correlated against Krumhansl-Schmuckler tonal profiles with exponential rolling decay
 * and hysteresis so it both locks onto new tracks quickly and adapts to mid-song key changes.
 */
class MusicalKeyDetector(
    private val liveFxProcessor: LiveAudioFxProcessor? = null
) {
    private val fftSize = 4096
    private val bits = 12 // log2(4096)

    private val pcmScratch = FloatArray(fftSize)
    private val real = FloatArray(fftSize)
    private val imag = FloatArray(fftSize)
    private val hannWindow = FloatArray(fftSize) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
    }
    private val bitReverse = IntArray(fftSize)
    private val cosTable = FloatArray(fftSize / 2)
    private val sinTable = FloatArray(fftSize / 2)

    private val frameChroma = FloatArray(12)
    private val rollingChroma = FloatArray(12)

    // Standard Krumhansl-Schmuckler key profiles (C=0 .. B=11)
    private val majorProfile = floatArrayOf(
        6.35f, 2.23f, 3.48f, 2.33f, 4.38f, 4.09f,
        2.52f, 5.19f, 2.39f, 3.66f, 2.29f, 2.88f
    )
    private val minorProfile = floatArrayOf(
        6.33f, 2.68f, 3.52f, 5.38f, 2.60f, 3.53f,
        2.54f, 4.75f, 3.98f, 2.69f, 3.34f, 3.17f
    )

    private var lockedKey: MusicalKey = MusicalKey.C
    private var lockedScale: MusicalScale = MusicalScale.MAJOR
    private var hasLocked = false
    private var keyChangeCount = 0

    private var pendingKey: MusicalKey? = null
    private var pendingScale: MusicalScale? = null
    private var pendingStreak = 0
    private var analyzedFrameCount = 0

    init {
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

    @Synchronized
    fun reset() {
        rollingChroma.fill(0f)
        frameChroma.fill(0f)
        hasLocked = false
        pendingKey = null
        pendingScale = null
        pendingStreak = 0
        analyzedFrameCount = 0
        keyChangeCount = 0
    }

    /**
     * Pulls the latest pre-FX mono PCM window from [LiveAudioFxProcessor] and updates key estimate.
     */
    @Synchronized
    fun analyzeFromLiveTap(): DetectedKeyInfo {
        val processor = liveFxProcessor ?: return currentEstimate(0f)
        val count = processor.copyLatestKeyTapSamples(pcmScratch)
        if (count < fftSize) return currentEstimate(0f)
        return analyzeSamples(pcmScratch, processor.activeSampleRate)
    }

    /**
     * Analyzes a mono PCM buffer (at least 4096 samples) and updates the rolling key estimate.
     */
    @Synchronized
    fun analyzeSamples(samples: FloatArray, sampleRate: Int): DetectedKeyInfo {
        if (samples.size < fftSize) return currentEstimate(0f)

        // Check signal energy (ignore silence / near-silent intros)
        var energySum = 0f
        for (i in 0 until fftSize) {
            val s = samples[i]
            energySum += s * s
            val rev = bitReverse[i]
            real[rev] = s * hannWindow[i]
            imag[rev] = 0f
        }
        val rms = sqrt(energySum / fftSize)
        if (rms < 0.008f) {
            return currentEstimate(if (hasLocked) 0.5f else 0f)
        }

        // In-place Radix-2 Cooley-Tukey FFT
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

        // Fold FFT magnitudes (65Hz .. 2100Hz) into 12-bin chromagram
        frameChroma.fill(0f)
        val sr = sampleRate.toDouble().coerceIn(8000.0, 384000.0)
        val binHz = sr / fftSize.toDouble()
        val minBin = (65.0 / binHz).toInt().coerceAtLeast(1)
        val maxBin = (2100.0 / binHz).toInt().coerceAtMost(fftSize / 2 - 1)
        val invLn2 = 1.0 / ln(2.0)

        var maxFrameBin = 0f
        for (bin in minBin..maxBin) {
            val re = real[bin]
            val im = imag[bin]
            val magSq = re * re + im * im
            if (magSq <= 1e-6f) continue

            val freq = bin * binHz
            val midi = 69.0 + 12.0 * (ln(freq / 440.0) * invLn2)
            val pc = ((midi.roundToInt() % 12) + 12) % 12
            val weight = sqrt(magSq)
            frameChroma[pc] += weight
            if (frameChroma[pc] > maxFrameBin) maxFrameBin = frameChroma[pc]
        }

        if (maxFrameBin <= 1e-5f) {
            return currentEstimate(if (hasLocked) 0.5f else 0f)
        }

        // Exponentially decayed rolling chromagram (fast initial lock, smooth key-change tracking)
        val decay = if (analyzedFrameCount < 4) 0.65f else 0.84f
        for (p in 0 until 12) {
            val normBin = frameChroma[p] / maxFrameBin
            rollingChroma[p] = rollingChroma[p] * decay + normBin * (1f - decay)
        }
        analyzedFrameCount++

        // Score all 24 keys (12 major + 12 minor) via Pearson correlation
        var bestKey = MusicalKey.C
        var bestScale = MusicalScale.MAJOR
        var bestScore = -2f
        var secondBestScore = -2f

        for (root in 0 until 12) {
            val majCorr = pearsonCorrelation(rollingChroma, majorProfile, root)
            if (majCorr > bestScore) {
                secondBestScore = bestScore
                bestScore = majCorr
                bestKey = MusicalKey.fromPitchClass(root)
                bestScale = MusicalScale.MAJOR
            } else if (majCorr > secondBestScore) {
                secondBestScore = majCorr
            }

            val minCorr = pearsonCorrelation(rollingChroma, minorProfile, root)
            if (minCorr > bestScore) {
                secondBestScore = bestScore
                bestScore = minCorr
                bestKey = MusicalKey.fromPitchClass(root)
                bestScale = MusicalScale.MINOR
            } else if (minCorr > secondBestScore) {
                secondBestScore = minCorr
            }
        }

        val confidence = ((bestScore + 1f) * 0.5f).coerceIn(0f, 1f)
        val margin = (bestScore - secondBestScore).coerceAtLeast(0f)

        if (!hasLocked) {
            // Lock immediately once we have a confident harmonic frame
            if (analyzedFrameCount >= 2 || bestScore > 0.55f) {
                lockedKey = bestKey
                lockedScale = bestScale
                hasLocked = true
                pendingKey = null
                pendingScale = null
                pendingStreak = 0
            }
        } else if (bestKey == lockedKey && bestScale == lockedScale) {
            pendingKey = null
            pendingScale = null
            pendingStreak = 0
        } else {
            // Handle mid-song key changes gracefully with hysteresis (avoids rapid flicker)
            if (bestKey == pendingKey && bestScale == pendingScale) {
                pendingStreak++
            } else {
                pendingKey = bestKey
                pendingScale = bestScale
                pendingStreak = 1
            }
            val requiredStreak = if (margin > 0.14f) 2 else 3
            if (pendingStreak >= requiredStreak && bestScore > 0.35f) {
                lockedKey = bestKey
                lockedScale = bestScale
                keyChangeCount++
                pendingKey = null
                pendingScale = null
                pendingStreak = 0
            }
        }

        return currentEstimate(confidence)
    }

    private fun currentEstimate(confidence: Float): DetectedKeyInfo = DetectedKeyInfo(
        key = lockedKey,
        scale = lockedScale,
        confidence = confidence,
        isDetected = hasLocked,
        keyChangeCount = keyChangeCount
    )

    private fun pearsonCorrelation(chroma: FloatArray, profile: FloatArray, rootOffset: Int): Float {
        var meanC = 0f
        var meanP = 0f
        for (i in 0 until 12) {
            meanC += chroma[(i + rootOffset) % 12]
            meanP += profile[i]
        }
        meanC /= 12f
        meanP /= 12f

        var num = 0f
        var denC = 0f
        var denP = 0f
        for (i in 0 until 12) {
            val dc = chroma[(i + rootOffset) % 12] - meanC
            val dp = profile[i] - meanP
            num += dc * dp
            denC += dc * dc
            denP += dp * dp
        }
        val denom = sqrt(denC * denP)
        return if (denom > 1e-6f) (num / denom) else 0f
    }
}

package com.example.model

import kotlin.math.abs

enum class MusicalKey(
    val label: String,
    val pitchClass: Int,
    val carrierBaseHz: Float
) {
    C("C", 0, 130.81f),
    C_SHARP("C#", 1, 138.59f),
    D("D", 2, 146.83f),
    D_SHARP("D#", 3, 155.56f),
    E("E", 4, 164.81f),
    F("F", 5, 174.61f),
    F_SHARP("F#", 6, 185.00f),
    G("G", 7, 196.00f),
    G_SHARP("G#", 8, 207.65f),
    A("A", 9, 220.00f),
    A_SHARP("A#", 10, 233.08f),
    B("B", 11, 246.94f);

    companion object {
        fun fromPitchClass(pc: Int): MusicalKey {
            val norm = ((pc % 12) + 12) % 12
            return entries[norm]
        }
    }
}

enum class MusicalScale(val label: String) {
    MAJOR("Major"),
    MINOR("Minor")
}

enum class HarmonyMode(val label: String) {
    VOCAL_ONLY("Vocal Only"),
    FULL_MUSIC("Full Music"),
    BOTH("Both")
}

enum class HarmonyInterval(
    val label: String,
    val diatonicSteps: Int,
    val shortDescription: String
) {
    THIRD("High 3rd", 2, "Melodic 3rd in key"),
    FOURTH("4th Above", 3, "Open 4th in key"),
    FIFTH("High 5th", 4, "Chord 5th in key"),
    SIXTH("High 6th", 5, "Warm 6th in key"),
    OCTAVE_UP("High Octave", 7, "Upper octave double"),
    OCTAVE_DOWN("Low Octave", -7, "Lower octave bass");

    fun semitonesFor(scale: MusicalScale): Float = when (this) {
        THIRD -> if (scale == MusicalScale.MAJOR) 4f else 3f
        FOURTH -> 5f
        FIFTH -> 7f
        SIXTH -> if (scale == MusicalScale.MAJOR) 9f else 8f
        OCTAVE_UP -> 12f
        OCTAVE_DOWN -> -12f
    }
}

enum class HarmonyVoicingPreset(
    val label: String,
    val intervals: Set<HarmonyInterval>
) {
    DUET("Duet (3rd)", setOf(HarmonyInterval.THIRD)),
    TRIO("Vocal Trio", setOf(HarmonyInterval.THIRD, HarmonyInterval.FIFTH)),
    WARM_CHOIR("Warm Choir", setOf(HarmonyInterval.THIRD, HarmonyInterval.SIXTH)),
    GOSPEL("Gospel Stack", setOf(HarmonyInterval.THIRD, HarmonyInterval.FIFTH, HarmonyInterval.OCTAVE_UP)),
    DEEP_CHORUS("Deep Chorus", setOf(HarmonyInterval.THIRD, HarmonyInterval.OCTAVE_DOWN))
}

/**
 * Maps detected melody pitches onto exact diatonic scale degrees of the active key & scale,
 * dynamically switching between major/minor intervals (e.g. +3 vs +4 semitones) so harmony
 * voices never sing out-of-key notes.
 */
object DiatonicHarmonyMapper {
    private val MAJOR_STEPS = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    private val MINOR_STEPS = intArrayOf(0, 2, 3, 5, 7, 8, 10)

    fun hzToMidi(freqHz: Float): Float {
        if (freqHz <= 1f) return 60f
        return (69.0 + 12.0 * kotlin.math.ln(freqHz / 440.0) / kotlin.math.ln(2.0)).toFloat()
    }

    fun diatonicShiftSemitones(
        detectedMidiNote: Float,
        key: MusicalKey,
        scale: MusicalScale,
        interval: HarmonyInterval
    ): Float {
        if (interval == HarmonyInterval.OCTAVE_UP) return 12f
        if (interval == HarmonyInterval.OCTAVE_DOWN) return -12f

        val scaleSteps = if (scale == MusicalScale.MAJOR) MAJOR_STEPS else MINOR_STEPS
        val relMidi = detectedMidiNote - key.pitchClass.toFloat()
        val approxOctave = kotlin.math.floor(relMidi / 12f).toInt()

        var bestOct = approxOctave
        var bestDeg = 0
        var bestMidi = approxOctave * 12f
        var bestDist = Float.MAX_VALUE

        for (oct in (approxOctave - 1)..(approxOctave + 1)) {
            for (deg in 0 until 7) {
                val candMidi = (oct * 12 + scaleSteps[deg]).toFloat()
                val dist = abs(relMidi - candMidi)
                if (dist < bestDist) {
                    bestDist = dist
                    bestOct = oct
                    bestDeg = deg
                    bestMidi = candMidi
                }
            }
        }

        // Preserve singer vibrato/micro-pitch expression while snapping scale degree
        val residual = (relMidi - bestMidi).coerceIn(-0.45f, 0.45f)
        val rawTargetDeg = bestDeg + interval.diatonicSteps
        val octShift = kotlin.math.floor(rawTargetDeg / 7.0).toInt()
        val wrappedDeg = ((rawTargetDeg % 7) + 7) % 7
        val targetRelMidi = (bestOct + octShift) * 12f + scaleSteps[wrappedDeg] + residual
        return (targetRelMidi - relMidi).coerceIn(-14f, 14f)
    }
}

enum class VocalSeparationQuality(val label: String) {
    FAST("Fast"),
    BALANCED("Balanced"),
    CLEAN("Clean")
}

enum class ProcessingQuality(val label: String) {
    LOW("Low"),
    BALANCED("Balanced"),
    HIGH("High")
}

enum class AudioLatencyMode(val label: String, val windowMs: Float) {
    LOW("Low", 26f),
    BALANCED("Balanced", 40f),
    STABLE("Stable", 58f)
}

data class DetectedKeyInfo(
    val key: MusicalKey = MusicalKey.C,
    val scale: MusicalScale = MusicalScale.MAJOR,
    val confidence: Float = 0f,
    val isDetected: Boolean = false,
    val keyChangeCount: Int = 0
) {
    val displayLabel: String
        get() = if (isDetected) "${key.label} ${scale.label}" else "Analyzing..."
}

data class LiveFxTelemetry(
    val inputLevel: Float = 0f,
    val vocalLevel: Float = 0f,
    val harmonyLevel: Float = 0f
) {
    companion object {
        val EMPTY = LiveFxTelemetry()
    }
}

data class LiveAudioFxState(
    // Harmony Engine (always auto-detects key & tracks vocal melody diatonically)
    val harmonyEnabled: Boolean = false,
    val harmonyMode: HarmonyMode = HarmonyMode.VOCAL_ONLY,
    val detectedKey: MusicalKey = MusicalKey.C,
    val detectedScale: MusicalScale = MusicalScale.MAJOR,
    val selectedIntervals: Set<HarmonyInterval> = setOf(HarmonyInterval.THIRD, HarmonyInterval.FIFTH),
    val harmonyIntensity: Float = 0.65f,
    val harmonyVolume: Float = 0.72f,
    val instrumentalHarmonyIntensity: Float = 0.42f,
    val instrumentalHarmonyVolume: Float = 0.48f,

    // Advanced Engine Controls
    val vocalSeparationQuality: VocalSeparationQuality = VocalSeparationQuality.BALANCED,
    val processingQuality: ProcessingQuality = ProcessingQuality.BALANCED,
    val latencyMode: AudioLatencyMode = AudioLatencyMode.BALANCED,
    val outputVolume: Float = 1.00f
) {
    val activeKey: MusicalKey
        get() = detectedKey

    val activeScale: MusicalScale
        get() = detectedScale

    val activeVoicingPreset: HarmonyVoicingPreset?
        get() = HarmonyVoicingPreset.entries.firstOrNull { it.intervals == selectedIntervals }

    val isAnyFxActive: Boolean
        get() = harmonyEnabled || abs(outputVolume - 1.0f) > 0.015f

    val requiresVocalSeparation: Boolean
        get() = harmonyEnabled && (harmonyMode == HarmonyMode.VOCAL_ONLY || harmonyMode == HarmonyMode.BOTH)

    fun resolvedIntervals(): List<HarmonyInterval> {
        val intervals = selectedIntervals.ifEmpty { setOf(HarmonyInterval.THIRD) }
        return intervals.sortedBy { it.ordinal }.take(3)
    }

    fun resolvedIntervalSemitones(detectedPitchHz: Float? = null): FloatArray {
        val scale = activeScale
        val key = activeKey
        val intervals = resolvedIntervals()
        return if (detectedPitchHz != null && detectedPitchHz > 60f) {
            val midi = DiatonicHarmonyMapper.hzToMidi(detectedPitchHz)
            intervals.map {
                DiatonicHarmonyMapper.diatonicShiftSemitones(midi, key, scale, it)
            }.toFloatArray()
        } else {
            intervals.map { it.semitonesFor(scale) }.toFloatArray()
        }
    }

    fun activeSummaryTags(): List<String> {
        val tags = mutableListOf<String>()
        if (harmonyEnabled) {
            val voicing = activeVoicingPreset?.label ?: "${resolvedIntervals().size}-Voice Harmony"
            tags += "$voicing (${activeKey.label} ${activeScale.label})"
        }
        return tags
    }
}

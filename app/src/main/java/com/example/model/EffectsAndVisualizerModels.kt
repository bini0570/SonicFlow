package com.example.model

import kotlin.math.abs

enum class VisualizerStyle(val label: String) {
    SPECTRUM_BARS("Spectrum"),
    WAVEFORM("Waveform"),
    BARS("Bars"),
    CIRCULAR_SPECTRUM("Circular"),
    MIRRORED_SPECTRUM("Mirrored"),
    PARTICLES("Particles")
}

enum class VisualizerBackground(val label: String) {
    OBSIDIAN_GLOW("Obsidian"),
    AURORA_NEBULA("Aurora"),
    CRIMSON_PULSE("Crimson"),
    PURE_OLED("Pure Black")
}

enum class AppAccentTheme(val label: String) {
    VELVET_VIOLET("Obsidian"),
    CYBER_CYAN("Cyan"),
    CRIMSON_BASS("Crimson"),
    EMERALD_PULSE("Emerald")
}

enum class ReverbMode(
    val label: String,
    val feedbackBase: Float,
    val damping: Float,
    val stereoWidth: Float
) {
    ROOM("Room", 0.56f, 0.44f, 0.24f),
    STUDIO("Studio", 0.66f, 0.32f, 0.34f),
    HALL("Hall", 0.78f, 0.24f, 0.46f),
    AMBIENT("Ambient", 0.87f, 0.16f, 0.58f)
}

enum class AudioEffectPreset(val label: String) {
    NORMAL("Normal"),
    NIGHTCORE("Nightcore"),
    SLOW("Slow"),
    SUPER_SLOW("Super Slow"),
    BASS("Bass"),
    VOCAL("Vocal")
}

enum class EqPreset(
    val label: String,
    val bandsDb: List<Float>,
    val preampDb: Float
) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f), 0f),
    BASS("Bass", listOf(6.5f, 4.0f, 0f, -1.0f, 0.5f), -1.5f),
    VOCAL("Vocal", listOf(-2.0f, 0.5f, 4.5f, 3.5f, 1.5f), 0f),
    CLUB("Club", listOf(4.5f, 2.0f, -1.5f, 3.0f, 4.0f), -1.0f),
    WARM("Warm", listOf(3.0f, 2.5f, 1.0f, -1.5f, -3.0f), 0f),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f), 0f)
}

val EQ_BAND_LABELS = listOf("60", "230", "910", "3.6k", "14k")
val EQ_BAND_FREQS_HZ = floatArrayOf(60f, 230f, 910f, 3600f, 14000f)

data class AudioEffectsState(
    val masterEnabled: Boolean = true,
    val speed: Float = 1.00f,
    val pitch: Float = 1.00f,
    val pitchLinkedToSpeed: Boolean = false,
    val eqEnabled: Boolean = false,
    val eqPreampDb: Float = 0f,
    val eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val eqPreset: EqPreset = EqPreset.FLAT,
    val reverbEnabled: Boolean = false,
    val reverbMode: ReverbMode = ReverbMode.STUDIO,
    val reverbIntensity: Float = 0.52f,
    val bassBoostEnabled: Boolean = false,
    val bassIntensity: Float = 0.62f,
    val hardcoreEnabled: Boolean = false,
    val hardcoreIntensity: Float = 0.70f,
    val hardcoreDrive: Float = 0.55f,
    val lofiEnabled: Boolean = false,
    val lofiIntensity: Float = 0.65f,
    val limiterEnabled: Boolean = true,
    val activePreset: AudioEffectPreset = AudioEffectPreset.NORMAL
) {
    val effectiveSpeed: Float
        get() = if (masterEnabled) speed.coerceIn(0.50f, 1.50f) else 1.00f

    val effectivePitch: Float
        get() = if (masterEnabled) pitch.coerceIn(0.50f, 1.50f) else 1.00f

    val isDefaultFlat: Boolean
        get() = abs(speed - 1.00f) < 0.015f &&
            abs(pitch - 1.00f) < 0.015f &&
            !eqEnabled &&
            !reverbEnabled &&
            !bassBoostEnabled &&
            !hardcoreEnabled &&
            !lofiEnabled

    fun activeSummaryTags(): List<String> {
        if (!masterEnabled) return listOf("Bypassed")
        val tags = mutableListOf<String>()
        if (abs(speed - 1.00f) >= 0.015f) tags += String.format("%.2fx", speed)
        if (abs(pitch - 1.00f) >= 0.015f && abs(pitch - speed) >= 0.015f) {
            tags += String.format("Pitch %.2fx", pitch)
        }
        if (eqEnabled) tags += if (eqPreset != EqPreset.FLAT) "EQ ${eqPreset.label}" else "EQ"
        if (reverbEnabled) tags += "${reverbMode.label} ${(reverbIntensity * 100).toInt()}%"
        if (bassBoostEnabled) tags += "Bass ${(bassIntensity * 100).toInt()}%"
        if (lofiEnabled) tags += "Lo-Fi"
        if (hardcoreEnabled) tags += "Hardcore"
        if (tags.isEmpty()) tags += "Normal"
        return tags
    }

    fun hasAnyActiveEffect(): Boolean =
        masterEnabled && (
            abs(speed - 1.00f) >= 0.015f ||
                abs(pitch - 1.00f) >= 0.015f ||
                eqEnabled ||
                reverbEnabled ||
                bassBoostEnabled ||
                lofiEnabled ||
                hardcoreEnabled
            )
}

data class UserSettings(
    val dynamicArtworkAccent: Boolean = true,
    val accentTheme: AppAccentTheme = AppAccentTheme.VELVET_VIOLET,
    val libraryLayoutMode: LibraryLayoutMode = LibraryLayoutMode.COMPACT_LIST,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SPECTRUM_BARS,
    val showMiniVisualizerInPlayer: Boolean = true,
    val visualizerSensitivity: Float = 1.15f,
    val visualizerHeightDp: Float = 64f,
    val visualizerBackground: VisualizerBackground = VisualizerBackground.OBSIDIAN_GLOW,
    val showArtwork: Boolean = true,
    val showSongInfo: Boolean = true,
    val showVisualizerClock: Boolean = false,
    val defaultSlowedSpeed: Float = 0.85f,
    val autoRestoreEffects: Boolean = true,
    val keepScreenOnVisualizer: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val showLyricsOfflineBadge: Boolean = true,
    val defaultLyricsOffsetMs: Long = 0L,
    val notificationOverlayEnabled: Boolean = true
)

class VisualizerFrame(
    val spectrum: FloatArray = FloatArray(48),
    val waveform: FloatArray = FloatArray(96),
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val highEnergy: Float = 0f,
    val rms: Float = 0f,
    val timestampMs: Long = 0L
) {
    companion object {
        val EMPTY = VisualizerFrame()
    }
}

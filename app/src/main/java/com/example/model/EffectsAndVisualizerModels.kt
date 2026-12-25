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
    VELVET_VIOLET("Violet"),
    CYBER_CYAN("Cyan"),
    CRIMSON_BASS("Crimson"),
    EMERALD_PULSE("Emerald"),
    AMBER_GOLD("Amber")
}

enum class DataSaverMode(val label: String, val description: String) {
    AUTO("Auto", "Conserve data on slow or metered connections"),
    ALWAYS_ON("Always On", "Minimize network requests & prefer cached data"),
    OFF("Off", "Fetch full lyrics metadata immediately")
}

enum class NetworkQuality(val label: String) {
    FAST("Fast"),
    SLOW("Slow"),
    METERED("Metered"),
    OFFLINE("Offline")
}

enum class ReverbMode(
    val label: String,
    val feedbackBase: Float,
    val damping: Float,
    val stereoWidth: Float,
    val preDelayMs: Float
) {
    ROOM("Room", 0.56f, 0.44f, 0.28f, 12f),
    STUDIO("Studio", 0.67f, 0.30f, 0.40f, 20f),
    HALL("Hall", 0.79f, 0.22f, 0.52f, 32f),
    AMBIENT("Ambient", 0.88f, 0.14f, 0.66f, 44f)
}

enum class AudioEffectPreset(val label: String) {
    NORMAL("Normal"),
    NIGHTCORE("Nightcore"),
    SLOW("Slow"),
    SUPER_SLOW("Super Slow"),
    BASS("Bass"),
    VOCAL("Vocal"),
    STUDIO("Studio"),
    LOFI("Lo-Fi")
}

enum class EqPreset(
    val label: String,
    val bandsDb: List<Float>,
    val preampDb: Float
) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f),
    BASS("Bass", listOf(7.0f, 6.0f, 4.5f, 2.0f, 0f, -0.5f, -1.0f, 0f, 0.5f, 1.0f), -2.0f),
    VOCAL("Vocal", listOf(-2.5f, -2.0f, -0.5f, 1.0f, 3.0f, 4.5f, 4.0f, 2.5f, 1.0f, 0f), -1.0f),
    CLUB("Club", listOf(5.5f, 4.5f, 2.5f, 0f, -1.5f, -1.0f, 2.0f, 3.5f, 4.5f, 4.0f), -1.5f),
    WARM("Warm", listOf(3.5f, 3.0f, 2.5f, 1.5f, 0.5f, -0.5f, -1.5f, -2.5f, -3.5f, -4.0f), 0f),
    CINEMATIC("Cinema", listOf(6.0f, 4.5f, 2.0f, -1.0f, -1.5f, 1.0f, 2.5f, 3.5f, 4.0f, 3.0f), -1.5f),
    ACOUSTIC("Acoustic", listOf(3.0f, 2.5f, 1.5f, 0.5f, 1.0f, 1.5f, 2.5f, 3.0f, 3.5f, 2.0f), -0.5f),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f)
}

val EQ_BAND_LABELS = listOf("31", "63", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
val EQ_BAND_FREQS_HZ = floatArrayOf(31f, 63f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
const val EQ_BAND_COUNT = 10

/**
 * Normalizes a persisted band list (legacy 5-band or current 10-band) to 10 bands.
 */
fun normalizeEqBands(bands: List<Float>): List<Float> {
    if (bands.size == EQ_BAND_COUNT) return bands.map { it.coerceIn(-12f, 12f) }
    if (bands.size == 5) {
        // Linearly interpolate legacy 5-band curve into 10 smooth octave bands
        return List(EQ_BAND_COUNT) { idx ->
            val pos = idx * (4f / (EQ_BAND_COUNT - 1))
            val low = pos.toInt().coerceIn(0, 4)
            val high = (low + 1).coerceIn(0, 4)
            val frac = pos - low
            (bands[low] * (1f - frac) + bands[high] * frac).coerceIn(-12f, 12f)
        }
    }
    return List(EQ_BAND_COUNT) { 0f }
}

data class DspTelemetry(
    val peakLeftDb: Float = -60f,
    val peakRightDb: Float = -60f,
    val rmsDb: Float = -60f,
    val gainReductionDb: Float = 0f,
    val isClippingGuardActive: Boolean = false
) {
    companion object {
        val SILENT = DspTelemetry()
    }
}

data class AudioEffectsState(
    val masterEnabled: Boolean = true,
    val speed: Float = 1.00f,
    val pitch: Float = 1.00f,
    val pitchLinkedToSpeed: Boolean = false,
    val eqEnabled: Boolean = false,
    val eqPreampDb: Float = 0f,
    val eqBandsDb: List<Float> = List(EQ_BAND_COUNT) { 0f },
    val eqPreset: EqPreset = EqPreset.FLAT,
    val reverbEnabled: Boolean = false,
    val reverbMode: ReverbMode = ReverbMode.STUDIO,
    val reverbIntensity: Float = 0.52f,
    val bassBoostEnabled: Boolean = false,
    val bassIntensity: Float = 0.62f,
    val stereoWidenerEnabled: Boolean = false,
    val stereoWidth: Float = 1.35f,
    val clarityEnabled: Boolean = false,
    val clarityIntensity: Float = 0.50f,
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
            !stereoWidenerEnabled &&
            !clarityEnabled &&
            !hardcoreEnabled &&
            !lofiEnabled

    fun activeSummaryTags(): List<String> {
        if (!masterEnabled) return listOf("Bypassed")
        val tags = mutableListOf<String>()
        if (abs(speed - 1.00f) >= 0.015f) tags += String.format("%.2fx", speed)
        if (abs(pitch - 1.00f) >= 0.015f && abs(pitch - speed) >= 0.015f) {
            tags += String.format("Pitch %.2fx", pitch)
        }
        if (eqEnabled) tags += if (eqPreset != EqPreset.FLAT) "EQ ${eqPreset.label}" else "10-Band EQ"
        if (reverbEnabled) tags += "${reverbMode.label} ${(reverbIntensity * 100).toInt()}%"
        if (bassBoostEnabled) tags += "Bass ${(bassIntensity * 100).toInt()}%"
        if (stereoWidenerEnabled) tags += "Width ${(stereoWidth * 100).toInt()}%"
        if (clarityEnabled) tags += "Clarity"
        if (lofiEnabled) tags += "Lo-Fi"
        if (hardcoreEnabled) tags += "Hardcore"
        if (tags.isEmpty()) tags += "Studio Flat"
        return tags
    }

    fun hasAnyActiveEffect(): Boolean =
        masterEnabled && (
            abs(speed - 1.00f) >= 0.015f ||
                abs(pitch - 1.00f) >= 0.015f ||
                eqEnabled ||
                reverbEnabled ||
                bassBoostEnabled ||
                stereoWidenerEnabled ||
                clarityEnabled ||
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
    val visualizerSensitivity: Float = 1.20f,
    val visualizerHeightDp: Float = 68f,
    val visualizerBackground: VisualizerBackground = VisualizerBackground.AURORA_NEBULA,
    val showArtwork: Boolean = true,
    val showSongInfo: Boolean = true,
    val showVisualizerClock: Boolean = false,
    val defaultSlowedSpeed: Float = 0.85f,
    val autoRestoreEffects: Boolean = true,
    val keepScreenOnVisualizer: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val crossfadeDurationSec: Int = 0,
    val showLyricsOfflineBadge: Boolean = true,
    val defaultLyricsOffsetMs: Long = 0L,
    val notificationOverlayEnabled: Boolean = true,
    val dataSaverMode: DataSaverMode = DataSaverMode.AUTO,
    val showAudioQualityBadge: Boolean = true
)

class VisualizerFrame(
    val spectrum: FloatArray = FloatArray(48),
    val peakHold: FloatArray = FloatArray(48),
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

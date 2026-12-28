package com.example.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs

enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class VisualizerStyle(val label: String) {
    SPECTRUM_BARS("Spectrum"),
    WAVEFORM("Waveform"),
    BARS("Bars"),
    CIRCULAR_SPECTRUM("Circular"),
    MIRRORED_SPECTRUM("Mirrored"),
    PARTICLES("Matrix")
}

enum class VisualizerBackground(val label: String) {
    EMERALD_GLOW("Emerald"),
    FOREST_DEPTH("Forest"),
    OBSIDIAN_GLOW("Slate"),
    PURE_OLED("Black")
}

enum class AppAccentTheme(val label: String) {
    EMERALD_PULSE("Emerald"),
    FOREST_JADE("Jade"),
    MINT_TEAL("Teal"),
    AMBER_GOLD("Amber"),
    COBALT_BLUE("Cobalt")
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
    STUDIO("Studio"),
    BASS("Bass"),
    VOCAL("Vocal"),
    SLOW("Slowed"),
    SUPER_SLOW("Deep Slow"),
    NIGHTCORE("Nightcore"),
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

fun normalizeEqBands(bands: List<Float>): List<Float> {
    if (bands.size == EQ_BAND_COUNT) return bands.map { it.coerceIn(-12f, 12f) }
    if (bands.size == 5) {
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

@Immutable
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

@Immutable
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
        if (abs(speed - 1.00f) >= 0.015f) tags += String.format(java.util.Locale.US, "%.2fx", speed)
        if (abs(pitch - 1.00f) >= 0.015f && abs(pitch - speed) >= 0.015f) {
            tags += String.format(java.util.Locale.US, "Pitch %.2fx", pitch)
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

@Immutable
data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val dynamicArtworkAccent: Boolean = false,
    val accentTheme: AppAccentTheme = AppAccentTheme.EMERALD_PULSE,
    val libraryLayoutMode: LibraryLayoutMode = LibraryLayoutMode.COMPACT_LIST,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SPECTRUM_BARS,
    val showMiniVisualizerInPlayer: Boolean = true,
    val visualizerSensitivity: Float = 1.20f,
    val visualizerHeightDp: Float = 68f,
    val visualizerBackground: VisualizerBackground = VisualizerBackground.EMERALD_GLOW,
    val showArtwork: Boolean = true,
    val showSongInfo: Boolean = true,
    val showVisualizerClock: Boolean = false,
    val defaultSlowedSpeed: Float = 0.85f,
    val autoRestoreEffects: Boolean = true,
    val keepScreenOnVisualizer: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val crossfadeDurationSec: Int = 0,
    val notificationOverlayEnabled: Boolean = true,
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

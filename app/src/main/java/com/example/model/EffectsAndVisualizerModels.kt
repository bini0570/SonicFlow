package com.example.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class ReverbMode(
    val label: String,
    val feedbackBase: Float,
    val damping: Float,
    val stereoWidth: Float,
    val preDelayMs: Float
) {
    ROOM("Room", 0.54f, 0.48f, 0.30f, 12f),
    HALL("Hall", 0.78f, 0.26f, 0.56f, 28f),
    AMBIENT("Ambient", 0.87f, 0.16f, 0.72f, 44f),
    DEEP_SPACE("Deep Space", 0.93f, 0.08f, 0.86f, 64f)
}

enum class EqPreset(
    val label: String,
    val bandsDb: List<Float>,
    val preampDb: Float
) {
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f),
    ROCK("Rock", listOf(4.5f, 3.5f, 2.0f, -1.0f, -2.0f, 0.5f, 2.5f, 4.0f, 4.5f, 3.5f), -1.0f),
    POP("Pop", listOf(-1.5f, 1.5f, 3.5f, 4.0f, 2.5f, -0.5f, -1.5f, 1.0f, 2.5f, 2.0f), -0.5f),
    CLASSICAL("Classical", listOf(4.0f, 3.0f, 1.5f, 0f, -1.5f, -1.5f, 0f, 2.0f, 3.5f, 4.0f), -0.5f),
    JAZZ("Jazz", listOf(3.0f, 2.0f, 0.5f, 1.5f, -1.5f, -1.5f, 0f, 1.5f, 3.0f, 3.5f), -0.5f),
    HIP_HOP("Hip-Hop", listOf(6.0f, 5.5f, 3.0f, 0.5f, -1.5f, -1.0f, 1.5f, 2.0f, 3.0f, 2.5f), -1.5f),
    ELECTRONIC("Electronic", listOf(5.5f, 4.5f, 2.0f, -1.5f, -2.0f, 1.0f, 3.0f, 4.5f, 5.0f, 4.0f), -1.5f),
    ACOUSTIC("Acoustic", listOf(3.0f, 2.5f, 1.5f, 0.5f, 1.0f, 1.5f, 2.5f, 3.0f, 3.5f, 2.0f), -0.5f)
}

const val MIN_PLAYBACK_SPEED = 0.20f
const val MAX_PLAYBACK_SPEED = 2.00f

val EQ_BAND_LABELS = listOf("32", "64", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
val EQ_BAND_FULL_LABELS = listOf("32Hz", "64Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
val EQ_BAND_FREQS_HZ = floatArrayOf(32f, 64f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
const val EQ_BAND_COUNT = 10

fun normalizeEqBands(bands: List<Float>): List<Float> {
    if (bands.size == EQ_BAND_COUNT) {
        return bands.map { v -> if (v.isFinite()) v.coerceIn(-12f, 12f) else 0f }
    }
    if (bands.size == 5) {
        return List(EQ_BAND_COUNT) { idx ->
            val pos = idx * (4f / (EQ_BAND_COUNT - 1))
            val low = pos.toInt().coerceIn(0, 4)
            val high = (low + 1).coerceIn(0, 4)
            val frac = pos - low
            val interp = bands[low] * (1f - frac) + bands[high] * frac
            if (interp.isFinite()) interp.coerceIn(-12f, 12f) else 0f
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
    val eqEnabled: Boolean = false,
    val eqPreampDb: Float = 0f,
    val eqBandsDb: List<Float> = List(EQ_BAND_COUNT) { 0f },
    val eqPreset: EqPreset = EqPreset.CUSTOM,
    val reverbEnabled: Boolean = false,
    val reverbMode: ReverbMode = ReverbMode.ROOM,
    val reverbIntensity: Float = 0.50f,
    val bassBoostEnabled: Boolean = false,
    val bassIntensity: Float = 0.60f,
    val slowedEnabled: Boolean = false
) {
    val effectiveSpeed: Float
        get() {
            if (!masterEnabled) return 1.00f
            val raw = if (speed.isFinite()) speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED) else 1.00f
            return if (slowedEnabled) raw else 1.00f
        }

    // Pitch naturally lowers/raises proportionally with playback speed (no independent pitch control)
    val effectivePitch: Float
        get() = effectiveSpeed

    val isDefaultFlat: Boolean
        get() = abs(effectiveSpeed - 1.00f) < 0.015f &&
            !eqEnabled &&
            !reverbEnabled &&
            !bassBoostEnabled

    fun hasAnyActiveEffect(): Boolean =
        masterEnabled && (
            abs(effectiveSpeed - 1.00f) >= 0.015f ||
                eqEnabled ||
                reverbEnabled ||
                bassBoostEnabled
            )
}

@Immutable
data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val notificationOverlayEnabled: Boolean = true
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

package com.example.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs

@Immutable
data class StudioEffectsState(
    val speed: Float = 1.00f,
    val reverb: Float = 0.00f,
    val bassBoost: Float = 0.00f,
    val deepBass: Float = 0.00f,
    val echo: Float = 0.00f
) {
    /** Analog varispeed: pitch is permanently locked to playback speed. */
    val pitchFactor: Float
        get() = speed.coerceIn(0.40f, 1.80f)

    val pitchSemitones: Float
        get() = speedToSemitones(pitchFactor)

    val isFlat: Boolean
        get() = abs(speed - 1.00f) < 0.01f &&
            reverb < 0.01f &&
            bassBoost < 0.01f &&
            deepBass < 0.01f &&
            echo < 0.01f
    fun hasTailEffect(): Boolean = reverb >= 0.01f || echo >= 0.01f
}

@Immutable
data class StudioUiState(
    val importedUriString: String? = null,
    val songName: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val waveformPeaks: List<Float> = emptyList(),
    val isAnalyzingWaveform: Boolean = false,
    val effects: StudioEffectsState = StudioEffectsState(),
    val isConverting: Boolean = false,
    val isSaving: Boolean = false,
    val exportProgress: Float = 0f,
    val convertedFilePath: String? = null,
    val convertedSizeBytes: Long = 0L,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val isExporting: Boolean
        get() = isConverting || isSaving

    val isConvertedReady: Boolean
        get() = !convertedFilePath.isNullOrBlank() && convertedSizeBytes > 0L
}

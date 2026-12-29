package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.AudioEffectsState
import com.example.model.EqPreset
import com.example.model.ReverbMode
import com.example.model.UserSettings
import com.example.model.normalizeEqBands
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "nexora_prefs")

@Immutable
data class ContinueListeningState(
    val trackUri: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUriString: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("dsp_master_enabled")
        val SPEED = floatPreferencesKey("dsp_speed")
        val SLOWED_ENABLED = booleanPreferencesKey("dsp_slowed_enabled")
        val EQ_ENABLED = booleanPreferencesKey("dsp_eq_enabled")
        val EQ_PREAMP = floatPreferencesKey("dsp_eq_preamp")
        val EQ_BANDS = stringPreferencesKey("dsp_eq_bands")
        val EQ_PRESET = stringPreferencesKey("dsp_eq_preset")
        val REVERB_ENABLED = booleanPreferencesKey("dsp_reverb_enabled")
        val REVERB_MODE = stringPreferencesKey("dsp_reverb_mode")
        val REVERB_INTENSITY = floatPreferencesKey("dsp_reverb_intensity")
        val BASS_ENABLED = booleanPreferencesKey("dsp_bass_enabled")
        val BASS_INTENSITY = floatPreferencesKey("dsp_bass_intensity")

        val THEME_MODE = stringPreferencesKey("ui_theme_mode")
        val NOTIFICATION_OVERLAY = booleanPreferencesKey("ui_notification_overlay")

        val CONTINUE_URI = stringPreferencesKey("continue_track_uri")
        val CONTINUE_TITLE = stringPreferencesKey("continue_track_title")
        val CONTINUE_ARTIST = stringPreferencesKey("continue_track_artist")
        val CONTINUE_ALBUM = stringPreferencesKey("continue_track_album")
        val CONTINUE_ARTWORK = stringPreferencesKey("continue_track_artwork")
        val CONTINUE_POSITION_MS = longPreferencesKey("continue_position_ms")
        val CONTINUE_DURATION_MS = longPreferencesKey("continue_duration_ms")
    }

    private val safeData: Flow<Preferences> = context.nexoraDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }

    val effectsState: Flow<AudioEffectsState> = safeData.map { prefs ->
        val rawBands = prefs[Keys.EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.trim().toFloatOrNull()?.takeIf { v -> v.isFinite() }?.coerceIn(-12f, 12f) }
            .orEmpty()
        val bands = normalizeEqBands(rawBands)

        val storedSpeed = (prefs[Keys.SPEED] ?: 1.00f).let {
            if (it.isFinite()) it.coerceIn(0.20f, 2.00f) else 1.00f
        }
        val slowedOn = prefs[Keys.SLOWED_ENABLED] ?: (kotlin.math.abs(storedSpeed - 1.00f) >= 0.015f)

        AudioEffectsState(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
            speed = storedSpeed,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreampDb = (prefs[Keys.EQ_PREAMP] ?: 0f).let { if (it.isFinite()) it.coerceIn(-6f, 6f) else 0f },
            eqBandsDb = bands,
            eqPreset = prefs[Keys.EQ_PRESET]?.let { name ->
                EqPreset.entries.firstOrNull { it.name == name }
            } ?: EqPreset.CUSTOM,
            reverbEnabled = prefs[Keys.REVERB_ENABLED] ?: false,
            reverbMode = prefs[Keys.REVERB_MODE]?.let { name ->
                ReverbMode.entries.firstOrNull { it.name == name }
            } ?: ReverbMode.ROOM,
            reverbIntensity = (prefs[Keys.REVERB_INTENSITY] ?: 0.50f).let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0.50f },
            bassBoostEnabled = prefs[Keys.BASS_ENABLED] ?: false,
            bassIntensity = (prefs[Keys.BASS_INTENSITY] ?: 0.60f).let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0.60f },
            slowedEnabled = slowedOn
        )
    }

    val userSettings: Flow<UserSettings> = safeData.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                AppThemeMode.entries.firstOrNull { it.name == name }
            } ?: AppThemeMode.DARK,
            notificationOverlayEnabled = prefs[Keys.NOTIFICATION_OVERLAY] ?: true
        )
    }

    val continueListening: Flow<ContinueListeningState?> = safeData.map { prefs ->
        val uri = prefs[Keys.CONTINUE_URI].orEmpty()
        if (uri.isBlank()) {
            null
        } else {
            ContinueListeningState(
                trackUri = uri,
                title = prefs[Keys.CONTINUE_TITLE].orEmpty().ifBlank { "Unknown Track" },
                artist = prefs[Keys.CONTINUE_ARTIST].orEmpty().ifBlank { "Unknown Artist" },
                album = prefs[Keys.CONTINUE_ALBUM].orEmpty().ifBlank { "Unknown Album" },
                artworkUriString = prefs[Keys.CONTINUE_ARTWORK]?.takeIf { it.isNotBlank() },
                positionMs = (prefs[Keys.CONTINUE_POSITION_MS] ?: 0L).coerceAtLeast(0L),
                durationMs = (prefs[Keys.CONTINUE_DURATION_MS] ?: 0L).coerceAtLeast(0L)
            )
        }
    }

    suspend fun saveEffectsState(state: AudioEffectsState) {
        runCatching {
            context.nexoraDataStore.edit { prefs ->
                prefs[Keys.MASTER_ENABLED] = state.masterEnabled
                prefs[Keys.SPEED] = if (state.speed.isFinite()) state.speed.coerceIn(0.20f, 2.00f) else 1.00f
                prefs[Keys.SLOWED_ENABLED] = state.slowedEnabled
                prefs[Keys.EQ_ENABLED] = state.eqEnabled
                prefs[Keys.EQ_PREAMP] = if (state.eqPreampDb.isFinite()) state.eqPreampDb.coerceIn(-6f, 6f) else 0f
                prefs[Keys.EQ_BANDS] = normalizeEqBands(state.eqBandsDb).joinToString(",")
                prefs[Keys.EQ_PRESET] = state.eqPreset.name
                prefs[Keys.REVERB_ENABLED] = state.reverbEnabled
                prefs[Keys.REVERB_MODE] = state.reverbMode.name
                prefs[Keys.REVERB_INTENSITY] = if (state.reverbIntensity.isFinite()) state.reverbIntensity.coerceIn(0f, 1f) else 0.50f
                prefs[Keys.BASS_ENABLED] = state.bassBoostEnabled
                prefs[Keys.BASS_INTENSITY] = if (state.bassIntensity.isFinite()) state.bassIntensity.coerceIn(0f, 1f) else 0.60f
            }
        }
    }

    suspend fun saveUserSettings(settings: UserSettings) {
        runCatching {
            context.nexoraDataStore.edit { prefs ->
                prefs[Keys.THEME_MODE] = settings.themeMode.name
                prefs[Keys.NOTIFICATION_OVERLAY] = settings.notificationOverlayEnabled
            }
        }
    }

    suspend fun saveContinueListening(state: ContinueListeningState) {
        if (state.trackUri.isBlank()) return
        runCatching {
            context.nexoraDataStore.edit { prefs ->
                prefs[Keys.CONTINUE_URI] = state.trackUri
                prefs[Keys.CONTINUE_TITLE] = state.title
                prefs[Keys.CONTINUE_ARTIST] = state.artist
                prefs[Keys.CONTINUE_ALBUM] = state.album
                prefs[Keys.CONTINUE_ARTWORK] = state.artworkUriString.orEmpty()
                prefs[Keys.CONTINUE_POSITION_MS] = state.positionMs.coerceAtLeast(0L)
                prefs[Keys.CONTINUE_DURATION_MS] = state.durationMs.coerceAtLeast(0L)
            }
        }
    }
}

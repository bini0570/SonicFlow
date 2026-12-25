package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppAccentTheme
import com.example.model.AudioEffectPreset
import com.example.model.AudioEffectsState
import com.example.model.DataSaverMode
import com.example.model.EqPreset
import com.example.model.LibraryLayoutMode
import com.example.model.ReverbMode
import com.example.model.UserSettings
import com.example.model.VisualizerBackground
import com.example.model.VisualizerStyle
import com.example.model.normalizeEqBands
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.velvetDataStore: DataStore<Preferences> by preferencesDataStore(name = "velvetwave_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("dsp_master_enabled")
        val SPEED = floatPreferencesKey("dsp_speed")
        val PITCH = floatPreferencesKey("dsp_pitch")
        val PITCH_LINKED = booleanPreferencesKey("dsp_pitch_linked")
        val EQ_ENABLED = booleanPreferencesKey("dsp_eq_enabled")
        val EQ_PREAMP = floatPreferencesKey("dsp_eq_preamp")
        val EQ_BANDS = stringPreferencesKey("dsp_eq_bands")
        val EQ_PRESET = stringPreferencesKey("dsp_eq_preset")
        val ACTIVE_PRESET = stringPreferencesKey("dsp_active_preset")
        val REVERB_ENABLED = booleanPreferencesKey("dsp_reverb_enabled")
        val REVERB_MODE = stringPreferencesKey("dsp_reverb_mode")
        val REVERB_INTENSITY = floatPreferencesKey("dsp_reverb_intensity")
        val BASS_ENABLED = booleanPreferencesKey("dsp_bass_enabled")
        val BASS_INTENSITY = floatPreferencesKey("dsp_bass_intensity")
        val STEREO_WIDENER_ENABLED = booleanPreferencesKey("dsp_stereo_widener_enabled")
        val STEREO_WIDTH = floatPreferencesKey("dsp_stereo_width")
        val CLARITY_ENABLED = booleanPreferencesKey("dsp_clarity_enabled")
        val CLARITY_INTENSITY = floatPreferencesKey("dsp_clarity_intensity")
        val HARDCORE_ENABLED = booleanPreferencesKey("dsp_hardcore_enabled")
        val HARDCORE_INTENSITY = floatPreferencesKey("dsp_hardcore_intensity")
        val HARDCORE_DRIVE = floatPreferencesKey("dsp_hardcore_drive")
        val LOFI_ENABLED = booleanPreferencesKey("dsp_lofi_enabled")
        val LOFI_INTENSITY = floatPreferencesKey("dsp_lofi_intensity")
        val LIMITER_ENABLED = booleanPreferencesKey("dsp_limiter_enabled")

        val DYNAMIC_ACCENT = booleanPreferencesKey("ui_dynamic_accent")
        val ACCENT_THEME = stringPreferencesKey("ui_accent_theme")
        val LIBRARY_LAYOUT = stringPreferencesKey("ui_library_layout")
        val VISUALIZER_STYLE = stringPreferencesKey("vis_style")
        val SHOW_MINI_VIS = booleanPreferencesKey("vis_show_mini_player")
        val VISUALIZER_SENSITIVITY = floatPreferencesKey("vis_sensitivity")
        val VISUALIZER_HEIGHT = floatPreferencesKey("vis_height")
        val VISUALIZER_BACKGROUND = stringPreferencesKey("vis_background")
        val SHOW_ARTWORK = booleanPreferencesKey("ui_show_artwork")
        val SHOW_SONG_INFO = booleanPreferencesKey("ui_show_song_info")
        val SHOW_VIS_CLOCK = booleanPreferencesKey("vis_show_clock")
        val DEFAULT_SLOWED_SPEED = floatPreferencesKey("dsp_default_slowed_speed")
        val AUTO_RESTORE_EFFECTS = booleanPreferencesKey("dsp_auto_restore")
        val KEEP_SCREEN_ON_VIS = booleanPreferencesKey("vis_keep_screen_on")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("playback_gapless")
        val CROSSFADE_DURATION_SEC = intPreferencesKey("playback_crossfade_sec")
        val LYRICS_OFFLINE_BADGE = booleanPreferencesKey("lyrics_offline_badge")
        val LYRICS_DEFAULT_OFFSET = longPreferencesKey("lyrics_default_offset")
        val NOTIFICATION_OVERLAY = booleanPreferencesKey("ui_notification_overlay")
        val DATA_SAVER_MODE = stringPreferencesKey("net_data_saver_mode")
        val SHOW_AUDIO_QUALITY_BADGE = booleanPreferencesKey("ui_show_audio_quality_badge")
        val FAVORITE_URIS = stringSetPreferencesKey("favorite_track_uris")
    }

    private val safeData: Flow<Preferences> = context.velvetDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }

    val effectsState: Flow<AudioEffectsState> = safeData.map { prefs ->
        val autoRestore = prefs[Keys.AUTO_RESTORE_EFFECTS] ?: true
        if (!autoRestore) {
            AudioEffectsState()
        } else {
            val rawBands = prefs[Keys.EQ_BANDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toFloatOrNull()?.coerceIn(-12f, 12f) }
                .orEmpty()
            val bands = normalizeEqBands(rawBands)

            AudioEffectsState(
                masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
                speed = (prefs[Keys.SPEED] ?: 1.00f).coerceIn(0.50f, 1.50f),
                pitch = (prefs[Keys.PITCH] ?: 1.00f).coerceIn(0.50f, 1.50f),
                pitchLinkedToSpeed = prefs[Keys.PITCH_LINKED] ?: false,
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
                eqPreampDb = (prefs[Keys.EQ_PREAMP] ?: 0f).coerceIn(-6f, 6f),
                eqBandsDb = bands,
                eqPreset = prefs[Keys.EQ_PRESET]?.let { name ->
                    EqPreset.entries.firstOrNull { it.name == name }
                } ?: EqPreset.FLAT,
                reverbEnabled = prefs[Keys.REVERB_ENABLED] ?: false,
                reverbMode = prefs[Keys.REVERB_MODE]?.let { name ->
                    ReverbMode.entries.firstOrNull { it.name == name }
                } ?: ReverbMode.STUDIO,
                reverbIntensity = (prefs[Keys.REVERB_INTENSITY] ?: 0.52f).coerceIn(0f, 1f),
                bassBoostEnabled = prefs[Keys.BASS_ENABLED] ?: false,
                bassIntensity = (prefs[Keys.BASS_INTENSITY] ?: 0.62f).coerceIn(0f, 1f),
                stereoWidenerEnabled = prefs[Keys.STEREO_WIDENER_ENABLED] ?: false,
                stereoWidth = (prefs[Keys.STEREO_WIDTH] ?: 1.35f).coerceIn(0f, 2f),
                clarityEnabled = prefs[Keys.CLARITY_ENABLED] ?: false,
                clarityIntensity = (prefs[Keys.CLARITY_INTENSITY] ?: 0.50f).coerceIn(0f, 1f),
                hardcoreEnabled = prefs[Keys.HARDCORE_ENABLED] ?: false,
                hardcoreIntensity = (prefs[Keys.HARDCORE_INTENSITY] ?: 0.70f).coerceIn(0f, 1f),
                hardcoreDrive = (prefs[Keys.HARDCORE_DRIVE] ?: 0.55f).coerceIn(0f, 1f),
                lofiEnabled = prefs[Keys.LOFI_ENABLED] ?: false,
                lofiIntensity = (prefs[Keys.LOFI_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
                limiterEnabled = prefs[Keys.LIMITER_ENABLED] ?: true,
                activePreset = prefs[Keys.ACTIVE_PRESET]?.let { name ->
                    AudioEffectPreset.entries.firstOrNull { it.name == name }
                } ?: AudioEffectPreset.NORMAL
            )
        }
    }

    val userSettings: Flow<UserSettings> = safeData.map { prefs ->
        UserSettings(
            dynamicArtworkAccent = prefs[Keys.DYNAMIC_ACCENT] ?: true,
            accentTheme = prefs[Keys.ACCENT_THEME]?.let { name ->
                AppAccentTheme.entries.firstOrNull { it.name == name }
            } ?: AppAccentTheme.VELVET_VIOLET,
            libraryLayoutMode = prefs[Keys.LIBRARY_LAYOUT]?.let { name ->
                LibraryLayoutMode.entries.firstOrNull { it.name == name }
            } ?: LibraryLayoutMode.COMPACT_LIST,
            visualizerStyle = prefs[Keys.VISUALIZER_STYLE]?.let { name ->
                VisualizerStyle.entries.firstOrNull { it.name == name }
            } ?: VisualizerStyle.SPECTRUM_BARS,
            showMiniVisualizerInPlayer = prefs[Keys.SHOW_MINI_VIS] ?: true,
            visualizerSensitivity = (prefs[Keys.VISUALIZER_SENSITIVITY] ?: 1.20f).coerceIn(0.4f, 2.2f),
            visualizerHeightDp = (prefs[Keys.VISUALIZER_HEIGHT] ?: 68f).coerceIn(40f, 128f),
            visualizerBackground = prefs[Keys.VISUALIZER_BACKGROUND]?.let { name ->
                VisualizerBackground.entries.firstOrNull { it.name == name }
            } ?: VisualizerBackground.AURORA_NEBULA,
            showArtwork = prefs[Keys.SHOW_ARTWORK] ?: true,
            showSongInfo = prefs[Keys.SHOW_SONG_INFO] ?: true,
            showVisualizerClock = prefs[Keys.SHOW_VIS_CLOCK] ?: false,
            defaultSlowedSpeed = (prefs[Keys.DEFAULT_SLOWED_SPEED] ?: 0.85f).coerceIn(0.50f, 1.25f),
            autoRestoreEffects = prefs[Keys.AUTO_RESTORE_EFFECTS] ?: true,
            keepScreenOnVisualizer = prefs[Keys.KEEP_SCREEN_ON_VIS] ?: true,
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            crossfadeDurationSec = (prefs[Keys.CROSSFADE_DURATION_SEC] ?: 0).coerceIn(0, 12),
            showLyricsOfflineBadge = prefs[Keys.LYRICS_OFFLINE_BADGE] ?: true,
            defaultLyricsOffsetMs = prefs[Keys.LYRICS_DEFAULT_OFFSET] ?: 0L,
            notificationOverlayEnabled = prefs[Keys.NOTIFICATION_OVERLAY] ?: true,
            dataSaverMode = prefs[Keys.DATA_SAVER_MODE]?.let { name ->
                DataSaverMode.entries.firstOrNull { it.name == name }
            } ?: DataSaverMode.AUTO,
            showAudioQualityBadge = prefs[Keys.SHOW_AUDIO_QUALITY_BADGE] ?: true
        )
    }

    suspend fun saveEffectsState(state: AudioEffectsState) {
        runCatching {
            context.velvetDataStore.edit { prefs ->
                prefs[Keys.MASTER_ENABLED] = state.masterEnabled
                prefs[Keys.SPEED] = state.speed
                prefs[Keys.PITCH] = state.pitch
                prefs[Keys.PITCH_LINKED] = state.pitchLinkedToSpeed
                prefs[Keys.EQ_ENABLED] = state.eqEnabled
                prefs[Keys.EQ_PREAMP] = state.eqPreampDb
                prefs[Keys.EQ_BANDS] = normalizeEqBands(state.eqBandsDb).joinToString(",")
                prefs[Keys.EQ_PRESET] = state.eqPreset.name
                prefs[Keys.ACTIVE_PRESET] = state.activePreset.name
                prefs[Keys.REVERB_ENABLED] = state.reverbEnabled
                prefs[Keys.REVERB_MODE] = state.reverbMode.name
                prefs[Keys.REVERB_INTENSITY] = state.reverbIntensity
                prefs[Keys.BASS_ENABLED] = state.bassBoostEnabled
                prefs[Keys.BASS_INTENSITY] = state.bassIntensity
                prefs[Keys.STEREO_WIDENER_ENABLED] = state.stereoWidenerEnabled
                prefs[Keys.STEREO_WIDTH] = state.stereoWidth
                prefs[Keys.CLARITY_ENABLED] = state.clarityEnabled
                prefs[Keys.CLARITY_INTENSITY] = state.clarityIntensity
                prefs[Keys.HARDCORE_ENABLED] = state.hardcoreEnabled
                prefs[Keys.HARDCORE_INTENSITY] = state.hardcoreIntensity
                prefs[Keys.HARDCORE_DRIVE] = state.hardcoreDrive
                prefs[Keys.LOFI_ENABLED] = state.lofiEnabled
                prefs[Keys.LOFI_INTENSITY] = state.lofiIntensity
                prefs[Keys.LIMITER_ENABLED] = state.limiterEnabled
            }
        }
    }

    suspend fun saveUserSettings(settings: UserSettings) {
        runCatching {
            context.velvetDataStore.edit { prefs ->
                prefs[Keys.DYNAMIC_ACCENT] = settings.dynamicArtworkAccent
                prefs[Keys.ACCENT_THEME] = settings.accentTheme.name
                prefs[Keys.LIBRARY_LAYOUT] = settings.libraryLayoutMode.name
                prefs[Keys.VISUALIZER_STYLE] = settings.visualizerStyle.name
                prefs[Keys.SHOW_MINI_VIS] = settings.showMiniVisualizerInPlayer
                prefs[Keys.VISUALIZER_SENSITIVITY] = settings.visualizerSensitivity
                prefs[Keys.VISUALIZER_HEIGHT] = settings.visualizerHeightDp
                prefs[Keys.VISUALIZER_BACKGROUND] = settings.visualizerBackground.name
                prefs[Keys.SHOW_ARTWORK] = settings.showArtwork
                prefs[Keys.SHOW_SONG_INFO] = settings.showSongInfo
                prefs[Keys.SHOW_VIS_CLOCK] = settings.showVisualizerClock
                prefs[Keys.DEFAULT_SLOWED_SPEED] = settings.defaultSlowedSpeed
                prefs[Keys.AUTO_RESTORE_EFFECTS] = settings.autoRestoreEffects
                prefs[Keys.KEEP_SCREEN_ON_VIS] = settings.keepScreenOnVisualizer
                prefs[Keys.GAPLESS_PLAYBACK] = settings.gaplessPlayback
                prefs[Keys.CROSSFADE_DURATION_SEC] = settings.crossfadeDurationSec.coerceIn(0, 12)
                prefs[Keys.LYRICS_OFFLINE_BADGE] = settings.showLyricsOfflineBadge
                prefs[Keys.LYRICS_DEFAULT_OFFSET] = settings.defaultLyricsOffsetMs
                prefs[Keys.NOTIFICATION_OVERLAY] = settings.notificationOverlayEnabled
                prefs[Keys.DATA_SAVER_MODE] = settings.dataSaverMode.name
                prefs[Keys.SHOW_AUDIO_QUALITY_BADGE] = settings.showAudioQualityBadge
            }
        }
    }

    val favoriteUris: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.FAVORITE_URIS] ?: emptySet()
    }

    suspend fun toggleFavorite(uriString: String) {
        runCatching {
            context.velvetDataStore.edit { prefs ->
                val current = prefs[Keys.FAVORITE_URIS] ?: emptySet()
                prefs[Keys.FAVORITE_URIS] = if (uriString in current) current - uriString else current + uriString
            }
        }
    }
}

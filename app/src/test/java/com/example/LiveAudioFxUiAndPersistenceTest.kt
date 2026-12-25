package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PlaybackUiState
import com.example.data.local.PreferencesRepository
import com.example.model.AudioEffectsState
import com.example.model.AudioLatencyMode
import com.example.model.AudioTrack
import com.example.model.DetectedKeyInfo
import com.example.model.HarmonyInterval
import com.example.model.HarmonyMode
import com.example.model.HarmonyVoicingPreset
import com.example.model.LiveAudioFxState
import com.example.model.LiveFxTelemetry
import com.example.model.MusicalKey
import com.example.model.MusicalScale
import com.example.model.ProcessingQuality
import com.example.model.UserSettings
import com.example.model.VisualizerFrame
import com.example.model.VocalSeparationQuality
import com.example.ui.player.FullPlayerScreen
import com.example.ui.player.LiveAudioFxScreen
import com.example.ui.theme.VelvetWaveTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveAudioFxUiAndPersistenceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTrack = AudioTrack(
        id = 701L,
        title = "Studio Harmonics",
        artist = "SonicFlow Offline",
        album = "Live Engine",
        albumId = 7L,
        durationMs = 205_000L,
        uriString = "content://media/external/audio/media/701",
        artworkUriString = null,
        dateAddedSec = 1700001000L,
        trackNumber = 1,
        folderPath = "/Music/Studio",
        folderName = "Studio",
        genre = "Electronic"
    )

    @Test
    fun `preferences repository persists and restores complete LiveAudioFxState`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)

        val target = LiveAudioFxState(
            harmonyEnabled = true,
            harmonyMode = HarmonyMode.BOTH,
            selectedIntervals = HarmonyVoicingPreset.GOSPEL.intervals,
            harmonyIntensity = 0.77f,
            harmonyVolume = 1.05f,
            instrumentalHarmonyIntensity = 0.42f,
            instrumentalHarmonyVolume = 0.68f,
            vocalSeparationQuality = VocalSeparationQuality.CLEAN,
            processingQuality = ProcessingQuality.HIGH,
            latencyMode = AudioLatencyMode.LOW,
            outputVolume = 1.15f
        )

        prefs.saveLiveFxState(target)
        val restored = prefs.liveFxState.first()

        assertTrue(restored.harmonyEnabled)
        assertEquals(HarmonyMode.BOTH, restored.harmonyMode)
        assertEquals(
            setOf(HarmonyInterval.THIRD, HarmonyInterval.FIFTH, HarmonyInterval.OCTAVE_UP),
            restored.selectedIntervals
        )
        assertEquals(HarmonyVoicingPreset.GOSPEL, restored.activeVoicingPreset)
        assertEquals(0.77f, restored.harmonyIntensity, 0.01f)
        assertEquals(1.05f, restored.harmonyVolume, 0.01f)
        assertEquals(0.42f, restored.instrumentalHarmonyIntensity, 0.01f)
        assertEquals(0.68f, restored.instrumentalHarmonyVolume, 0.01f)
        assertEquals(VocalSeparationQuality.CLEAN, restored.vocalSeparationQuality)
        assertEquals(ProcessingQuality.HIGH, restored.processingQuality)
        assertEquals(AudioLatencyMode.LOW, restored.latencyMode)
        assertEquals(1.15f, restored.outputVolume, 0.01f)
    }

    @Test
    fun `live audio FX screen supports Harmony and Advanced tabs, voicing presets, and reset`() {
        var state by mutableStateOf(LiveAudioFxState(detectedKey = MusicalKey.G, detectedScale = MusicalScale.MAJOR))
        var telemetryRegistered = false

        composeRule.setContent {
            VelvetWaveTheme {
                LiveAudioFxScreen(
                    playbackState = PlaybackUiState(currentTrack = sampleTrack, isPlaying = true),
                    liveFxState = state,
                    detectedKeyInfo = DetectedKeyInfo(MusicalKey.G, MusicalScale.MAJOR, 0.86f, true),
                    telemetry = LiveFxTelemetry(0.65f, 0.50f, 0.45f),
                    onRegisterTelemetry = { telemetryRegistered = true },
                    onUnregisterTelemetry = {},
                    onClose = {},
                    onTogglePlayPause = {},
                    onHarmonyEnabledChange = { state = state.copy(harmonyEnabled = it) },
                    onHarmonyModeChange = { state = state.copy(harmonyMode = it) },
                    onApplyVoicingPreset = { preset -> state = state.copy(selectedIntervals = preset.intervals) },
                    onHarmonyIntensityChange = { state = state.copy(harmonyIntensity = it) },
                    onHarmonyVolumeChange = { state = state.copy(harmonyVolume = it) },
                    onInstHarmonyIntensityChange = { state = state.copy(instrumentalHarmonyIntensity = it) },
                    onInstHarmonyVolumeChange = { state = state.copy(instrumentalHarmonyVolume = it) },
                    onVocalSepQualityChange = { state = state.copy(vocalSeparationQuality = it) },
                    onProcessingQualityChange = { state = state.copy(processingQuality = it) },
                    onLatencyModeChange = { state = state.copy(latencyMode = it) },
                    onOutputVolumeChange = { state = state.copy(outputVolume = it) },
                    onResetAll = { state = LiveAudioFxState() }
                )
            }
        }

        composeRule.waitForIdle()
        assertTrue(telemetryRegistered)

        // Ensure removed Robot / Manual Key / Interval controls are absent
        composeRule.onNodeWithTag("live_fx_tab_ROBOT").assertDoesNotExist()
        composeRule.onNodeWithTag("key_mode_MANUAL").assertDoesNotExist()
        composeRule.onNodeWithTag("harmony_interval_THIRD").assertDoesNotExist()

        // TAB 1: HARMONY
        composeRule.onNodeWithTag("live_audio_fx_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("live_fx_meter_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("live_fx_detected_key_pill").assertIsDisplayed()
        composeRule.onNodeWithText("G Major").assertIsDisplayed()

        composeRule.onNodeWithTag("live_fx_harmony_switch").performClick()
        assertTrue(state.harmonyEnabled)

        composeRule.onNodeWithTag("harmony_mode_BOTH").performClick()
        assertEquals(HarmonyMode.BOTH, state.harmonyMode)

        composeRule.onNodeWithTag("harmony_voicing_GOSPEL").performScrollTo().performClick()
        assertEquals(HarmonyVoicingPreset.GOSPEL.intervals, state.selectedIntervals)

        // TAB 2: ADVANCED
        composeRule.onNodeWithTag("live_fx_tab_ADVANCED").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vocal_sep_CLEAN").performClick()
        assertEquals(VocalSeparationQuality.CLEAN, state.vocalSeparationQuality)
        composeRule.onNodeWithTag("latency_mode_LOW").performScrollTo().performClick()
        assertEquals(AudioLatencyMode.LOW, state.latencyMode)

        composeRule.onNodeWithTag("live_fx_reset_button").performScrollTo().performClick()
        assertFalse(state.harmonyEnabled)
    }

    @Test
    fun `full player screen exposes live FX button and triggers callback`() {
        var openedLiveFx = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                FullPlayerScreen(
                    playbackState = PlaybackUiState(currentTrack = sampleTrack, isPlaying = true, durationMs = 205_000L),
                    effectsState = AudioEffectsState(),
                    settings = UserSettings(),
                    visualizerFrame = VisualizerFrame.EMPTY,
                    lyrics = null,
                    favoriteUris = emptySet(),
                    onRegisterVisualizer = {},
                    onUnregisterVisualizer = {},
                    onClose = {},
                    onTogglePlayPause = {},
                    onPrevious = {},
                    onNext = {},
                    onSeekTo = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onToggleFavorite = {},
                    onOpenQueue = {},
                    onOpenEffects = {},
                    onOpenFullVisualizer = {},
                    onChangeVisualizerStyle = {},
                    onAdjustLyricsOffset = {},
                    onSaveLyrics = {},
                    liveFxActive = true,
                    onOpenLiveFx = { openedLiveFx = true }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("full_player_live_fx_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150)
        assertTrue(openedLiveFx)
        composeRule.onNodeWithText("Live FX").assertIsDisplayed()
    }
}

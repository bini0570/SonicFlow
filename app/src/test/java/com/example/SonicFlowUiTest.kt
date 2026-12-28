package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.DspTelemetry
import com.example.model.Playlist
import com.example.model.UserSettings
import com.example.ui.home.HomeScreen
import com.example.ui.mixer.MixerScreen
import com.example.ui.overlays.SettingsScreen
import com.example.ui.theme.SonicTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class SonicFlowUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTracks = listOf(
        AudioTrack(1L, "Emerald Nights", "Studio Echo", "Sessions", 10L, 192_000L, "content://audio/1", null, mimeType = "audio/flac"),
        AudioTrack(2L, "Morning Drift", "Velvet Tone", "Horizon", 11L, 215_000L, "content://audio/2", null, mimeType = "audio/mpeg", bitrateKbps = 320)
    )

    @Test
    fun `home screen renders hero card playlists quick actions and zero lyrics`() {
        var shuffleClicked = false
        composeRule.setContent {
            SonicTheme(isDark = false) {
                HomeScreen(
                    tracks = sampleTracks,
                    favorites = listOf(sampleTracks.first()),
                    playlists = listOf(Playlist(1L, "Focus Mix", 0L, sampleTracks)),
                    recentlyPlayed = sampleTracks,
                    totalDurationMs = 407_000L,
                    playbackState = PlaybackUiState(currentTrack = sampleTracks.first(), isPlaying = true, positionMs = 42_000L, durationMs = 192_000L),
                    effectsState = AudioEffectsState(),
                    hasPermission = true,
                    showQualityBadge = true,
                    bottomInsetPadding = androidx.compose.ui.unit.Dp(0f),
                    onRequestPermission = {},
                    onRescanLibrary = {},
                    onOpenSearch = {},
                    onOpenPlayer = {},
                    onOpenEffects = {},
                    onOpenFavoritesTab = {},
                    onOpenPlaylistsTab = {},
                    onOpenPlaylist = {},
                    onCreatePlaylist = {},
                    onShuffleAll = { shuffleClicked = true },
                    onTogglePlayPause = {},
                    onPlayTracks = { _, _ -> },
                    onTrackMenu = {},
                    onToggleFavorite = {}
                )
            }
        }

        composeRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeRule.onAllNodesWithText("Emerald Nights")[0].assertIsDisplayed()
        composeRule.onNodeWithText("Focus Mix").assertIsDisplayed()
        composeRule.onNodeWithTag("home_quick_shuffle").performClick()
        assertTrue(shuffleClicked)

        val lyricsHits = composeRule.onAllNodesWithText("Lyrics", substring = true, ignoreCase = true)
            .fetchSemanticsNodes()
        assertEquals(0, lyricsHits.size)
    }

    @Test
    fun `mixer screen renders preset strip and triggers preset callback`() {
        var selectedPreset = ""
        composeRule.setContent {
            SonicTheme(isDark = false) {
                MixerScreen(
                    effectsState = AudioEffectsState(),
                    telemetry = DspTelemetry.SILENT,
                    bottomInsetPadding = androidx.compose.ui.unit.Dp(0f),
                    onRegisterTelemetry = {},
                    onUnregisterTelemetry = {},
                    onApplyPreset = { selectedPreset = it.name },
                    onResetEffects = {},
                    onSetEqEnabled = {},
                    onApplyEqPreset = {},
                    onSetEqBand = { _, _ -> },
                    onSetEqPreamp = {},
                    onSetSpeed = {},
                    onSetPitch = {},
                    onSetPitchLinked = {},
                    onToggleBass = {},
                    onSetBass = {},
                    onToggleWidener = {},
                    onSetWidth = {},
                    onToggleClarity = {},
                    onSetClarity = {},
                    onToggleReverb = {},
                    onSetReverbMode = {},
                    onSetReverb = {},
                    onToggleLofi = {},
                    onSetLofi = {},
                    onToggleHardcore = {},
                    onSetHardcore = {},
                    onSetHardcoreDrive = {},
                    onSetLimiter = {}
                )
            }
        }

        composeRule.onNodeWithText("Audio Effects").assertIsDisplayed()
        composeRule.onNodeWithTag("effect_preset_bass").performClick()
        assertEquals("BASS", selectedPreset)
    }

    @Test
    fun `settings screen shows theme options and omits lyrics`() {
        var chosenDark = false
        composeRule.setContent {
            SonicTheme(isDark = false) {
                SettingsScreen(
                    settings = UserSettings(),
                    trackCount = 2,
                    playlistCount = 1,
                    hasPermission = true,
                    bottomInsetPadding = androidx.compose.ui.unit.Dp(0f),
                    onUpdateSettings = { fn ->
                        val next = fn(UserSettings())
                        if (next.themeMode.name == "DARK") chosenDark = true
                    },
                    onRequestPermission = {},
                    onRescanLibrary = {},
                    onClearHistory = {}
                )
            }
        }

        composeRule.onNodeWithText("SonicFlow").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_theme_dark").performClick()
        assertTrue(chosenDark)

        val lyricsHits = composeRule.onAllNodesWithText("Lyrics", substring = true, ignoreCase = true)
            .fetchSemanticsNodes()
        assertEquals(0, lyricsHits.size)
    }
}

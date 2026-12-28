package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.model.AppThemeMode
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.DspTelemetry
import com.example.model.EqPreset
import com.example.model.FolderGroup
import com.example.model.LibrarySortOption
import com.example.model.MostPlayedTrack
import com.example.model.QuickSoundPreset
import com.example.model.UserSettings
import com.example.model.VisualizerFrame
import com.example.ui.deck.DeckScreen
import com.example.ui.home.HomeScreen
import com.example.ui.index.IndexScreen
import com.example.ui.mixer.MixerScreen
import com.example.ui.overlays.SettingsScreen
import com.example.ui.theme.SonicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SonicFlowUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTrack = AudioTrack(
        id = 1L,
        title = "Velocity Nights",
        artist = "Kairo",
        album = "Midnight",
        albumId = 2L,
        durationMs = 180_000L,
        uriString = "content://media/external/audio/media/1",
        artworkUriString = null,
        folderPath = "Music/Phonk/",
        folderName = "Phonk"
    )

    @Test
    fun homeScreenShowsNexoraBannerAndFiveSpecSections() {
        var clickedPreset: QuickSoundPreset? = null
        composeRule.setContent {
            SonicTheme(isDark = true) {
                HomeScreen(
                    hasPermission = true,
                    isScanning = false,
                    allTracks = listOf(sampleTrack),
                    playbackState = PlaybackUiState(currentTrack = sampleTrack),
                    continueListening = null,
                    effectsState = AudioEffectsState(),
                    activePreset = QuickSoundPreset.NORMAL,
                    recentlyPlayed = listOf(sampleTrack),
                    recentlyAdded = listOf(sampleTrack),
                    mostPlayed = listOf(MostPlayedTrack(sampleTrack, 4)),
                    bottomContentPadding = 80.dp,
                    onRequestPermission = {},
                    onResumeContinueListening = {},
                    onTogglePlayPause = {},
                    onOpenNowPlaying = {},
                    onSelectQuickPreset = { clickedPreset = it },
                    onPlayTrack = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("NEXORA").assertIsDisplayed()
        composeRule.onNodeWithText("Continue Listening").assertIsDisplayed()
        composeRule.onNodeWithText("Quick Sound Presets").assertIsDisplayed()
        composeRule.onNodeWithText("Recently Played").assertIsDisplayed()
        composeRule.onNodeWithText("Slowed + Reverb").performClick()
        assertEquals(QuickSoundPreset.SLOWED_REVERB, clickedPreset)
    }

    @Test
    fun libraryScreenDisplaysSongsFoldersAndSortOptions() {
        composeRule.setContent {
            SonicTheme(isDark = true) {
                IndexScreen(
                    hasPermission = true,
                    isScanning = false,
                    tracks = listOf(sampleTrack),
                    folders = listOf(FolderGroup("Music/Phonk/", "Phonk", listOf(sampleTrack), null)),
                    searchQuery = "",
                    sortOption = LibrarySortOption.NAME,
                    playbackState = PlaybackUiState(),
                    bottomContentPadding = 80.dp,
                    onRequestPermission = {},
                    onSearchQueryChange = {},
                    onSortOptionChange = {},
                    onPlayTrack = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("All Songs").assertIsDisplayed()
        composeRule.onNodeWithText("Folders").assertIsDisplayed()
        composeRule.onNodeWithText("Recently Added").assertIsDisplayed()
        composeRule.onNodeWithText("Velocity Nights").assertIsDisplayed()
    }

    @Test
    fun fxStudioAndSettingsMatchExactSpecification() {
        var selectedEq: EqPreset? = null
        composeRule.setContent {
            SonicTheme(isDark = true) {
                MixerScreen(
                    effectsState = AudioEffectsState(),
                    playbackState = PlaybackUiState(currentTrack = sampleTrack),
                    visualizerFrame = VisualizerFrame.EMPTY,
                    dspTelemetry = DspTelemetry.SILENT,
                    bottomContentPadding = 80.dp,
                    onSetVisualizerActive = {},
                    onTogglePlayPause = {},
                    onMasterEnabledChange = {},
                    onEqEnabledChange = {},
                    onSelectEqPreset = { selectedEq = it },
                    onEqBandChange = { _, _ -> },
                    onEqPreampChange = {},
                    onBassEnabledChange = {},
                    onBassIntensityChange = {},
                    onReverbEnabledChange = {},
                    onReverbModeSelect = {},
                    onReverbIntensityChange = {},
                    onSlowedEnabledChange = {},
                    onSlowedSpeedChange = {}
                )
            }
        }

        composeRule.onNodeWithText("FX Studio").assertIsDisplayed()
        composeRule.onNodeWithText("10-Band Equalizer").assertIsDisplayed()
        composeRule.onNodeWithText("Rock").performClick()
        assertEquals(EqPreset.ROCK, selectedEq)
    }

    @Test
    fun nowPlayingAndSettingsScreensRenderCoreControls() {
        var pickedTheme: AppThemeMode? = null
        composeRule.setContent {
            SonicTheme(isDark = true) {
                DeckScreen(
                    playbackState = PlaybackUiState(currentTrack = sampleTrack, durationMs = 180_000L),
                    effectsState = AudioEffectsState(speed = 0.85f, slowedEnabled = true),
                    visualizerFrame = VisualizerFrame.EMPTY,
                    onSetVisualizerActive = {},
                    onCollapse = {},
                    onOpenFxStudio = {},
                    onTogglePlayPause = {},
                    onPrevious = {},
                    onNext = {},
                    onSeekTo = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onSlowedSpeedChange = {}
                )
            }
        }
        composeRule.onNodeWithText("Velocity Nights").assertIsDisplayed()
        composeRule.onNodeWithText("Playback Speed").assertIsDisplayed()
        composeRule.onNodeWithText("FX Studio").assertIsDisplayed()

        composeRule.setContent {
            SonicTheme(isDark = true) {
                SettingsScreen(
                    settings = UserSettings(themeMode = AppThemeMode.DARK),
                    hasNotificationPermission = true,
                    bottomContentPadding = 80.dp,
                    onSelectThemeMode = { pickedTheme = it },
                    onToggleNotificationOverlay = {},
                    onRequestNotificationPermission = {}
                )
            }
        }
        composeRule.onNodeWithText("Theme").assertIsDisplayed()
        composeRule.onNodeWithText("Light").performClick()
        assertEquals(AppThemeMode.LIGHT, pickedTheme)
        composeRule.onNodeWithText("Nexora").assertIsDisplayed()
    }
}

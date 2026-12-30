package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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
import com.example.model.StudioUiState
import com.example.model.UserSettings
import com.example.model.VisualizerFrame
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.CenteredNexoraBanner
import com.example.ui.NavTab
import com.example.ui.NexoraBottomNavBar
import com.example.ui.home.HomeScreen
import com.example.ui.index.IndexScreen
import com.example.ui.mixer.MixerScreen
import com.example.ui.overlays.SettingsScreen
import com.example.ui.studio.StudioScreen
import com.example.ui.theme.SonicTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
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
    fun homeScreenShowsNexoraBannerAndDirectEqProfileShortcuts() {
        var clickedPreset: EqPreset? = null
        composeRule.setContent {
            SonicTheme(isDark = true) {
                HomeScreen(
                    hasPermission = true,
                    isScanning = false,
                    allTracks = listOf(sampleTrack),
                    playbackState = PlaybackUiState(currentTrack = sampleTrack),
                    continueListening = null,
                    effectsState = AudioEffectsState(),
                    recentlyPlayed = listOf(sampleTrack),
                    recentlyAdded = listOf(sampleTrack),
                    mostPlayed = listOf(MostPlayedTrack(sampleTrack, 4)),
                    bottomContentPadding = 80.dp,
                    onRequestPermission = {},
                    onResumeContinueListening = {},
                    onTogglePlayPause = {},
                    onOpenNowPlaying = {},
                    onSelectEqPreset = { clickedPreset = it },
                    onPlayTrack = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("NEXORA").assertIsDisplayed()
        composeRule.onNodeWithText("Continue Listening").assertIsDisplayed()
        composeRule.onNodeWithText("Quick Sound Presets").assertIsDisplayed()
        composeRule.onNodeWithText("Recently Played").assertIsDisplayed()
        composeRule.onNodeWithText("Rock").performClick()
        assertEquals(EqPreset.ROCK, clickedPreset)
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
                    onPrevious = {},
                    onNext = {},
                    onStop = {},
                    onSeekTo = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onMasterEnabledChange = {},
                    onEqEnabledChange = {},
                    onSelectEqPreset = { selectedEq = it },
                    onEqBandChange = { _, _ -> },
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
        composeRule.onNodeWithText("Velocity Nights").assertIsDisplayed()
        composeRule.onNodeWithText("Equalizer").assertIsDisplayed()
        composeRule.onNodeWithText("Hip-Hop").performClick()
        assertEquals(EqPreset.HIP_HOP, selectedEq)
    }

    @Test
    fun settingsScreenRendersCoreControls() {
        var pickedTheme: AppThemeMode? = null
        var openedStudio = false
        composeRule.setContent {
            SonicTheme(isDark = true) {
                SettingsScreen(
                    settings = UserSettings(themeMode = AppThemeMode.DARK),
                    hasNotificationPermission = true,
                    bottomContentPadding = 80.dp,
                    onSelectThemeMode = { pickedTheme = it },
                    onToggleNotificationOverlay = {},
                    onRequestNotificationPermission = {},
                    onOpenStudio = { openedStudio = true }
                )
            }
        }
        composeRule.onNodeWithTag("settings_studio_item").assertIsDisplayed().performClick()
        assertEquals(true, openedStudio)
        composeRule.onNodeWithText("Theme").assertIsDisplayed()
        composeRule.onNodeWithText("Light").performClick()
        assertEquals(AppThemeMode.LIGHT, pickedTheme)
        composeRule.onNodeWithText("Nexora").assertIsDisplayed()
    }

    @Test
    fun studioScreenRendersControlsAndFiveEffects() {
        composeRule.setContent {
            SonicTheme(isDark = true) {
                StudioScreen(
                    state = StudioUiState(),
                    onBack = {},
                    onImportAudio = {},
                    onPlay = {},
                    onPause = {},
                    onStop = {},
                    onSeekTo = {},
                    onSpeedChange = {},
                    onReverbChange = {},
                    onBassBoostChange = {},
                    onDeepBassChange = {},
                    onEchoChange = {},
                    onResetEffects = {},
                    onConvertAudio = {},
                    onCancelExport = {},
                    onDownloadAudio = {}
                )
            }
        }

        composeRule.onNodeWithText("Studio").assertIsDisplayed()
        composeRule.onNodeWithText("Import").assertIsDisplayed()
        composeRule.onNodeWithText("No Audio").assertIsDisplayed()
        composeRule.onNodeWithText("Presets").assertDoesNotExist()
        composeRule.onNodeWithText("Speed & Pitch").assertDoesNotExist()
        composeRule.onNode(hasText("Reverb") and hasClickAction().not()).assertIsDisplayed()
        composeRule.onNode(hasText("Bass Boost") and hasClickAction().not()).assertIsDisplayed()
        composeRule.onNode(hasText("Deep Bass") and hasClickAction().not()).assertIsDisplayed()
        composeRule.onNode(hasText("Echo") and hasClickAction().not()).assertIsDisplayed()
        composeRule.onNode(hasText("Speed") and hasClickAction().not()).assertIsDisplayed()
        composeRule.onNodeWithTag("studio_list").performScrollToNode(hasTestTag("studio_convert_button"))
        composeRule.onNodeWithTag("studio_convert_button").assertIsDisplayed()
        composeRule.onNodeWithText("Convert Audio").assertIsDisplayed()
    }

    @Test
    fun studioScreenShowsCancelWhileConvertingAndDownloadWhenReady() {
        var canceled = false
        var downloaded = false
        var studioState by mutableStateOf(
            StudioUiState(
                importedUriString = "content://media/external/audio/media/1",
                songName = "Velocity Nights.mp3",
                durationMs = 180_000L,
                isConverting = true,
                exportProgress = 0.42f
            )
        )

        composeRule.setContent {
            SonicTheme(isDark = true) {
                StudioScreen(
                    state = studioState,
                    onBack = {},
                    onImportAudio = {},
                    onPlay = {},
                    onPause = {},
                    onStop = {},
                    onSeekTo = {},
                    onSpeedChange = {},
                    onReverbChange = {},
                    onBassBoostChange = {},
                    onDeepBassChange = {},
                    onEchoChange = {},
                    onResetEffects = {},
                    onConvertAudio = {},
                    onCancelExport = { canceled = true },
                    onDownloadAudio = { downloaded = true }
                )
            }
        }

        composeRule.onNodeWithTag("studio_list").performScrollToNode(hasTestTag("studio_cancel_export_button"))
        composeRule.onNodeWithText("Converting").assertIsDisplayed()
        composeRule.onNodeWithText("42%").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_cancel_export_button").assertIsDisplayed().performClick()
        assertEquals(true, canceled)

        studioState = studioState.copy(
            isConverting = false,
            exportProgress = 1f,
            convertedFilePath = "/tmp/velocity_ready.m4a",
            convertedSizeBytes = (2.5 * 1024 * 1024).toLong()
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("studio_list").performScrollToNode(hasTestTag("studio_download_button"))
        composeRule.onNodeWithText("Converted M4A ready").assertIsDisplayed()
        composeRule.onNodeWithText("2.5 MB").assertIsDisplayed()
        composeRule.onNodeWithText("Download").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_download_button").performClick()
        assertEquals(true, downloaded)
    }

    @Test
    fun bottomNavBarSwitchesToHomeWithoutCrashing() {
        var selected by mutableStateOf(NavTab.SETTINGS)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            SonicTheme(isDark = true) {
                NexoraBottomNavBar(
                    selectedTab = selected,
                    onSelectTab = { selected = it }
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        repeat(40) {
            composeRule.mainClock.advanceTimeByFrame()
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(NavTab.HOME, selected)
    }

    @Test
    fun bannerReportsCenterOnlyWhileIntroHidesWordmark() {
        var reportsAfterIntro = 0
        var reportsDuringIntro = 0
        composeRule.setContent {
            SonicTheme(isDark = true) {
                CenteredNexoraBanner(
                    hideWordmark = false,
                    onWordmarkCenterChanged = { reportsAfterIntro++ }
                )
                CenteredNexoraBanner(
                    hideWordmark = true,
                    onWordmarkCenterChanged = { reportsDuringIntro++ }
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, reportsAfterIntro)
        assertEquals(1, reportsDuringIntro)
    }
}

package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PlaybackUiState
import com.example.data.local.PreferencesRepository
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioEffectPreset
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.EqPreset
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.LibraryLayoutMode
import com.example.model.LibrarySortOption
import com.example.model.LyricLine
import com.example.model.Playlist
import com.example.model.RepeatModeOption
import com.example.model.ReverbMode
import com.example.model.TrackLyrics
import com.example.model.UserSettings
import com.example.model.VisualizerFrame
import com.example.ui.SearchResults
import com.example.ui.components.QueueBottomSheet
import com.example.ui.home.HomeScreen
import com.example.ui.library.LibraryScreen
import com.example.ui.player.AudioEffectsSheet
import com.example.ui.player.FullPlayerScreen
import com.example.ui.player.LyricsView
import com.example.ui.playlists.PlaylistsScreen
import com.example.ui.search.SearchScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.VelvetWaveTheme
import com.example.ui.visualizer.FullScreenVisualizerScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VelvetWaveUiAndFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTrack1 = AudioTrack(
        id = 101L,
        title = "Midnight Velvet",
        artist = "Luna Echo",
        album = "Obsidian Nights",
        albumId = 10L,
        durationMs = 214_000L,
        uriString = "content://media/external/audio/media/101",
        artworkUriString = null,
        dateAddedSec = 1700000000L,
        trackNumber = 1,
        folderPath = "/Music/Midnight",
        folderName = "Midnight",
        genre = "Electronic"
    )

    private val sampleTrack2 = AudioTrack(
        id = 102L,
        title = "Subwoofer Drift",
        artist = "Bassline Architect",
        album = "Obsidian Nights",
        albumId = 10L,
        durationMs = 188_000L,
        uriString = "content://media/external/audio/media/102",
        artworkUriString = null,
        dateAddedSec = 1700000500L,
        trackNumber = 2,
        folderPath = "/Music/Drift",
        folderName = "Drift",
        genre = "Ambient"
    )

    @Test
    fun `home screen renders empty state and triggers open file callback`() {
        var openFileClicked = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                HomeScreen(
                    hasPermission = true,
                    isScanning = false,
                    playbackState = PlaybackUiState(),
                    allTracks = emptyList(),
                    recentlyPlayed = emptyList(),
                    recentlyAdded = emptyList(),
                    albums = emptyList(),
                    artists = emptyList(),
                    playlists = emptyList(),
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onRequestPermission = {},
                    onRefreshLibrary = {},
                    onOpenAudioFile = { openFileClicked = true },
                    onPlayTracks = { _, _ -> },
                    onTogglePlayPause = {},
                    onOpenFullPlayer = {},
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("home_top_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("home_brand_title").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_no_music_title").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_open_file_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        assertTrue(openFileClicked)
    }

    @Test
    fun `home screen renders populated local music sections and hides empty sections`() {
        var searchOpened = false
        var settingsOpened = false
        composeRule.setContent {
            VelvetWaveTheme {
                HomeScreen(
                    hasPermission = true,
                    isScanning = false,
                    playbackState = PlaybackUiState(currentTrack = sampleTrack1, isPlaying = false),
                    allTracks = listOf(sampleTrack1, sampleTrack2),
                    recentlyPlayed = listOf(sampleTrack1),
                    recentlyAdded = listOf(sampleTrack2),
                    albums = listOf(AlbumGroup(10L, "Obsidian Nights", "Luna Echo", null, listOf(sampleTrack1, sampleTrack2))),
                    artists = listOf(ArtistGroup("Luna Echo", 1, listOf(sampleTrack1), null)),
                    playlists = emptyList(),
                    onOpenSearch = { searchOpened = true },
                    onOpenSettings = { settingsOpened = true },
                    onRequestPermission = {},
                    onRefreshLibrary = {},
                    onOpenAudioFile = {},
                    onPlayTracks = { _, _ -> },
                    onTogglePlayPause = {},
                    onOpenFullPlayer = {},
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_recent_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_button").performClick()
        composeRule.onNodeWithTag("home_settings_button").performClick()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_continue_card"))
        composeRule.onNodeWithTag("home_continue_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasText("Recently Added"))
        composeRule.onNodeWithText("Recently Added").assertIsDisplayed()
        assertTrue(searchOpened)
        assertTrue(settingsOpened)
    }

    @Test
    fun `library screen switches across all 5 subtabs and triggers song click`() {
        var playedIndex = -1
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                LibraryScreen(
                    hasPermission = true,
                    isScanning = false,
                    tracks = listOf(sampleTrack1, sampleTrack2),
                    albums = listOf(AlbumGroup(10L, "Obsidian Nights", "Luna Echo", null, listOf(sampleTrack1, sampleTrack2))),
                    artists = listOf(ArtistGroup("Luna Echo", 1, listOf(sampleTrack1), null)),
                    folders = listOf(FolderGroup("/Music/Midnight", "Midnight", listOf(sampleTrack1), null)),
                    genres = listOf(GenreGroup("Electronic", listOf(sampleTrack1), null)),
                    playlists = emptyList(),
                    favoriteUris = setOf(sampleTrack1.uriString),
                    currentPlayingUri = sampleTrack1.uriString,
                    isPlaying = true,
                    sortOption = LibrarySortOption.TITLE,
                    layoutMode = LibraryLayoutMode.COMPACT_LIST,
                    onRequestPermission = {},
                    onRefreshLibrary = {},
                    onOpenAudioFile = {},
                    onOpenSearch = {},
                    onSortOptionChange = {},
                    onLayoutModeChange = {},
                    onPlayTrackFromList = { _, idx -> playedIndex = idx },
                    onPlayNext = {},
                    onAddToQueue = {},
                    onToggleFavorite = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onCreatePlaylist = {},
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenFolder = {},
                    onOpenGenre = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(150)

        composeRule.onNodeWithTag("song_row_0").assertIsDisplayed()
        composeRule.onNodeWithTag("song_row_1").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(150)
        assertEquals(1, playedIndex)

        composeRule.onNodeWithTag("library_subtab_ALBUMS").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("Obsidian Nights").assertIsDisplayed()

        composeRule.onNodeWithTag("library_subtab_ARTISTS").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("Luna Echo").assertIsDisplayed()

        composeRule.onNodeWithTag("library_subtab_FOLDERS").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("Midnight").assertIsDisplayed()

        composeRule.onNodeWithTag("library_subtab_GENRES").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("Electronic").assertIsDisplayed()
    }

    @Test
    fun `playlists screen displays playlists and opens playlist`() {
        var openedId = -1L
        composeRule.setContent {
            VelvetWaveTheme {
                PlaylistsScreen(
                    playlists = listOf(
                        Playlist(id = 7L, name = "Night Drive", createdAt = 1700000000L, tracks = listOf(sampleTrack1))
                    ),
                    allTracks = listOf(sampleTrack1, sampleTrack2),
                    onOpenPlaylist = { openedId = it.id },
                    onCreatePlaylist = {},
                    onRenamePlaylist = { _, _ -> },
                    onDeletePlaylist = {},
                    onPlayPlaylist = {},
                    onShufflePlaylist = {},
                    onAddTrackToPlaylist = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_playlist_button").assertIsDisplayed()
        composeRule.onNodeWithText("Night Drive").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_card_7").performClick()
        assertEquals(7L, openedId)
    }

    @Test
    fun `full player screen renders controls and triggers effects and lyrics tabs`() {
        var playPauseClicked = false
        var effectsOpened = false
        var favoriteUri: String? = null

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                FullPlayerScreen(
                    playbackState = PlaybackUiState(
                        currentTrack = sampleTrack1,
                        queue = listOf(sampleTrack1, sampleTrack2),
                        currentQueueIndex = 0,
                        isPlaying = true,
                        positionMs = 45_000L,
                        durationMs = 214_000L,
                        shuffleEnabled = false,
                        repeatMode = RepeatModeOption.OFF
                    ),
                    effectsState = AudioEffectsState(masterEnabled = true, activePreset = AudioEffectPreset.SLOW),
                    settings = UserSettings(),
                    visualizerFrame = VisualizerFrame.EMPTY,
                    lyrics = null,
                    favoriteUris = emptySet(),
                    onRegisterVisualizer = {},
                    onUnregisterVisualizer = {},
                    onClose = {},
                    onTogglePlayPause = { playPauseClicked = true },
                    onPrevious = {},
                    onNext = {},
                    onSeekTo = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onToggleFavorite = { favoriteUri = it },
                    onOpenQueue = {},
                    onOpenEffects = { effectsOpened = true },
                    onOpenFullVisualizer = {},
                    onChangeVisualizerStyle = {},
                    onAdjustLyricsOffset = {},
                    onSaveLyrics = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(150)

        composeRule.onNodeWithTag("full_player_song_title").assertIsDisplayed()
        composeRule.onNodeWithTag("full_player_play_pause_button").performClick()
        composeRule.onNodeWithTag("full_player_effects_button").performClick()
        composeRule.onNodeWithTag("full_player_favorite_button").performClick()
        composeRule.onNodeWithTag("full_player_lyrics_tab").performClick()
        composeRule.mainClock.advanceTimeBy(250)

        assertTrue(playPauseClicked)
        assertTrue(effectsOpened)
        assertEquals(sampleTrack1.uriString, favoriteUri)
        composeRule.onNodeWithTag("lyrics_view_root").assertIsDisplayed()
    }

    @Test
    fun `lyrics view shows synced lines offline badge and triggers tap to seek`() {
        var seekMs = -1L
        var offsetDelta = 0L
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                LyricsView(
                    lyrics = TrackLyrics(
                        trackUri = sampleTrack1.uriString,
                        rawText = "[00:05.00]First line\n[00:12.00]Second line",
                        lines = listOf(
                            LyricLine(5_000L, "First line"),
                            LyricLine(12_000L, "Second line")
                        ),
                        isSynced = true,
                        offsetMs = 0L,
                        isSavedOffline = true
                    ),
                    positionMs = 6_000L,
                    showOfflineBadge = true,
                    accentColor = Color(0xFFA78BFA),
                    onSeekTo = { seekMs = it },
                    onAdjustOffset = { offsetDelta = it },
                    onSaveLyrics = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("lyrics_offline_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("lyric_line_1").performClick()
        composeRule.onNodeWithTag("lyrics_offset_plus").performClick()
        assertEquals(12_000L, seekMs)
        assertEquals(250L, offsetDelta)
    }

    @Test
    fun `audio effects sheet renders presets eq reverb and triggers preset selection`() {
        var selectedPreset: AudioEffectPreset? = null
        var selectedReverb: ReverbMode? = null
        composeRule.setContent {
            VelvetWaveTheme {
                AudioEffectsSheet(
                    effectsState = AudioEffectsState(
                        masterEnabled = true,
                        eqEnabled = true,
                        reverbEnabled = true,
                        reverbMode = ReverbMode.STUDIO
                    ),
                    onDismiss = {},
                    onApplyPreset = { selectedPreset = it },
                    onSpeedChanged = {},
                    onPitchChanged = {},
                    onTogglePitchLink = {},
                    onResetSpeedPitch = {},
                    onToggleEq = {},
                    onApplyEqPreset = {},
                    onSetEqBand = { _, _ -> },
                    onSetEqPreamp = {},
                    onToggleReverb = {},
                    onSetReverbMode = { selectedReverb = it },
                    onSetReverbIntensity = {},
                    onToggleBassBoost = {},
                    onSetBassIntensity = {},
                    onToggleLofi = {},
                    onSetLofiIntensity = {},
                    onToggleHardcore = {},
                    onSetHardcoreIntensity = {},
                    onToggleLimiter = {},
                    onResetAll = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("preset_NIGHTCORE").performClick()
        composeRule.onNodeWithTag("reverb_mode_AMBIENT").performScrollTo().performClick()
        assertEquals(AudioEffectPreset.NIGHTCORE, selectedPreset)
        assertEquals(ReverbMode.AMBIENT, selectedReverb)
    }

    @Test
    fun `search screen displays local results across categories`() {
        composeRule.setContent {
            VelvetWaveTheme {
                SearchScreen(
                    query = "Mid",
                    results = SearchResults(
                        query = "Mid",
                        songs = listOf(sampleTrack1),
                        artists = listOf(ArtistGroup("Midnight Duo", 1, listOf(sampleTrack1), null)),
                        albums = listOf(AlbumGroup(10L, "Midnight Album", "Luna Echo", null, listOf(sampleTrack1))),
                        playlists = emptyList(),
                        folders = listOf(FolderGroup("/Music/Midnight", "Midnight", listOf(sampleTrack1), null))
                    ),
                    favoriteUris = emptySet(),
                    currentPlayingUri = null,
                    isPlaying = false,
                    onQueryChange = {},
                    onClose = {},
                    onPlaySongs = { _, _ -> },
                    onPlayNext = {},
                    onAddToQueue = {},
                    onAddToPlaylist = {},
                    onToggleFavorite = {},
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {},
                    onOpenFolder = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_query_field").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight Velvet").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight Duo").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight Album").assertIsDisplayed()
    }

    @Test
    fun `settings screen renders only theme, notification overlay, and about sections`() {
        var overlayEnabled = true
        var permissionRequested = false
        composeRule.setContent {
            VelvetWaveTheme {
                SettingsScreen(
                    settings = UserSettings(notificationOverlayEnabled = overlayEnabled),
                    onUpdateSettings = { transform ->
                        val updated = transform(UserSettings(notificationOverlayEnabled = overlayEnabled))
                        overlayEnabled = updated.notificationOverlayEnabled
                    },
                    onEnsureNotificationPermission = { permissionRequested = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_section_theme").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_section_notification_overlay").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_section_about").performScrollTo().assertIsDisplayed()

        // Ensure removed sections do not exist
        composeRule.onNodeWithText("PLAYBACK").assertDoesNotExist()
        composeRule.onNodeWithText("AUDIO").assertDoesNotExist()
        composeRule.onNodeWithText("LYRICS").assertDoesNotExist()
        composeRule.onNodeWithText("STORAGE").assertDoesNotExist()

        composeRule.onNodeWithTag("settings_notification_overlay_switch").performClick()
        assertFalse(overlayEnabled)
        assertFalse(permissionRequested)
    }

    @Test
    fun `fullscreen visualizer and queue sheet render and exit cleanly`() {
        var exited = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                FullScreenVisualizerScreen(
                    playbackState = PlaybackUiState(currentTrack = sampleTrack1, isPlaying = true),
                    effectsState = AudioEffectsState(masterEnabled = true, speed = 0.85f, pitch = 0.85f),
                    settings = UserSettings(),
                    visualizerFrame = VisualizerFrame.EMPTY,
                    onRegisterVisualizer = {},
                    onUnregisterVisualizer = {},
                    onTogglePlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onChangeStyle = {},
                    onCycleBackground = {},
                    onOpenSettings = {},
                    onExit = { exited = true }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("fullscreen_visualizer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("exit_fullscreen_visualizer_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        assertTrue(exited)
    }

    @Test
    fun `queue bottom sheet displays currently playing and up next items`() {
        var shuffled = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VelvetWaveTheme {
                QueueBottomSheet(
                    queue = listOf(sampleTrack1, sampleTrack2),
                    currentIndex = 0,
                    isPlaying = true,
                    onDismiss = {},
                    onPlayAt = {},
                    onRemoveAt = {},
                    onMoveItem = { _, _ -> },
                    onShuffleQueue = { shuffled = true },
                    onClearQueue = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.onNodeWithText("CURRENTLY PLAYING").assertIsDisplayed()
        composeRule.onNodeWithText("UP NEXT").assertIsDisplayed()
        composeRule.onNodeWithTag("queue_item_0").assertIsDisplayed()
        composeRule.onNodeWithTag("queue_shuffle_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        assertTrue(shuffled)
    }

    @Test
    fun `preferences repository persists favorites and SonicFlow effects state`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)

        val uri = sampleTrack1.uriString
        prefs.toggleFavorite(uri)
        assertTrue(uri in prefs.favoriteUris.first())

        prefs.toggleFavorite(uri)
        assertFalse(uri in prefs.favoriteUris.first())

        val targetEffects = AudioEffectsState(
            masterEnabled = true,
            speed = 0.78f,
            pitch = 0.82f,
            eqEnabled = true,
            eqPreset = EqPreset.CLUB,
            eqBandsDb = EqPreset.CLUB.bandsDb,
            eqPreampDb = -1.0f,
            reverbEnabled = true,
            reverbMode = ReverbMode.HALL,
            reverbIntensity = 0.65f,
            lofiEnabled = true,
            lofiIntensity = 0.80f,
            activePreset = AudioEffectPreset.SLOW
        )
        prefs.saveEffectsState(targetEffects)
        val loaded = prefs.effectsState.first()
        assertTrue(loaded.eqEnabled)
        assertEquals(EqPreset.CLUB, loaded.eqPreset)
        assertEquals(ReverbMode.HALL, loaded.reverbMode)
        assertEquals(0.78f, loaded.speed, 0.01f)
        assertEquals(0.82f, loaded.pitch, 0.01f)
        assertEquals(0.80f, loaded.lofiIntensity, 0.01f)

        prefs.saveUserSettings(UserSettings(notificationOverlayEnabled = false))
        assertFalse(prefs.userSettings.first().notificationOverlayEnabled)
        prefs.saveUserSettings(UserSettings(notificationOverlayEnabled = true))
        assertTrue(prefs.userSettings.first().notificationOverlayEnabled)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivitySmokeTest {

    @get:Rule(order = 0)
    val robolectricSetupRule = object : org.junit.rules.ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app).setBindServiceCallsOnServiceConnectedDirectly(false)
            Shadows.shadowOf(app).declareActionUnbindable(androidx.media3.session.MediaSessionService.SERVICE_INTERFACE)
        }
    }

    @get:Rule(order = 1)
    val activityRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `main activity launches and switches across all 3 navigation tabs without crashing`() {
        activityRule.mainClock.autoAdvance = false
        activityRule.mainClock.advanceTimeBy(200)
        activityRule.onNodeWithTag("tab_home").assertIsDisplayed()
        activityRule.onNodeWithTag("tab_library").assertIsDisplayed()
        activityRule.onNodeWithTag("tab_playlists").assertDoesNotExist()
        activityRule.onNodeWithTag("tab_settings").assertIsDisplayed()

        activityRule.onNodeWithTag("tab_library").performClick()
        activityRule.mainClock.advanceTimeBy(300)

        activityRule.onNodeWithTag("tab_settings").performClick()
        activityRule.mainClock.advanceTimeBy(300)

        activityRule.onNodeWithTag("tab_home").performClick()
        activityRule.mainClock.advanceTimeBy(300)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaybackServiceTest {

    @Test
    fun `playback service initializes media session and player with local audio config`() {
        val controller = org.robolectric.Robolectric.buildService(com.example.audio.PlaybackService::class.java)
        val service = controller.create().get()
        try {
            val binder = service.onBind(
                android.content.Intent(androidx.media3.session.MediaSessionService.SERVICE_INTERFACE)
            )
            org.junit.Assert.assertNotNull(binder)
            assertEquals(1, service.sessions.size)

            val session = service.sessions.first()
            val player = session.player
            val localFileItem = androidx.media3.common.MediaItem.Builder()
                .setMediaId("file:///sdcard/Music/demo.mp3")
                .setUri("file:///sdcard/Music/demo.mp3")
                .build()
            val contentItem = androidx.media3.common.MediaItem.Builder()
                .setMediaId("content://media/external/audio/media/42")
                .setUri("content://media/external/audio/media/42")
                .build()
            player.setMediaItems(listOf(localFileItem, contentItem))
            assertEquals(2, player.mediaItemCount)
            assertEquals("file:///sdcard/Music/demo.mp3", player.getMediaItemAt(0).mediaId)
            assertEquals("content://media/external/audio/media/42", player.getMediaItemAt(1).mediaId)
        } finally {
            controller.destroy()
        }
    }
}

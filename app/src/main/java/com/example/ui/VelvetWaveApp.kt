package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppAccentTheme
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.VisualizerBackground
import com.example.ui.components.ArtworkImage
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.pressScale
import com.example.ui.components.rememberArtworkPalette
import com.example.ui.home.HomeScreen
import com.example.ui.library.AddTrackToPlaylistDialog
import com.example.ui.library.AlbumDetailPage
import com.example.ui.library.ArtistDetailPage
import com.example.ui.library.CreateOrRenamePlaylistDialog
import com.example.ui.library.FolderOrGenreDetailPage
import com.example.ui.library.LibraryScreen
import com.example.ui.library.PickSongsForPlaylistDialog
import com.example.ui.library.PlaylistDetailPage
import com.example.ui.player.AudioEffectsSheet
import com.example.ui.player.FullPlayerScreen
import com.example.ui.player.LiveAudioFxScreen
import com.example.ui.search.SearchScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonSecondary
import com.example.ui.theme.CyberPrimary
import com.example.ui.theme.CyberSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VelvetPrimary
import com.example.ui.theme.VelvetSecondary
import com.example.ui.theme.VelvetWaveTheme
import com.example.ui.visualizer.FullScreenVisualizerScreen

private enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    LIBRARY(R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "tab_library"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
}

private sealed interface DetailOverlay {
    data class Album(val id: Long, val name: String) : DetailOverlay
    data class Artist(val name: String) : DetailOverlay
    data class Folder(val path: String, val name: String) : DetailOverlay
    data class Genre(val name: String) : DetailOverlay
    data class PlaylistDetail(val playlistId: Long) : DetailOverlay
}

@Composable
fun VelvetWaveApp(
    viewModel: MusicPlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val libraryTracks by viewModel.libraryTracks.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val favoriteUris by viewModel.favoriteUris.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val effectsState by viewModel.effectsState.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val visualizerFrame by viewModel.visualizerFrame.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val lyricsUiState by viewModel.lyricsUiState.collectAsStateWithLifecycle()
    val liveFxState by viewModel.liveFxState.collectAsStateWithLifecycle()
    val detectedKeyInfo by viewModel.detectedKeyInfo.collectAsStateWithLifecycle()
    val liveFxTelemetry by viewModel.liveFxTelemetry.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var detailOverlay by remember { mutableStateOf<DetailOverlay?>(null) }
    var showSearchScreen by rememberSaveable { mutableStateOf(false) }
    var showFullPlayer by rememberSaveable { mutableStateOf(false) }
    var showLiveAudioFx by rememberSaveable { mutableStateOf(false) }
    var showEffectsSheet by rememberSaveable { mutableStateOf(false) }
    var showQueueSheet by rememberSaveable { mutableStateOf(false) }
    var showFullScreenVisualizer by rememberSaveable { mutableStateOf(false) }

    var addToPlaylistTarget by remember { mutableStateOf<AudioTrack?>(null) }
    var pickSongsPlaylistTarget by remember { mutableStateOf<Playlist?>(null) }
    var renamePlaylistTarget by remember { mutableStateOf<Playlist?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val openAudioFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importAudioFile(uri)
            showFullPlayer = true
        }
    }

    // Check permission on launch & request if needed
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(granted)
        if (!granted) {
            audioPermissionLauncher.launch(audioPermission)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Automatically re-check permission & load music when returning from permission dialog or Settings
    DisposableEffect(lifecycleOwner, audioPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
                    PackageManager.PERMISSION_GRANTED
                viewModel.onPermissionResult(granted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val baseFallback = when (settings.accentTheme) {
        AppAccentTheme.VELVET_VIOLET -> VelvetPrimary to VelvetSecondary
        AppAccentTheme.CYBER_CYAN -> CyberPrimary to CyberSecondary
        AppAccentTheme.CRIMSON_BASS -> CrimsonPrimary to CrimsonSecondary
        AppAccentTheme.EMERALD_PULSE -> EmeraldPrimary to EmeraldSecondary
    }
    val dynamicPalette = rememberArtworkPalette(
        artworkUri = if (settings.dynamicArtworkAccent) playbackState.currentTrack?.artworkUriString else null,
        fallbackPrimary = baseFallback.first,
        fallbackSecondary = baseFallback.second
    )

    VelvetWaveTheme(
        accentTheme = settings.accentTheme,
        dynamicPrimary = if (settings.dynamicArtworkAccent) dynamicPalette.primaryGlow else null,
        dynamicSecondary = if (settings.dynamicArtworkAccent) dynamicPalette.secondaryGlow else null
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Base Scaffold with 4 Bottom Tabs + Floating Mini Player
            Scaffold(
                containerColor = BgMain,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val activeTrack = playbackState.currentTrack
                        AnimatedVisibility(
                            visible = activeTrack != null && !showFullPlayer && !showFullScreenVisualizer && !showLiveAudioFx,
                            enter = slideInVertically { it / 2 } + fadeIn(tween(240)),
                            exit = slideOutVertically { it / 2 } + fadeOut(tween(180))
                        ) {
                            if (activeTrack != null) {
                                MiniPlayerBar(
                                    track = activeTrack,
                                    positionMs = playbackState.positionMs,
                                    durationMs = playbackState.durationMs,
                                    isPlaying = playbackState.isPlaying,
                                    onClick = { showFullPlayer = true },
                                    onTogglePlayPause = viewModel::togglePlayPause
                                )
                            }
                        }

                        SonicFlowBottomNavigationBar(
                            currentTab = currentTab,
                            onSelectTab = { tab ->
                                detailOverlay = null
                                showSearchScreen = false
                                currentTab = tab
                            }
                        )
                    }
                }
            ) { innerPadding ->
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        val slideOffset = { fullWidth: Int ->
                            if (forward) fullWidth / 16 else -fullWidth / 16
                        }
                        (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(210, easing = FastOutSlowInEasing), slideOffset))
                            .togetherWith(
                                fadeOut(tween(150)) +
                                    slideOutHorizontally(tween(150)) { fullWidth ->
                                        if (forward) -fullWidth / 20 else fullWidth / 20
                                    }
                            )
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    label = "tab_transition"
                ) { tab ->
                    when (tab) {
                        MainTab.HOME -> {
                            HomeScreen(
                                hasPermission = hasAudioPermission,
                                isScanning = isScanning,
                                playbackState = playbackState,
                                allTracks = libraryTracks,
                                recentlyPlayed = recentlyPlayed,
                                recentlyAdded = recentlyAdded,
                                albums = albums,
                                artists = artists,
                                playlists = playlists,
                                onOpenSearch = { showSearchScreen = true },
                                onOpenSettings = { currentTab = MainTab.SETTINGS },
                                onRequestPermission = { audioPermissionLauncher.launch(audioPermission) },
                                onRefreshLibrary = viewModel::refreshLibrary,
                                onOpenAudioFile = { openAudioFileLauncher.launch(arrayOf("audio/*")) },
                                onPlayTracks = viewModel::playTrackInList,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onOpenFullPlayer = { showFullPlayer = true },
                                onOpenAlbum = { alb -> detailOverlay = DetailOverlay.Album(alb.id, alb.name) },
                                onOpenArtist = { art -> detailOverlay = DetailOverlay.Artist(art.name) },
                                onOpenPlaylist = { pl -> detailOverlay = DetailOverlay.PlaylistDetail(pl.id) }
                            )
                        }

                        MainTab.LIBRARY -> {
                            LibraryScreen(
                                hasPermission = hasAudioPermission,
                                isScanning = isScanning,
                                tracks = libraryTracks,
                                albums = albums,
                                artists = artists,
                                folders = folders,
                                genres = genres,
                                playlists = playlists,
                                favoriteUris = favoriteUris,
                                currentPlayingUri = playbackState.currentTrack?.uriString,
                                isPlaying = playbackState.isPlaying,
                                sortOption = sortOption,
                                layoutMode = settings.libraryLayoutMode,
                                onRequestPermission = { audioPermissionLauncher.launch(audioPermission) },
                                onRefreshLibrary = viewModel::refreshLibrary,
                                onOpenAudioFile = { openAudioFileLauncher.launch(arrayOf("audio/*")) },
                                onOpenSearch = { showSearchScreen = true },
                                onSortOptionChange = viewModel::updateSortOption,
                                onLayoutModeChange = viewModel::setLibraryLayoutMode,
                                onPlayTrackFromList = viewModel::playTrackInList,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onOpenAlbum = { alb -> detailOverlay = DetailOverlay.Album(alb.id, alb.name) },
                                onOpenArtist = { art -> detailOverlay = DetailOverlay.Artist(art.name) },
                                onOpenFolder = { fld -> detailOverlay = DetailOverlay.Folder(fld.path, fld.name) },
                                onOpenGenre = { g -> detailOverlay = DetailOverlay.Genre(g.name) }
                            )
                        }

                        MainTab.SETTINGS -> {
                            SettingsScreen(
                                settings = settings,
                                onUpdateSettings = viewModel::updateSettings,
                                onEnsureNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 2. Detail Pages Overlay (Album / Artist / Folder / Genre / Playlist)
            AnimatedVisibility(
                visible = detailOverlay != null,
                enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(200)),
                exit = slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(180))
            ) {
                when (val overlay = detailOverlay) {
                    is DetailOverlay.Album -> {
                        val album = albums.firstOrNull { it.id == overlay.id && it.name == overlay.name }
                            ?: albums.firstOrNull { it.name == overlay.name }
                        if (album != null) {
                            AlbumDetailPage(
                                album = album,
                                favoriteUris = favoriteUris,
                                currentPlayingUri = playbackState.currentTrack?.uriString,
                                isPlaying = playbackState.isPlaying,
                                onBack = { detailOverlay = null },
                                onPlayTrack = viewModel::playTrackInList,
                                onShuffle = viewModel::shuffleTracks,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddToPlaylist = { addToPlaylistTarget = it },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenArtistByName = { name -> detailOverlay = DetailOverlay.Artist(name) }
                            )
                        } else {
                            LaunchedEffect(overlay) { detailOverlay = null }
                        }
                    }

                    is DetailOverlay.Artist -> {
                        val artist = artists.firstOrNull { it.name == overlay.name }
                        if (artist != null) {
                            val artistAlbums = albums.filter { alb ->
                                alb.artist.equals(artist.name, ignoreCase = true) ||
                                    alb.tracks.any { it.artist.equals(artist.name, ignoreCase = true) }
                            }
                            ArtistDetailPage(
                                artist = artist,
                                artistAlbums = artistAlbums,
                                favoriteUris = favoriteUris,
                                currentPlayingUri = playbackState.currentTrack?.uriString,
                                isPlaying = playbackState.isPlaying,
                                onBack = { detailOverlay = null },
                                onPlayTrack = viewModel::playTrackInList,
                                onShuffle = viewModel::shuffleTracks,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddToPlaylist = { addToPlaylistTarget = it },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenAlbum = { alb -> detailOverlay = DetailOverlay.Album(alb.id, alb.name) }
                            )
                        } else {
                            LaunchedEffect(overlay) { detailOverlay = null }
                        }
                    }

                    is DetailOverlay.Folder -> {
                        val folder = folders.firstOrNull { it.path == overlay.path }
                        if (folder != null) {
                            FolderOrGenreDetailPage(
                                title = folder.name,
                                isFolder = true,
                                tracks = folder.tracks,
                                favoriteUris = favoriteUris,
                                currentPlayingUri = playbackState.currentTrack?.uriString,
                                isPlaying = playbackState.isPlaying,
                                onBack = { detailOverlay = null },
                                onPlayTrack = viewModel::playTrackInList,
                                onShuffle = viewModel::shuffleTracks,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddToPlaylist = { addToPlaylistTarget = it },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        } else {
                            LaunchedEffect(overlay) { detailOverlay = null }
                        }
                    }

                    is DetailOverlay.Genre -> {
                        val genre = genres.firstOrNull { it.name == overlay.name }
                        if (genre != null) {
                            FolderOrGenreDetailPage(
                                title = genre.name,
                                isFolder = false,
                                tracks = genre.tracks,
                                favoriteUris = favoriteUris,
                                currentPlayingUri = playbackState.currentTrack?.uriString,
                                isPlaying = playbackState.isPlaying,
                                onBack = { detailOverlay = null },
                                onPlayTrack = viewModel::playTrackInList,
                                onShuffle = viewModel::shuffleTracks,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddToPlaylist = { addToPlaylistTarget = it },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        } else {
                            LaunchedEffect(overlay) { detailOverlay = null }
                        }
                    }

                    is DetailOverlay.PlaylistDetail -> {
                        val playlist = playlists.firstOrNull { it.id == overlay.playlistId }
                        if (playlist != null) {
                            PlaylistDetailPage(
                                playlist = playlist,
                                currentPlayingUri = playbackState.currentTrack?.uriString,
                                onBack = { detailOverlay = null },
                                onPlay = {
                                    if (playlist.tracks.isNotEmpty()) viewModel.playTrackInList(playlist.tracks, 0)
                                },
                                onShuffle = {
                                    if (playlist.tracks.isNotEmpty()) viewModel.shuffleTracks(playlist.tracks)
                                },
                                onPlayAt = { idx -> viewModel.playTrackInList(playlist.tracks, idx) },
                                onAddSongs = { pickSongsPlaylistTarget = playlist },
                                onRename = { renamePlaylistTarget = playlist },
                                onDelete = {
                                    viewModel.deletePlaylist(playlist.id)
                                    detailOverlay = null
                                },
                                onRemoveAt = { idx -> viewModel.removeTrackFromPlaylist(playlist.id, idx) },
                                onMoveTrack = { from, to -> viewModel.moveTrackInPlaylist(playlist.id, from, to) }
                            )
                        } else {
                            LaunchedEffect(overlay) { detailOverlay = null }
                        }
                    }

                    null -> Unit
                }
            }

            // 3. Instant Local Search Overlay
            AnimatedVisibility(
                visible = showSearchScreen,
                enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(180)) { it / 12 } + fadeOut(tween(160))
            ) {
                SearchScreen(
                    query = searchQuery,
                    results = searchResults,
                    favoriteUris = favoriteUris,
                    currentPlayingUri = playbackState.currentTrack?.uriString,
                    isPlaying = playbackState.isPlaying,
                    onQueryChange = viewModel::updateSearchQuery,
                    onClose = { showSearchScreen = false },
                    onPlaySongs = viewModel::playTrackInList,
                    onPlayNext = viewModel::playNext,
                    onAddToQueue = viewModel::addToQueue,
                    onAddToPlaylist = { addToPlaylistTarget = it },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenAlbum = { alb ->
                        showSearchScreen = false
                        detailOverlay = DetailOverlay.Album(alb.id, alb.name)
                    },
                    onOpenArtist = { art ->
                        showSearchScreen = false
                        detailOverlay = DetailOverlay.Artist(art.name)
                    },
                    onOpenPlaylist = { pl ->
                        showSearchScreen = false
                        detailOverlay = DetailOverlay.PlaylistDetail(pl.id)
                    },
                    onOpenFolder = { fld ->
                        showSearchScreen = false
                        detailOverlay = DetailOverlay.Folder(fld.path, fld.name)
                    }
                )
            }

            // 4. Signature Full Player Overlay (Player + Immersive Lyrics)
            AnimatedVisibility(
                visible = showFullPlayer && !showFullScreenVisualizer,
                enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(240)),
                exit = slideOutVertically(tween(250, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200))
            ) {
                val trackUri = playbackState.currentTrack?.uriString.orEmpty()
                FullPlayerScreen(
                    playbackState = playbackState,
                    effectsState = effectsState,
                    settings = settings,
                    visualizerFrame = visualizerFrame,
                    lyrics = currentLyrics,
                    favoriteUris = favoriteUris,
                    onRegisterVisualizer = viewModel::registerVisualizerObserver,
                    onUnregisterVisualizer = viewModel::unregisterVisualizerObserver,
                    onClose = { showFullPlayer = false },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onPrevious = viewModel::previousTrack,
                    onNext = viewModel::nextTrack,
                    onSeekTo = viewModel::seekTo,
                    onToggleShuffle = viewModel::toggleShuffleMode,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenQueue = { showQueueSheet = true },
                    onOpenEffects = { showEffectsSheet = true },
                    onOpenFullVisualizer = { showFullScreenVisualizer = true },
                    onChangeVisualizerStyle = viewModel::setVisualizerStyle,
                    onAdjustLyricsOffset = viewModel::adjustLyricsOffset,
                    onSaveLyrics = { raw ->
                        if (trackUri.isNotEmpty()) viewModel.saveLyrics(trackUri, raw)
                    },
                    lyricsUiState = lyricsUiState,
                    onRetryOnlineLyrics = { viewModel.retryOnlineLyrics(force = true) },
                    liveFxActive = liveFxState.isAnyFxActive,
                    onOpenLiveFx = { showLiveAudioFx = true }
                )
            }

            // 4b. LIVE AUDIO FX Overlay (Auto-Key Pitch-Tracked Harmony)
            AnimatedVisibility(
                visible = showLiveAudioFx && !showFullScreenVisualizer,
                enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(180))
            ) {
                LiveAudioFxScreen(
                    playbackState = playbackState,
                    liveFxState = liveFxState,
                    detectedKeyInfo = detectedKeyInfo,
                    telemetry = liveFxTelemetry,
                    onRegisterTelemetry = viewModel::registerLiveFxUiObserver,
                    onUnregisterTelemetry = viewModel::unregisterLiveFxUiObserver,
                    onClose = { showLiveAudioFx = false },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onHarmonyEnabledChange = viewModel::setHarmonyEnabled,
                    onHarmonyModeChange = viewModel::setHarmonyMode,
                    onApplyVoicingPreset = viewModel::applyHarmonyVoicingPreset,
                    onHarmonyIntensityChange = viewModel::setHarmonyIntensity,
                    onHarmonyVolumeChange = viewModel::setHarmonyVolume,
                    onInstHarmonyIntensityChange = viewModel::setInstrumentalHarmonyIntensity,
                    onInstHarmonyVolumeChange = viewModel::setInstrumentalHarmonyVolume,
                    onVocalSepQualityChange = viewModel::setVocalSeparationQuality,
                    onProcessingQualityChange = viewModel::setProcessingQuality,
                    onLatencyModeChange = viewModel::setAudioLatencyMode,
                    onOutputVolumeChange = viewModel::setLiveFxOutputVolume,
                    onResetAll = viewModel::resetLiveFx
                )
            }

            // 5. Full-Screen Real-Time Visualizer
            if (showFullScreenVisualizer) {
                FullScreenVisualizerScreen(
                    playbackState = playbackState,
                    effectsState = effectsState,
                    settings = settings,
                    visualizerFrame = visualizerFrame,
                    onRegisterVisualizer = viewModel::registerVisualizerObserver,
                    onUnregisterVisualizer = viewModel::unregisterVisualizerObserver,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onNext = viewModel::nextTrack,
                    onPrevious = viewModel::previousTrack,
                    onChangeStyle = viewModel::setVisualizerStyle,
                    onCycleBackground = {
                        val allBg = VisualizerBackground.entries
                        val nextIdx = (allBg.indexOf(settings.visualizerBackground) + 1) % allBg.size
                        viewModel.setVisualizerBackground(allBg[nextIdx])
                    },
                    onOpenSettings = {
                        showFullScreenVisualizer = false
                        showFullPlayer = false
                        currentTab = MainTab.SETTINGS
                    },
                    onExit = { showFullScreenVisualizer = false }
                )
            }

            // 6. Modal Sheets & Dialogs
            if (showEffectsSheet) {
                AudioEffectsSheet(
                    effectsState = effectsState,
                    onDismiss = { showEffectsSheet = false },
                    onApplyPreset = viewModel::applyEffectPreset,
                    onSpeedChanged = viewModel::setSpeed,
                    onPitchChanged = viewModel::setPitch,
                    onTogglePitchLink = viewModel::togglePitchLinked,
                    onResetSpeedPitch = viewModel::resetSpeedAndPitch,
                    onToggleEq = viewModel::toggleEq,
                    onApplyEqPreset = viewModel::applyEqPreset,
                    onSetEqBand = viewModel::setEqBand,
                    onSetEqPreamp = viewModel::setEqPreamp,
                    onToggleReverb = viewModel::toggleReverb,
                    onSetReverbMode = viewModel::setReverbMode,
                    onSetReverbIntensity = viewModel::setReverbIntensity,
                    onToggleBassBoost = viewModel::toggleBassBoost,
                    onSetBassIntensity = viewModel::setBassIntensity,
                    onToggleLofi = viewModel::toggleLofi,
                    onSetLofiIntensity = viewModel::setLofiIntensity,
                    onToggleHardcore = viewModel::toggleHardcore,
                    onSetHardcoreIntensity = viewModel::setHardcoreIntensity,
                    onToggleLimiter = viewModel::toggleLimiter,
                    onResetAll = viewModel::resetAllEffects,
                    liveFxActive = liveFxState.isAnyFxActive,
                    onOpenLiveFx = {
                        showEffectsSheet = false
                        showLiveAudioFx = true
                    }
                )
            }

            if (showQueueSheet) {
                QueueBottomSheet(
                    queue = playbackState.queue,
                    currentIndex = playbackState.currentQueueIndex,
                    isPlaying = playbackState.isPlaying,
                    onDismiss = { showQueueSheet = false },
                    onPlayAt = viewModel::playQueueItem,
                    onRemoveAt = viewModel::removeFromQueue,
                    onMoveItem = viewModel::moveQueueItem,
                    onShuffleQueue = viewModel::shuffleQueue,
                    onClearQueue = viewModel::clearQueue
                )
            }

            addToPlaylistTarget?.let { track ->
                AddTrackToPlaylistDialog(
                    track = track,
                    playlists = playlists,
                    onDismiss = { addToPlaylistTarget = null },
                    onSelectPlaylist = { pid -> viewModel.addTrackToPlaylist(pid, track) },
                    onCreateNewPlaylist = { name -> viewModel.createPlaylist(name) }
                )
            }

            pickSongsPlaylistTarget?.let { playlist ->
                PickSongsForPlaylistDialog(
                    playlistName = playlist.name,
                    allTracks = libraryTracks,
                    onDismiss = { pickSongsPlaylistTarget = null },
                    onAddSelected = { selected ->
                        selected.forEach { t -> viewModel.addTrackToPlaylist(playlist.id, t) }
                    }
                )
            }

            renamePlaylistTarget?.let { playlist ->
                CreateOrRenamePlaylistDialog(
                    title = "Rename Playlist",
                    initialName = playlist.name,
                    confirmLabel = "Save",
                    onDismiss = { renamePlaylistTarget = null },
                    onConfirm = { newName -> viewModel.renamePlaylist(playlist.id, newName) }
                )
            }
        }
    }
}

@Composable
private fun SonicFlowBottomNavigationBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        color = BgSecondary.copy(alpha = 0.96f),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = SubtleBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val interactionSource = remember { MutableInteractionSource() }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.07f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "nav_scale"
                    )
                    val pillWidth by animateDpAsState(
                        targetValue = if (selected) 52.dp else 34.dp,
                        animationSpec = tween(200),
                        label = "nav_pill"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) primary else TextMuted,
                        animationSpec = tween(180),
                        label = "nav_tint"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .pressScale(interactionSource, 0.95f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onSelectTab(tab) }
                            .padding(vertical = 4.dp)
                            .testTag(tab.tag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(28.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) primary.copy(alpha = 0.16f) else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = tint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .scale(iconScale)
                            )
                        }
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) TextPrimary else TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    track: AudioTrack,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    var swipeDelta by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { swipeDelta = 0f },
                    onVerticalDrag = { _, dragAmount -> swipeDelta += dragAmount },
                    onDragEnd = {
                        if (swipeDelta < -48f) onClick()
                        swipeDelta = 0f
                    }
                )
            }
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(22.dp),
            color = com.example.ui.theme.BgCard.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, SubtleBorder),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interactionSource, 0.985f)
                .testTag("mini_player_bar")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        artworkUri = track.artworkUriString,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mini_player_play_pause")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
                // Subtle hairline playback progress along bottom edge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(TextPrimary.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(Brush.horizontalGradient(listOf(primary, secondary)))
                    )
                }
            }
        }
    }
}

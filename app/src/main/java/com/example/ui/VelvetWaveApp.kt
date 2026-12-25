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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.VisualizerBackground
import com.example.ui.components.ArtworkImage
import com.example.ui.components.PlayingEqualizerIndicator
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
import com.example.ui.search.SearchScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgMain
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleBorderStrong
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VelvetWaveTheme
import com.example.ui.theme.accentTripleFor
import com.example.ui.visualizer.FullScreenVisualizerScreen
import kotlin.math.roundToInt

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
    val dspTelemetry by viewModel.dspTelemetry.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val visualizerFrame by viewModel.visualizerFrame.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val lyricsUiState by viewModel.lyricsUiState.collectAsStateWithLifecycle()
    val networkQuality by viewModel.networkQuality.collectAsStateWithLifecycle()
    val lyricsCacheCount by viewModel.lyricsCacheCount.collectAsStateWithLifecycle()
    val lyricsCacheBytes by viewModel.lyricsCacheBytes.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var detailOverlay by remember { mutableStateOf<DetailOverlay?>(null) }
    var showSearchScreen by rememberSaveable { mutableStateOf(false) }
    var showFullPlayer by rememberSaveable { mutableStateOf(false) }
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

    val baseAccent = accentTripleFor(settings.accentTheme)
    val dynamicPalette = rememberArtworkPalette(
        artworkUri = if (settings.dynamicArtworkAccent) playbackState.currentTrack?.artworkUriString else null,
        fallbackPrimary = baseAccent.first,
        fallbackSecondary = baseAccent.second
    )

    VelvetWaveTheme(
        accentTheme = settings.accentTheme,
        dynamicPrimary = if (settings.dynamicArtworkAccent) dynamicPalette.primaryGlow else null,
        dynamicSecondary = if (settings.dynamicArtworkAccent) dynamicPalette.secondaryGlow else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgMain)
        ) {
            // 1. Base Content with Floating Mini-Player + Floating Glass Navigation Pill
            Scaffold(
                containerColor = BgMain,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            val forward = targetState.ordinal > initialState.ordinal
                            val slideOffset = { fullWidth: Int ->
                                if (forward) fullWidth / 12 else -fullWidth / 12
                            }
                            (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                scaleIn(
                                    initialScale = 0.965f,
                                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                                ) +
                                slideInHorizontally(tween(280, easing = FastOutSlowInEasing), slideOffset))
                                .togetherWith(
                                    fadeOut(tween(170)) +
                                        scaleOut(targetScale = 0.98f, animationSpec = tween(170)) +
                                        slideOutHorizontally(tween(200)) { fullWidth ->
                                            if (forward) -fullWidth / 18 else fullWidth / 18
                                        }
                                )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding()),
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
                                    onOpenPlaylist = { pl -> detailOverlay = DetailOverlay.PlaylistDetail(pl.id) },
                                    onOpenEffects = { showEffectsSheet = true },
                                    onOpenVisualizer = { showFullScreenVisualizer = true }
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
                                    onOpenGenre = { g -> detailOverlay = DetailOverlay.Genre(g.name) },
                                    showQualityBadge = settings.showAudioQualityBadge,
                                    onOpenPlaylist = { pl -> detailOverlay = DetailOverlay.PlaylistDetail(pl.id) },
                                    onRenamePlaylist = viewModel::renamePlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onPlayPlaylist = { pl ->
                                        if (pl.tracks.isNotEmpty()) viewModel.playTrackInList(pl.tracks, 0)
                                    },
                                    onShufflePlaylist = { pl ->
                                        if (pl.tracks.isNotEmpty()) viewModel.shuffleTracks(pl.tracks)
                                    }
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
                                    },
                                    networkQuality = networkQuality,
                                    lyricsCacheCount = lyricsCacheCount,
                                    lyricsCacheBytes = lyricsCacheBytes,
                                    onClearLyricsCache = viewModel::clearLyricsCache,
                                    onRefreshLibrary = viewModel::refreshLibrary
                                )
                            }
                        }
                    }

                    // Bottom Gradient Scrim behind Floating Dock so content glides cleanly underneath
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(152.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        BgMain.copy(alpha = 0.72f),
                                        BgMain.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )

                    // Floating Mini-Player + Floating Glass Navigation Pill
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val activeTrack = playbackState.currentTrack
                        AnimatedVisibility(
                            visible = activeTrack != null && !showFullPlayer && !showFullScreenVisualizer,
                            enter = slideInVertically(
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                            ) { it } + fadeIn(tween(240)) + scaleIn(initialScale = 0.94f),
                            exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(170)) + scaleOut(targetScale = 0.95f)
                        ) {
                            if (activeTrack != null) {
                                FloatingGlassMiniPlayer(
                                    track = activeTrack,
                                    positionMs = playbackState.positionMs,
                                    durationMs = playbackState.durationMs,
                                    isPlaying = playbackState.isPlaying,
                                    glowPrimary = dynamicPalette.primaryGlow,
                                    glowSecondary = dynamicPalette.secondaryGlow,
                                    onClick = { showFullPlayer = true },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onNext = viewModel::nextTrack,
                                    onPrevious = viewModel::previousTrack
                                )
                            }
                        }

                        FloatingGlassNavigationBar(
                            currentTab = currentTab,
                            onSelectTab = { tab ->
                                detailOverlay = null
                                showSearchScreen = false
                                currentTab = tab
                            }
                        )
                    }
                }
            }

            // 2. Detail Pages Overlay (Album / Artist / Folder / Genre / Playlist)
            AnimatedVisibility(
                visible = detailOverlay != null,
                enter = slideInHorizontally(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                ) { it / 3 } + fadeIn(tween(220)) + scaleIn(initialScale = 0.97f),
                exit = slideOutHorizontally(tween(210, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(180))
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
                enter = slideInVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) { it / 10 } + fadeIn(tween(210)) + scaleIn(initialScale = 0.96f),
                exit = slideOutVertically(tween(180)) { it / 10 } + fadeOut(tween(160))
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

            // 4. Signature Full Player Overlay (Cinema Stage + Kinetic Lyrics + Inline Wave)
            AnimatedVisibility(
                visible = showFullPlayer && !showFullScreenVisualizer,
                enter = slideInVertically(
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                ) { it } + scaleIn(initialScale = 0.92f, animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                    fadeIn(tween(240)),
                exit = slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { it } +
                    scaleOut(targetScale = 0.94f, animationSpec = tween(220)) +
                    fadeOut(tween(200))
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
                    onRetryOnlineLyrics = { viewModel.retryOnlineLyrics(force = true) }
                )
            }

            // 5. Full-Screen Real-Time 60fps Visualizer
            AnimatedVisibility(
                visible = showFullScreenVisualizer,
                enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.95f)
            ) {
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

            // 6. Sound Studio Modal Sheet (10-Band EQ + Stereo Widener + Clarity + Reverb + VU Telemetry)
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
                    dspTelemetry = dspTelemetry,
                    onRegisterTelemetry = viewModel::registerDspTelemetryObserver,
                    onUnregisterTelemetry = viewModel::unregisterDspTelemetryObserver,
                    onToggleStereoWidener = viewModel::toggleStereoWidener,
                    onSetStereoWidth = viewModel::setStereoWidth,
                    onToggleClarity = viewModel::toggleClarity,
                    onSetClarityIntensity = viewModel::setClarityIntensity,
                    onSetHardcoreDrive = viewModel::setHardcoreDrive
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
private fun FloatingGlassNavigationBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = BgGlass.copy(alpha = 0.88f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(30.dp),
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = primary.copy(alpha = 0.25f)
            )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabCount = MainTab.entries.size
            val slotWidth = maxWidth / tabCount
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * currentTab.ordinal,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "nav_indicator_x"
            )

            // Morphing glowing pill indicator sliding behind active tab
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                primary.copy(alpha = 0.24f),
                                secondary.copy(alpha = 0.16f)
                            )
                        )
                    )
                    .drawBehind {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    primary.copy(alpha = 0.75f),
                                    secondary.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.2f, 1.5f),
                            end = Offset(size.width * 0.8f, 1.5f),
                            strokeWidth = 2.5f
                        )
                    }
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val interactionSource = remember { MutableInteractionSource() }
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                        label = "tab_icon_scale"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) TextPrimary else TextMuted,
                        animationSpec = tween(220),
                        label = "tab_tint"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .pressScale(interactionSource, pressedScale = 0.92f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            }
                            .testTag(tab.tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = if (selected) primary else contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassMiniPlayer(
    track: AudioTrack,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    glowPrimary: Color,
    glowSecondary: Color,
    onClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val safeDuration = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(220, easing = LinearEasing),
        label = "mini_progress"
    )

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val offsetX by animateFloatAsState(
        targetValue = dragX.coerceIn(-120f, 120f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "mini_drag_x"
    )

    // Gentle vinyl rotation when playing
    val infinite = rememberInfiniteTransition(label = "mini_vinyl")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_art_spin"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xD8131622),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    glowPrimary.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.14f),
                    glowSecondary.copy(alpha = 0.32f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = glowPrimary.copy(alpha = 0.35f),
                spotColor = glowSecondary.copy(alpha = 0.35f)
            )
            .pressScale(interactionSource, pressedScale = 0.975f)
            .pointerInput(track.uriString) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, delta -> dragX += delta },
                    onDragEnd = {
                        when {
                            dragX < -95f -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNext()
                            }
                            dragX > 95f -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPrevious()
                            }
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, delta -> dragY += delta },
                    onDragEnd = {
                        if (dragY < -55f) onClick()
                        dragY = 0f
                    },
                    onDragCancel = { dragY = 0f }
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("mini_player_bar")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            glowPrimary.copy(alpha = 0.22f),
                            Color.Transparent,
                            glowSecondary.copy(alpha = 0.14f)
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 9.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        artworkUri = track.artworkUriString,
                        shape = CircleShape,
                        targetSizePx = 128,
                        showInnerRim = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (isPlaying) rotationZ = spin
                            }
                    )
                    // Subtle vinyl spindle dot
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(BgMain)
                            .drawBehind {
                                drawCircle(color = glowPrimary.copy(alpha = 0.85f), radius = 2.2f)
                            }
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPlaying) {
                            PlayingEqualizerIndicator(
                                isPlaying = true,
                                color = glowPrimary,
                                secondaryColor = glowSecondary,
                                barCount = 3,
                                modifier = Modifier.size(width = 14.dp, height = 12.dp)
                            )
                        }
                    }
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePlayPause()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    glowPrimary.copy(alpha = 0.90f),
                                    glowSecondary.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .testTag("mini_player_play_pause")
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = 0.65f)) + fadeIn(tween(120)))
                                .togetherWith(scaleOut(tween(100)) + fadeOut(tween(100)))
                        },
                        label = "mini_pp_icon"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = Color(0xFF060609),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNext()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = TextPrimary.copy(alpha = 0.90f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Glowing live progress hairline at the bottom of the mini-player card
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(SubtleBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(glowPrimary, glowSecondary, Color.White.copy(alpha = 0.9f))
                            )
                        )
                )
            }
        }
    }
}

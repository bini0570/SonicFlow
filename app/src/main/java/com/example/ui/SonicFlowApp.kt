package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppThemeMode
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.VisualizerBackground
import com.example.ui.deck.DeckScreen
import com.example.ui.home.HomeScreen
import com.example.ui.index.IndexScreen
import com.example.ui.index.LibraryDetail
import com.example.ui.index.LibraryFilterTab
import com.example.ui.mixer.MixerScreen
import com.example.ui.overlays.PickPlaylistDialog
import com.example.ui.overlays.PickTracksDialog
import com.example.ui.overlays.PlaylistNameDialog
import com.example.ui.overlays.QueueOverlay
import com.example.ui.overlays.SearchOverlay
import com.example.ui.overlays.SettingsScreen
import com.example.ui.overlays.TrackOptionsDialog
import com.example.ui.overlays.VisualizerOverlay
import com.example.ui.theme.BodyFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.SonicColors
import com.example.ui.theme.SonicTheme

enum class SonicTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    PLAYER("Player", Icons.Rounded.PlayCircle),
    EFFECTS("Effects", Icons.Rounded.Tune),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun SonicFlowApp(
    onUpdateSystemBars: (Boolean) -> Unit = {},
    vm: SonicViewModel = viewModel()
) {
    val context = LocalContext.current
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favoriteUris by vm.favoriteUris.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val recentlyPlayed by vm.recentlyPlayed.collectAsStateWithLifecycle()
    val totalDurationMs by vm.totalDurationMs.collectAsStateWithLifecycle()
    val playbackState by vm.playbackState.collectAsStateWithLifecycle()
    val playbackError by vm.playbackError.collectAsStateWithLifecycle()
    val effectsState by vm.effectsState.collectAsStateWithLifecycle()
    val dspTelemetry by vm.dspTelemetry.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val visFrame by vm.visualizerFrame.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val sortOption by vm.sortOption.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val hasPermission by vm.hasPermission.collectAsStateWithLifecycle()

    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemDark
    }

    LaunchedEffect(isDark) {
        onUpdateSystemBars(isDark)
    }

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.onPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        vm.onPermissionResult(granted)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(playbackError) {
        val msg = playbackError
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.dismissPlaybackError()
        }
    }

    var currentTab by remember { mutableStateOf(SonicTab.HOME) }
    var libraryTab by remember { mutableStateOf(LibraryFilterTab.SONGS) }
    var libraryDetail by remember { mutableStateOf<LibraryDetail?>(null) }

    var showSearch by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showVisualizer by remember { mutableStateOf(false) }

    var menuTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var pickPlaylistForTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var addingTracksToPlaylist by remember { mutableStateOf<Playlist?>(null) }

    val dynamicAccent = rememberDynamicAccent(
        artworkUri = playbackState.currentTrack?.artworkUriString,
        enabled = settings.dynamicArtworkAccent
    )

    SonicTheme(
        isDark = isDark,
        accentTheme = settings.accentTheme,
        overrideAccent = dynamicAccent
    ) {
        val palette = SonicColors
        val hasMiniPlayer = playbackState.currentTrack != null && currentTab != SonicTab.PLAYER
        val bottomContentInset = if (hasMiniPlayer) 74.dp else 8.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
        ) {
            Scaffold(
                containerColor = palette.bg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (hasMiniPlayer) 76.dp else 8.dp)
                    )
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bg)
                            .navigationBarsPadding()
                    ) {
                        if (hasMiniPlayer) {
                            val active = playbackState.currentTrack!!
                            MiniPlayerBar(
                                track = active,
                                isPlaying = playbackState.isPlaying,
                                positionMs = playbackState.positionMs,
                                durationMs = playbackState.durationMs,
                                onOpenPlayer = { currentTab = SonicTab.PLAYER },
                                onTogglePlayPause = { vm.togglePlayPause() },
                                onNext = { vm.next() },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        SonicBottomNavBar(
                            currentTab = currentTab,
                            onSelectTab = { tab ->
                                if (tab == SonicTab.LIBRARY && currentTab == SonicTab.LIBRARY) {
                                    libraryDetail = null
                                }
                                currentTab = tab
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    Crossfade(
                        targetState = currentTab,
                        animationSpec = tween(180),
                        label = "tabCrossfade"
                    ) { tab ->
                        when (tab) {
                            SonicTab.HOME -> HomeScreen(
                                tracks = tracks,
                                favorites = favorites,
                                playlists = playlists,
                                recentlyPlayed = recentlyPlayed,
                                totalDurationMs = totalDurationMs,
                                playbackState = playbackState,
                                effectsState = effectsState,
                                hasPermission = hasPermission,
                                showQualityBadge = settings.showAudioQualityBadge,
                                bottomInsetPadding = 12.dp,
                                onRequestPermission = { permissionLauncher.launch(audioPermission) },
                                onRescanLibrary = { vm.refreshLibrary(silent = false) },
                                onOpenSearch = { showSearch = true },
                                onOpenPlayer = { currentTab = SonicTab.PLAYER },
                                onOpenEffects = { currentTab = SonicTab.EFFECTS },
                                onOpenFavoritesTab = {
                                    libraryTab = LibraryFilterTab.FAVORITES
                                    libraryDetail = null
                                    currentTab = SonicTab.LIBRARY
                                },
                                onOpenPlaylistsTab = {
                                    libraryTab = LibraryFilterTab.PLAYLISTS
                                    libraryDetail = null
                                    currentTab = SonicTab.LIBRARY
                                },
                                onOpenPlaylist = { pl ->
                                    libraryTab = LibraryFilterTab.PLAYLISTS
                                    libraryDetail = LibraryDetail.PlaylistDetail(pl.id)
                                    currentTab = SonicTab.LIBRARY
                                },
                                onCreatePlaylist = { showCreatePlaylist = true },
                                onShuffleAll = { if (tracks.isNotEmpty()) vm.shuffleList(tracks) },
                                onTogglePlayPause = { vm.togglePlayPause() },
                                onPlayTracks = { list, idx -> vm.playList(list, idx) },
                                onTrackMenu = { menuTrack = it },
                                onToggleFavorite = { vm.toggleFavorite(it) }
                            )

                            SonicTab.LIBRARY -> IndexScreen(
                                selectedTab = libraryTab,
                                onSelectTab = { libraryTab = it },
                                activeDetail = libraryDetail,
                                onOpenDetail = { libraryDetail = it },
                                tracks = tracks,
                                favorites = favorites,
                                albums = albums,
                                artists = artists,
                                playlists = playlists,
                                folders = folders,
                                genres = genres,
                                playbackState = playbackState,
                                sortOption = sortOption,
                                layoutMode = settings.libraryLayoutMode,
                                isScanning = isScanning,
                                hasPermission = hasPermission,
                                showQualityBadge = settings.showAudioQualityBadge,
                                bottomInsetPadding = 12.dp,
                                onRequestPermission = { permissionLauncher.launch(audioPermission) },
                                onRefresh = { vm.refreshLibrary(silent = false) },
                                onOpenSearch = { showSearch = true },
                                onSortChange = { vm.setSortOption(it) },
                                onLayoutChange = { vm.setLayoutMode(it) },
                                onPlayTracks = { list, idx -> vm.playList(list, idx) },
                                onShuffleTracks = { list -> vm.shuffleList(list) },
                                onTrackMenu = { menuTrack = it },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onCreatePlaylist = { showCreatePlaylist = true },
                                onRenamePlaylist = { renamingPlaylist = it },
                                onDeletePlaylist = { vm.deletePlaylist(it.id) },
                                onAddSongsToPlaylist = { addingTracksToPlaylist = it },
                                onRemoveFromPlaylist = { id, idx -> vm.removeFromPlaylist(id, idx) },
                                onMoveInPlaylist = { id, from, to -> vm.moveInPlaylist(id, from, to) }
                            )

                            SonicTab.PLAYER -> DeckScreen(
                                playbackState = playbackState,
                                effectsState = effectsState,
                                visualizerFrame = visFrame,
                                isFavorite = playbackState.currentTrack?.uriString in favoriteUris,
                                showMiniVisualizer = settings.showMiniVisualizerInPlayer,
                                showQualityBadge = settings.showAudioQualityBadge,
                                bottomInsetPadding = 12.dp,
                                onRegisterVisualizer = { vm.registerVisualizer() },
                                onUnregisterVisualizer = { vm.unregisterVisualizer() },
                                onBack = { currentTab = SonicTab.HOME },
                                onOpenLibrary = { currentTab = SonicTab.LIBRARY },
                                onOpenQueue = { showQueue = true },
                                onOpenEffects = { currentTab = SonicTab.EFFECTS },
                                onOpenVisualizer = { showVisualizer = true },
                                onToggleFavorite = { vm.toggleFavorite(it) },
                                onTogglePlayPause = { vm.togglePlayPause() },
                                onSeek = { vm.seekTo(it) },
                                onNext = { vm.next() },
                                onPrevious = { vm.previous() },
                                onToggleShuffle = { vm.toggleShuffle() },
                                onCycleRepeat = { vm.cycleRepeat() }
                            )

                            SonicTab.EFFECTS -> MixerScreen(
                                effectsState = effectsState,
                                telemetry = dspTelemetry,
                                bottomInsetPadding = 12.dp,
                                onRegisterTelemetry = { vm.registerTelemetry() },
                                onUnregisterTelemetry = { vm.unregisterTelemetry() },
                                onApplyPreset = { vm.applyEffectPreset(it) },
                                onResetEffects = { vm.resetEffects() },
                                onSetEqEnabled = { vm.setEqEnabled(it) },
                                onApplyEqPreset = { vm.applyEqPreset(it) },
                                onSetEqBand = { i, db -> vm.setEqBand(i, db) },
                                onSetEqPreamp = { vm.setEqPreamp(it) },
                                onSetSpeed = { vm.setSpeed(it) },
                                onSetPitch = { vm.setPitch(it) },
                                onSetPitchLinked = { vm.setPitchLinked(it) },
                                onToggleBass = { vm.toggleBass() },
                                onSetBass = { vm.setBass(it) },
                                onToggleWidener = { vm.toggleWidener() },
                                onSetWidth = { vm.setWidth(it) },
                                onToggleClarity = { vm.toggleClarity() },
                                onSetClarity = { vm.setClarity(it) },
                                onToggleReverb = { vm.toggleReverb() },
                                onSetReverbMode = { vm.setReverbMode(it) },
                                onSetReverb = { vm.setReverb(it) },
                                onToggleLofi = { vm.toggleLofi() },
                                onSetLofi = { vm.setLofi(it) },
                                onToggleHardcore = { vm.toggleHardcore() },
                                onSetHardcore = { vm.setHardcore(it) },
                                onSetHardcoreDrive = { vm.setHardcoreDrive(it) },
                                onSetLimiter = { vm.setLimiter(it) }
                            )

                            SonicTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                trackCount = tracks.size,
                                playlistCount = playlists.size,
                                hasPermission = hasPermission,
                                bottomInsetPadding = bottomContentInset.coerceAtMost(16.dp),
                                onUpdateSettings = { vm.updateSettings(it) },
                                onRequestPermission = { permissionLauncher.launch(audioPermission) },
                                onRescanLibrary = { vm.refreshLibrary(silent = false) },
                                onClearHistory = { vm.clearHistory() }
                            )
                        }
                    }
                }
            }

            // Fullscreen Overlays
            if (showSearch) {
                SearchOverlay(
                    query = searchQuery,
                    results = searchResults,
                    showQualityBadge = settings.showAudioQualityBadge,
                    onQueryChange = { vm.setSearchQuery(it) },
                    onPlaySong = { list, idx -> vm.playList(list, idx) },
                    onTrackMenu = { menuTrack = it },
                    onClose = { showSearch = false }
                )
            }

            if (showQueue) {
                QueueOverlay(
                    queue = playbackState.queue,
                    currentIndex = playbackState.currentQueueIndex,
                    isPlaying = playbackState.isPlaying,
                    showQualityBadge = settings.showAudioQualityBadge,
                    onPlayAt = { vm.playQueueAt(it) },
                    onRemoveAt = { vm.removeQueueAt(it) },
                    onMove = { from, to -> vm.moveQueue(from, to) },
                    onShuffle = { vm.shuffleQueue() },
                    onClear = { vm.clearQueue() },
                    onClose = { showQueue = false }
                )
            }

            if (showVisualizer) {
                VisualizerOverlay(
                    track = playbackState.currentTrack,
                    isPlaying = playbackState.isPlaying,
                    frame = visFrame,
                    style = settings.visualizerStyle,
                    background = settings.visualizerBackground,
                    showClock = settings.showVisualizerClock,
                    showArtwork = settings.showArtwork,
                    showSongInfo = settings.showSongInfo,
                    keepScreenOn = settings.keepScreenOnVisualizer,
                    onRegisterVisualizer = { vm.registerVisualizer() },
                    onUnregisterVisualizer = { vm.unregisterVisualizer() },
                    onTogglePlayPause = { vm.togglePlayPause() },
                    onNext = { vm.next() },
                    onPrevious = { vm.previous() },
                    onStyleChange = { vm.setVisualizerStyle(it) },
                    onCycleBackground = {
                        val all = VisualizerBackground.entries
                        val next = all[(all.indexOf(settings.visualizerBackground) + 1) % all.size]
                        vm.setVisualizerBackground(next)
                    },
                    onExit = { showVisualizer = false }
                )
            }

            // Dialogs
            menuTrack?.let { t ->
                TrackOptionsDialog(
                    track = t,
                    isFavorite = t.uriString in favoriteUris,
                    onDismiss = { menuTrack = null },
                    onPlayNow = { vm.playList(listOf(t), 0) },
                    onPlayNext = { vm.playNext(t) },
                    onAddToQueue = { vm.addToQueue(t) },
                    onToggleFavorite = { vm.toggleFavorite(t.uriString) },
                    onAddToPlaylist = { pickPlaylistForTrack = t }
                )
            }

            pickPlaylistForTrack?.let { t ->
                PickPlaylistDialog(
                    playlists = playlists,
                    onDismiss = { pickPlaylistForTrack = null },
                    onPick = { pl ->
                        vm.addToPlaylist(pl.id, t)
                        pickPlaylistForTrack = null
                    },
                    onCreateNew = {
                        pickPlaylistForTrack = null
                        showCreatePlaylist = true
                    }
                )
            }

            if (showCreatePlaylist) {
                PlaylistNameDialog(
                    title = "Create Playlist",
                    confirmLabel = "Create",
                    onDismiss = { showCreatePlaylist = false },
                    onConfirm = { name ->
                        vm.createPlaylist(name)
                        showCreatePlaylist = false
                    }
                )
            }

            renamingPlaylist?.let { pl ->
                PlaylistNameDialog(
                    title = "Rename Playlist",
                    initialName = pl.name,
                    confirmLabel = "Rename",
                    onDismiss = { renamingPlaylist = null },
                    onConfirm = { name ->
                        vm.renamePlaylist(pl.id, name)
                        renamingPlaylist = null
                    }
                )
            }

            addingTracksToPlaylist?.let { pl ->
                PickTracksDialog(
                    playlistName = pl.name,
                    allTracks = tracks,
                    onDismiss = { addingTracksToPlaylist = null },
                    onPick = { t -> vm.addToPlaylist(pl.id, t) }
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    track: AudioTrack,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 0.dp else 6.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = palette.heroStart.copy(alpha = 0.14f),
                spotColor = palette.heroStart.copy(alpha = 0.14f)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.line)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ArtworkBox(
                    uriString = track.artworkUriString,
                    contentDescription = track.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(42.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = TextStyle(fontFamily = BodyFont, fontSize = 11.sp),
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_play_pause")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = palette.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("mini_player_next")) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = palette.ink
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = palette.primary,
                trackColor = palette.primarySoft
            )
        }
    }
}

@Composable
private fun SonicBottomNavBar(
    currentTab: SonicTab,
    onSelectTab: (SonicTab) -> Unit
) {
    val palette = SonicColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.navBar)
    ) {
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            SonicTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.primarySoft else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) palette.primary else palette.inkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = tab.label,
                        style = TextStyle(
                            fontFamily = BodyFont,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp
                        ),
                        color = if (selected) palette.primary else palette.inkMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

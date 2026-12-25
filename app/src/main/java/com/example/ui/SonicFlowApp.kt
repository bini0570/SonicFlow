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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.VisualizerBackground
import com.example.model.formatDuration
import com.example.ui.deck.DeckScreen
import com.example.ui.index.IndexScreen
import com.example.ui.mixer.MixerScreen
import com.example.ui.overlays.LyricsOverlay
import com.example.ui.overlays.PickPlaylistDialog
import com.example.ui.overlays.PickTracksDialog
import com.example.ui.overlays.PlaylistNameDialog
import com.example.ui.overlays.QueueOverlay
import com.example.ui.overlays.SearchOverlay
import com.example.ui.overlays.SettingsOverlay
import com.example.ui.overlays.VisualizerOverlay
import com.example.ui.theme.BoneInk
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonLine
import com.example.ui.theme.CarbonRaised
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.PewterInk
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SonicFlowTheme
import com.example.ui.theme.accentColorFor

private enum class SonicMode(val label: String) {
    DECK("DECK"),
    INDEX("INDEX"),
    MIXER("MIXER")
}

@Composable
fun SonicFlowApp(
    vm: SonicViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    val hasPermission by vm.hasPermission.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val favoriteUris by vm.favoriteUris.collectAsStateWithLifecycle()
    val sortOption by vm.sortOption.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val playbackState by vm.playbackState.collectAsStateWithLifecycle()
    val effectsState by vm.effectsState.collectAsStateWithLifecycle()
    val telemetry by vm.dspTelemetry.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val visFrame by vm.visualizerFrame.collectAsStateWithLifecycle()
    val lyrics by vm.currentLyrics.collectAsStateWithLifecycle()
    val lyricsUiState by vm.lyricsUiState.collectAsStateWithLifecycle()
    val networkQuality by vm.networkQuality.collectAsStateWithLifecycle()
    val cacheCount by vm.lyricsCacheCount.collectAsStateWithLifecycle()
    val cacheBytes by vm.lyricsCacheBytes.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableStateOf(SonicMode.DECK) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showVisualizer by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var addSongsTarget by remember { mutableStateOf<Playlist?>(null) }
    var addTrackTarget by remember { mutableStateOf<AudioTrack?>(null) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { vm.onPermissionResult(it) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    val openFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            vm.importAudioFile(uri)
            mode = SonicMode.DECK
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        vm.onPermissionResult(granted)
        if (!granted) audioPermLauncher.launch(audioPermission)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val nGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!nGranted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(lifecycleOwner, audioPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
                    PackageManager.PERMISSION_GRANTED
                vm.onPermissionResult(granted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val dynamicAccent = rememberDynamicAccent(
        artworkUri = playbackState.currentTrack?.artworkUriString,
        enabled = settings.dynamicArtworkAccent,
        fallback = accentColorFor(settings.accentTheme)
    )

    SonicFlowTheme(
        accentTheme = settings.accentTheme,
        dynamicAccent = if (settings.dynamicArtworkAccent) dynamicAccent else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CarbonBg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Minimal Industrial Top Header (ZERO banner bloat, ZERO descriptions)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusLed(
                            active = playbackState.isPlaying,
                            color = MaterialTheme.colorScheme.primary,
                            size = 8.dp
                        )
                        Text(
                            text = "SONICFLOW",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DisplayFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BoneInk
                        )
                        if (tracks.isNotEmpty()) {
                            Text(
                                text = String.format("%02d", tracks.size),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                color = SlateInk
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showSearch = true
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = BoneInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showSettings = true
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "Settings",
                                tint = BoneInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Hairline()

                // Architectural 3-Mode Switcher: DECK | INDEX | MIXER
                ModeSwitcherBar(
                    current = mode,
                    hasActiveFx = effectsState.hasAnyActiveEffect(),
                    onSelect = { next ->
                        if (next != mode) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            mode = next
                        }
                    }
                )

                Hairline()

                // Primary View Stage
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (slideInHorizontally(
                                spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                            ) { it / 4 * dir } + fadeIn(tween(180)))
                                .togetherWith(
                                    slideOutHorizontally(tween(150)) { -it / 6 * dir } + fadeOut(tween(130))
                                )
                        },
                        label = "mode_stage"
                    ) { activeMode ->
                        when (activeMode) {
                            SonicMode.DECK -> DeckScreen(
                                hasPermission = hasPermission,
                                isScanning = isScanning,
                                tracks = tracks,
                                playbackState = playbackState,
                                effectsState = effectsState,
                                visualizerFrame = visFrame,
                                favoriteUris = favoriteUris,
                                showQualityBadge = settings.showAudioQualityBadge,
                                onRequestPermission = { audioPermLauncher.launch(audioPermission) },
                                onOpenFile = { openFileLauncher.launch(arrayOf("audio/*")) },
                                onPlayList = vm::playList,
                                onTogglePlayPause = vm::togglePlayPause,
                                onNext = vm::next,
                                onPrevious = vm::previous,
                                onSeekTo = vm::seekTo,
                                onToggleShuffle = vm::toggleShuffle,
                                onCycleRepeat = vm::cycleRepeat,
                                onToggleFavorite = vm::toggleFavorite,
                                onOpenLyrics = { showLyrics = true },
                                onOpenVisualizer = { showVisualizer = true },
                                onOpenMixer = { mode = SonicMode.MIXER },
                                onOpenQueue = { showQueue = true },
                                onRegisterVisualizer = vm::registerVisualizer,
                                onUnregisterVisualizer = vm::unregisterVisualizer
                            )

                            SonicMode.INDEX -> IndexScreen(
                                hasPermission = hasPermission,
                                isScanning = isScanning,
                                tracks = tracks,
                                albums = albums,
                                artists = artists,
                                playlists = playlists,
                                folders = folders,
                                genres = genres,
                                favoriteUris = favoriteUris,
                                currentTrackUri = playbackState.currentTrack?.uriString,
                                isPlaying = playbackState.isPlaying,
                                sortOption = sortOption,
                                layoutMode = settings.libraryLayoutMode,
                                showQualityBadge = settings.showAudioQualityBadge,
                                onRequestPermission = { audioPermLauncher.launch(audioPermission) },
                                onRefresh = { vm.refreshLibrary(silent = false) },
                                onOpenFile = { openFileLauncher.launch(arrayOf("audio/*")) },
                                onSortChange = vm::setSortOption,
                                onLayoutChange = vm::setLayoutMode,
                                onPlayList = { list, idx ->
                                    vm.playList(list, idx)
                                },
                                onShuffleList = vm::shuffleList,
                                onPlayNext = vm::playNext,
                                onAddToQueue = vm::addToQueue,
                                onToggleFavorite = vm::toggleFavorite,
                                onAddTrackToPlaylist = { addTrackTarget = it },
                                onCreatePlaylist = { showCreatePlaylist = true },
                                onRenamePlaylist = { renameTarget = it },
                                onDeletePlaylist = vm::deletePlaylist,
                                onAddSongsToPlaylist = { addSongsTarget = it },
                                onRemoveFromPlaylist = vm::removeFromPlaylist,
                                onMoveInPlaylist = vm::moveInPlaylist
                            )

                            SonicMode.MIXER -> MixerScreen(
                                effectsState = effectsState,
                                telemetry = telemetry,
                                onRegisterTelemetry = vm::registerTelemetry,
                                onUnregisterTelemetry = vm::unregisterTelemetry,
                                onApplyPreset = vm::applyEffectPreset,
                                onToggleEq = vm::setEqEnabled,
                                onApplyEqPreset = vm::applyEqPreset,
                                onSetEqBand = vm::setEqBand,
                                onSetEqPreamp = vm::setEqPreamp,
                                onToggleBass = vm::toggleBass,
                                onSetBass = vm::setBass,
                                onToggleWidener = vm::toggleWidener,
                                onSetWidth = vm::setWidth,
                                onToggleClarity = vm::toggleClarity,
                                onSetClarity = vm::setClarity,
                                onToggleReverb = vm::toggleReverb,
                                onSetReverbMode = vm::setReverbMode,
                                onSetReverb = vm::setReverb,
                                onSetSpeed = vm::setSpeed,
                                onSetPitch = vm::setPitch,
                                onSetPitchLinked = vm::setPitchLinked,
                                onToggleLofi = vm::toggleLofi,
                                onSetLofi = vm::setLofi,
                                onToggleHardcore = vm::toggleHardcore,
                                onSetHardcore = vm::setHardcore,
                                onSetHardcoreDrive = vm::setHardcoreDrive,
                                onSetLimiter = vm::setLimiter,
                                onReset = vm::resetEffects
                            )
                        }
                    }

                    // Machined Bottom Transport Strip (only visible outside DECK when a track is loaded)
                    val activeTrack = playbackState.currentTrack
                    AnimatedVisibility(
                        visible = mode != SonicMode.DECK && activeTrack != null,
                        enter = slideInVertically { it } + fadeIn(tween(180)),
                        exit = slideOutVertically { it } + fadeOut(tween(150)),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        if (activeTrack != null) {
                            TransportStrip(
                                track = activeTrack,
                                positionMs = playbackState.positionMs,
                                durationMs = playbackState.durationMs,
                                isPlaying = playbackState.isPlaying,
                                onOpenDeck = { mode = SonicMode.DECK },
                                onTogglePlayPause = vm::togglePlayPause,
                                onNext = vm::next,
                                onPrevious = vm::previous
                            )
                        }
                    }
                }

                // Ensure nav bar inset is always respected cleanly on DECK & empty states
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                )
            }

            // Full-Screen Overlays
            AnimatedVisibility(
                visible = showLyrics,
                enter = slideInVertically { it / 2 } + fadeIn(tween(200)),
                exit = slideOutVertically { it / 2 } + fadeOut(tween(160))
            ) {
                LyricsOverlay(
                    track = playbackState.currentTrack,
                    positionMs = playbackState.positionMs,
                    durationMs = playbackState.durationMs,
                    isPlaying = playbackState.isPlaying,
                    lyrics = lyrics,
                    lyricsUiState = lyricsUiState,
                    showOfflineBadge = settings.showLyricsOfflineBadge,
                    onClose = { showLyrics = false },
                    onTogglePlayPause = vm::togglePlayPause,
                    onSeekTo = vm::seekTo,
                    onAdjustOffset = vm::adjustLyricsOffset,
                    onSaveLyrics = { raw ->
                        val uri = playbackState.currentTrack?.uriString ?: return@LyricsOverlay
                        vm.saveLyrics(uri, raw)
                    },
                    onRetryOnline = vm::retryLyrics
                )
            }

            AnimatedVisibility(
                visible = showVisualizer,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(170))
            ) {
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
                    onRegisterVisualizer = vm::registerVisualizer,
                    onUnregisterVisualizer = vm::unregisterVisualizer,
                    onTogglePlayPause = vm::togglePlayPause,
                    onNext = vm::next,
                    onPrevious = vm::previous,
                    onStyleChange = vm::setVisualizerStyle,
                    onCycleBackground = {
                        val all = VisualizerBackground.entries
                        vm.setVisualizerBackground(all[(all.indexOf(settings.visualizerBackground) + 1) % all.size])
                    },
                    onExit = { showVisualizer = false }
                )
            }

            AnimatedVisibility(
                visible = showSearch,
                enter = slideInVertically { it / 8 } + fadeIn(tween(180)),
                exit = slideOutVertically { it / 8 } + fadeOut(tween(140))
            ) {
                SearchOverlay(
                    query = searchQuery,
                    results = searchResults,
                    favoriteUris = favoriteUris,
                    currentTrackUri = playbackState.currentTrack?.uriString,
                    isPlaying = playbackState.isPlaying,
                    onQueryChange = vm::setSearchQuery,
                    onClose = { showSearch = false },
                    onPlayList = { list, idx ->
                        vm.playList(list, idx)
                        showSearch = false
                        mode = SonicMode.DECK
                    },
                    onPlayNext = vm::playNext,
                    onAddToQueue = vm::addToQueue,
                    onAddToPlaylist = { addTrackTarget = it },
                    onToggleFavorite = vm::toggleFavorite
                )
            }

            AnimatedVisibility(
                visible = showQueue,
                enter = slideInVertically { it } + fadeIn(tween(200)),
                exit = slideOutVertically { it } + fadeOut(tween(160))
            ) {
                QueueOverlay(
                    queue = playbackState.queue,
                    currentIndex = playbackState.currentQueueIndex,
                    isPlaying = playbackState.isPlaying,
                    onClose = { showQueue = false },
                    onPlayAt = vm::playQueueAt,
                    onRemoveAt = vm::removeQueueAt,
                    onMove = vm::moveQueue,
                    onShuffle = vm::shuffleQueue,
                    onClear = vm::clearQueue
                )
            }

            AnimatedVisibility(
                visible = showSettings,
                enter = slideInHorizontally { it } + fadeIn(tween(200)),
                exit = slideOutHorizontally { it } + fadeOut(tween(160))
            ) {
                SettingsOverlay(
                    settings = settings,
                    networkQuality = networkQuality,
                    lyricsCacheCount = cacheCount,
                    lyricsCacheBytes = cacheBytes,
                    onClose = { showSettings = false },
                    onUpdate = vm::updateSettings,
                    onClearCache = vm::clearLyricsCache,
                    onRescan = { vm.refreshLibrary(silent = false) },
                    onEnsureNotifPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }

            // Dialogs
            if (showCreatePlaylist) {
                PlaylistNameDialog(
                    title = "NEW PLAYLIST",
                    initial = "",
                    onDismiss = { showCreatePlaylist = false },
                    onConfirm = { name -> vm.createPlaylist(name) }
                )
            }
            renameTarget?.let { pl ->
                PlaylistNameDialog(
                    title = "RENAME",
                    initial = pl.name,
                    onDismiss = { renameTarget = null },
                    onConfirm = { name -> vm.renamePlaylist(pl.id, name) }
                )
            }
            addTrackTarget?.let { tr ->
                PickPlaylistDialog(
                    track = tr,
                    playlists = playlists,
                    onDismiss = { addTrackTarget = null },
                    onPick = { id -> vm.addToPlaylist(id, tr) },
                    onCreateNew = { name -> vm.createPlaylist(name) }
                )
            }
            addSongsTarget?.let { pl ->
                PickTracksDialog(
                    playlistName = pl.name,
                    allTracks = tracks,
                    onDismiss = { addSongsTarget = null },
                    onAdd = { selected -> selected.forEach { vm.addToPlaylist(pl.id, it) } }
                )
            }
        }
    }
}

@Composable
private fun ModeSwitcherBar(
    current: SonicMode,
    hasActiveFx: Boolean,
    onSelect: (SonicMode) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(CarbonBg)
    ) {
        val slotW = maxWidth / SonicMode.entries.size
        val barX by animateDpAsState(
            targetValue = slotW * current.ordinal,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
            label = "mode_bar_x"
        )

        Row(modifier = Modifier.fillMaxSize()) {
            SonicMode.entries.forEach { item ->
                val active = item == current
                val color by animateColorAsState(
                    targetValue = if (active) BoneInk else SlateInk,
                    animationSpec = tween(150),
                    label = "mode_txt"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(item) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = MonoFont,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = color
                        )
                        if (item == SonicMode.MIXER && hasActiveFx) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(accent)
                            )
                        }
                    }
                }
            }
        }

        // Sharp sliding accent indicator bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = barX)
                .width(slotW)
                .height(2.dp)
                .background(accent)
        )
    }
}

@Composable
private fun TransportStrip(
    track: AudioTrack,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onOpenDeck: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    val safeDur = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val frac by animateFloatAsState(
        targetValue = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "strip_prog"
    )
    var dragX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonSurface)
            .pointerInput(track.uriString) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, d -> dragX += d },
                    onDragEnd = {
                        if (dragX < -90f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNext()
                        } else if (dragX > 90f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPrevious()
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f }
                )
            }
            .clickable(onClick = onOpenDeck)
    ) {
        // Razor progress rail right across the top edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(CarbonLine)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .background(accent)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkBox(
                uri = track.artworkUriString,
                shape = RoundedCornerShape(3.dp),
                sizePx = 112,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = BoneInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatDuration(positionMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                        color = accent
                    )
                    Text(
                        text = track.artist.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                        color = PewterInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePlayPause()
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isPlaying) accent else BoneInk)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else CarbonBg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNext()
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(CarbonRaised)
                    .border(1.dp, CarbonLine, RoundedCornerShape(3.dp))
            ) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = BoneInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

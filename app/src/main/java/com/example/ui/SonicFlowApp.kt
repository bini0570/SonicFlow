package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.PlaybackUiState
import com.example.model.AppThemeMode
import com.example.ui.deck.DeckScreen
import com.example.ui.home.HomeScreen
import com.example.ui.index.IndexScreen
import com.example.ui.mixer.MixerScreen
import com.example.ui.overlays.SettingsScreen
import com.example.ui.theme.SonicColors
import com.example.ui.theme.SonicTheme

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    FX_STUDIO("FX Studio", Icons.Rounded.GraphicEq),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun SonicFlowApp(
    onUpdateSystemBars: (isDark: Boolean) -> Unit = {},
    viewModel: SonicViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasPermission by viewModel.hasStoragePermission.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val allTracks by viewModel.tracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val filteredFolders by viewModel.filteredFolders.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val mostPlayed by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val continueListening by viewModel.continueListening.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val effectsState by viewModel.uiEffectsState.collectAsStateWithLifecycle()
    val visualizerFrame by viewModel.visualizerFrame.collectAsStateWithLifecycle()
    val dspTelemetry by viewModel.dspTelemetry.collectAsStateWithLifecycle()

    val isSystemDark = isSystemInDarkTheme()
    val isDarkTheme = when (settings.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemDark
    }

    LaunchedEffect(isDarkTheme) {
        onUpdateSystemBars(isDarkTheme)
    }

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(granted)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val audioGranted = ContextCompat.checkSelfPermission(
                    context,
                    audioPermission
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.onPermissionResult(audioGranted)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(audioGranted)
        if (!audioGranted) {
            storageLauncher.launch(audioPermission)
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(playbackState.lastErrorMessage) {
        val err = playbackState.lastErrorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearPlaybackError()
        }
    }

    SonicTheme(isDark = isDarkTheme) {
        val colors = SonicColors.current
        val showMiniPlayer = playbackState.currentTrack != null && !isNowPlayingOpen
        val bottomOverlayInset = if (showMiniPlayer) 156.dp else 80.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
        ) {
            Scaffold(
                containerColor = colors.bg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = bottomOverlayInset)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(150, easing = FastOutSlowInEasing))
                        },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            NavTab.HOME -> HomeScreen(
                                hasPermission = hasPermission,
                                isScanning = isScanning,
                                allTracks = allTracks,
                                playbackState = playbackState,
                                continueListening = continueListening,
                                effectsState = effectsState,
                                activePreset = viewModel.activeQuickPreset(effectsState),
                                recentlyPlayed = recentlyPlayed,
                                recentlyAdded = recentlyAdded,
                                mostPlayed = mostPlayed,
                                bottomContentPadding = bottomOverlayInset,
                                onRequestPermission = { storageLauncher.launch(audioPermission) },
                                onResumeContinueListening = { viewModel.resumeContinueListening() },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onOpenNowPlaying = { isNowPlayingOpen = true },
                                onSelectQuickPreset = { viewModel.applyQuickPreset(it) },
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) }
                            )

                            NavTab.LIBRARY -> IndexScreen(
                                hasPermission = hasPermission,
                                isScanning = isScanning,
                                tracks = filteredTracks,
                                folders = filteredFolders,
                                searchQuery = searchQuery,
                                sortOption = sortOption,
                                playbackState = playbackState,
                                bottomContentPadding = bottomOverlayInset,
                                onRequestPermission = { storageLauncher.launch(audioPermission) },
                                onSearchQueryChange = { viewModel.setSearchQuery(it) },
                                onSortOptionChange = { viewModel.setSortOption(it) },
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) }
                            )

                            NavTab.FX_STUDIO -> MixerScreen(
                                effectsState = effectsState,
                                playbackState = playbackState,
                                visualizerFrame = visualizerFrame,
                                dspTelemetry = dspTelemetry,
                                bottomContentPadding = bottomOverlayInset,
                                onSetVisualizerActive = { viewModel.setVisualizerConsumerActive(it) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onMasterEnabledChange = { viewModel.setMasterEnabled(it) },
                                onEqEnabledChange = { viewModel.setEqEnabled(it) },
                                onSelectEqPreset = { viewModel.applyEqPreset(it) },
                                onEqBandChange = { idx, db -> viewModel.setEqBand(idx, db) },
                                onEqPreampChange = { viewModel.setEqPreamp(it) },
                                onBassEnabledChange = { viewModel.setBassEnabled(it) },
                                onBassIntensityChange = { viewModel.setBassIntensity(it) },
                                onReverbEnabledChange = { viewModel.setReverbEnabled(it) },
                                onReverbModeSelect = { viewModel.setReverbMode(it) },
                                onReverbIntensityChange = { viewModel.setReverbIntensity(it) },
                                onSlowedEnabledChange = { viewModel.setSlowedEnabled(it) },
                                onSlowedSpeedChange = { viewModel.setSlowedSpeed(it) }
                            )

                            NavTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                hasNotificationPermission = hasNotificationPermission,
                                bottomContentPadding = bottomOverlayInset,
                                onSelectThemeMode = { viewModel.setThemeMode(it) },
                                onToggleNotificationOverlay = { enabled ->
                                    viewModel.setNotificationOverlayEnabled(enabled)
                                    if (enabled && !hasNotificationPermission &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Persistent Bottom Bar + Floating Mini Player
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)
                    ) + fadeIn(tween(200)),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 2 }
                    ) + fadeOut(tween(150))
                ) {
                    MiniPlayerBar(
                        playbackState = playbackState,
                        onOpenNowPlaying = { isNowPlayingOpen = true },
                        onPrevious = { viewModel.previous() },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onNext = { viewModel.next() },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp)
                    )
                }

                NexoraBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }

            // Fullscreen Now Playing Modal Sheet (opened ONLY from Mini Player / Continue Listening)
            androidx.compose.animation.AnimatedVisibility(
                visible = isNowPlayingOpen,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeOut(tween(180))
            ) {
                BackHandler(enabled = isNowPlayingOpen) {
                    isNowPlayingOpen = false
                }
                DeckScreen(
                    playbackState = playbackState,
                    effectsState = effectsState,
                    visualizerFrame = visualizerFrame,
                    onSetVisualizerActive = { viewModel.setVisualizerConsumerActive(it) },
                    onCollapse = { isNowPlayingOpen = false },
                    onOpenFxStudio = {
                        isNowPlayingOpen = false
                        selectedTab = NavTab.FX_STUDIO
                    },
                    onTogglePlayPause = { viewModel.togglePlayPause() },
                    onPrevious = { viewModel.previous() },
                    onNext = { viewModel.next() },
                    onSeekTo = { viewModel.seekTo(it) },
                    onToggleShuffle = { viewModel.toggleShuffle() },
                    onCycleRepeat = { viewModel.cycleRepeatMode() },
                    onSlowedSpeedChange = { viewModel.setSlowedSpeed(it) }
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onOpenNowPlaying: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    val track = playbackState.currentTrack ?: return
    val duration = playbackState.durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val progress = (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(track.uriString) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onDragCancel = { dragAccumulated = 0f },
                    onDragEnd = {
                        when {
                            dragAccumulated > 90f -> onPrevious()
                            dragAccumulated < -90f -> onNext()
                        }
                        dragAccumulated = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                    }
                )
            }
            .tactilePress(pressedScale = 0.985f, onClick = onOpenNowPlaying),
        shape = RoundedCornerShape(20.dp),
        color = colors.glass,
        border = BorderStroke(1.dp, colors.lineStrong),
        shadowElevation = 6.dp
    ) {
        Column {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = colors.primaryBright,
                trackColor = colors.surfaceMuted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkBox(
                    artworkUri = track.artworkUri,
                    size = 44.dp,
                    cornerRadius = 11.dp,
                    isPlaying = playbackState.isPlaying,
                    contentDescription = track.title
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .tactilePress(pressedScale = 0.90f, onClick = onTogglePlayPause),
                    shape = CircleShape,
                    color = colors.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = colors.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = colors.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NexoraBottomNavBar(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    val colors = SonicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.glass,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = colors.line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.primaryBright else colors.inkMuted,
                        animationSpec = tween(200),
                        label = "navTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navScale"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.PlaybackUiState
import com.example.model.AppThemeMode
import com.example.ui.home.HomeScreen
import com.example.ui.index.IndexScreen
import com.example.ui.intro.NexoraIntroOverlay
import com.example.ui.mixer.MixerScreen
import com.example.ui.overlays.SettingsScreen
import com.example.ui.studio.StudioScreen
import com.example.ui.theme.SonicColors
import com.example.ui.theme.SonicTheme

internal enum class NavTab(val label: String, val icon: ImageVector) {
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
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()

    val isSystemDark = isSystemInDarkTheme()
    val isDarkTheme = when (settings.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemDark
    }

    var showIntro by rememberSaveable { mutableStateOf(true) }

    val effectiveDarkBars = if (showIntro) true else isDarkTheme
    LaunchedEffect(effectiveDarkBars) {
        onUpdateSystemBars(effectiveDarkBars)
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

    val studioImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.studioImportAudio(uri)
        }
    }

    val studioExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mp4")
    ) { uri ->
        if (uri != null) {
            viewModel.studioSaveConvertedAudio(uri)
        }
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

    LaunchedEffect(showIntro) {
        val audioGranted = ContextCompat.checkSelfPermission(
            context,
            audioPermission
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(audioGranted)
        if (!showIntro && !audioGranted) {
            runCatching { storageLauncher.launch(audioPermission) }
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var isStudioOpen by rememberSaveable { mutableStateOf(false) }
    var bannerWordmarkCenter by remember { mutableStateOf<Offset?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(playbackState.lastErrorMessage) {
        val err = playbackState.lastErrorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearPlaybackError()
        }
    }
    LaunchedEffect(studioState.statusMessage, studioState.errorMessage) {
        val msg = studioState.errorMessage ?: studioState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.studioClearMessages()
        }
    }

    SonicTheme(isDark = isDarkTheme) {
        val colors = SonicColors.current
        val showMiniPlayer = playbackState.currentTrack != null &&
            selectedTab != NavTab.FX_STUDIO &&
            !isStudioOpen
        val bottomOverlayInset = if (showMiniPlayer) 166.dp else 94.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
        ) {
            NexoraAmbientBackground()
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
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
                                recentlyPlayed = recentlyPlayed,
                                recentlyAdded = recentlyAdded,
                                mostPlayed = mostPlayed,
                                bottomContentPadding = bottomOverlayInset,
                                onRequestPermission = { runCatching { storageLauncher.launch(audioPermission) } },
                                onResumeContinueListening = { viewModel.resumeContinueListening() },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onOpenNowPlaying = { selectedTab = NavTab.FX_STUDIO },
                                onSelectEqPreset = { viewModel.applyEqPreset(it) },
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                                hideBannerWordmark = showIntro,
                                onBannerWordmarkCenter = { center ->
                                    if (showIntro) bannerWordmarkCenter = center
                                }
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
                                onRequestPermission = { runCatching { storageLauncher.launch(audioPermission) } },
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
                                onPrevious = { viewModel.previous() },
                                onNext = { viewModel.next() },
                                onStop = { viewModel.stopPlayback() },
                                onSeekTo = { viewModel.seekTo(it) },
                                onToggleShuffle = { viewModel.toggleShuffle() },
                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                onMasterEnabledChange = { viewModel.setMasterEnabled(it) },
                                onEqEnabledChange = { viewModel.setEqEnabled(it) },
                                onSelectEqPreset = { viewModel.applyEqPreset(it) },
                                onEqBandChange = { idx, db -> viewModel.setEqBand(idx, db) },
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
                                        runCatching {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        runCatching {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                },
                                onOpenStudio = { isStudioOpen = true }
                            )
                        }
                    }

                    // Studio Editor (keeps persistent bottom navigation bar visible)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isStudioOpen,
                        enter = slideInVertically(
                            initialOffsetY = { it / 6 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn(tween(200)),
                        exit = slideOutVertically(
                            targetOffsetY = { it / 6 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) + fadeOut(tween(160))
                    ) {
                        BackHandler(enabled = isStudioOpen) {
                            viewModel.studioPause()
                            isStudioOpen = false
                        }
                        StudioScreen(
                            state = studioState,
                            bottomContentPadding = bottomOverlayInset,
                            onBack = {
                                viewModel.studioPause()
                                isStudioOpen = false
                            },
                            onImportAudio = {
                                runCatching { studioImportLauncher.launch(arrayOf("audio/*")) }
                            },
                            onPlay = { viewModel.studioPlay() },
                            onPause = { viewModel.studioPause() },
                            onStop = { viewModel.studioStop() },
                            onSeekTo = { viewModel.studioSeekTo(it) },
                            onSpeedChange = { viewModel.studioSetSpeed(it) },
                            onReverbChange = { viewModel.studioSetReverb(it) },
                            onBassBoostChange = { viewModel.studioSetBassBoost(it) },
                            onDeepBassChange = { viewModel.studioSetDeepBass(it) },
                            onEchoChange = { viewModel.studioSetEcho(it) },
                            onResetEffects = { viewModel.studioResetEffects() },
                            onConvertAudio = { viewModel.studioConvertAudio() },
                            onCancelExport = { viewModel.studioCancelExport() },
                            onDownloadAudio = {
                                val baseName = studioState.songName
                                    .substringBeforeLast('.')
                                    .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                                    .ifBlank { "nexora_audio" }
                                runCatching { studioExportLauncher.launch("${baseName}_studio.m4a") }
                            }
                        )
                    }
                }
            }

            // Persistent Bottom Bar + Integrated Mini Player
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
                        onOpenNowPlaying = { selectedTab = NavTab.FX_STUDIO },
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
                    onSelectTab = { tab ->
                        if (isStudioOpen) {
                            viewModel.studioPause()
                            isStudioOpen = false
                        }
                        selectedTab = tab
                    }
                )
            }

            // Render snackbars above bottom navigation so Studio and Now Playing messages stay visible
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = bottomOverlayInset)
            )

            if (showIntro) {
                NexoraIntroOverlay(
                    onFinished = { showIntro = false },
                    targetWordmarkCenter = bannerWordmarkCenter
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
                color = colors.accent,
                trackColor = colors.surfaceMuted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkBox(
                    artworkUri = track.artworkUri,
                    size = 42.dp,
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
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .tactilePress(pressedScale = 0.90f, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = CircleShape,
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            androidx.compose.ui.graphics.Color.White.copy(alpha = 0.55f)
                        )
                    ) {
                        Box(
                            modifier = Modifier.background(com.example.ui.theme.cyanPillBrush()),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) {
                                    Icons.Rounded.Pause
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = colors.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun NexoraBottomNavBar(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    val colors = SonicColors.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val tabCount = NavTab.entries.size
    val selectedIndex = selectedTab.ordinal
    val dockFill = androidx.compose.ui.graphics.Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(
                androidx.compose.ui.graphics.Color(0xDB242F42),
                androidx.compose.ui.graphics.Color(0xE8131A26)
            )
        } else {
            listOf(
                colors.glass.copy(alpha = 0.96f),
                colors.surface.copy(alpha = 0.98f)
            )
        }
    )
    val dockBorder = androidx.compose.ui.graphics.Brush.horizontalGradient(
        colors = if (colors.isDark) {
            listOf(
                colors.neonCyan.copy(alpha = 0.45f),
                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.24f),
                colors.neonCyan.copy(alpha = 0.22f),
                colors.neonCyan.copy(alpha = 0.45f)
            )
        } else {
            listOf(
                colors.lineStrong,
                colors.primary.copy(alpha = 0.35f),
                colors.lineStrong
            )
        }
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = androidx.compose.ui.graphics.Color.Transparent,
            border = BorderStroke(1.dp, dockBorder),
            shadowElevation = 14.dp
        ) {
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .background(dockFill)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val slotWidth = maxWidth / tabCount
                val indicatorOffset by androidx.compose.animation.core.animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dockIndicatorOffset"
                )
                val activePillBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = if (colors.isDark) {
                        listOf(
                            androidx.compose.ui.graphics.Color(0x9E445066),
                            androidx.compose.ui.graphics.Color(0x782C3546)
                        )
                    } else {
                        listOf(
                            colors.primary.copy(alpha = 0.16f),
                            colors.primary.copy(alpha = 0.08f)
                        )
                    }
                )

                // Sliding frosted glass active capsule highlight
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val maxPx = (slotWidth * (tabCount - 1)).toPx().coerceAtLeast(0f)
                            translationX = indicatorOffset.toPx().coerceIn(0f, maxPx)
                        }
                        .width(slotWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(activePillBrush)
                        .border(
                            width = 0.9.dp,
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = if (colors.isDark) {
                                    listOf(
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.42f),
                                        colors.neonCyan.copy(alpha = 0.22f),
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f)
                                    )
                                } else {
                                    listOf(
                                        colors.primary.copy(alpha = 0.45f),
                                        androidx.compose.ui.graphics.Color.Transparent
                                    )
                                }
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                )

                // Foreground interactive tab buttons
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        val activeIconColor = if (colors.isDark) colors.neonCyan else colors.primary
                        val activeLabelColor = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF3F4F6) else colors.ink
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) activeIconColor else colors.inkMuted,
                            animationSpec = tween(220),
                            label = "navIconTint"
                        )
                        val labelTint by animateColorAsState(
                            targetValue = if (selected) activeLabelColor else colors.inkMuted,
                            animationSpec = tween(220),
                            label = "navLabelTint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.10f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "navScale"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp))
                                .testTag("nav_tab_${tab.name.lowercase()}")
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!selected) {
                                        haptics.performHapticFeedback(
                                            androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                        )
                                    }
                                    onSelectTab(tab)
                                }
                                .padding(top = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    letterSpacing = 0.34.sp
                                ),
                                color = labelTint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

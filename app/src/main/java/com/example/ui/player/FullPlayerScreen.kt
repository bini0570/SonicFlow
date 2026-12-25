package com.example.ui.player

import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.LyricsUiState
import com.example.model.RepeatModeOption
import com.example.model.TrackLyrics
import com.example.model.UserSettings
import com.example.model.VisualizerFrame
import com.example.model.VisualizerStyle
import com.example.model.formatDuration
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioQualityBadge
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.pressScale
import com.example.ui.components.rememberArtworkPalette
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgMain
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleBorderStrong
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.visualizer.AudioVisualizerCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private enum class PlayerSurfaceMode(val label: String) {
    STAGE("Stage"),
    LYRICS("Lyrics"),
    WAVE("Wave")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullPlayerScreen(
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    settings: UserSettings,
    visualizerFrame: VisualizerFrame,
    lyrics: TrackLyrics?,
    favoriteUris: Set<String>,
    onRegisterVisualizer: () -> Unit,
    onUnregisterVisualizer: () -> Unit,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenFullVisualizer: () -> Unit,
    onChangeVisualizerStyle: (VisualizerStyle) -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit,
    onSaveLyrics: (String) -> Unit,
    lyricsUiState: LyricsUiState? = null,
    onRetryOnlineLyrics: () -> Unit = {}
) {
    BackHandler { onClose() }

    DisposableEffect(Unit) {
        onRegisterVisualizer()
        onDispose { onUnregisterVisualizer() }
    }

    val haptic = LocalHapticFeedback.current
    val track = playbackState.currentTrack
    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val palette = rememberArtworkPalette(
        artworkUri = track?.artworkUriString,
        fallbackPrimary = themePrimary,
        fallbackSecondary = themeSecondary
    )

    val liveBass = if (playbackState.isPlaying) visualizerFrame.bassEnergy.coerceIn(0f, 1.2f) else 0f
    var mode by remember { mutableStateOf(PlayerSurfaceMode.STAGE) }
    var showRemainingTime by remember { mutableStateOf(false) }

    // Swipe-down-to-close spring physics
    var rawDismissOffset by remember { mutableFloatStateOf(0f) }
    var isDismissDragging by remember { mutableStateOf(false) }
    val dismissOffset by animateFloatAsState(
        targetValue = if (isDismissDragging) rawDismissOffset.coerceAtLeast(0f) else 0f,
        animationSpec = if (isDismissDragging) tween(0) else spring(
            dampingRatio = 0.78f,
            stiffness = 380f
        ),
        label = "fp_dismiss_offset"
    )
    val dismissProgress = (dismissOffset / 520f).coerceIn(0f, 1f)

    // Apple Music playing/paused artwork spring + subtle bass breathing
    val playStateScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.90f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 240f
        ),
        label = "fp_play_scale"
    )
    val bassBreathScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f + liveBass * 0.035f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "fp_bass_breath"
    )

    // Scrub state shared between scrubber & timestamp readout
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val displayedFraction = if (isScrubbing) {
        scrubFraction
    } else {
        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
    val displayedPositionMs = if (isScrubbing) {
        (scrubFraction * durationMs.toFloat()).toLong().coerceIn(0L, durationMs)
    } else {
        playbackState.positionMs.coerceIn(0L, durationMs)
    }

    val isFav = track != null && track.uriString in favoriteUris
    val fxActive = effectsState.hasAnyActiveEffect()
    val activeFxTags = remember(effectsState) { effectsState.activeSummaryTags() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .graphicsLayer {
                translationY = dismissOffset
                val shrink = 1f - dismissProgress * 0.05f
                scaleX = shrink
                scaleY = shrink
                alpha = 1f - dismissProgress * 0.25f
                shape = RoundedCornerShape((dismissProgress * 32f).dp)
                clip = dismissProgress > 0.01f
            }
            .pointerInput(mode) {
                if (mode != PlayerSurfaceMode.LYRICS) {
                    detectVerticalDragGestures(
                        onDragStart = { isDismissDragging = true },
                        onDragEnd = {
                            val shouldClose = rawDismissOffset > 150f
                            isDismissDragging = false
                            rawDismissOffset = 0f
                            if (shouldClose) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                            }
                        },
                        onDragCancel = {
                            isDismissDragging = false
                            rawDismissOffset = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount > 0f || rawDismissOffset > 0f) {
                                rawDismissOffset = (rawDismissOffset + dragAmount).coerceAtLeast(0f)
                            }
                        }
                    )
                }
            }
            .testTag("full_player_root")
    ) {
        // 1. Living OLED Liquid Aurora Mesh Backdrop
        LiquidAuroraBackground(
            primaryColor = palette.primaryGlow,
            secondaryColor = palette.secondaryGlow,
            tertiaryColor = palette.tertiaryGlow,
            bassEnergy = liveBass,
            intensity = when (mode) {
                PlayerSurfaceMode.LYRICS -> 1.08f
                PlayerSurfaceMode.WAVE -> 0.85f
                PlayerSurfaceMode.STAGE -> 0.98f
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle blurred artwork color wash for organic depth
        if (track?.artworkUriString != null) {
            ArtworkImage(
                artworkUri = track.artworkUriString,
                targetSizePx = 128,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(84.dp)
                    .alpha(if (mode == PlayerSurfaceMode.LYRICS) 0.16f else 0.14f),
                shape = RoundedCornerShape(0.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to BgMain.copy(alpha = 0.34f),
                            0.45f to BgMain.copy(alpha = 0.18f),
                            0.85f to BgMain.copy(alpha = 0.54f),
                            1.0f to BgMain.copy(alpha = 0.82f)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle drag handle indicator (pull down to minimize)
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { isDismissDragging = true },
                            onDragEnd = {
                                val shouldClose = rawDismissOffset > 110f
                                isDismissDragging = false
                                rawDismissOffset = 0f
                                if (shouldClose) onClose()
                            },
                            onDragCancel = {
                                isDismissDragging = false
                                rawDismissOffset = 0f
                            },
                            onVerticalDrag = { _, delta ->
                                if (delta > 0f || rawDismissOffset > 0f) {
                                    rawDismissOffset = (rawDismissOffset + delta).coerceAtLeast(0f)
                                }
                            }
                        )
                    }
            )

            Spacer(Modifier.height(10.dp))

            // 2. Top Chrome Bar: Minimize Pill | Animated 3-Way Switcher | Queue & Visualizer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClose()
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        0.8.dp,
                        Brush.verticalGradient(
                            listOf(
                                palette.primaryGlow.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("full_player_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_close_player),
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Centered segmented glass pill switcher: Stage | Lyrics | Wave
                PlayerModeSegmentedControl(
                    selectedMode = mode,
                    accentColor = palette.primaryGlow,
                    onSelect = { next ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        mode = next
                    }
                )

                // Top-right Visualizer + quick Queue trigger
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenFullVisualizer()
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(0.8.dp, SubtleBorderStrong),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("full_player_visualizer_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = stringResource(R.string.action_visualizer),
                                tint = TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 3. Main Content Surface (Stage / Lyrics / Wave)
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(260)) +
                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 8 * direction })
                        .togetherWith(
                            fadeOut(tween(180)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(180)) +
                                slideOutHorizontally(tween(200)) { -it / 10 * direction }
                        )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "fp_surface_mode"
            ) { activeMode ->
                when (activeMode) {
                    PlayerSurfaceMode.LYRICS -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Subtle compact track context bar inside Lyrics mode
                            if (track != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ArtworkImage(
                                        artworkUri = track.artworkUriString,
                                        targetSizePx = 96,
                                        shape = RoundedCornerShape(10.dp),
                                        showInnerRim = true,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            fontFamily = SpaceGroteskFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTogglePlayPause()
                                        },
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(0.8.dp, SubtleBorderStrong),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(R.string.cd_play_pause),
                                                tint = TextPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            LyricsView(
                                lyrics = lyrics,
                                positionMs = playbackState.positionMs,
                                showOfflineBadge = settings.showLyricsOfflineBadge,
                                accentColor = palette.primaryGlow,
                                onSeekTo = onSeekTo,
                                onAdjustOffset = onAdjustLyricsOffset,
                                onSaveLyrics = onSaveLyrics,
                                lyricsUiState = lyricsUiState,
                                onRetryOnline = onRetryOnlineLyrics,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    PlayerSurfaceMode.STAGE -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val availH = maxHeight
                            val isCompact = availH < 270.dp
                            val isUltraCompact = availH < 210.dp
                            val artMaxSize = when {
                                isUltraCompact -> 130.dp
                                isCompact -> 190.dp
                                else -> minOf(maxWidth - 20.dp, availH - if (settings.showMiniVisualizerInPlayer) 104.dp else 54.dp)
                            }.coerceAtLeast(110.dp)

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                // Cinema Artwork Stage with Horizontal Swipe-to-Skip + Bass Glow Halo
                                SwipeableCinemaArtwork(
                                    trackKey = track?.uriString,
                                    artworkUri = track?.artworkUriString,
                                    glowPrimary = palette.primaryGlow,
                                    glowSecondary = palette.secondaryGlow,
                                    bassEnergy = liveBass,
                                    isPlaying = playbackState.isPlaying,
                                    scaleMultiplier = playStateScale * bassBreathScale,
                                    onNext = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNext()
                                    },
                                    onPrevious = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPrevious()
                                    },
                                    modifier = Modifier.size(artMaxSize)
                                )

                                // Audio Quality Badge + Active DSP Summary Pills
                                if (!isUltraCompact) {
                                    Spacer(Modifier.height(if (isCompact) 10.dp else 16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val qualityBadge = track?.qualityBadge
                                        if (settings.showAudioQualityBadge && !qualityBadge.isNullOrBlank()) {
                                            AudioQualityBadge(
                                                text = qualityBadge,
                                                modifier = Modifier.padding(end = 6.dp)
                                            )
                                        }
                                        val visibleTags = if (fxActive) activeFxTags.take(2) else listOf("Studio Flat")
                                        visibleTags.forEachIndexed { idx, tag ->
                                            if (idx > 0) Spacer(Modifier.width(5.dp))
                                            Surface(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onOpenEffects()
                                                },
                                                shape = RoundedCornerShape(50),
                                                color = if (fxActive) palette.primaryGlow.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                                                border = BorderStroke(
                                                    0.75.dp,
                                                    if (fxActive) palette.primaryGlow.copy(alpha = 0.45f) else SubtleBorder
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (idx == 0 && fxActive) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(palette.primaryGlow)
                                                        )
                                                    }
                                                    Text(
                                                        text = tag,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = if (fxActive) TextPrimary else TextMuted,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Optional subtle live visualizer ribbon beneath artwork
                                if (settings.showMiniVisualizerInPlayer && !isUltraCompact) {
                                    Spacer(Modifier.height(if (isCompact) 8.dp else 12.dp))
                                    val visModes = remember {
                                        listOf(
                                            VisualizerStyle.SPECTRUM_BARS,
                                            VisualizerStyle.WAVEFORM,
                                            VisualizerStyle.MIRRORED_SPECTRUM,
                                            VisualizerStyle.BARS
                                        )
                                    }
                                    GlassSurface(
                                        shape = RoundedCornerShape(16.dp),
                                        backgroundColor = BgCard.copy(alpha = 0.48f),
                                        borderTopAlpha = 0.12f,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val idx = visModes.indexOf(settings.visualizerStyle)
                                            onChangeVisualizerStyle(visModes[(idx + 1).coerceAtLeast(0) % visModes.size])
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp)
                                            .testTag("full_player_mini_visualizer")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(if (isCompact) 34.dp else 44.dp)
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            AudioVisualizerCanvas(
                                                frame = visualizerFrame,
                                                style = settings.visualizerStyle,
                                                primaryColor = palette.primaryGlow,
                                                secondaryColor = palette.secondaryGlow,
                                                tertiaryColor = palette.tertiaryGlow,
                                                isMini = true,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlayerSurfaceMode.WAVE -> {
                        EmbeddedWaveStage(
                            frame = visualizerFrame,
                            style = settings.visualizerStyle,
                            primaryColor = palette.primaryGlow,
                            secondaryColor = palette.secondaryGlow,
                            tertiaryColor = palette.tertiaryGlow,
                            onChangeStyle = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onChangeVisualizerStyle(it)
                            },
                            onExpandFullscreen = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenFullVisualizer()
                            }
                        )
                    }
                }
            }

            // 4. Shared Deck Controls (Track Info, Scrubber, Transport) — shown in Stage & Wave
            if (mode != PlayerSurfaceMode.LYRICS) {
                Spacer(Modifier.height(10.dp))

                // Title & Artist + Favorite Heart Burst
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedContent(
                        targetState = track,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { 18 })
                                .togetherWith(fadeOut(tween(150)))
                        },
                        modifier = Modifier.weight(1f),
                        label = "fp_track_meta"
                    ) { current ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = current?.title ?: "Nothing playing",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                lineHeight = 28.sp,
                                letterSpacing = (-0.4).sp,
                                color = TextPrimary,
                                maxLines = 1,
                                modifier = Modifier
                                    .basicMarquee(iterations = Int.MAX_VALUE)
                                    .testTag("full_player_song_title")
                            )
                            Text(
                                text = buildString {
                                    append(current?.artist.orEmpty())
                                    if (!current?.album.isNullOrBlank() && current?.album != "<unknown>") {
                                        if (isNotEmpty()) append(" · ")
                                        append(current?.album)
                                    }
                                }.ifBlank { "Local Library" },
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FavoriteBurstButton(
                        isFavorite = isFav,
                        accentColor = AccentRose,
                        onClick = {
                            if (track != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFavorite(track.uriString)
                            }
                        },
                        modifier = Modifier.testTag("full_player_favorite_button")
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Glowing Interactive Track Progress Scrubber
                GlowingTrackScrubber(
                    fraction = displayedFraction,
                    isDragging = isScrubbing,
                    dragLabel = formatDuration(displayedPositionMs),
                    primaryColor = palette.primaryGlow,
                    secondaryColor = palette.secondaryGlow,
                    onScrubChange = { f ->
                        isScrubbing = true
                        scrubFraction = f
                    },
                    onScrubFinish = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val targetMs = (scrubFraction * durationMs.toFloat()).toLong().coerceIn(0L, durationMs)
                        onSeekTo(targetMs)
                        isScrubbing = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("full_player_seek_slider")
                )

                // Crisp JetBrainsMono elapsed / remaining timestamps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDuration(displayedPositionMs),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isScrubbing) palette.primaryGlow else TextSecondary
                    )
                    Text(
                        text = if (showRemainingTime) {
                            "-${formatDuration((durationMs - displayedPositionMs).coerceAtLeast(0L))}"
                        } else {
                            formatDuration(playbackState.durationMs)
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showRemainingTime = !showRemainingTime }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Studio Transport Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val shuffleActive = playbackState.shuffleEnabled
                    val shuffleTint by animateColorAsState(
                        targetValue = if (shuffleActive) palette.primaryGlow else TextSecondary,
                        animationSpec = tween(200),
                        label = "fp_shuffle_tint"
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleShuffle()
                            },
                            modifier = Modifier.testTag("full_player_shuffle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.cd_shuffle),
                                tint = shuffleTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (shuffleActive) palette.primaryGlow else Color.Transparent)
                        )
                    }

                    val prevInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevious()
                        },
                        interactionSource = prevInteraction,
                        modifier = Modifier
                            .size(52.dp)
                            .pressScale(prevInteraction, 0.88f)
                            .testTag("full_player_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous),
                            tint = TextPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Massive glowing gradient Play/Pause bloom button
                    PlayPauseBloomButton(
                        isPlaying = playbackState.isPlaying,
                        bassEnergy = liveBass,
                        primaryColor = palette.primaryGlow,
                        secondaryColor = palette.secondaryGlow,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        },
                        modifier = Modifier.testTag("full_player_play_pause_button")
                    )

                    val nextInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        },
                        interactionSource = nextInteraction,
                        modifier = Modifier
                            .size(52.dp)
                            .pressScale(nextInteraction, 0.88f)
                            .testTag("full_player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next),
                            tint = TextPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    val repeatActive = playbackState.repeatMode != RepeatModeOption.OFF
                    val repeatIcon = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    val repeatTint by animateColorAsState(
                        targetValue = if (repeatActive) palette.primaryGlow else TextSecondary,
                        animationSpec = tween(200),
                        label = "fp_repeat_tint"
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCycleRepeat()
                            },
                            modifier = Modifier.testTag("full_player_repeat_button")
                        ) {
                            Icon(
                                imageVector = repeatIcon,
                                contentDescription = stringResource(R.string.cd_repeat),
                                tint = repeatTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (repeatActive) palette.primaryGlow else Color.Transparent)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 5. Sleek Bottom Utility Pill Dock (Sound Studio | Lyrics | Visualizer | Queue)
            GlassSurface(
                shape = RoundedCornerShape(50),
                backgroundColor = BgGlass.copy(alpha = 0.72f),
                borderTopAlpha = 0.16f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sound Studio button with glowing active dot when DSP effects active
                    val studioInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (fxActive) palette.primaryGlow.copy(alpha = 0.16f) else Color.Transparent
                            )
                            .clickable(
                                interactionSource = studioInteraction,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenEffects()
                            }
                            .pressScale(studioInteraction, 0.92f)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("full_player_effects_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = stringResource(R.string.action_effects),
                                    tint = if (fxActive) palette.primaryGlow else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (fxActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-2).dp)
                                            .clip(CircleShape)
                                            .background(palette.primaryGlow)
                                    )
                                }
                            }
                            Text(
                                text = "Studio",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = if (fxActive) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (fxActive) TextPrimary else TextSecondary
                            )
                        }
                    }

                    // Lyrics toggle
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            mode = if (mode == PlayerSurfaceMode.LYRICS) PlayerSurfaceMode.STAGE else PlayerSurfaceMode.LYRICS
                        },
                        modifier = Modifier.testTag("full_player_lyrics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = stringResource(R.string.action_lyrics),
                            tint = if (mode == PlayerSurfaceMode.LYRICS) palette.primaryGlow else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Full-screen Visualizer trigger
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenFullVisualizer()
                        },
                        modifier = Modifier.testTag("full_player_dock_visualizer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = stringResource(R.string.action_visualizer),
                            tint = if (mode == PlayerSurfaceMode.WAVE) palette.secondaryGlow else TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // Queue button
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenQueue()
                        },
                        modifier = Modifier.testTag("full_player_queue_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = stringResource(R.string.action_queue),
                            tint = TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerModeSegmentedControl(
    selectedMode: PlayerSurfaceMode,
    accentColor: Color,
    onSelect: (PlayerSurfaceMode) -> Unit
) {
    val modes = PlayerSurfaceMode.entries
    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)
    val itemWidth = 64.dp
    val pillPadding = 3.dp
    val indicatorOffset by animateDpAsState(
        targetValue = itemWidth * selectedIndex,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 440f
        ),
        label = "fp_segment_offset"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
                ),
                shape = RoundedCornerShape(50)
            )
            .padding(pillPadding)
    ) {
        // Animated sliding indicator pill
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(itemWidth)
                .height(30.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = accentColor.copy(alpha = 0.45f),
                    spotColor = accentColor.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.90f), accentColor.copy(alpha = 0.68f))
                    )
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            modes.forEach { tab ->
                val isSelected = tab == selectedMode
                val tag = when (tab) {
                    PlayerSurfaceMode.STAGE -> "full_player_stage_tab"
                    PlayerSurfaceMode.LYRICS -> "full_player_lyrics_tab"
                    PlayerSurfaceMode.WAVE -> "full_player_wave_tab"
                }
                Box(
                    modifier = Modifier
                        .width(itemWidth)
                        .height(30.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelect(tab) }
                        .testTag(tag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableCinemaArtwork(
    trackKey: String?,
    artworkUri: String?,
    glowPrimary: Color,
    glowSecondary: Color,
    bassEnergy: Float,
    isPlaying: Boolean,
    scaleMultiplier: Float,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val dragX by animateFloatAsState(
        targetValue = if (isDragging) rawDragX else 0f,
        animationSpec = if (isDragging) tween(0) else spring(
            dampingRatio = 0.72f,
            stiffness = 380f
        ),
        label = "fp_art_drag"
    )
    val tiltDeg = (dragX / 36f).coerceIn(-9f, 9f)
    val dragFade = (1f - abs(dragX) / 560f).coerceIn(0.68f, 1f)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Soft radial vinyl halo glow reacting gently to bass
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(if (isPlaying) 1.06f + bassEnergy * 0.08f else 0.94f)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to glowPrimary.copy(alpha = (0.34f + bassEnergy * 0.20f).coerceAtMost(0.55f)),
                            0.55f to glowSecondary.copy(alpha = (0.14f + bassEnergy * 0.10f).coerceAtMost(0.28f)),
                            1.0f to Color.Transparent
                        ),
                        radius = size.maxDimension * 0.62f
                    )
                }
        )

        AnimatedContent(
            targetState = trackKey to artworkUri,
            transitionSpec = {
                (fadeIn(tween(340)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.76f)))
                    .togetherWith(fadeOut(tween(200)) + scaleOut(targetScale = 0.94f))
            },
            label = "fp_cinema_art",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = dragX
                    rotationZ = tiltDeg
                    scaleX = scaleMultiplier
                    scaleY = scaleMultiplier
                    alpha = dragFade
                }
                .pointerInput(trackKey) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            val threshold = 110f
                            val delta = rawDragX
                            isDragging = false
                            rawDragX = 0f
                            if (delta < -threshold) onNext()
                            else if (delta > threshold) onPrevious()
                        },
                        onDragCancel = {
                            isDragging = false
                            rawDragX = 0f
                        },
                        onHorizontalDrag = { _, delta ->
                            rawDragX += delta * 0.85f
                        }
                    )
                }
        ) { (_, artUri) ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (isPlaying) 28.dp else 14.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = Color.Black.copy(alpha = 0.65f),
                        spotColor = glowPrimary.copy(alpha = if (isPlaying) 0.55f else 0.25f)
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.26f),
                                Color.White.copy(alpha = 0.06f),
                                glowPrimary.copy(alpha = 0.18f)
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
            ) {
                ArtworkImage(
                    artworkUri = artUri,
                    targetSizePx = 1024,
                    shape = RoundedCornerShape(28.dp),
                    showInnerRim = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun EmbeddedWaveStage(
    frame: VisualizerFrame,
    style: VisualizerStyle,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    onChangeStyle: (VisualizerStyle) -> Unit,
    onExpandFullscreen: () -> Unit
) {
    val styles = remember { VisualizerStyle.entries }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassSurface(
            shape = RoundedCornerShape(28.dp),
            backgroundColor = BgCard.copy(alpha = 0.58f),
            glowTint = primaryColor.copy(alpha = 0.55f),
            onClick = {
                val idx = styles.indexOf(style)
                onChangeStyle(styles[(idx + 1).coerceAtLeast(0) % styles.size])
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AudioVisualizerCanvas(
                    frame = frame,
                    style = style,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    tertiaryColor = tertiaryColor,
                    isMini = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                )

                // Top-left style badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = style.label.uppercase(),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Top-right fullscreen expand button
                Surface(
                    onClick = onExpandFullscreen,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Expand Visualizer",
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Live Frequency Energy Micro-Bars bottom-left
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EnergyMiniMeter("BASS", frame.bassEnergy, primaryColor, Modifier.weight(1f))
                    EnergyMiniMeter("MID", frame.midEnergy, secondaryColor, Modifier.weight(1f))
                    EnergyMiniMeter("HIGH", frame.highEnergy, tertiaryColor, Modifier.weight(1f))
                }
            }
        }

        // Quick style chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            listOf(
                VisualizerStyle.SPECTRUM_BARS,
                VisualizerStyle.CIRCULAR_SPECTRUM,
                VisualizerStyle.WAVEFORM,
                VisualizerStyle.MIRRORED_SPECTRUM
            ).forEach { opt ->
                val selected = opt == style
                Surface(
                    onClick = { onChangeStyle(opt) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) primaryColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(
                        0.8.dp,
                        if (selected) primaryColor.copy(alpha = 0.65f) else SubtleBorder
                    )
                ) {
                    Text(
                        text = opt.label,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) TextPrimary else TextSecondary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EnergyMiniMeter(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val smoothed by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = tween(75),
        label = "fp_energy_$label"
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            color = TextMuted,
            letterSpacing = 0.6.sp
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(smoothed)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun FavoriteBurstButton(
    isFavorite: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var burstTrigger by remember { mutableIntStateOf(0) }
    var burstActive by remember { mutableStateOf(false) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            burstActive = true
            delay(460)
            burstActive = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "fp_fav_scale"
    )
    val burstProgress by animateFloatAsState(
        targetValue = if (burstActive) 1f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "fp_fav_burst"
    )

    Box(
        modifier = modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        if (burstActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension * 0.48f
                val count = 8
                for (i in 0 until count) {
                    val angle = (i * (2.0 * PI / count))
                    val r = maxR * (0.35f + burstProgress * 0.65f)
                    val pt = Offset(
                        center.x + (cos(angle) * r).toFloat(),
                        center.y + (sin(angle) * r).toFloat()
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - burstProgress).coerceIn(0f, 1f)),
                        radius = (3.2.dp.toPx() * (1f - burstProgress * 0.6f)).coerceAtLeast(1f),
                        center = pt
                    )
                }
            }
        }

        IconButton(
            onClick = {
                if (!isFavorite) burstTrigger++
                onClick()
            },
            modifier = Modifier.scale(scale)
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) accentColor else TextSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun GlowingTrackScrubber(
    fraction: Float,
    isDragging: Boolean,
    dragLabel: String,
    primaryColor: Color,
    secondaryColor: Color,
    onScrubChange: (Float) -> Unit,
    onScrubFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val clamped = fraction.coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 6.5.dp else 4.dp,
        animationSpec = spring(stiffness = 480f),
        label = "fp_scrub_h"
    )
    val thumbRadius by animateFloatAsState(
        targetValue = if (isDragging) 1.38f else 1.0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "fp_scrub_thumb"
    )

    Box(modifier = modifier.height(34.dp), contentAlignment = Alignment.Center) {
        // Floating timestamp tooltip while scrubbing
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            val density = LocalDensity.current
            val tooltipWidthPx = with(density) { 58.dp.toPx() }
            val rawX = (clamped * widthPx - tooltipWidthPx / 2f).coerceIn(0f, (widthPx - tooltipWidthPx).coerceAtLeast(0f))
            Surface(
                shape = RoundedCornerShape(50),
                color = BgCard.copy(alpha = 0.94f),
                border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.65f)),
                modifier = Modifier.offset { IntOffset(rawX.roundToInt(), with(density) { (-18).dp.roundToPx() }) }
            ) {
                Text(
                    text = dragLabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onScrubChange(f)
                        onScrubFinish()
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onScrubChange(f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val f = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onScrubChange(f)
                        },
                        onDragEnd = onScrubFinish,
                        onDragCancel = onScrubFinish
                    )
                }
        ) {
            val h = trackHeight.toPx()
            val cy = size.height / 2f
            val r = h / 2f
            val activeW = (size.width * clamped).coerceIn(0f, size.width)

            // Inactive frosted track
            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(0f, cy - r),
                size = Size(size.width, h),
                cornerRadius = CornerRadius(r, r)
            )

            // Soft glow aura beneath active bar
            if (activeW > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(primaryColor.copy(alpha = 0.34f), secondaryColor.copy(alpha = 0.34f))
                    ),
                    topLeft = Offset(0f, cy - h * 1.4f),
                    size = Size(activeW, h * 2.8f),
                    cornerRadius = CornerRadius(h, h)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                    topLeft = Offset(0f, cy - r),
                    size = Size(activeW, h),
                    cornerRadius = CornerRadius(r, r)
                )
            }

            // Glowing white thumb
            val thumbCenter = Offset(activeW.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx()), cy)
            val baseRadius = 6.dp.toPx() * thumbRadius
            drawCircle(
                color = primaryColor.copy(alpha = if (isDragging) 0.42f else 0.24f),
                radius = baseRadius * 1.9f,
                center = thumbCenter
            )
            drawCircle(
                color = Color.White,
                radius = baseRadius,
                center = thumbCenter
            )
        }
    }
}

@Composable
private fun PlayPauseBloomButton(
    isPlaying: Boolean,
    bassEnergy: Float,
    primaryColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val infinite = rememberInfiniteTransition(label = "fp_play_bloom")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fp_bloom_pulse"
    )
    val haloScale = if (isPlaying) 1.06f + pulse * 0.08f + bassEnergy * 0.14f else 0.96f

    Box(
        modifier = modifier.size(86.dp),
        contentAlignment = Alignment.Center
    ) {
        // Ambient bass-reactive radial bloom halo
        Box(
            modifier = Modifier
                .size(84.dp)
                .scale(haloScale)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to primaryColor.copy(alpha = if (isPlaying) 0.48f else 0.16f),
                            0.60f to secondaryColor.copy(alpha = if (isPlaying) 0.18f else 0.04f),
                            1.0f to Color.Transparent
                        )
                    )
                }
        )

        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .size(72.dp)
                .pressScale(interactionSource, 0.90f)
                .shadow(
                    elevation = if (isPlaying) 22.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = primaryColor.copy(alpha = 0.55f),
                    spotColor = secondaryColor.copy(alpha = 0.45f)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(primaryColor, secondaryColor)
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (fadeIn(tween(150)) + scaleIn(initialScale = 0.76f, animationSpec = spring(dampingRatio = 0.6f)))
                            .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.76f))
                    },
                    label = "fp_play_morph"
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
    }
}

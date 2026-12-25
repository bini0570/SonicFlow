package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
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
import com.example.ui.components.pressScale
import com.example.ui.components.rememberArtworkPalette
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.visualizer.AudioVisualizerCanvas
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private enum class PlayerSurfaceMode {
    PLAYER,
    LYRICS
}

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
    onRetryOnlineLyrics: () -> Unit = {},
    liveFxActive: Boolean = false,
    onOpenLiveFx: () -> Unit = {}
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

    var mode by remember { mutableStateOf(PlayerSurfaceMode.PLAYER) }

    val infinite = rememberInfiniteTransition(label = "fp_ambient")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "fp_drift"
    )
    val bassScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) (1f + visualizerFrame.bassEnergy * 0.028f) else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "fp_art_scale"
    )

    var verticalSwipeDelta by remember { mutableFloatStateOf(0f) }

    val nextTrack = remember(playbackState.queue, playbackState.currentQueueIndex) {
        val nextIdx = playbackState.currentQueueIndex + 1
        playbackState.queue.getOrNull(nextIdx)
    }
    val afterNextTrack = remember(playbackState.queue, playbackState.currentQueueIndex) {
        val afterIdx = playbackState.currentQueueIndex + 2
        playbackState.queue.getOrNull(afterIdx)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BgSecondary,
                        BgMain,
                        Color(0xFFDADAE1)
                    )
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (verticalSwipeDelta > 130f) onClose()
                        verticalSwipeDelta = 0f
                    },
                    onDragCancel = { verticalSwipeDelta = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalSwipeDelta += dragAmount }
                )
            }
            .testTag("full_player_root")
    ) {
        // Soft blurred artwork mist + subtle atmospheric bottom glow
        if (track?.artworkUriString != null) {
            ArtworkImage(
                artworkUri = track.artworkUriString,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(72.dp)
                    .alpha(if (mode == PlayerSurfaceMode.LYRICS) 0.22f else 0.18f),
                shape = RoundedCornerShape(0.dp)
            )
        }

        // Subtle central vertical frosted ribbon (signature silhouette from reference design)
        Box(
            modifier = Modifier
                .width(248.dp)
                .fillMaxHeight()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TextPrimary.copy(alpha = 0.14f),
                            TextPrimary.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val cx = size.width * (0.5f + 0.07f * cos(drift))
                    val cy = size.height * (0.82f + 0.03f * sin(drift))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.secondaryGlow.copy(alpha = 0.20f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = size.maxDimension * 0.50f
                        ),
                        radius = size.maxDimension * 0.50f,
                        center = Offset(cx, cy)
                    )
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal Top Bar: < Back + Player/Lyrics Switch + Visualizer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("full_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_close_player),
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Mode Switch: Player vs Lyrics
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BgCard.copy(alpha = 0.78f))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isPlayer = mode == PlayerSurfaceMode.PLAYER
                    Surface(
                        onClick = { mode = PlayerSurfaceMode.PLAYER },
                        shape = RoundedCornerShape(50),
                        color = if (isPlayer) themePrimary else Color.Transparent
                    ) {
                        Text(
                            text = "Player",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isPlayer) Color.White else TextSecondary,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        onClick = { mode = PlayerSurfaceMode.LYRICS },
                        shape = RoundedCornerShape(50),
                        color = if (!isPlayer) themePrimary else Color.Transparent,
                        modifier = Modifier.testTag("full_player_lyrics_tab")
                    ) {
                        Text(
                            text = "Lyrics",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (!isPlayer) Color.White else TextSecondary,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenFullVisualizer,
                    modifier = Modifier.testTag("full_player_visualizer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.action_visualizer),
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (mode == PlayerSurfaceMode.LYRICS) {
                LyricsView(
                    lyrics = lyrics,
                    positionMs = playbackState.positionMs,
                    showOfflineBadge = settings.showLyricsOfflineBadge,
                    accentColor = themePrimary,
                    onSeekTo = onSeekTo,
                    onAdjustOffset = onAdjustLyricsOffset,
                    onSaveLyrics = onSaveLyrics,
                    lyricsUiState = lyricsUiState,
                    onRetryOnline = onRetryOnlineLyrics,
                    modifier = Modifier.weight(1f)
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val availH = maxHeight
                    val isCompactHeight = availH < 520.dp
                    val isUltraCompact = availH < 450.dp
                    val scrubberSize = when {
                        isUltraCompact -> 148.dp
                        isCompactHeight -> 200.dp
                        else -> 268.dp
                    }
                    val discSize = when {
                        isUltraCompact -> 122.dp
                        isCompactHeight -> 166.dp
                        else -> 226.dp
                    }
                    val stackBoxHeight = when {
                        isUltraCompact -> 162.dp
                        isCompactHeight -> 232.dp
                        else -> 324.dp
                    }
                    val midOffset = when {
                        isUltraCompact -> (-22).dp
                        isCompactHeight -> (-32).dp
                        else -> (-50).dp
                    }
                    val backOffset = when {
                        isUltraCompact -> (-36).dp
                        isCompactHeight -> (-54).dp
                        else -> (-84).dp
                    }
                    val playBtnSize = if (isUltraCompact) 58.dp else 72.dp

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.weight(0.18f))

                        val duration = playbackState.durationMs.coerceAtLeast(1L)
                        var isDragging by remember { mutableStateOf(false) }
                        var dragPosMs by remember { mutableFloatStateOf(0f) }
                        val frac = if (isDragging) {
                            (dragPosMs / duration.toFloat()).coerceIn(0f, 1f)
                        } else {
                            (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                        }

                        // Stacked Circular Vinyl Discs + Curved Bottom Arc Seek Slider
                        var horizDrag by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(stackBoxHeight),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            // Backmost stacked circular disc (queue +2 or subtle frosted vinyl shadow)
                            Box(
                                modifier = Modifier
                                    .offset(y = backOffset)
                                    .size(discSize * 0.87f)
                                    .shadow(16.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                                    .clip(CircleShape)
                                    .background(Color(0xFF24242A))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            ) {
                                if (afterNextTrack?.artworkUriString != null) {
                                    ArtworkImage(
                                        artworkUri = afterNextTrack.artworkUriString,
                                        modifier = Modifier.fillMaxSize().alpha(0.75f),
                                        shape = CircleShape
                                    )
                                }
                            }

                            // Middle stacked circular disc (Playing Next)
                            Box(
                                modifier = Modifier
                                    .offset(y = midOffset)
                                    .size(discSize * 0.95f)
                                    .shadow(20.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.30f))
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1A20))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                if (nextTrack?.artworkUriString != null) {
                                    ArtworkImage(
                                        artworkUri = nextTrack.artworkUriString,
                                        modifier = Modifier.fillMaxSize().alpha(0.85f),
                                        shape = CircleShape
                                    )
                                }
                                if (nextTrack != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.48f))
                                            .padding(top = 10.dp, bottom = 5.dp, start = 16.dp, end = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Playing Next: ${nextTrack.title}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White.copy(alpha = 0.94f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Active Main Circular Disc + Interactive Curved Bottom Arc Scrubber
                            Box(
                                modifier = Modifier.size(scrubberSize),
                                contentAlignment = Alignment.Center
                            ) {
                                // Curved lower semicircle progress scrubber around the circular disc
                                CurvedArcProgressScrubber(
                                    value = frac,
                                    onValueChange = { f ->
                                        isDragging = true
                                        dragPosMs = f * duration.toFloat()
                                    },
                                    onValueChangeFinished = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSeekTo(dragPosMs.toLong())
                                        isDragging = false
                                    },
                                    activeColor = themePrimary,
                                    trackColor = Color(0xFFBEBEC8),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("full_player_seek_slider")
                                )

                                // Active Circular Artwork Disc
                                AnimatedContent(
                                    targetState = track?.uriString to track?.artworkUriString,
                                    transitionSpec = {
                                        (fadeIn(tween(320)) + scaleIn(initialScale = 0.93f, animationSpec = tween(320)))
                                            .togetherWith(
                                                fadeOut(tween(200)) + scaleOut(targetScale = 0.96f, animationSpec = tween(200))
                                            )
                                    },
                                    label = "fp_artwork_transition",
                                    modifier = Modifier
                                        .size(discSize)
                                        .scale(bassScale)
                                        .pointerInput(track?.uriString) {
                                            detectHorizontalDragGestures(
                                                onDragEnd = {
                                                    if (horizDrag < -90f) onNext()
                                                    else if (horizDrag > 90f) onPrevious()
                                                    horizDrag = 0f
                                                },
                                                onDragCancel = { horizDrag = 0f },
                                                onHorizontalDrag = { _, delta -> horizDrag += delta }
                                            )
                                        }
                                ) { (_, artUri) ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .shadow(
                                                elevation = 24.dp,
                                                shape = CircleShape,
                                                ambientColor = Color.Black.copy(alpha = 0.35f),
                                                spotColor = palette.primaryGlow.copy(alpha = 0.35f)
                                            )
                                            .clip(CircleShape)
                                            .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                                    ) {
                                        ArtworkImage(
                                            artworkUri = artUri,
                                            modifier = Modifier.fillMaxSize(),
                                            shape = CircleShape
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        // Centered crisp timestamp readout (03:16 / 5:27)
                        val pos = if (isDragging) dragPosMs.toLong() else playbackState.positionMs
                        Text(
                            text = "${formatDuration(pos)} / ${formatDuration(playbackState.durationMs)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp
                            ),
                            color = if (isDragging) themePrimary else TextPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.weight(0.25f))

                // Song Title + Artist + Live FX quick launch pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedContent(
                        targetState = track,
                        transitionSpec = { fadeIn(tween(240)).togetherWith(fadeOut(tween(160))) },
                        modifier = Modifier.weight(1f),
                        label = "fp_title_transition"
                    ) { current ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = current?.title ?: "",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("full_player_song_title")
                            )
                            Text(
                                text = current?.artist ?: "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val liveFxBg by animateColorAsState(
                        targetValue = if (liveFxActive) themePrimary else BgCard.copy(alpha = 0.88f),
                        animationSpec = tween(220),
                        label = "fp_live_fx_bg"
                    )
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenLiveFx()
                        },
                        shape = RoundedCornerShape(50),
                        color = liveFxBg,
                        border = BorderStroke(
                            1.dp,
                            if (liveFxActive) themePrimary else SubtleBorder
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("full_player_live_fx_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = stringResource(R.string.action_live_fx),
                                tint = if (liveFxActive) Color.White else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Live FX",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (liveFxActive) Color.White else TextPrimary
                            )
                        }
                    }
                }

                // Subtle optional inline visualizer (Spectrum · Waveform · Bars)
                if (settings.showMiniVisualizerInPlayer && !isUltraCompact) {
                    Spacer(Modifier.height(if (isCompactHeight) 6.dp else 10.dp))
                    val visModes = remember {
                        listOf(VisualizerStyle.SPECTRUM_BARS, VisualizerStyle.WAVEFORM, VisualizerStyle.BARS)
                    }
                    Surface(
                        onClick = {
                            val idx = visModes.indexOf(settings.visualizerStyle)
                            val next = visModes[(idx + 1).coerceAtLeast(0) % visModes.size]
                            onChangeVisualizerStyle(next)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = BgCard.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("full_player_mini_visualizer")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCompactHeight) 36.dp else 48.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            AudioVisualizerCanvas(
                                frame = visualizerFrame,
                                style = settings.visualizerStyle,
                                primaryColor = themePrimary,
                                secondaryColor = themeSecondary,
                                isMini = true
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (isUltraCompact) 6.dp else 14.dp))

                // Main Transport Row matching screenshot: Shuffle · Previous · Jet-Black Play/Pause · Next · Repeat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val shuffleTint by animateColorAsState(
                        targetValue = if (playbackState.shuffleEnabled) themePrimary else TextSecondary,
                        label = "shf"
                    )
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.testTag("full_player_shuffle_button")
                    ) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle),
                            tint = shuffleTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val prevInt = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevious()
                        },
                        interactionSource = prevInt,
                        modifier = Modifier
                            .pressScale(prevInt, 0.90f)
                            .testTag("full_player_prev_button")
                    ) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous),
                            tint = TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    val playInt = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        },
                        interactionSource = playInt,
                        shape = CircleShape,
                        color = themePrimary,
                        modifier = Modifier
                            .size(playBtnSize)
                            .pressScale(playInt, 0.93f)
                            .shadow(
                                18.dp,
                                CircleShape,
                                ambientColor = themePrimary.copy(alpha = 0.40f),
                                spotColor = themePrimary.copy(alpha = 0.40f)
                            )
                            .testTag("full_player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = playbackState.isPlaying,
                                transitionSpec = {
                                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f))
                                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.8f))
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

                    val nextInt = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        },
                        interactionSource = nextInt,
                        modifier = Modifier
                            .pressScale(nextInt, 0.90f)
                            .testTag("full_player_next_button")
                    ) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next),
                            tint = TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    val repeatActive = playbackState.repeatMode != RepeatModeOption.OFF
                    val repeatIcon = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    val repeatTint by animateColorAsState(
                        targetValue = if (repeatActive) themePrimary else TextSecondary,
                        label = "rpt"
                    )
                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.testTag("full_player_repeat_button")
                    ) {
                        Icon(
                            repeatIcon,
                            contentDescription = stringResource(R.string.cd_repeat),
                            tint = repeatTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Secondary Controls: Favorite · Queue · Effects · Lyrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isFav = track != null && track.uriString in favoriteUris
                    val favScale by animateFloatAsState(
                        targetValue = if (isFav) 1.15f else 1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                        label = "fp_fav"
                    )
                    IconButton(
                        onClick = {
                            if (track != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFavorite(track.uriString)
                            }
                        },
                        modifier = Modifier
                            .scale(favScale)
                            .testTag("full_player_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) AccentRose else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenQueue,
                        modifier = Modifier.testTag("full_player_queue_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = stringResource(R.string.action_queue),
                            tint = TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val fxActive = effectsState.hasAnyActiveEffect()
                    IconButton(
                        onClick = onOpenEffects,
                        modifier = Modifier.testTag("full_player_effects_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = stringResource(R.string.action_effects),
                            tint = if (fxActive) themePrimary else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = { mode = PlayerSurfaceMode.LYRICS },
                        modifier = Modifier.testTag("full_player_lyrics_button")
                    ) {
                        Icon(
                            Icons.Rounded.Lyrics,
                            contentDescription = stringResource(R.string.action_lyrics),
                            tint = TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurvedArcProgressScrubber(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val clampedValue = value.coerceIn(0f, 1f)

    fun pointToFraction(offset: Offset, size: IntSize): Float {
        if (size.width <= 0 || size.height <= 0) return clampedValue
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val dx = offset.x - cx
        val dy = offset.y - cy
        var deg = (atan2(dy, dx) * (180.0 / PI)).toFloat()
        if (deg < 0f) deg += 360f
        // Bottom arc spans 165 deg (left) counter-clockwise through 90 deg (bottom) to 15 deg (right)
        val normalized = when {
            deg in 15f..165f -> (165f - deg) / 150f
            deg > 165f && deg <= 270f -> 0f
            else -> 1f
        }
        return normalized.coerceIn(0f, 1f)
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onValueChange(pointToFraction(offset, boxSize))
                    onValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onValueChange(pointToFraction(offset, boxSize))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        onValueChange(pointToFraction(change.position, boxSize))
                    },
                    onDragEnd = { onValueChangeFinished() },
                    onDragCancel = { onValueChangeFinished() }
                )
            }
    ) {
        val inset = 10.dp.toPx()
        val arcDiameter = (size.minDimension - inset * 2f).coerceAtLeast(10f)
        val topLeft = Offset((size.width - arcDiameter) * 0.5f, (size.height - arcDiameter) * 0.5f)
        val arcSize = Size(arcDiameter, arcDiameter)
        val radius = arcDiameter * 0.5f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)

        // Inactive lower semicircle arc (from 165 deg left to 15 deg right)
        drawArc(
            color = trackColor,
            startAngle = 165f,
            sweepAngle = -150f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Active dark progress arc
        if (clampedValue > 0.005f) {
            drawArc(
                color = activeColor,
                startAngle = 165f,
                sweepAngle = -150f * clampedValue,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Thumb circle along the bottom arc
        val thetaRad = ((165f - 150f * clampedValue) * (PI / 180.0)).toFloat()
        val thumbCenter = Offset(
            x = center.x + radius * cos(thetaRad),
            y = center.y + radius * sin(thetaRad)
        )
        drawCircle(
            color = Color.White,
            radius = 6.dp.toPx(),
            center = thumbCenter
        )
        drawCircle(
            color = activeColor,
            radius = 6.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 2.2.dp.toPx())
        )
    }
}

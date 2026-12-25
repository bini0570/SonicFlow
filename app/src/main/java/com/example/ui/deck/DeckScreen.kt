package com.example.ui.deck

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.RepeatModeOption
import com.example.model.VisualizerFrame
import com.example.ui.ArtworkBox
import com.example.ui.EmptyPoster
import com.example.ui.Hairline
import com.example.ui.StatusLed
import com.example.ui.tactilePress
import com.example.ui.theme.BoneInk
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonLine
import com.example.ui.theme.CarbonLineStrong
import com.example.ui.theme.CarbonRaised
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.PewterInk
import com.example.ui.theme.SlateInk
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import java.util.Locale

@Composable
fun DeckScreen(
    hasPermission: Boolean,
    isScanning: Boolean,
    tracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    visualizerFrame: VisualizerFrame,
    favoriteUris: Set<String>,
    showQualityBadge: Boolean,
    onRequestPermission: () -> Unit,
    onOpenFile: () -> Unit,
    onPlayList: (List<AudioTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenQueue: () -> Unit,
    onRegisterVisualizer: () -> Unit,
    onUnregisterVisualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBg)
    ) {
        when {
            !hasPermission -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyPoster(
                        title = "ALLOW AUDIO",
                        actionLabel = "ALLOW",
                        onAction = onRequestPermission,
                        secondaryLabel = "OPEN FILE",
                        onSecondary = onOpenFile
                    )
                }
            }

            isScanning && tracks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ScanningPoster(accent = accent)
                }
            }

            tracks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyPoster(
                        title = "NO TRACKS",
                        actionLabel = "OPEN FILE",
                        onAction = onOpenFile
                    )
                }
            }

            else -> {
                DisposableEffect(Unit) {
                    onRegisterVisualizer()
                    onDispose { onUnregisterVisualizer() }
                }

                ActiveDeck(
                    tracks = tracks,
                    playbackState = playbackState,
                    effectsState = effectsState,
                    visualizerFrame = visualizerFrame,
                    favoriteUris = favoriteUris,
                    showQualityBadge = showQualityBadge,
                    accent = accent,
                    onPlayList = onPlayList,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onSeekTo = onSeekTo,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onToggleFavorite = onToggleFavorite,
                    onOpenLyrics = onOpenLyrics,
                    onOpenVisualizer = onOpenVisualizer,
                    onOpenMixer = onOpenMixer,
                    onOpenQueue = onOpenQueue
                )
            }
        }
    }
}

@Composable
private fun ScanningPoster(accent: Color) {
    val transition = rememberInfiniteTransition(label = "scan")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_bar"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CarbonLine, RoundedCornerShape(4.dp))
            .background(CarbonSurface)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusLed(active = true, color = accent, size = 7.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "MEDIA INDEX",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = PewterInk
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "SCANNING",
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = DisplayFont),
            color = BoneInk
        )
        Spacer(Modifier.height(20.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
        ) {
            drawRect(color = CarbonLineStrong, size = size)
            val segW = size.width * 0.34f
            val x = -segW + (size.width + segW) * progress
            drawRect(
                color = accent,
                topLeft = Offset(x.coerceAtLeast(0f), 0f),
                size = Size(
                    width = (x + segW).coerceAtMost(size.width) - x.coerceAtLeast(0f),
                    height = size.height
                )
            )
        }
    }
}

@Composable
private fun ActiveDeck(
    tracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    visualizerFrame: VisualizerFrame,
    favoriteUris: Set<String>,
    showQualityBadge: Boolean,
    accent: Color,
    onPlayList: (List<AudioTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenQueue: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val deckTracks = remember(playbackState.queue, tracks) {
        if (playbackState.queue.isNotEmpty()) playbackState.queue else tracks
    }

    val activeIndex = remember(deckTracks, playbackState.currentTrack, playbackState.currentQueueIndex) {
        val current = playbackState.currentTrack
        when {
            playbackState.queue.isNotEmpty() && playbackState.currentQueueIndex in deckTracks.indices ->
                playbackState.currentQueueIndex
            current != null ->
                deckTracks.indexOfFirst { it.uriString == current.uriString }.coerceAtLeast(0)
            else -> 0
        }
    }

    val activeTrack = deckTracks.getOrNull(activeIndex) ?: playbackState.currentTrack ?: return
    val isPlaying = playbackState.isPlaying
    val isFavorite = favoriteUris.contains(activeTrack.uriString)
    val durationMs = playbackState.durationMs.takeIf { it > 0L } ?: activeTrack.durationMs.coerceAtLeast(0L)
    val positionMs = playbackState.positionMs.coerceIn(0L, durationMs.coerceAtLeast(1L))
    var showRemaining by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(
        initialPage = activeIndex.coerceIn(0, (deckTracks.size - 1).coerceAtLeast(0)),
        pageCount = { deckTracks.size }
    )

    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var awaitingUserSettle by remember { mutableStateOf(false) }

    val currentActiveIndex by rememberUpdatedState(activeIndex)
    val currentHasQueue by rememberUpdatedState(playbackState.queue.isNotEmpty())
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentOnPlayList by rememberUpdatedState(onPlayList)

    LaunchedEffect(isDragged) {
        if (isDragged) awaitingUserSettle = true
    }

    // Sync pager when playback changes from player controls or auto-advance.
    LaunchedEffect(activeIndex, deckTracks.size) {
        val target = activeIndex.coerceIn(0, (deckTracks.size - 1).coerceAtLeast(0))
        if (!awaitingUserSettle && !pagerState.isScrollInProgress && pagerState.currentPage != target) {
            if (abs(pagerState.currentPage - target) > 2) {
                pagerState.scrollToPage(target)
            } else {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    // Dispatch track switch only after a user-initiated swipe settles.
    LaunchedEffect(deckTracks) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, scrolling) ->
                if (!scrolling && awaitingUserSettle) {
                    awaitingUserSettle = false
                    val expected = currentActiveIndex
                    if (page in deckTracks.indices && page != expected) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        when {
                            currentHasQueue && page == expected + 1 -> currentOnNext()
                            currentHasQueue && page == expected - 1 -> currentOnPrevious()
                            else -> currentOnPlayList(deckTracks, page)
                        }
                    }
                }
            }
    }

    val spinRotation by rememberInfiniteTransition(label = "spindle").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spindle_deg"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp, bottom = 10.dp)
    ) {
        // 3D Swipeable Cover Deck
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            val maxSquare = (maxHeight - 4.dp).coerceAtLeast(120.dp)
            val horizPad = ((maxWidth - maxSquare) / 2f).coerceAtLeast(36.dp)
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = horizPad),
                pageSpacing = 14.dp,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val track = deckTracks[page]
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                val clampedOffset = abs(pageOffset).coerceIn(0f, 1f)
                val isCentered = page == pagerState.currentPage
                val cardPlaying = isCentered && isPlaying

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val scale = lerp(1f, 0.86f, clampedOffset)
                            scaleX = scale
                            scaleY = scale
                            alpha = lerp(1f, 0.46f, clampedOffset)
                            rotationY = (pageOffset * -11f).coerceIn(-12f, 12f)
                            cameraDistance = 14f * density
                        }
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CoverCard(
                        track = track,
                        index = page,
                        totalCount = deckTracks.size,
                        isCurrent = isCentered,
                        isPlaying = cardPlaying,
                        spindleDegrees = if (cardPlaying) spinRotation else 0f,
                        spectrum = visualizerFrame.spectrum,
                        showQualityBadge = showQualityBadge,
                        accent = accent,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Title + Favorite + Artist / FX Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeTrack.title.uppercase(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 28.sp,
                        letterSpacing = (-0.9).sp
                    ),
                    color = BoneInk,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .basicMarquee(iterations = Int.MAX_VALUE)
                )
                Spacer(Modifier.width(12.dp))
                FavoriteToggleButton(
                    isFavorite = isFavorite,
                    accent = accent,
                    onClick = { onToggleFavorite(activeTrack.uriString) }
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = activeTrack.artist.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFont,
                        letterSpacing = 0.7.sp
                    ),
                    color = PewterInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val fxActive = effectsState.hasAnyActiveEffect()
                val fxLabel = remember(effectsState) { buildCompactFxLabel(effectsState) }
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = if (fxActive) accent.copy(alpha = 0.14f) else CarbonSurface,
                    border = BorderStroke(
                        1.dp,
                        if (fxActive) accent else CarbonLine
                    ),
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenMixer()
                    }
                ) {
                    Text(
                        text = fxLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFont,
                            fontWeight = if (fxActive) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.8.sp
                        ),
                        color = if (fxActive) accent else SlateInk,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Interactive Dot-Matrix Waveform Scrubber
        WaveformScrubber(
            trackSeed = activeTrack.uriString.hashCode(),
            positionMs = positionMs,
            durationMs = durationMs,
            showRemaining = showRemaining,
            accent = accent,
            onSeekTo = onSeekTo,
            onToggleRemaining = { showRemaining = !showRemaining },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        Spacer(Modifier.height(14.dp))

        // Machined Hardware Transport Strip
        Hairline(color = CarbonLine)
        TransportStrip(
            isPlaying = isPlaying,
            shuffleEnabled = playbackState.shuffleEnabled,
            repeatMode = playbackState.repeatMode,
            bassEnergy = visualizerFrame.bassEnergy,
            accent = accent,
            onToggleShuffle = onToggleShuffle,
            onPrevious = onPrevious,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            onCycleRepeat = onCycleRepeat
        )
        Hairline(color = CarbonLine)

        Spacer(Modifier.height(12.dp))

        // Bottom Quick-Action Key Strip
        ActionKeyStrip(
            queueCount = deckTracks.size,
            fxActive = effectsState.hasAnyActiveEffect(),
            accent = accent,
            onOpenLyrics = onOpenLyrics,
            onOpenVisualizer = onOpenVisualizer,
            onOpenMixer = onOpenMixer,
            onOpenQueue = onOpenQueue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun CoverCard(
    track: AudioTrack,
    index: Int,
    totalCount: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    spindleDegrees: Float,
    spectrum: FloatArray,
    showQualityBadge: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    val rimColor by animateColorAsState(
        targetValue = if (isPlaying) accent.copy(alpha = 0.72f) else CarbonLineStrong,
        animationSpec = tween(220),
        label = "cover_rim"
    )
    val badgeText = track.qualityBadge
    val isLossless = badgeText == "FLAC" || badgeText == "WAV" || badgeText == "ALAC"

    Box(
        modifier = modifier
            .clip(shape)
            .background(CarbonSurface)
            .border(1.dp, rimColor, shape)
    ) {
        ArtworkBox(
            uri = track.artworkUriString,
            shape = shape,
            sizePx = 900,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top/bottom edge scrims so crisp HUD tags stay readable on bright covers
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.24f)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(CarbonBg.copy(alpha = 0.62f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.30f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, CarbonBg.copy(alpha = 0.82f))
                    )
                )
        )

        // Subtle spinning spindle ring overlay while playing
        if (isCurrent) {
            Canvas(
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.Center)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension / 2f
                val ringAlpha = if (isPlaying) 0.78f else 0.34f

                drawCircle(
                    color = CarbonBg.copy(alpha = if (isPlaying) 0.42f else 0.22f),
                    radius = outerR
                )
                drawCircle(
                    color = BoneInk.copy(alpha = ringAlpha * 0.65f),
                    radius = outerR,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = BoneInk.copy(alpha = ringAlpha * 0.35f),
                    radius = outerR * 0.62f,
                    style = Stroke(width = 1.dp.toPx())
                )
                // Rotating index marker
                val rad = (spindleDegrees - 90f) * (PI / 180.0)
                val sx = cx + cos(rad).toFloat() * (outerR * 0.62f)
                val sy = cy + sin(rad).toFloat() * (outerR * 0.62f)
                val ex = cx + cos(rad).toFloat() * outerR
                val ey = cy + sin(rad).toFloat() * outerR
                drawLine(
                    color = if (isPlaying) accent else BoneInk.copy(alpha = 0.55f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Butt
                )
                // Center spindle dot
                drawCircle(
                    color = if (isPlaying) BoneInk else PewterInk,
                    radius = 4.dp.toPx()
                )
                drawCircle(
                    color = CarbonBg,
                    radius = 1.5.dp.toPx()
                )
            }
        }

        // Top-left mono counter badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .background(CarbonBg.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
                .border(1.dp, CarbonLineStrong, RoundedCornerShape(2.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            StatusLed(active = isPlaying, color = accent, size = 5.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = String.format(Locale.US, "%02d / %02d", index + 1, totalCount),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = BoneInk
            )
        }

        // Top-right audio quality badge
        if (showQualityBadge && !badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(CarbonBg.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
                    .border(
                        1.dp,
                        if (isLossless) accent.copy(alpha = 0.85f) else CarbonLineStrong,
                        RoundedCornerShape(2.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = if (isLossless) accent else BoneInk,
                    maxLines = 1
                )
            }
        }

        // Bottom hairline bass-reactive live audio strip (48 micro-bars)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val barCount = 48
            val gap = 2.dp.toPx()
            val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(1f)
            val minH = 2.dp.toPx()
            for (i in 0 until barCount) {
                val amp = if (isPlaying && spectrum.isNotEmpty()) {
                    val idx = ((i.toFloat() / barCount) * spectrum.size).toInt().coerceIn(0, spectrum.lastIndex)
                    spectrum[idx].coerceIn(0f, 1f)
                } else {
                    0f
                }
                val barH = (minH + amp * (size.height - minH)).coerceAtMost(size.height)
                val barColor = when {
                    !isPlaying -> SlateInk.copy(alpha = 0.55f)
                    amp > 0.62f -> accent
                    amp > 0.25f -> BoneInk.copy(alpha = 0.90f)
                    else -> PewterInk.copy(alpha = 0.65f)
                }
                drawRect(
                    color = barColor,
                    topLeft = Offset(i * (barW + gap), size.height - barH),
                    size = Size(barW, barH)
                )
            }
        }
    }
}

@Composable
private fun FavoriteToggleButton(
    isFavorite: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val popScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "fav_pop"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isFavorite) accent else PewterInk,
        animationSpec = tween(160),
        label = "fav_tint"
    )

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (isFavorite) accent.copy(alpha = 0.12f) else CarbonSurface)
            .border(1.dp, if (isFavorite) accent else CarbonLine, RoundedCornerShape(4.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
            tint = iconColor,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                }
        )
    }
}

@Composable
private fun WaveformScrubber(
    trackSeed: Int,
    positionMs: Long,
    durationMs: Long,
    showRemaining: Boolean,
    accent: Color,
    onSeekTo: (Long) -> Unit,
    onToggleRemaining: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentOnSeekTo by rememberUpdatedState(onSeekTo)
    val bars = remember(trackSeed) { generateWaveformBars(trackSeed, count = 56) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableFloatStateOf(1f) }

    val actualFraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val displayFraction = if (isScrubbing) scrubFraction else actualFraction
    val displayPosMs = if (isScrubbing) (scrubFraction * durationMs).toLong() else positionMs
    val remainingMs = (durationMs - displayPosMs).coerceAtLeast(0L)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(durationMs) {
                    if (durationMs <= 0L) return@pointerInput
                    detectTapGestures { offset ->
                        val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnSeekTo((frac * durationMs).toLong())
                    }
                }
                .pointerInput(durationMs) {
                    if (durationMs <= 0L) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isScrubbing = true
                            scrubFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            scrubFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            currentOnSeekTo((scrubFraction * durationMs).toLong())
                            isScrubbing = false
                        },
                        onDragCancel = {
                            isScrubbing = false
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = bars.size
                val gap = 2.5.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1.5f)
                val maxBarH = size.height - 10.dp.toPx()
                val cy = size.height / 2f
                val playheadX = (size.width * displayFraction).coerceIn(0f, size.width)
                val radius = CornerRadius(1.dp.toPx(), 1.dp.toPx())

                for (i in 0 until count) {
                    val x = i * (barW + gap)
                    val tickCenter = x + barW / 2f
                    val h = (bars[i] * maxBarH).coerceAtLeast(4.dp.toPx())
                    val played = tickCenter <= playheadX
                    drawRoundRect(
                        color = if (played) accent else CarbonLineStrong,
                        topLeft = Offset(x, cy - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = radius
                    )
                }

                // Bright BoneInk playhead needle
                val needleW = if (isScrubbing) 2.5.dp.toPx() else 2.dp.toPx()
                drawRect(
                    color = BoneInk,
                    topLeft = Offset(
                        (playheadX - needleW / 2f).coerceIn(0f, size.width - needleW),
                        2.dp.toPx()
                    ),
                    size = Size(needleW, size.height - 4.dp.toPx())
                )
                if (isScrubbing) {
                    drawRect(
                        color = accent,
                        topLeft = Offset((playheadX - 3.dp.toPx()).coerceIn(0f, size.width - 6.dp.toPx()), 0f),
                        size = Size(6.dp.toPx(), 3.dp.toPx())
                    )
                    drawRect(
                        color = accent,
                        topLeft = Offset(
                            (playheadX - 3.dp.toPx()).coerceIn(0f, size.width - 6.dp.toPx()),
                            size.height - 3.dp.toPx()
                        ),
                        size = Size(6.dp.toPx(), 3.dp.toPx())
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMonoTime(displayPosMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = MonoFont,
                    fontWeight = if (isScrubbing) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.8.sp
                ),
                color = if (isScrubbing) accent else BoneInk
            )
            Text(
                text = if (showRemaining) "-${formatMonoTime(remainingMs)}" else formatMonoTime(durationMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = MonoFont,
                    letterSpacing = 0.8.sp
                ),
                color = PewterInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .clickable(onClick = onToggleRemaining)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun TransportStrip(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatModeOption,
    bassEnergy: Float,
    accent: Color,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val prevInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }

    val playBg by animateColorAsState(
        targetValue = if (isPlaying) accent else BoneInk,
        animationSpec = tween(180),
        label = "play_bg"
    )
    val playFg by animateColorAsState(
        targetValue = if (isPlaying) MaterialTheme.colorScheme.onPrimary else CarbonBg,
        animationSpec = tween(180),
        label = "play_fg"
    )
    val pulseScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f + bassEnergy.coerceIn(0f, 1f) * 0.14f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "bass_ring"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonSurface.copy(alpha = 0.65f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shuffle
        TransportModeToggle(
            icon = Icons.Rounded.Shuffle,
            contentDescription = "Shuffle",
            active = shuffleEnabled,
            accent = accent,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleShuffle()
            }
        )

        // Previous machined square button
        Box(
            modifier = Modifier
                .size(54.dp)
                .tactilePress(prevInteraction, pressedScale = 0.92f)
                .clip(RoundedCornerShape(4.dp))
                .background(CarbonRaised)
                .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                .clickable(interactionSource = prevInteraction, indication = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPrevious()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = BoneInk,
                modifier = Modifier.size(28.dp)
            )
        }

        // Play / Pause high-contrast circular button with subtle bass-reactive ring
        Box(
            modifier = Modifier.size(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .clip(CircleShape)
                    .border(
                        width = if (isPlaying) 1.5.dp else 1.dp,
                        color = if (isPlaying) accent.copy(alpha = 0.45f) else CarbonLine,
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .tactilePress(playInteraction, pressedScale = 0.93f)
                    .clip(CircleShape)
                    .background(playBg)
                    .clickable(interactionSource = playInteraction, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePlayPause()
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (fadeIn(tween(130)) + scaleIn(initialScale = 0.72f, animationSpec = tween(140))) togetherWith
                            (fadeOut(tween(100)) + scaleOut(targetScale = 0.72f, animationSpec = tween(100)))
                    },
                    label = "play_icon"
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = playFg,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }

        // Next machined square button
        Box(
            modifier = Modifier
                .size(54.dp)
                .tactilePress(nextInteraction, pressedScale = 0.92f)
                .clip(RoundedCornerShape(4.dp))
                .background(CarbonRaised)
                .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                .clickable(interactionSource = nextInteraction, indication = null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNext()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = BoneInk,
                modifier = Modifier.size(28.dp)
            )
        }

        // Repeat (shows 1 badge for RepeatModeOption.ONE)
        TransportModeToggle(
            icon = if (repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = "Repeat",
            active = repeatMode != RepeatModeOption.OFF,
            badgeText = if (repeatMode == RepeatModeOption.ONE) "1" else null,
            accent = accent,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCycleRepeat()
            }
        )
    }
}

@Composable
private fun TransportModeToggle(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (active) accent else PewterInk,
        animationSpec = tween(160),
        label = "mode_tint"
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
                if (badgeText != null) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                lineHeight = 8.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(if (active) accent else Color.Transparent)
            )
        }
    }
}

@Composable
private fun ActionKeyStrip(
    queueCount: Int,
    fxActive: Boolean,
    accent: Color,
    onOpenLyrics: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .height(52.dp)
            .clip(shape)
            .background(CarbonSurface)
            .border(1.dp, CarbonLine, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActionKey(
            label = "LYRICS",
            icon = Icons.Rounded.Lyrics,
            onClick = onOpenLyrics,
            modifier = Modifier.weight(1f)
        )
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(CarbonLine))
        ActionKey(
            label = "VISUAL",
            icon = Icons.Rounded.GraphicEq,
            onClick = onOpenVisualizer,
            modifier = Modifier.weight(1f)
        )
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(CarbonLine))
        ActionKey(
            label = "MIXER",
            icon = Icons.Rounded.Tune,
            dotColor = if (fxActive) accent else null,
            onClick = onOpenMixer,
            modifier = Modifier.weight(1f)
        )
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(CarbonLine))
        ActionKey(
            label = "QUEUE",
            icon = Icons.Rounded.QueueMusic,
            countBadge = queueCount,
            onClick = onOpenQueue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionKey(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    countBadge: Int? = null
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .tactilePress(interaction, pressedScale = 0.94f)
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PewterInk,
                modifier = Modifier.size(16.dp)
            )
            if (dotColor != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            if (countBadge != null && countBadge > 0) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .background(CarbonRaised, RoundedCornerShape(2.dp))
                        .border(1.dp, CarbonLineStrong, RoundedCornerShape(2.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (countBadge > 99) "99+" else countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFont,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            letterSpacing = 0.sp
                        ),
                        color = PewterInk
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                lineHeight = 10.sp,
                letterSpacing = 0.8.sp
            ),
            color = BoneInk,
            maxLines = 1
        )
    }
}

private fun buildCompactFxLabel(effects: AudioEffectsState): String {
    if (!effects.masterEnabled) return "BYPASS"
    val tags = mutableListOf<String>()
    if (abs(effects.speed - 1.00f) >= 0.015f) {
        tags += String.format(Locale.US, "%.2FX", effects.speed)
    }
    if (abs(effects.pitch - 1.00f) >= 0.015f && abs(effects.pitch - effects.speed) >= 0.015f) {
        tags += "PTCH"
    }
    if (effects.eqEnabled) tags += "EQ"
    if (effects.reverbEnabled) tags += "REV"
    if (effects.bassBoostEnabled) tags += "BASS"
    if (effects.stereoWidenerEnabled) tags += "WIDE"
    if (effects.clarityEnabled) tags += "CLR"
    if (effects.lofiEnabled) tags += "LOFI"
    if (effects.hardcoreEnabled) tags += "HC"
    return when {
        tags.isEmpty() -> "FLAT"
        tags.size <= 2 -> tags.joinToString(" · ")
        else -> "${tags[0]} · ${tags[1]} +${tags.size - 2}"
    }
}

private fun formatMonoTime(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun generateWaveformBars(seed: Int, count: Int): FloatArray {
    var state = seed xor -0x61c88647
    val raw = FloatArray(count)
    for (i in 0 until count) {
        state = state * 1664525 + 1013904223
        val rand = ((state ushr 8) and 0xFFFFFF) / 16777215f
        val pos = i.toFloat() / (count - 1).coerceAtLeast(1)
        // Natural intro/body/outro amplitude contour blended with harmonic variation
        val envelope = 0.55f + 0.45f * sin(pos * PI).toFloat()
        val swell = 0.72f + 0.28f * abs(sin(pos * PI * 3.0 + (seed and 7) * 0.4)).toFloat()
        raw[i] = (0.20f + rand * 0.80f) * envelope * swell
    }
    return FloatArray(count) { i ->
        val prev = raw[(i - 1).coerceAtLeast(0)]
        val curr = raw[i]
        val next = raw[(i + 1).coerceAtMost(count - 1)]
        (prev * 0.20f + curr * 0.60f + next * 0.20f).coerceIn(0.16f, 1f)
    }
}

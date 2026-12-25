package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SignalWifiStatusbarConnectedNoInternet4
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.LrcParser
import com.example.model.LyricsLookupStatus
import com.example.model.LyricsUiState
import com.example.model.TrackLyrics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.SkeletonShimmerBox
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleBorderStrong
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun LyricsView(
    lyrics: TrackLyrics?,
    positionMs: Long,
    showOfflineBadge: Boolean,
    accentColor: Color,
    onSeekTo: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onSaveLyrics: (String) -> Unit,
    lyricsUiState: LyricsUiState? = null,
    onRetryOnline: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var showEditDialog by remember { mutableStateOf(false) }

    val effectiveLyrics = lyricsUiState?.lyrics ?: lyrics
    val hasLyrics = effectiveLyrics != null && effectiveLyrics.lines.isNotEmpty()
    val status = lyricsUiState?.status ?: LyricsLookupStatus.IDLE
    val isSlowRetrying = status == LyricsLookupStatus.RETRYING_SLOW_NETWORK
    val isLoadingEmpty = !hasLyrics && (lyricsUiState?.isLoading == true || status == LyricsLookupStatus.FETCHING_ONLINE || isSlowRetrying)

    val activeIndex = remember(effectiveLyrics, positionMs) {
        LrcParser.activeLineIndex(effectiveLyrics, positionMs)
    }
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    // Auto-follow pauses when user manually scrolls and can be resumed via the floating Re-sync pill
    var isAutoFollow by remember(effectiveLyrics?.trackUri) { mutableStateOf(true) }
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && !isProgrammaticScroll && effectiveLyrics?.isSynced == true) {
            isAutoFollow = false
        }
    }

    val infinite = rememberInfiniteTransition(label = "lyrics_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(880, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyrics_dot_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("lyrics_view_root")
    ) {
        // Top Sleek Source / Network Status Pill
        if (effectiveLyrics != null && effectiveLyrics.lines.isNotEmpty()) {
            val baseLabel = lyricsUiState?.sourceLabel ?: when {
                effectiveLyrics.isSynced && lyricsUiState?.isLowBandwidth == true -> "Synced • Low Data"
                effectiveLyrics.isSynced -> stringResource(R.string.lyrics_source_synced)
                else -> stringResource(R.string.lyrics_source_plain)
            }
            val pillDotColor = when {
                isSlowRetrying -> AccentAmber
                effectiveLyrics.isSynced -> accentColor
                else -> TextMuted
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BgGlass.copy(alpha = 0.72f),
                    border = BorderStroke(
                        0.8.dp,
                        if (isSlowRetrying) AccentAmber.copy(alpha = 0.45f) else SubtleBorderStrong
                    ),
                    modifier = Modifier.testTag("lyrics_source_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .alpha(if (effectiveLyrics.isSynced || isSlowRetrying) pulseAlpha else 0.7f)
                                .background(pillDotColor)
                        )
                        Text(
                            text = if (isSlowRetrying) stringResource(R.string.lyrics_retrying_slow) else baseLabel,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSlowRetrying) AccentAmber else TextPrimary
                        )
                        if (effectiveLyrics.isSavedOffline && showOfflineBadge) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = "Cached offline",
                                tint = AccentEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Main Lyrics Content Viewport
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val viewportHeightPx = with(density) { maxHeight.toPx() }
            val centerScrollOffset = (viewportHeightPx * 0.34f).toInt()

            LaunchedEffect(activeIndex, centerScrollOffset, isAutoFollow) {
                if (isAutoFollow && effectiveLyrics?.isSynced == true && activeIndex >= 0 && activeIndex < effectiveLyrics.lines.size) {
                    isProgrammaticScroll = true
                    try {
                        listState.animateScrollToItem(
                            index = activeIndex,
                            scrollOffset = -centerScrollOffset
                        )
                    } finally {
                        isProgrammaticScroll = false
                    }
                }
            }

            when {
                isLoadingEmpty -> {
                    LyricsSkeletonLoadingView(
                        isSlowRetrying = isSlowRetrying,
                        accentColor = accentColor,
                        pulseAlpha = pulseAlpha,
                        trackTitle = lyricsUiState?.trackTitle.orEmpty(),
                        trackArtist = lyricsUiState?.trackArtist.orEmpty()
                    )
                }

                effectiveLyrics == null || effectiveLyrics.lines.isEmpty() -> {
                    val isOfflineState = status == LyricsLookupStatus.OFFLINE_UNAVAILABLE ||
                        (lyricsUiState != null && !lyricsUiState.isOnline)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .testTag("lyrics_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            EmptyStateCard(
                                title = when {
                                    isOfflineState -> stringResource(R.string.lyrics_offline_title)
                                    status == LyricsLookupStatus.NOT_FOUND -> stringResource(R.string.lyrics_not_found_title)
                                    status == LyricsLookupStatus.ERROR -> stringResource(R.string.lyrics_error_title)
                                    else -> "No lyrics yet"
                                },
                                subtitle = when {
                                    isOfflineState -> stringResource(R.string.lyrics_offline_subtitle)
                                    status == LyricsLookupStatus.NOT_FOUND -> stringResource(R.string.lyrics_not_found_subtitle)
                                    status == LyricsLookupStatus.ERROR -> stringResource(R.string.lyrics_error_subtitle)
                                    else -> "Paste synced LRC timestamps or plain lyrics to sing along offline."
                                },
                                icon = if (isOfflineState) Icons.Rounded.CloudOff else Icons.Rounded.Lyrics
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (lyricsUiState != null) {
                                    VelvetPrimaryButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRetryOnline()
                                        },
                                        modifier = Modifier.testTag("lyrics_retry_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.lyrics_retry),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                VelvetSecondaryButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showEditDialog = true
                                    },
                                    modifier = Modifier.testTag("lyrics_add_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.lyrics_add_manual),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    val lines = effectiveLyrics.lines
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.10f to Color.Black,
                                        0.86f to Color.Black,
                                        1.0f to Color.Transparent
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            },
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 68.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        itemsIndexed(lines, key = { idx, line -> "${idx}_${line.timestampMs}" }) { idx, line ->
                            val isActive = effectiveLyrics.isSynced && idx == activeIndex
                            val distance = if (activeIndex >= 0) abs(idx - activeIndex) else idx

                            val targetAlpha = when {
                                !effectiveLyrics.isSynced -> 0.86f
                                isActive -> 1.0f
                                distance == 1 -> 0.65f
                                distance == 2 -> 0.40f
                                else -> 0.24f
                            }
                            val targetScale = when {
                                !effectiveLyrics.isSynced -> 1.0f
                                isActive -> 1.04f
                                distance == 1 -> 0.985f
                                else -> 0.955f
                            }

                            val scale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "lyric_scale_$idx"
                            )
                            val lineAlpha by animateFloatAsState(
                                targetValue = targetAlpha,
                                animationSpec = tween(260),
                                label = "lyric_alpha_$idx"
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (isActive) Color.White else TextPrimary,
                                animationSpec = tween(240),
                                label = "lyric_color_$idx"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = lineAlpha
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .drawBehind {
                                        if (isActive) {
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    0.0f to accentColor.copy(alpha = 0.20f),
                                                    0.65f to accentColor.copy(alpha = 0.06f),
                                                    1.0f to Color.Transparent
                                                )
                                            )
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        accentColor.copy(alpha = 0.18f),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width * 0.25f, size.height * 0.5f),
                                                    radius = size.width * 0.45f
                                                ),
                                                radius = size.width * 0.45f,
                                                center = Offset(size.width * 0.25f, size.height * 0.5f)
                                            )
                                        }
                                    }
                                    .clickable(enabled = line.timestampMs != null) {
                                        line.timestampMs?.let { ts ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isAutoFollow = true
                                            onSeekTo((ts - effectiveLyrics.offsetMs).coerceAtLeast(0L))
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = if (isActive) 8.dp else 5.dp)
                                    .testTag("lyric_line_$idx"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.5.dp)
                                            .height(28.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(
                                    text = line.text,
                                    fontFamily = if (isActive) SpaceGroteskFamily else PlusJakartaSansFamily,
                                    fontSize = if (isActive) 25.sp else 19.sp,
                                    lineHeight = if (isActive) 33.sp else 26.sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Floating Glowing Re-sync Pill when user manually scrolls away
                    AnimatedVisibility(
                        visible = !isAutoFollow && effectiveLyrics.isSynced && activeIndex >= 0,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f) + slideInVertically { it / 2 },
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.88f) + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isAutoFollow = true
                                scope.launch {
                                    isProgrammaticScroll = true
                                    try {
                                        listState.animateScrollToItem(
                                            index = activeIndex.coerceAtLeast(0),
                                            scrollOffset = -centerScrollOffset
                                        )
                                    } finally {
                                        isProgrammaticScroll = false
                                    }
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = BgCard.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .shadow(
                                    elevation = 16.dp,
                                    shape = RoundedCornerShape(50),
                                    ambientColor = accentColor.copy(alpha = 0.55f),
                                    spotColor = accentColor.copy(alpha = 0.55f)
                                )
                                .testTag("lyrics_resync_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "Re-sync lyrics",
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Re-sync",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sleek Floating Bottom Footer: Offline Badge, Timing Offset Stepper, Refresh & Edit
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (effectiveLyrics != null && effectiveLyrics.isSavedOffline && showOfflineBadge) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgGlass.copy(alpha = 0.80f),
                        border = BorderStroke(0.8.dp, AccentEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("lyrics_offline_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = "Saved offline",
                                tint = AccentEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.lyrics_saved_offline),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (effectiveLyrics?.isSynced == true) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgGlass.copy(alpha = 0.80f),
                        border = BorderStroke(0.8.dp, SubtleBorderStrong)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAdjustOffset(-250L)
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("lyrics_offset_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Delay lyrics",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = String.format("%+.2fs", effectiveLyrics.offsetMs / 1000f),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (effectiveLyrics.offsetMs != 0L) accentColor else TextSecondary,
                                modifier = Modifier.padding(horizontal = 3.dp)
                            )
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAdjustOffset(250L)
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("lyrics_offset_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Advance lyrics",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (lyricsUiState != null) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRetryOnline()
                        },
                        shape = CircleShape,
                        color = BgGlass.copy(alpha = 0.80f),
                        border = BorderStroke(0.8.dp, SubtleBorderStrong),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("lyrics_refresh_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.lyrics_refresh_online),
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showEditDialog = true
                    },
                    shape = CircleShape,
                    color = BgGlass.copy(alpha = 0.80f),
                    border = BorderStroke(0.8.dp, SubtleBorderStrong),
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("lyrics_edit_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit lyrics",
                            tint = TextPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditLyricsDialog(
            initialText = effectiveLyrics?.rawText.orEmpty(),
            accentColor = accentColor,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onSaveLyrics(updated)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun LyricsSkeletonLoadingView(
    isSlowRetrying: Boolean,
    accentColor: Color,
    pulseAlpha: Float,
    trackTitle: String,
    trackArtist: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 26.dp)
            .testTag("lyrics_loading_state"),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Sleek status pill at top (Amber when retrying on slow network)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSlowRetrying) AccentAmber.copy(alpha = 0.14f) else BgGlass.copy(alpha = 0.80f),
                border = BorderStroke(
                    0.9.dp,
                    if (isSlowRetrying) AccentAmber.copy(alpha = 0.55f) else accentColor.copy(alpha = 0.40f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSlowRetrying) {
                        Icon(
                            imageVector = Icons.Rounded.SignalWifiStatusbarConnectedNoInternet4,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(15.dp).alpha(pulseAlpha)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .alpha(pulseAlpha)
                                .background(accentColor)
                        )
                    }
                    Text(
                        text = if (isSlowRetrying) {
                            stringResource(R.string.lyrics_retrying_slow)
                        } else {
                            stringResource(R.string.lyrics_searching)
                        },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSlowRetrying) AccentAmber else TextPrimary
                    )
                }
            }
        }

        if (trackTitle.isNotBlank()) {
            Text(
                text = listOf(trackTitle, trackArtist).filter { it.isNotBlank() }.joinToString(" · "),
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = TextMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        Spacer(Modifier.height(6.dp))

        // Pulsing lyric shimmer skeleton lines mimicking centered Apple Music lyrics
        val widths = listOf(0.76f, 0.92f, 0.64f, 0.88f, 0.56f, 0.84f, 0.70f, 0.48f)
        widths.forEachIndexed { idx, frac ->
            val isHero = idx == 2
            SkeletonShimmerBox(
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(if (isHero) 26.dp else 18.dp)
                    .alpha(if (isHero) 0.92f else (0.72f - idx * 0.05f).coerceAtLeast(0.28f))
            )
        }
    }
}

@Composable
private fun EditLyricsDialog(
    initialText: String,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember { mutableStateOf(initialText) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassSurface(
            shape = RoundedCornerShape(26.dp),
            backgroundColor = BgSecondary.copy(alpha = 0.96f),
            glowTint = accentColor.copy(alpha = 0.35f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Lyrics Editor",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Supports [mm:ss.xx] synced LRC or plain text",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            text = "[00:12.00] First line…",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = TextPrimary
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = SubtleBorderStrong,
                        focusedContainerColor = BgCard.copy(alpha = 0.72f),
                        unfocusedContainerColor = BgCard.copy(alpha = 0.56f),
                        cursorColor = accentColor
                    ),
                    shape = RoundedCornerShape(16.dp),
                    minLines = 7,
                    maxLines = 14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .testTag("lyrics_editor_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextMuted)
                    }
                    Spacer(Modifier.width(8.dp))
                    VelvetPrimaryButton(
                        onClick = { onSave(draft) },
                        modifier = Modifier.testTag("lyrics_save_button")
                    ) {
                        Text("Save Lyrics", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

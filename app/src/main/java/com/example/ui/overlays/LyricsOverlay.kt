package com.example.ui.overlays

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AudioTrack
import com.example.model.LrcParser
import com.example.model.LyricsLookupStatus
import com.example.model.LyricsUiState
import com.example.model.TrackLyrics
import com.example.model.formatDuration
import com.example.ui.EmptyPoster
import com.example.ui.Hairline
import com.example.ui.IndustrialButton
import com.example.ui.MonoTag
import com.example.ui.StatusLed
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.BodyFont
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
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun LyricsOverlay(
    track: AudioTrack?,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    lyrics: TrackLyrics?,
    lyricsUiState: LyricsUiState,
    showOfflineBadge: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onSaveLyrics: (String) -> Unit,
    onRetryOnline: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    val listState = rememberLazyListState()

    var showEditor by remember { mutableStateOf(false) }
    var userScrolling by remember(track?.uriString) { mutableStateOf(false) }

    val lines = lyrics?.lines.orEmpty()
    val hasLyrics = lines.isNotEmpty()
    val isSynced = lyrics?.isSynced == true && hasLyrics
    val activeIndex = remember(lyrics, positionMs) {
        if (isSynced) LrcParser.activeLineIndex(lyrics, positionMs) else -1
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && isSynced) {
            userScrolling = true
        }
    }

    LaunchedEffect(activeIndex, userScrolling, isSynced) {
        if (isSynced && activeIndex >= 0 && !userScrolling) {
            val target = (activeIndex - 3).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    val isRetrying = lyricsUiState.status == LyricsLookupStatus.RETRYING_SLOW_NETWORK
    val sourceBadge: Pair<String, Color>? = remember(lyrics, lyricsUiState, isSynced, isRetrying, accent) {
        when {
            isRetrying -> "RETRYING" to AccentAmber
            lyricsUiState.isLowBandwidth && lyricsUiState.isLoading -> "LOW DATA" to AccentAmber
            isSynced -> "SYNCED" to accent
            !lyricsUiState.sourceLabel.isNullOrBlank() -> {
                val raw = lyricsUiState.sourceLabel.orEmpty().uppercase()
                val label = when {
                    raw.contains("LOCAL") || raw.contains("SIDECAR") || raw.contains("FILE") -> "LOCAL"
                    raw.contains("CACHE") || raw.contains("SAVED") || raw.contains("OFFLINE") -> "SAVED"
                    raw.contains("LOW") -> "LOW DATA"
                    raw.contains("SYNC") -> "SYNCED"
                    else -> raw.take(10)
                }
                val color = if (label == "LOW DATA") AccentAmber else accent
                label to color
            }
            lyrics?.isSavedOffline == true && hasLyrics -> "SAVED" to PewterInk
            lyricsUiState.isLowBandwidth -> "LOW DATA" to AccentAmber
            else -> null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KeyIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onClose
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "—",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFont),
                    color = BoneInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = (track?.artist ?: "").uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                    color = PewterInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (sourceBadge != null) {
                val (label, badgeColor) = sourceBadge
                if (isRetrying) {
                    PulsingRetryingTag(text = label, color = badgeColor)
                } else {
                    MonoTag(
                        text = label,
                        active = label == "SYNCED",
                        accent = badgeColor
                    )
                }
            }

            KeyIconButton(
                icon = Icons.Rounded.Refresh,
                onClick = onRetryOnline
            )
            KeyIconButton(
                icon = Icons.Rounded.Edit,
                onClick = { showEditor = true }
            )
        }

        Hairline(color = CarbonLine)

        // Main lyrics viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                lyricsUiState.isLoading && !hasLyrics -> {
                    LyricsSkeleton(isRetrying = isRetrying)
                }

                !hasLyrics -> {
                    val emptyTitle = when {
                        lyricsUiState.status == LyricsLookupStatus.OFFLINE_UNAVAILABLE || !lyricsUiState.isOnline -> "OFFLINE"
                        lyricsUiState.status == LyricsLookupStatus.ERROR -> "ERROR"
                        else -> "NO LYRICS"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyPoster(
                            title = emptyTitle,
                            actionLabel = "RETRY",
                            onAction = onRetryOnline,
                            secondaryLabel = "ADD",
                            onSecondary = { showEditor = true }
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            top = 36.dp,
                            bottom = 120.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isSynced) 18.dp else 14.dp)
                    ) {
                        itemsIndexed(
                            items = lines,
                            key = { idx, line -> "${idx}_${line.timestampMs ?: -1L}" }
                        ) { idx, line ->
                            if (isSynced) {
                                val dist = if (activeIndex >= 0) abs(idx - activeIndex) else idx
                                val isActive = idx == activeIndex
                                val targetColor = when {
                                    isActive -> BoneInk
                                    dist == 1 -> PewterInk.copy(alpha = 0.86f)
                                    dist == 2 -> PewterInk.copy(alpha = 0.56f)
                                    else -> SlateInk.copy(alpha = 0.52f)
                                }
                                val lineColor by animateColorAsState(
                                    targetValue = targetColor,
                                    animationSpec = tween(220),
                                    label = "lyric_color"
                                )
                                val scale by animateFloatAsState(
                                    targetValue = if (isActive) 1.0f else 0.94f,
                                    animationSpec = spring(
                                        dampingRatio = 0.78f,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "lyric_scale"
                                )
                                val barAlpha by animateFloatAsState(
                                    targetValue = if (isActive) 1f else 0f,
                                    animationSpec = tween(200),
                                    label = "lyric_bar"
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(3.dp))
                                        .clickable(enabled = line.timestampMs != null) {
                                            val ts = line.timestampMs ?: return@clickable
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            userScrolling = false
                                            val offset = lyrics?.offsetMs ?: 0L
                                            onSeekTo((ts - offset).coerceAtLeast(0L))
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(if (isActive) 34.dp else 18.dp)
                                            .background(accent.copy(alpha = barAlpha))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                scaleX = scale
                                                scaleY = scale
                                                transformOrigin = TransformOrigin(0f, 0.5f)
                                            }
                                    ) {
                                        if (isActive && line.timestampMs != null) {
                                            Text(
                                                text = formatDuration(line.timestampMs),
                                                style = TextStyle(
                                                    fontFamily = MonoFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 1.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = accent,
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = line.text,
                                            style = TextStyle(
                                                fontFamily = DisplayFont,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = if (isActive) 26.sp else 20.sp,
                                                lineHeight = if (isActive) 31.sp else 25.sp,
                                                letterSpacing = if (isActive) (-0.8).sp else (-0.4).sp
                                            ),
                                            color = lineColor
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = line.text,
                                    style = TextStyle(
                                        fontFamily = BodyFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 18.sp,
                                        lineHeight = 25.sp
                                    ),
                                    color = BoneInk.copy(alpha = 0.88f),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    // Resync pill on manual scroll
                    AnimatedVisibility(
                        visible = isSynced && userScrolling,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = accent,
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                userScrolling = false
                                if (activeIndex >= 0) {
                                    scope.launch {
                                        listState.animateScrollToItem((activeIndex - 3).coerceAtLeast(0))
                                    }
                                }
                            }
                        ) {
                            Text(
                                text = "RESYNC",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Razor progress rail above bottom bar
        val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(CarbonLine)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(2.dp)
                    .background(accent)
            )
        }

        // Compact bottom transport & offset bar
        val offsetMs = lyrics?.offsetMs ?: 0L
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CarbonSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (isPlaying) accent else CarbonRaised,
                border = BorderStroke(1.dp, if (isPlaying) accent else CarbonLineStrong),
                modifier = Modifier
                    .size(40.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePlayPause()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else BoneInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = formatDuration(positionMs),
                style = TextStyle(
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = BoneInk
            )

            if (showOfflineBadge && lyrics?.isSavedOffline == true && hasLyrics) {
                MonoTag(text = "CACHED", active = false, accent = PewterInk)
            }

            Spacer(Modifier.weight(1f))

            // Offset stepper (±250ms)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                    .background(CarbonBg)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 34.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustOffset(-250L)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "−",
                        style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                        color = BoneInk
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(CarbonLine)
                )
                Text(
                    text = String.format("%+.2fs", offsetMs / 1000f),
                    style = TextStyle(
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (offsetMs != 0L) accent else PewterInk,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(CarbonLine)
                )
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 34.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustOffset(250L)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                        color = BoneInk
                    )
                }
            }
        }
    }

    if (showEditor) {
        LrcEditorDialog(
            initial = lyrics?.rawText.orEmpty(),
            onDismiss = { showEditor = false },
            onSave = { raw ->
                showEditor = false
                onSaveLyrics(raw)
            }
        )
    }
}

@Composable
private fun KeyIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonLine),
        modifier = modifier
            .size(36.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BoneInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PulsingRetryingTag(
    text: String,
    color: Color
) {
    val pulse by rememberInfiniteTransition(label = "retry_pulse").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "retry_alpha"
    )
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = color.copy(alpha = 0.14f * pulse),
        border = BorderStroke(1.dp, color.copy(alpha = pulse))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StatusLed(active = true, color = color, size = 5.dp)
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold
                ),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LyricsSkeleton(isRetrying: Boolean) {
    val shimmer by rememberInfiniteTransition(label = "skel").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skel_a"
    )
    val widths = remember { listOf(0.72f, 0.56f, 0.84f, 0.48f, 0.78f, 0.62f, 0.40f, 0.68f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (isRetrying) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusLed(active = true, color = AccentAmber, size = 6.dp)
                Text(
                    text = "RETRYING...",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                    color = AccentAmber
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        widths.forEachIndexed { idx, w ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(w)
                    .height(if (idx == 2) 22.dp else 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CarbonSurface.copy(alpha = shimmer))
                    .border(1.dp, CarbonLine.copy(alpha = shimmer * 0.6f), RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun LrcEditorDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(initial) { mutableStateOf(initial) }
    val accent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CarbonSurface)
                .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "EDIT LYRICS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                    color = BoneInk
                )
                KeyIconButton(icon = Icons.Rounded.Close, onClick = onDismiss)
            }

            Hairline(color = CarbonLine)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CarbonBg)
                    .border(1.dp, CarbonLine, RoundedCornerShape(4.dp))
                    .padding(12.dp)
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = "[00:00.00] LRC / TEXT",
                        style = TextStyle(fontFamily = MonoFont, fontSize = 12.sp),
                        color = SlateInk
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = TextStyle(
                        fontFamily = MonoFont,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        color = BoneInk
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IndustrialButton(
                    label = "CANCEL",
                    onClick = onDismiss,
                    primary = false,
                    modifier = Modifier.weight(1f)
                )
                IndustrialButton(
                    label = "SAVE",
                    onClick = { onSave(text) },
                    primary = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

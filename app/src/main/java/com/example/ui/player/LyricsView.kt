package com.example.ui.player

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LrcParser
import com.example.model.LyricsLookupStatus
import com.example.model.LyricsUiState
import com.example.model.TrackLyrics
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
    var showEditDialog by remember { mutableStateOf(false) }

    val effectiveLyrics = lyricsUiState?.lyrics ?: lyrics
    val activeIndex = remember(effectiveLyrics, positionMs) {
        LrcParser.activeLineIndex(effectiveLyrics, positionMs)
    }
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("lyrics_view_root")
    ) {
        // Subtle Shazam-style live synced header chip
        if (effectiveLyrics != null && effectiveLyrics.lines.isNotEmpty()) {
            val statusLabel = lyricsUiState?.sourceLabel ?: if (effectiveLyrics.isSynced) {
                stringResource(R.string.lyrics_source_synced)
            } else {
                stringResource(R.string.lyrics_source_plain)
            }
            val infinite = rememberInfiniteTransition(label = "live_lyrics_pulse")
            val pulseAlpha by infinite.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
                label = "pulse_dot"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BgCard.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.testTag("lyrics_source_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (effectiveLyrics.isSynced) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .alpha(pulseAlpha)
                                    .background(accentColor)
                            )
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val viewportHeightPx = with(density) { maxHeight.toPx() }
            val centerScrollOffset = (viewportHeightPx * 0.34f).toInt()

            LaunchedEffect(activeIndex, centerScrollOffset) {
                if (activeIndex >= 0 && effectiveLyrics != null && activeIndex < effectiveLyrics.lines.size) {
                    listState.animateScrollToItem(
                        index = activeIndex,
                        scrollOffset = -centerScrollOffset
                    )
                }
            }

            when {
                lyricsUiState?.isLoading == true && (effectiveLyrics == null || effectiveLyrics.lines.isEmpty()) -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("lyrics_loading_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(horizontal = 28.dp)
                        ) {
                            CircularProgressIndicator(
                                color = accentColor,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.lyrics_searching),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            if (lyricsUiState.trackTitle.isNotBlank()) {
                                Text(
                                    text = listOf(lyricsUiState.trackTitle, lyricsUiState.trackArtist)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                effectiveLyrics == null || effectiveLyrics.lines.isEmpty() -> {
                    val status = lyricsUiState?.status ?: LyricsLookupStatus.IDLE
                    val isOfflineState = status == LyricsLookupStatus.OFFLINE_UNAVAILABLE ||
                        (lyricsUiState != null && !lyricsUiState.isOnline)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("lyrics_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 28.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(BgCard.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isOfflineState) Icons.Rounded.CloudOff else Icons.Rounded.Lyrics,
                                    contentDescription = null,
                                    tint = if (isOfflineState) TextSecondary else accentColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isOfflineState -> stringResource(R.string.lyrics_offline_title)
                                    status == LyricsLookupStatus.NOT_FOUND -> stringResource(R.string.lyrics_not_found_title)
                                    status == LyricsLookupStatus.ERROR -> stringResource(R.string.lyrics_error_title)
                                    else -> "No lyrics"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = when {
                                    isOfflineState -> stringResource(R.string.lyrics_offline_subtitle)
                                    status == LyricsLookupStatus.NOT_FOUND -> stringResource(R.string.lyrics_not_found_subtitle)
                                    status == LyricsLookupStatus.ERROR -> stringResource(R.string.lyrics_error_subtitle)
                                    else -> "Tap Add Lyrics to paste LRC or plain lyrics."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (lyricsUiState != null) {
                                    VelvetPrimaryButton(
                                        onClick = onRetryOnline,
                                        modifier = Modifier.testTag("lyrics_retry_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.lyrics_retry))
                                    }
                                }
                                VelvetSecondaryButton(
                                    onClick = { showEditDialog = true },
                                    modifier = Modifier.testTag("lyrics_add_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.lyrics_add_manual))
                                }
                            }
                        }
                    }
                }

                else -> {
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
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 72.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        itemsIndexed(effectiveLyrics.lines, key = { idx, line -> "${idx}_${line.timestampMs}" }) { idx, line ->
                            val isActive = idx == activeIndex
                            val targetScale = if (isActive) 1.04f else 0.96f
                            val scale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "lyric_scale"
                            )
                            val textColor by animateColorAsState(
                                targetValue = when {
                                    isActive -> TextPrimary
                                    !effectiveLyrics.isSynced -> TextPrimary.copy(alpha = 0.85f)
                                    idx < activeIndex -> TextPrimary.copy(alpha = 0.28f)
                                    else -> TextPrimary.copy(alpha = 0.50f)
                                },
                                animationSpec = tween(240),
                                label = "lyric_color"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isActive) accentColor.copy(alpha = 0.08f) else Color.Transparent
                                    )
                                    .clickable(enabled = line.timestampMs != null) {
                                        line.timestampMs?.let { ts ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSeekTo((ts - effectiveLyrics.offsetMs).coerceAtLeast(0L))
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("lyric_line_$idx"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.5.dp)
                                            .height(26.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = if (isActive) 24.sp else 18.sp,
                                        lineHeight = if (isActive) 32.sp else 25.sp,
                                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium
                                    ),
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact floating bottom controls: Offline indicator, Offset +/- , Refresh Online, Edit
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                        color = BgCard.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SubtleBorder),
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
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.lyrics_saved_offline),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (effectiveLyrics?.isSynced == true) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgCard.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            IconButton(
                                onClick = { onAdjustOffset(-250L) },
                                modifier = Modifier.testTag("lyrics_offset_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Delay lyrics", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = String.format("%+.2fs", effectiveLyrics.offsetMs / 1000f),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (effectiveLyrics.offsetMs != 0L) accentColor else TextSecondary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            IconButton(
                                onClick = { onAdjustOffset(250L) },
                                modifier = Modifier.testTag("lyrics_offset_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Advance lyrics", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (lyricsUiState != null) {
                    IconButton(
                        onClick = onRetryOnline,
                        modifier = Modifier.testTag("lyrics_refresh_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(BgCard.copy(alpha = 0.88f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.lyrics_refresh_online),
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("lyrics_edit_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(BgCard.copy(alpha = 0.88f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit lyrics",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditLyricsDialog(
            initialText = effectiveLyrics?.rawText.orEmpty(),
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onSaveLyrics(updated)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun EditLyricsDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Lyrics") },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("[00:12.00] First line…") },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth().height(220.dp).testTag("lyrics_editor_field")
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }, modifier = Modifier.testTag("lyrics_save_button")) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

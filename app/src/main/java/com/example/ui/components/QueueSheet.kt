package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioTrack
import com.example.model.formatDuration
import com.example.model.formatTotalDuration
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<AudioTrack>,
    currentIndex: Int,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onShuffleQueue: () -> Unit,
    onClearQueue: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val haptics = LocalHapticFeedback.current

    val totalDurationMs = remember(queue) {
        queue.sumOf { it.durationMs.coerceAtLeast(0L) }
    }
    val stableKeys = remember(queue) {
        val counts = HashMap<String, Int>(queue.size)
        queue.map { track ->
            val occ = counts.getOrDefault(track.uriString, 0)
            counts[track.uriString] = occ + 1
            "${track.uriString}#$occ"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = BgSecondary,
        contentColor = TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.68f),
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(top = 12.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = primary.copy(alpha = 0.55f),
                            spotColor = secondary.copy(alpha = 0.45f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    primary.copy(alpha = 0.65f),
                                    Color.White.copy(alpha = 0.72f),
                                    secondary.copy(alpha = 0.65f)
                                )
                            )
                        )
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            // Header row: Up Next + duration pill + Shuffle / Clear controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(primary.copy(alpha = 0.24f), secondary.copy(alpha = 0.14f))
                                )
                            )
                            .border(1.dp, primary.copy(alpha = 0.36f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Up Next",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            letterSpacing = (-0.4).sp,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (queue.isEmpty()) "0 tracks"
                                else "${queue.size} tracks • ${formatTotalDuration(totalDurationMs)}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VelvetSecondaryButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShuffleQueue()
                        },
                        enabled = queue.size > 1,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("queue_shuffle_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp), tint = primary)
                        Spacer(Modifier.width(5.dp))
                        Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                    }
                    VelvetSecondaryButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClearQueue()
                        },
                        enabled = queue.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("queue_clear_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Specular hairline divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Spacer(Modifier.height(14.dp))

            if (queue.isEmpty()) {
                EmptyStateCard(
                    title = "Queue is quiet",
                    subtitle = "Tap any song or use Play Next to build your listening session.",
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val currentTrack = queue.getOrNull(currentIndex)
                if (currentTrack != null) {
                    Text(
                        text = "NOW PLAYING",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = primary,
                        modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
                    )
                    GlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = primary.copy(alpha = 0.13f),
                        glowTint = primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(20.dp),
                                ambientColor = primary.copy(alpha = 0.30f),
                                spotColor = secondary.copy(alpha = 0.22f)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            primary.copy(alpha = 0.16f),
                                            secondary.copy(alpha = 0.06f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                artworkUri = currentTrack.artworkUriString,
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(13.dp),
                                targetSizePx = 160,
                                showInnerRim = true
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentTrack.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    currentTrack.qualityBadge?.let { badge ->
                                        AudioQualityBadge(text = badge.substringBefore(" •"))
                                    }
                                    Text(
                                        text = "${currentTrack.artist}  •  ${formatDuration(currentTrack.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            PlayingEqualizerIndicator(
                                isPlaying = isPlaying,
                                color = primary,
                                secondaryColor = secondary,
                                barCount = 4
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                Text(
                    text = "QUEUE ORDER",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(
                        items = queue,
                        key = { index, _ -> stableKeys[index] }
                    ) { index, track ->
                        val isCurrent = index == currentIndex
                        val rowBg by animateColorAsState(
                            targetValue = if (isCurrent) primary.copy(alpha = 0.14f) else BgCard.copy(alpha = 0.78f),
                            animationSpec = tween(220),
                            label = "queue_row_bg"
                        )
                        val rowInteraction = remember { MutableInteractionSource() }
                        val rowShape = RoundedCornerShape(15.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .pressScale(rowInteraction, 0.985f)
                                .clip(rowShape)
                                .background(rowBg)
                                .border(
                                    width = 0.9.dp,
                                    color = if (isCurrent) primary.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.06f),
                                    shape = rowShape
                                )
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlayAt(index)
                                }
                                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
                                .testTag("queue_item_$index"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.width(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCurrent) {
                                    PlayingEqualizerIndicator(
                                        isPlaying = isPlaying,
                                        color = primary,
                                        secondaryColor = secondary,
                                        barCount = 3
                                    )
                                } else {
                                    Text(
                                        text = "${index + 1}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            ArtworkImage(
                                artworkUri = track.artworkUriString,
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                targetSizePx = 160,
                                showInnerRim = true
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isCurrent) primary else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${track.artist}  •  ${formatDuration(track.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveItem(index, index - 1)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move up",
                                    tint = if (index > 0) TextSecondary else TextMuted.copy(alpha = 0.28f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (index < queue.lastIndex) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveItem(index, index + 1)
                                    }
                                },
                                enabled = index < queue.lastIndex,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move down",
                                    tint = if (index < queue.lastIndex) TextSecondary else TextMuted.copy(alpha = 0.28f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRemoveAt(index)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = TextMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

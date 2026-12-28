package com.example.ui.deck

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.RepeatModeOption
import com.example.model.VisualizerFrame
import com.example.model.formatDuration
import com.example.ui.ArtworkBox
import com.example.ui.CleanCard
import com.example.ui.EmeraldSlider
import com.example.ui.EmptyStateCard
import com.example.ui.StatusBadgePill
import com.example.ui.theme.BodyFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SonicColors
import kotlin.math.abs

@Composable
fun DeckScreen(
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    visualizerFrame: VisualizerFrame,
    isFavorite: Boolean,
    showMiniVisualizer: Boolean,
    showQualityBadge: Boolean,
    bottomInsetPadding: Dp,
    onRegisterVisualizer: () -> Unit,
    onUnregisterVisualizer: () -> Unit,
    onBack: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    val track = playbackState.currentTrack

    DisposableEffect(showMiniVisualizer) {
        if (showMiniVisualizer) onRegisterVisualizer()
        onDispose { if (showMiniVisualizer) onUnregisterVisualizer() }
    }

    val spinTransition = rememberInfiniteTransition(label = "vinylSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinylAngle"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInsetPadding + 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Clean Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("player_back_button")) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = palette.ink
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "NOW PLAYING",
                    style = TextStyle(
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp
                    ),
                    color = palette.inkMuted
                )
                if (playbackState.queue.isNotEmpty() && playbackState.currentQueueIndex >= 0) {
                    Text(
                        text = "${playbackState.currentQueueIndex + 1} of ${playbackState.queue.size}",
                        style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp),
                        color = palette.inkSecondary
                    )
                }
            }
            IconButton(onClick = onOpenQueue, modifier = Modifier.testTag("player_queue_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = stringResource(R.string.cd_queue),
                    tint = palette.ink
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (track == null) {
            Spacer(Modifier.height(28.dp))
            EmptyStateCard(
                icon = Icons.Rounded.MusicNote,
                title = "Nothing Playing",
                actionLabel = "Browse Library",
                onAction = onOpenLibrary
            )
            return@Column
        }

        // Single Vinyl Disc (honoring user preference: keep single vinyl disc + mini visualizer)
        Box(
            modifier = Modifier
                .widthIn(max = 288.dp)
                .fillMaxWidth(0.76f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            // Soft outer emerald halo ring
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(palette.primarySoft.copy(alpha = 0.75f))
                    .border(1.5.dp, palette.primary.copy(alpha = 0.2f), CircleShape)
            )
            // Subtle vinyl platter grooves
            Box(
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .shadow(
                        elevation = if (palette.isDark) 0.dp else 12.dp,
                        shape = CircleShape,
                        ambientColor = palette.heroStart.copy(alpha = 0.22f),
                        spotColor = palette.heroStart.copy(alpha = 0.22f)
                    )
                    .clip(CircleShape)
                    .background(Color(0xFF101916))
                    .graphicsLayer {
                        rotationZ = if (playbackState.isPlaying) spinAngle else 0f
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rMax = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    listOf(0.92f, 0.84f, 0.76f, 0.68f).forEach { factor ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = rMax * factor,
                            center = center,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                        )
                    }
                }
                ArtworkBox(
                    uriString = track.artworkUriString,
                    contentDescription = track.title,
                    cornerRadius = 999.dp,
                    modifier = Modifier.fillMaxSize(0.66f)
                )
                // Center spindle hole
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(palette.bg)
                        .border(2.dp, palette.primary.copy(alpha = 0.45f), CircleShape)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Live Mini Visualizer (rounded emerald bars matching reference bar charts)
        if (showMiniVisualizer) {
            CleanCard(
                cornerRadius = 18.dp,
                backgroundColor = palette.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clickable(onClick = onOpenVisualizer)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val bars = 28
                    val gap = 4.dp.toPx()
                    val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                    val spec = visualizerFrame.spectrum
                    for (i in 0 until bars) {
                        val srcIdx = ((i.toFloat() / bars) * (spec.size - 1)).toInt().coerceIn(0, spec.lastIndex)
                        val energy = if (playbackState.isPlaying) {
                            spec[srcIdx].coerceIn(0.08f, 1f)
                        } else {
                            0.12f
                        }
                        val bh = (size.height * energy).coerceAtLeast(4.dp.toPx())
                        val x = i * (barW + gap)
                        val y = (size.height - bh) / 2f
                        drawRoundRect(
                            color = palette.primary.copy(alpha = 0.35f + 0.65f * energy),
                            topLeft = Offset(x, y),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // Title, Artist, Quality Badge & Favorite
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = track.title,
                    style = TextStyle(
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = (-0.4).sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = track.artist,
                        style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp),
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showQualityBadge && !track.qualityBadge.isNullOrBlank()) {
                        StatusBadgePill(text = track.qualityBadge!!)
                    }
                }
            }
            IconButton(
                onClick = { onToggleFavorite(track.uriString) },
                modifier = Modifier.testTag("player_favorite_button")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (isFavorite) palette.chipCoral else palette.inkSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Seek Slider & Tabular Timestamps
        val duration = playbackState.durationMs.coerceAtLeast(1L)
        val posFrac = (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        EmeraldSlider(
            value = posFrac,
            onValueChange = { frac -> onSeek((frac * duration).toLong()) },
            modifier = Modifier.testTag("player_seek_slider")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(playbackState.positionMs),
                style = TextStyle(fontFamily = MonoFont, fontSize = 11.sp, fontFeatureSettings = "tnum"),
                color = palette.inkSecondary
            )
            val remaining = (playbackState.durationMs - playbackState.positionMs).coerceAtLeast(0L)
            Text(
                text = "-${formatDuration(remaining)}",
                style = TextStyle(fontFamily = MonoFont, fontSize = 11.sp, fontFeatureSettings = "tnum"),
                color = palette.inkMuted
            )
        }

        Spacer(Modifier.height(14.dp))

        // Primary Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("player_shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.cd_shuffle),
                    tint = if (playbackState.shuffleEnabled) palette.primary else palette.inkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("player_prev_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_previous),
                    tint = palette.ink,
                    modifier = Modifier.size(34.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(
                        elevation = if (palette.isDark) 0.dp else 10.dp,
                        shape = CircleShape,
                        ambientColor = palette.primary.copy(alpha = 0.35f),
                        spotColor = palette.primary.copy(alpha = 0.35f)
                    )
                    .clip(CircleShape)
                    .background(palette.heroBrush)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("player_play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("player_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = palette.ink,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("player_repeat_button")
            ) {
                Icon(
                    imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = stringResource(R.string.cd_repeat),
                    tint = if (playbackState.repeatMode != RepeatModeOption.OFF) palette.primary else palette.inkMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Clean Quick Action Strip (Effects, Visualizer, Queue)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlayerActionPill(
                icon = Icons.Rounded.Tune,
                label = "Effects",
                active = effectsState.hasAnyActiveEffect(),
                onClick = onOpenEffects,
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_effects_pill")
            )
            PlayerActionPill(
                icon = Icons.Rounded.GraphicEq,
                label = "Visualizer",
                active = false,
                onClick = onOpenVisualizer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_visualizer_pill")
            )
            PlayerActionPill(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Queue",
                active = false,
                onClick = onOpenQueue,
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_queue_pill")
            )
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) palette.primarySoft else palette.surface)
            .border(1.dp, if (active) palette.primary.copy(alpha = 0.4f) else palette.line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) palette.primary else palette.inkSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
            color = if (active) palette.primary else palette.ink,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

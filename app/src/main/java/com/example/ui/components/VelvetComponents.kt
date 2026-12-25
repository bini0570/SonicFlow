package com.example.ui.components

import android.graphics.Bitmap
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.model.AudioTrack
import com.example.model.formatDuration
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun VelvetLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(primary.copy(alpha = 0.25f), secondary.copy(alpha = 0.16f))
                )
            )
            .border(1.dp, primary.copy(alpha = 0.38f), RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.58f)) {
            val w = this.size.width
            val h = this.size.height
            val barW = w * 0.16f
            val heights = floatArrayOf(0.42f, 0.88f, 0.58f, 0.96f)
            val gap = (w - barW * heights.size) / (heights.size - 1)
            val barBrush = Brush.verticalGradient(listOf(primary, secondary))

            heights.forEachIndexed { index, frac ->
                val bh = h * frac
                val x = index * (barW + gap)
                val y = (h - bh) * 0.5f
                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(x, y),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
    }
}

@Composable
fun SonicFlowPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    VelvetPrimaryButton(onClick, modifier, enabled, contentPadding, content)
}

@Composable
fun VelvetPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val primary = MaterialTheme.colorScheme.primary
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        contentPadding = contentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = BgElevated,
            disabledContentColor = TextMuted
        ),
        modifier = modifier
            .pressScale(interactionSource)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = primary.copy(alpha = 0.42f),
                        spotColor = primary.copy(alpha = 0.42f)
                    )
                } else Modifier
            ),
        content = content
    )
}

@Composable
fun VelvetSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = if (enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (enabled) TextPrimary else TextMuted,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

@Composable
fun VelvetCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = SubtleBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier.pressScale(interactionSource, pressedScale = 0.98f)
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun VelvetSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    contentDescriptionText: String = "Toggle"
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> BgElevated.copy(alpha = 0.45f)
            checked -> accentColor
            else -> BgElevated
        },
        animationSpec = tween(200),
        label = "switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked && enabled) accentColor.copy(alpha = 0.7f) else SubtleBorder,
        animationSpec = tween(200),
        label = "switch_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switch_thumb"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(width = 48.dp, height = 28.dp)
            .semantics { contentDescription = contentDescriptionText }
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Switch
            ) { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(22.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked && enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
        )
    }
}

@Composable
fun VelvetPremiumSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    secondaryAccent: Color = MaterialTheme.colorScheme.secondary,
    enabled: Boolean = true
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val normalizedTarget = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(normalizedTarget) }
    var widthPx by remember { mutableFloatStateOf(1f) }

    val displayFraction = if (isDragging) dragFraction else normalizedTarget
    val animatedFraction by animateFloatAsState(
        targetValue = displayFraction,
        animationSpec = if (isDragging) tween(0) else tween(80, easing = FastOutSlowInEasing),
        label = "slider_progress"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.32f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "slider_thumb_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                        dragFraction = frac
                        onValueChange(valueRange.start + frac * span)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        dragFraction = frac
                        onValueChange(valueRange.start + frac * span)
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
            val cy = size.height * 0.5f
            val pad = 8.dp.toPx()
            val trackStart = pad
            val trackEnd = (size.width - pad).coerceAtLeast(trackStart + 1f)
            val trackW = trackEnd - trackStart
            val activeX = trackStart + trackW * animatedFraction.coerceIn(0f, 1f)
            val trackH = if (isDragging) 5.dp.toPx() else 3.5.dp.toPx()

            drawLine(
                color = Color(0xFFC8C8D2),
                start = Offset(trackStart, cy),
                end = Offset(trackEnd, cy),
                strokeWidth = trackH,
                cap = StrokeCap.Round
            )

            if (activeX > trackStart + 1f) {
                drawLine(
                    color = accentColor.copy(alpha = if (isDragging) 0.24f else 0.12f),
                    start = Offset(trackStart, cy),
                    end = Offset(activeX, cy),
                    strokeWidth = trackH * 2.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(accentColor, secondaryAccent),
                        startX = trackStart,
                        endX = activeX.coerceAtLeast(trackStart + 1f)
                    ),
                    start = Offset(trackStart, cy),
                    end = Offset(activeX, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }

            val baseThumbR = 6.dp.toPx()
            val thumbR = baseThumbR * thumbScale
            drawCircle(
                color = accentColor.copy(alpha = if (isDragging) 0.22f else 0.10f),
                radius = thumbR * 1.85f,
                center = Offset(activeX, cy)
            )
            drawCircle(
                color = if (enabled) Color.White else BgElevated,
                radius = thumbR,
                center = Offset(activeX, cy)
            )
            drawCircle(
                color = if (enabled) accentColor else TextMuted,
                radius = thumbR,
                center = Offset(activeX, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
fun PlayingEqualizerBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val vals = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "mini_eq_bars")
        val p1 by infinite.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
            label = "eq_b1"
        )
        val p2 by infinite.animateFloat(
            initialValue = 0.90f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
            label = "eq_b2"
        )
        val p3 by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
            label = "eq_b3"
        )
        floatArrayOf(p1, p2, p3)
    } else {
        floatArrayOf(0.45f, 0.72f, 0.38f)
    }

    Canvas(modifier = modifier.size(16.dp)) {
        val h = size.height
        val w = size.width
        val barW = w * 0.22f
        val gap = (w - barW * 3) / 2f

        vals.forEachIndexed { idx, frac ->
            val bh = (h * frac).coerceAtLeast(3f)
            val x = idx * (barW + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, h - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun PlaylistCollageArtwork(
    tracks: List<AudioTrack>,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    val artUris = remember(tracks) {
        tracks.mapNotNull { it.artworkUriString }.distinct().take(4)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(BgElevated),
        contentAlignment = Alignment.Center
    ) {
        when {
            artUris.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        ArtworkImage(artUris[0], modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp))
                        ArtworkImage(artUris[1], modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp))
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        ArtworkImage(artUris[2], modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp))
                        ArtworkImage(artUris[3], modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp))
                    }
                }
            }
            artUris.isNotEmpty() -> {
                ArtworkImage(artUris.first(), modifier = Modifier.fillMaxSize(), shape = shape)
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun TrackRowItem(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrent) primary.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            ArtworkImage(
                artworkUri = track.artworkUriString,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(11.dp)
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.Black.copy(alpha = 0.56f)),
                    contentAlignment = Alignment.Center
                ) {
                    PlayingEqualizerBars(isPlaying = isPlaying, color = Color.White)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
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
                text = "${track.artist}  ·  ${formatDuration(track.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                tint = if (isFavorite) AccentRose else TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = BgSecondary
            ) {
                DropdownMenuItem(
                    text = { Text("Play Next") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Queue") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onAddToPlaylist()
                    }
                )
            }
        }
    }
}

@Composable
fun SkeletonTrackList(count: Int = 6) {
    val infinite = rememberInfiniteTransition(label = "skeleton")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeleton_alpha"
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(BgCard.copy(alpha = alpha))
                )
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(13.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(BgCard.copy(alpha = alpha))
                    )
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(BgCard.copy(alpha = alpha * 0.8f))
                    )
                }
            }
        }
    }
}

data class ArtworkPalette(
    val primaryGlow: Color,
    val secondaryGlow: Color
)

@Composable
fun rememberArtworkPalette(
    artworkUri: String?,
    fallbackPrimary: Color,
    fallbackSecondary: Color
): ArtworkPalette {
    val context = LocalContext.current
    var extracted by remember(fallbackPrimary, fallbackSecondary) {
        mutableStateOf(ArtworkPalette(fallbackPrimary, fallbackSecondary))
    }

    LaunchedEffect(artworkUri, fallbackPrimary, fallbackSecondary) {
        if (artworkUri.isNullOrBlank()) {
            extracted = ArtworkPalette(fallbackPrimary, fallbackSecondary)
            return@LaunchedEffect
        }
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(40)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable?.toBitmap(
                    width = 32,
                    height = 32,
                    config = Bitmap.Config.ARGB_8888
                ) ?: return@runCatching null
                extractDominantColors(bitmap, fallbackPrimary, fallbackSecondary)
            }.getOrNull()
        }
        extracted = sampled ?: ArtworkPalette(fallbackPrimary, fallbackSecondary)
    }

    val smoothPrimary by animateColorAsState(
        targetValue = extracted.primaryGlow,
        animationSpec = tween(550),
        label = "art_glow_primary"
    )
    val smoothSecondary by animateColorAsState(
        targetValue = extracted.secondaryGlow,
        animationSpec = tween(550),
        label = "art_glow_secondary"
    )
    return ArtworkPalette(smoothPrimary, smoothSecondary)
}

private fun extractDominantColors(
    bitmap: Bitmap,
    fallbackPrimary: Color,
    fallbackSecondary: Color
): ArtworkPalette {
    var bestColor1 = fallbackPrimary.toArgb()
    var bestScore1 = -1f
    var bestColor2 = fallbackSecondary.toArgb()
    var bestScore2 = -1f

    val hsv = FloatArray(3)
    for (y in 0 until bitmap.height step 2) {
        for (x in 0 until bitmap.width step 2) {
            val pixel = bitmap.getPixel(x, y)
            android.graphics.Color.colorToHSV(pixel, hsv)
            val sat = hsv[1]
            val valBright = hsv[2]
            if (valBright < 0.18f) continue
            val vibrancy = sat * 1.6f + (1f - kotlin.math.abs(valBright - 0.62f))
            if (vibrancy > bestScore1) {
                bestScore2 = bestScore1
                bestColor2 = bestColor1
                bestScore1 = vibrancy
                bestColor1 = pixel
            } else if (vibrancy > bestScore2 && kotlin.math.abs(pixel - bestColor1) > 0x00222222) {
                bestScore2 = vibrancy
                bestColor2 = pixel
            }
        }
    }

    fun boostColor(argb: Int): Color {
        android.graphics.Color.colorToHSV(argb, hsv)
        hsv[1] = max(0.38f, min(0.85f, hsv[1]))
        hsv[2] = max(0.55f, min(0.92f, hsv[2]))
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    return ArtworkPalette(
        primaryGlow = if (bestScore1 > 0f) boostColor(bestColor1) else fallbackPrimary,
        secondaryGlow = if (bestScore2 > 0f) boostColor(bestColor2) else fallbackSecondary
    )
}

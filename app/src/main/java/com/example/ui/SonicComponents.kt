package com.example.ui

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Color as AndroidColor
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Scale
import com.example.model.AudioTrack
import com.example.model.formatDuration
import com.example.ui.theme.InterFont
import com.example.ui.theme.SonicColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

fun Modifier.tactilePress(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactileScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun CenteredNexoraBanner(modifier: Modifier = Modifier) {
    val colors = SonicColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(
            colors.ink,
            colors.primaryBright,
            colors.ink
        )
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "NEXORA",
            style = TextStyle(
                fontFamily = InterFont,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                letterSpacing = 8.sp,
                brush = gradient
            ),
            maxLines = 1
        )
    }
}

@Composable
fun CleanCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    containerColor: Color = SonicColors.current.surface,
    borderColor: Color = SonicColors.current.line,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = SonicColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.surfaceMuted,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.inkSecondary,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "pillFg"
    )
    Surface(
        modifier = modifier.tactilePress(onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, colors.line),
        tonalElevation = 0.dp
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = SonicColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.surfaceMuted,
            disabledContentColor = colors.inkMuted
        ),
        contentPadding = PaddingValues(horizontal = 18.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
fun ArtworkBox(
    artworkUri: Uri?,
    size: Dp,
    cornerRadius: Dp = 12.dp,
    isPlaying: Boolean = false,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    val context = LocalContext.current
    val pxSize = with(LocalDensity.current) { size.roundToPx().coerceIn(64, 720) }
    var imageLoaded by remember(artworkUri) { mutableStateOf(false) }

    val imageRequest = remember(artworkUri, pxSize) {
        artworkUri?.let { uri ->
            ImageRequest.Builder(context)
                .data(uri)
                .size(pxSize, pxSize)
                .scale(Scale.FILL)
                .crossfade(true)
                .build()
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.surfaceMuted, colors.surfaceElevated)
                )
            )
            .border(0.5.dp, colors.lineStrong.copy(alpha = 0.65f), RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (!imageLoaded) {
            val iconSize = (size * 0.40f).coerceIn(16.dp, 68.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = colors.primaryBright.copy(alpha = 0.85f),
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = { imageLoaded = true },
                onError = { imageLoaded = false },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isPlaying && size <= 76.dp) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f)),
                contentAlignment = Alignment.Center
            ) {
                MiniEqualizerBars(color = colors.primaryBright)
            }
        }
    }
}

@Composable
fun MiniEqualizerBars(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "miniEq")
    val b1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(410, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(470, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )
    Canvas(modifier = modifier.size(16.dp, 13.dp)) {
        val barWidth = 2.6.dp.toPx()
        val gap = (size.width - barWidth * 3f) / 2f
        val heights = floatArrayOf(b1, b2, b3)
        heights.forEachIndexed { idx, frac ->
            val barH = size.height * frac
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Clean edge-to-edge pro track list row with subtle active tint and optional hairline divider,
 * avoiding heavy card clutter around every list element.
 */
@Composable
fun CleanTrackRow(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    showDivider: Boolean = true
) {
    val colors = SonicColors.current
    val rowBg by animateColorAsState(
        targetValue = if (isCurrent) colors.primarySoft.copy(alpha = 0.65f) else Color.Transparent,
        animationSpec = tween(220),
        label = "rowBg"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .tactilePress(pressedScale = 0.985f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkBox(
                artworkUri = track.artworkUri,
                size = 48.dp,
                cornerRadius = 10.dp,
                isPlaying = isCurrent && isPlaying,
                contentDescription = track.title
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) colors.primaryBright else colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (trailingBadge != null) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceMuted
                    ) {
                        Text(
                            text = trailingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = formatDuration(track.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrent) colors.primaryBright else colors.inkMuted
                )
            }
        }
        if (showDivider && !isCurrent) {
            HorizontalDivider(
                color = colors.line,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 68.dp, end = 8.dp)
            )
        }
    }
}

@Composable
fun CleanSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surfaceMuted,
        animationSpec = tween(200),
        label = "switchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.primaryBright.copy(alpha = 0.55f) else colors.lineStrong,
        animationSpec = tween(200),
        label = "switchBorder"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switchThumb"
    )
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(19.dp)
                .clip(CircleShape)
                .background(if (checked) colors.onPrimary else colors.inkSecondary)
        )
    }
}

/**
 * Custom pro-audio horizontal slider with sleek 4dp track, glowing active fill,
 * optional center-detent tick, and responsive machined thumb with haptic detent feedback.
 */
@Composable
fun VelvetSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    detentValue: Float? = null,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val colors = SonicColors.current
    val haptics = LocalHapticFeedback.current
    val minVal = valueRange.start
    val maxVal = valueRange.endInclusive
    val span = (maxVal - minVal).coerceAtLeast(1e-5f)
    val clamped = value.coerceIn(minVal, maxVal)
    val fraction = ((clamped - minVal) / span).coerceIn(0f, 1f)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    val thumbRadiusScale by animateFloatAsState(
        targetValue = if (isDragging) 1.28f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "sliderThumbScale"
    )

    val padPx = with(LocalDensity.current) { 10.dp.toPx() }

    fun mapOffsetToValue(x: Float): Float {
        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val rawFrac = ((x - padPx) / usable).coerceIn(0f, 1f)
        var mapped = minVal + rawFrac * span
        if (detentValue != null && abs(mapped - detentValue) < span * 0.024f) {
            if (abs(clamped - detentValue) >= span * 0.024f) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            mapped = detentValue
        }
        return mapped.coerceIn(minVal, maxVal)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, minVal, maxVal, detentValue) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onValueChange(mapOffsetToValue(offset.x))
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, minVal, maxVal, detentValue) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        onValueChange(mapOffsetToValue(offset.x))
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onValueChange(mapOffsetToValue(change.position.x))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)
            val cy = size.height / 2f
            val trackH = 4.dp.toPx()

            // Track background
            drawRoundRect(
                color = colors.surfaceElevated,
                topLeft = Offset(padPx, cy - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )

            // Detent origin or start
            val originFrac = if (detentValue != null) {
                ((detentValue - minVal) / span).coerceIn(0f, 1f)
            } else 0f
            val thumbX = padPx + usableW * fraction
            val originX = padPx + usableW * originFrac

            val activeLeft = minOf(originX, thumbX)
            val activeWidth = abs(thumbX - originX)
            if (activeWidth > 0.5f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.primary, colors.primaryBright),
                        startX = activeLeft,
                        endX = activeLeft + activeWidth
                    ),
                    topLeft = Offset(activeLeft, cy - trackH / 2f),
                    size = Size(activeWidth, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
            }

            // Optional detent notch
            if (detentValue != null) {
                drawCircle(
                    color = colors.inkMuted.copy(alpha = 0.7f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(originX, cy)
                )
            }

            // Touch halo when dragging
            if (isDragging) {
                drawCircle(
                    color = colors.primaryBright.copy(alpha = 0.22f),
                    radius = 15.dp.toPx(),
                    center = Offset(thumbX, cy)
                )
            }

            // Outer ring + precision machined thumb core
            val thumbR = 7.dp.toPx() * thumbRadiusScale
            drawCircle(
                color = colors.surface,
                radius = thumbR + 1.5.dp.toPx(),
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = if (enabled) colors.primaryBright else colors.inkMuted,
                radius = thumbR,
                center = Offset(thumbX, cy)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = SonicColors.current
    CleanCard(modifier = modifier, contentPadding = PaddingValues(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.primarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primaryBright,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                PrimaryPillButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun rememberDynamicAccent(artworkUri: Uri?, defaultColor: Color): Color {
    val context = LocalContext.current
    var extracted by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(artworkUri) {
        if (artworkUri == null) {
            extracted = null
            return@LaunchedEffect
        }
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(96, 96)
                    .allowHardware(false)
                    .build()
                val drawable = context.imageLoader.execute(request).drawable
                val bitmap: Bitmap? = (drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    withContext(Dispatchers.Default) {
                        extractVibrantColor(bitmap)
                    }
                } else {
                    null
                }
            }.getOrNull()
        }
        extracted = sampled
    }

    val target = extracted ?: defaultColor
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "dynamicAccent"
    )
    return animated
}

private fun extractVibrantColor(bitmap: Bitmap): Color? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val stepX = (w / 12).coerceAtLeast(1)
    val stepY = (h / 12).coerceAtLeast(1)
    val hsv = FloatArray(3)
    var bestScore = -1f
    var bestColor: Int? = null
    var sumR = 0L
    var sumG = 0L
    var sumB = 0L
    var count = 0
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bitmap.getPixel(x, y)
            if (AndroidColor.alpha(px) > 128) {
                val r = AndroidColor.red(px)
                val g = AndroidColor.green(px)
                val b = AndroidColor.blue(px)
                sumR += r
                sumG += g
                sumB += b
                count++
                AndroidColor.colorToHSV(px, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                if (valB in 0.22f..0.95f && sat > 0.25f) {
                    val score = sat * 1.6f + valB * 0.4f
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = px
                    }
                }
            }
            x += stepX
        }
        y += stepY
    }
    if (bestColor != null) return Color(bestColor)
    if (count == 0) return null
    return Color(AndroidColor.rgb((sumR / count).toInt(), (sumG / count).toInt(), (sumB / count).toInt()))
}

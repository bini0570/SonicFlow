package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.R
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Sharp tactile depression on press */
fun Modifier.tactilePress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessHigh),
        label = "tactile"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Hairline(
    modifier: Modifier = Modifier,
    color: Color = CarbonLine
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

@Composable
fun ArtworkBox(
    uri: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
    sizePx: Int? = null
) {
    val fallback = painterResource(R.drawable.img_default_artwork)
    Box(
        modifier = modifier
            .clip(shape)
            .background(CarbonRaised)
    ) {
        if (uri.isNullOrBlank()) {
            Image(
                painter = fallback,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val context = LocalContext.current
            val request = remember(uri, sizePx) {
                ImageRequest.Builder(context)
                    .data(uri)
                    .crossfade(180)
                    .apply { if (sizePx != null) size(sizePx) }
                    .build()
            }
            AsyncImage(
                model = request,
                placeholder = fallback,
                error = fallback,
                fallback = fallback,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun StatusLed(
    active: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 7.dp
) {
    val pulse by rememberInfiniteTransition(label = "led").animateFloat(
        initialValue = 1f,
        targetValue = if (active) 0.35f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "led_alpha"
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) color.copy(alpha = pulse) else SlateInk.copy(alpha = 0.45f))
    )
}

@Composable
fun MonoTag(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null
) {
    val bg by animateColorAsState(
        targetValue = if (active) accent else CarbonSurface,
        animationSpec = tween(160),
        label = "tag_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.onPrimary else PewterInk,
        animationSpec = tween(160),
        label = "tag_fg"
    )
    val borderColor = if (active) accent else CarbonLine

    Surface(
        shape = RoundedCornerShape(3.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFont,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun IndustrialButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    icon: ImageVector? = null
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val bg = if (primary) MaterialTheme.colorScheme.primary else CarbonRaised
    val fg = if (primary) MaterialTheme.colorScheme.onPrimary else BoneInk
    val border = if (primary) MaterialTheme.colorScheme.primary else CarbonLineStrong

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .height(44.dp)
            .tactilePress(interaction)
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HardwareSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    val trackColor by animateColorAsState(
        targetValue = if (checked) accent else CarbonRaised,
        animationSpec = tween(160),
        label = "sw_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessHigh),
        label = "sw_thumb"
    )
    val thumbColor = if (checked) MaterialTheme.colorScheme.onPrimary else PewterInk

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(trackColor)
            .border(1.dp, if (checked) accent else CarbonLineStrong, RoundedCornerShape(3.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(thumbColor)
        )
    }
}

@Composable
fun HardwareSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var widthPx by remember { mutableFloatStateOf(1f) }

    fun updateFromX(x: Float) {
        val ratio = (x / widthPx).coerceIn(0f, 1f)
        onValueChange(valueRange.start + ratio * span)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    updateFromX(offset.x)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        updateFromX(change.position.x)
                    },
                    onDragEnd = { onValueChangeFinished?.invoke() },
                    onDragCancel = { onValueChangeFinished?.invoke() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackH = 3.dp.toPx()
            val fillW = size.width * frac

            // Tick grid underneath
            val ticks = 20
            for (i in 0..ticks) {
                val tx = size.width * (i.toFloat() / ticks)
                val major = i % 5 == 0
                val th = if (major) 9.dp.toPx() else 5.dp.toPx()
                drawLine(
                    color = if (tx <= fillW) accent.copy(alpha = 0.55f) else CarbonLine,
                    start = Offset(tx, cy - th / 2f),
                    end = Offset(tx, cy + th / 2f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Base rail
            drawRect(
                color = CarbonLineStrong,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH)
            )
            // Active fill
            drawRect(
                color = accent,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(fillW, trackH)
            )
            // Machined needle thumb
            val thumbW = 6.dp.toPx()
            val thumbH = 18.dp.toPx()
            val tx = (fillW - thumbW / 2f).coerceIn(0f, size.width - thumbW)
            drawRect(
                color = BoneInk,
                topLeft = Offset(tx, cy - thumbH / 2f),
                size = Size(thumbW, thumbH)
            )
        }
    }
}

@Composable
fun MiniWaveMeter(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val t by rememberInfiniteTransition(label = "mw").animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "mw_t"
    )
    Canvas(modifier = modifier) {
        val bars = 4
        val gap = 2.dp.toPx()
        val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(1f)
        for (i in 0 until bars) {
            val hFrac = if (isPlaying) {
                (0.28f + 0.68f * abs(kotlin.math.sin(t + i * 1.35f))).coerceIn(0.2f, 1f)
            } else {
                0.2f
            }
            val bh = size.height * hFrac
            drawRect(
                color = color,
                topLeft = Offset(i * (bw + gap), size.height - bh),
                size = Size(bw, bh)
            )
        }
    }
}

@Composable
fun EmptyPoster(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, CarbonLine, RoundedCornerShape(4.dp))
            .background(CarbonSurface)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(3.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = DisplayFont),
            color = BoneInk
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IndustrialButton(label = actionLabel, onClick = onAction, primary = true)
                if (secondaryLabel != null && onSecondary != null) {
                    IndustrialButton(label = secondaryLabel, onClick = onSecondary, primary = false)
                }
            }
        }
    }
}

@Composable
fun rememberDynamicAccent(
    artworkUri: String?,
    enabled: Boolean,
    fallback: Color
): Color {
    val context = LocalContext.current
    var extracted by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(artworkUri, enabled) {
        if (!enabled || artworkUri.isNullOrBlank()) {
            extracted = null
            return@LaunchedEffect
        }
        val color = withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(48)
                    .allowHardware(false)
                    .build()
                val res = context.imageLoader.execute(req) as? SuccessResult ?: return@runCatching null
                val bmp: Bitmap = res.drawable.toBitmap(32, 32)
                var bestColor = 0
                var bestScore = 0f
                val hsv = FloatArray(3)
                for (y in 0 until bmp.height step 2) {
                    for (x in 0 until bmp.width step 2) {
                        val px = bmp.getPixel(x, y)
                        android.graphics.Color.colorToHSV(px, hsv)
                        val sat = hsv[1]
                        val v = hsv[2]
                        if (sat > 0.35f && v in 0.35f..0.95f) {
                            val score = sat * v
                            if (score > bestScore) {
                                bestScore = score
                                bestColor = px
                            }
                        }
                    }
                }
                if (bestScore > 0f) Color(bestColor) else null
            }.getOrNull()
        }
        extracted = color
    }

    val target = if (enabled && extracted != null) extracted!! else fallback
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(550),
        label = "dyn_accent"
    )
    return animated
}

fun formatBytes(bytes: Long): String {
    return when {
        bytes <= 0L -> "0 KB"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${max(1L, bytes / 1024L)} KB"
        else -> String.format("%.1f MB", min(bytes / (1024.0 * 1024.0), 999.9))
    }
}

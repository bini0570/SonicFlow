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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.model.AudioTrack
import com.example.model.formatDuration
import com.example.ui.theme.AccentIvoryGold
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.955f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Signature OLED "Obsidian Vinyl × Liquid Aurora" drifting multi-point mesh backdrop.
 * Reacts organically to [bassEnergy] over pure [BgMain] with zero harsh banding.
 */
@Composable
fun LiquidAuroraBackground(
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color = primaryColor,
    bassEnergy: Float = 0f,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infinite = rememberInfiniteTransition(label = "liquid_aurora")
    val orbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_orbit"
    )
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 31_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_drift"
    )

    val bass = bassEnergy.coerceIn(0f, 1.2f)
    val clampedIntensity = intensity.coerceIn(0f, 1.5f)

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = BgMain)

        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f || clampedIntensity <= 0.01f) return@Canvas

        val maxDim = max(w, h)
        val bassBoost = 1f + bass * 0.22f
        val alphaBoost = (1f + bass * 0.28f) * clampedIntensity

        // Blob 1: Primary aurora drifting across upper-left to center
        val c1 = Offset(
            x = w * (0.22f + 0.19f * cos(orbit)),
            y = h * (0.20f + 0.12f * sin(orbit * 1.0f + 0.5f))
        )
        val r1 = maxDim * 0.72f * bassBoost
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to primaryColor.copy(alpha = (0.30f * alphaBoost).coerceAtMost(0.56f)),
                0.34f to primaryColor.copy(alpha = (0.14f * alphaBoost).coerceAtMost(0.28f)),
                0.68f to primaryColor.copy(alpha = (0.04f * alphaBoost).coerceAtMost(0.10f)),
                1.0f to Color.Transparent,
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )

        // Blob 2: Secondary iridescent cyan/accent sweeping lower-right
        val c2 = Offset(
            x = w * (0.78f + 0.16f * sin(orbit * 0.9f + 1.7f)),
            y = h * (0.64f + 0.17f * cos(drift + 0.8f))
        )
        val r2 = maxDim * 0.68f * (1f + bass * 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to secondaryColor.copy(alpha = (0.24f * alphaBoost).coerceAtMost(0.48f)),
                0.36f to secondaryColor.copy(alpha = (0.11f * alphaBoost).coerceAtMost(0.22f)),
                0.70f to secondaryColor.copy(alpha = (0.03f * alphaBoost).coerceAtMost(0.08f)),
                1.0f to Color.Transparent,
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )

        // Blob 3: Tertiary velvet highlight gliding along upper-right
        val c3 = Offset(
            x = w * (0.74f + 0.22f * cos(drift * 1.1f + 2.4f)),
            y = h * (0.28f + 0.18f * sin(drift * 0.8f + 1.1f))
        )
        val r3 = maxDim * 0.56f * bassBoost
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to tertiaryColor.copy(alpha = (0.18f * alphaBoost).coerceAtMost(0.38f)),
                0.40f to tertiaryColor.copy(alpha = (0.08f * alphaBoost).coerceAtMost(0.16f)),
                0.75f to tertiaryColor.copy(alpha = (0.02f * alphaBoost).coerceAtMost(0.05f)),
                1.0f to Color.Transparent,
                center = c3,
                radius = r3
            ),
            radius = r3,
            center = c3
        )

        // Blob 4: Subtle bass-reactive deep underglow at bottom center
        val c4 = Offset(
            x = w * (0.50f + 0.12f * sin(orbit * 0.7f)),
            y = h * 0.96f
        )
        val r4 = maxDim * 0.54f * (0.95f + bass * 0.30f)
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to primaryColor.copy(alpha = (0.14f * alphaBoost).coerceAtMost(0.32f)),
                0.55f to secondaryColor.copy(alpha = (0.04f * alphaBoost).coerceAtMost(0.10f)),
                1.0f to Color.Transparent,
                center = c4,
                radius = r4
            ),
            radius = r4,
            center = c4
        )

        // Smooth OLED vignette so content retains razor-sharp contrast
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to BgMain.copy(alpha = 0.28f),
                0.42f to Color.Transparent,
                0.78f to BgMain.copy(alpha = 0.32f),
                1.0f to BgMain.copy(alpha = 0.72f)
            )
        )
    }
}

private fun specularBorderStroke(
    topAlpha: Float = 0.14f,
    bottomAlpha: Float = 0.04f,
    tint: Color = Color.White,
    width: Dp = 1.dp
): BorderStroke = BorderStroke(
    width = width,
    brush = Brush.verticalGradient(
        colors = listOf(
            tint.copy(alpha = topAlpha),
            tint.copy(alpha = (topAlpha + bottomAlpha) * 0.42f),
            tint.copy(alpha = bottomAlpha)
        )
    )
)

/**
 * Sleek frosted obsidian glass container with top-edge specular gradient border.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    backgroundColor: Color = BgGlass,
    glowTint: Color? = null,
    borderTopAlpha: Float = 0.15f,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = if (glowTint != null) {
        specularBorderStroke(topAlpha = 0.38f, bottomAlpha = 0.10f, tint = glowTint)
    } else {
        specularBorderStroke(topAlpha = borderTopAlpha, bottomAlpha = 0.04f)
    }

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = backgroundColor,
            border = border,
            modifier = modifier.pressScale(interactionSource, pressedScale = 0.98f)
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = backgroundColor,
            border = border,
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun VelvetLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val shape = RoundedCornerShape(size * 0.32f)

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.40f),
                spotColor = primary.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.28f),
                        BgElevated,
                        secondary.copy(alpha = 0.22f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.26f),
                        primary.copy(alpha = 0.38f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.58f)) {
            val w = this.size.width
            val h = this.size.height
            val barW = w * 0.16f
            val heights = floatArrayOf(0.40f, 0.90f, 0.56f, 0.96f)
            val gap = (w - barW * heights.size) / (heights.size - 1)
            val barBrush = Brush.verticalGradient(listOf(secondary, primary, tertiary))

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
    val secondary = MaterialTheme.colorScheme.secondary
    val shape = RoundedCornerShape(50)

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = BgElevated,
            disabledContentColor = TextMuted
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = shape,
                        ambientColor = primary.copy(alpha = 0.52f),
                        spotColor = secondary.copy(alpha = 0.42f)
                    )
                } else Modifier
            )
    ) {
        val bgBrush = if (enabled) {
            Brush.horizontalGradient(listOf(primary, secondary.copy(alpha = 0.92f)))
        } else {
            Brush.horizontalGradient(listOf(BgElevated, BgElevated))
        }
        Row(
            modifier = Modifier
                .clip(shape)
                .background(bgBrush)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (enabled) 0.34f else 0.06f),
                            Color.Transparent
                        )
                    ),
                    shape = shape
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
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
        color = if (enabled) BgElevated.copy(alpha = 0.86f) else BgCard.copy(alpha = 0.6f),
        contentColor = if (enabled) TextPrimary else TextMuted,
        border = specularBorderStroke(
            topAlpha = if (enabled) 0.16f else 0.06f,
            bottomAlpha = 0.04f
        ),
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
    shape: Shape = RoundedCornerShape(22.dp),
    backgroundColor: Color = BgCard.copy(alpha = 0.88f),
    borderColor: Color = SubtleBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = if (borderColor == SubtleBorder) {
        specularBorderStroke(topAlpha = 0.14f, bottomAlpha = 0.04f)
    } else {
        BorderStroke(1.dp, borderColor)
    }

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = backgroundColor,
            border = border,
            modifier = modifier.pressScale(interactionSource, pressedScale = 0.98f)
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = backgroundColor,
            border = border,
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
    val haptics = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> BgElevated.copy(alpha = 0.42f)
            checked -> accentColor
            else -> Color(0xFF1F2233)
        },
        animationSpec = tween(220),
        label = "switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked && enabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f),
        animationSpec = tween(220),
        label = "switch_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_thumb"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1.04f else 0.94f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switch_thumb_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(width = 48.dp, height = 28.dp)
            .semantics { contentDescription = contentDescriptionText }
            .then(
                if (checked && enabled) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = accentColor.copy(alpha = 0.50f),
                        spotColor = accentColor.copy(alpha = 0.45f)
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Switch
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .size(22.dp)
                .shadow(5.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    if (checked && enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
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
    val haptics = LocalHapticFeedback.current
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
        targetValue = if (isDragging) 1.38f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slider_thumb_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
        Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
            val cy = size.height * 0.5f
            val pad = 9.dp.toPx()
            val trackStart = pad
            val trackEnd = (size.width - pad).coerceAtLeast(trackStart + 1f)
            val trackW = trackEnd - trackStart
            val activeX = trackStart + trackW * animatedFraction.coerceIn(0f, 1f)
            val trackH = if (isDragging) 5.5.dp.toPx() else 3.8.dp.toPx()

            // Frosted obsidian inactive track
            drawLine(
                color = Color.White.copy(alpha = if (enabled) 0.14f else 0.07f),
                start = Offset(trackStart, cy),
                end = Offset(trackEnd, cy),
                strokeWidth = trackH,
                cap = StrokeCap.Round
            )

            if (activeX > trackStart + 1f) {
                // Soft ambient glow halo along active range
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDragging) 0.34f else 0.18f),
                            secondaryAccent.copy(alpha = if (isDragging) 0.34f else 0.18f)
                        ),
                        startX = trackStart,
                        endX = activeX.coerceAtLeast(trackStart + 1f)
                    ),
                    start = Offset(trackStart, cy),
                    end = Offset(activeX, cy),
                    strokeWidth = trackH * 2.8f,
                    cap = StrokeCap.Round
                )
                // Crisp gradient fill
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

            // Glowing studio thumb
            val baseThumbR = 6.dp.toPx()
            val thumbR = baseThumbR * thumbScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryAccent.copy(alpha = if (isDragging) 0.42f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(activeX, cy),
                    radius = thumbR * 2.2f
                ),
                radius = thumbR * 2.2f,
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

/**
 * Silky animated 3-bar or 4-bar dancing wave indicator matching the active theme accent.
 */
@Composable
fun PlayingEqualizerIndicator(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    secondaryColor: Color = color
) {
    val count = barCount.coerceIn(3, 5)
    val bars: FloatArray = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "eq_indicator")
        val p1 by infinite.animateFloat(
            initialValue = 0.24f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                tween(410, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "eq_i1"
        )
        val p2 by infinite.animateFloat(
            initialValue = 0.92f,
            targetValue = 0.26f,
            animationSpec = infiniteRepeatable(
                tween(510, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "eq_i2"
        )
        val p3 by infinite.animateFloat(
            initialValue = 0.42f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(
                tween(360, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "eq_i3"
        )
        val p4 by infinite.animateFloat(
            initialValue = 0.78f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                tween(470, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "eq_i4"
        )
        when (count) {
            3 -> floatArrayOf(p1, p2, p3)
            4 -> floatArrayOf(p1, p2, p3, p4)
            else -> floatArrayOf(p1, p2, p3, p4, (p1 + p3) * 0.5f)
        }
    } else {
        when (count) {
            3 -> floatArrayOf(0.42f, 0.72f, 0.34f)
            4 -> floatArrayOf(0.36f, 0.76f, 0.52f, 0.32f)
            else -> floatArrayOf(0.32f, 0.62f, 0.80f, 0.48f, 0.30f)
        }
    }

    Canvas(modifier = modifier.size(if (count >= 4) 18.dp else 16.dp)) {
        val h = size.height
        val w = size.width
        val barW = (w / (count * 1.65f)).coerceAtLeast(2f)
        val gap = if (count > 1) (w - barW * count) / (count - 1) else 0f
        val brush = Brush.verticalGradient(listOf(secondaryColor, color))

        bars.forEachIndexed { idx, frac ->
            val bh = (h * frac).coerceAtLeast(3.dp.toPx().coerceAtMost(h))
            val x = idx * (barW + gap)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, h - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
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
    PlayingEqualizerIndicator(
        isPlaying = isPlaying,
        color = color,
        secondaryColor = color,
        barCount = 3,
        modifier = modifier
    )
}

/**
 * Tiny JetBrainsMono glass micro-pill displaying audio codec / bitrate (e.g. `FLAC`, `AAC • 256k`).
 */
@Composable
fun AudioQualityBadge(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color? = null
) {
    val upper = text.uppercase()
    val isLossless = upper.startsWith("FLAC") || upper.startsWith("WAV") || upper.startsWith("ALAC")
    val tint = accentColor ?: if (isLossless) AccentIvoryGold else TextSecondary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isLossless) tint.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = 0.75.dp,
                color = if (isLossless) tint.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = upper,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = if (isLossless) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            letterSpacing = 0.3.sp,
            color = tint,
            maxLines = 1,
            softWrap = false
        )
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
            .background(BgElevated)
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            artUris.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        ArtworkImage(
                            artUris[0],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(0.dp),
                            targetSizePx = 160
                        )
                        ArtworkImage(
                            artUris[1],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(0.dp),
                            targetSizePx = 160
                        )
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        ArtworkImage(
                            artUris[2],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(0.dp),
                            targetSizePx = 160
                        )
                        ArtworkImage(
                            artUris[3],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            shape = RoundedCornerShape(0.dp),
                            targetSizePx = 160
                        )
                    }
                }
            }
            artUris.isNotEmpty() -> {
                ArtworkImage(
                    artUris.first(),
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                    targetSizePx = 220
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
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
    modifier: Modifier = Modifier,
    showQualityBadge: Boolean = true
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val favoriteScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fav_burst_scale"
    )
    val favoriteTint by animateColorAsState(
        targetValue = if (isFavorite) AccentRose else TextMuted,
        animationSpec = tween(220),
        label = "fav_tint"
    )
    val rowShape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.985f)
            .clip(rowShape)
            .then(
                if (isCurrent) {
                    Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    primary.copy(alpha = 0.18f),
                                    secondary.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    primary.copy(alpha = 0.42f),
                                    secondary.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            ),
                            shape = rowShape
                        )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(52.dp)) {
            ArtworkImage(
                artworkUri = track.artworkUriString,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(13.dp),
                targetSizePx = 160,
                showInnerRim = true
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(13.dp))
                        .background(BgMain.copy(alpha = 0.62f))
                        .border(1.dp, primary.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PlayingEqualizerIndicator(
                        isPlaying = isPlaying,
                        color = primary,
                        secondaryColor = secondary,
                        barCount = 4
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isCurrent) primary else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val badge = track.qualityBadge
                if (showQualityBadge && !badge.isNullOrBlank()) {
                    AudioQualityBadge(text = badge.substringBefore(" •"))
                }
                Text(
                    text = "${track.artist}  ·  ${formatDuration(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCurrent) TextPrimary.copy(alpha = 0.78f) else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleFavorite()
            }
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                tint = favoriteTint,
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer {
                        scaleX = favoriteScale
                        scaleY = favoriteScale
                    }
            )
        }

        Box {
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    menuExpanded = true
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = TextMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = BgSecondary,
                border = specularBorderStroke(topAlpha = 0.16f, bottomAlpha = 0.06f)
            ) {
                DropdownMenuItem(
                    text = { Text("Play Next", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = null,
                            tint = primary
                        )
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Queue", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = secondary
                        )
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to Playlist", color = TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = false
                        onAddToPlaylist()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isFavorite) "Remove Favorite" else "Favorite",
                            color = TextPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) AccentRose else TextSecondary
                        )
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                letterSpacing = (-0.35).sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            val interactionSource = remember { MutableInteractionSource() }
            Surface(
                onClick = onAction,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(50),
                color = BgElevated.copy(alpha = 0.72f),
                border = specularBorderStroke(topAlpha = 0.14f, bottomAlpha = 0.04f),
                modifier = Modifier.pressScale(interactionSource, 0.94f)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MusicNote,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        backgroundColor = BgCard.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(16.dp, CircleShape, ambientColor = primary.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(primary.copy(alpha = 0.22f), secondary.copy(alpha = 0.16f))
                        )
                    )
                    .border(1.dp, primary.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(4.dp))
                VelvetPrimaryButton(onClick = onAction) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Smooth obsidian pulsing diagonal shimmer placeholder for scanning / loading states.
 */
@Composable
fun SkeletonShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    val infinite = rememberInfiniteTransition(label = "shimmer_box")
    val progress by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )

    Canvas(modifier = modifier.clip(shape)) {
        val w = size.width
        val h = size.height
        val startX = progress * w
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    BgCard,
                    BgElevated.copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.08f),
                    BgElevated.copy(alpha = 0.95f),
                    BgCard
                ),
                start = Offset(startX - w * 0.45f, 0f),
                end = Offset(startX + w * 0.45f, h)
            )
        )
    }
}

@Composable
fun SkeletonTrackList(count: Int = 6) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) { idx ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonShimmerBox(
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(13.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    val titleWidth = if (idx % 2 == 0) 186.dp else 148.dp
                    val subWidth = if (idx % 2 == 0) 118.dp else 94.dp
                    SkeletonShimmerBox(
                        modifier = Modifier
                            .width(titleWidth)
                            .height(13.dp),
                        shape = RoundedCornerShape(7.dp)
                    )
                    SkeletonShimmerBox(
                        modifier = Modifier
                            .width(subWidth)
                            .height(10.dp),
                        shape = RoundedCornerShape(6.dp)
                    )
                }
            }
        }
    }
}

data class ArtworkPalette(
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val tertiaryGlow: Color = secondaryGlow,
    val ambientGlow: Color = primaryGlow
)

@Composable
fun rememberArtworkPalette(
    artworkUri: String?,
    fallbackPrimary: Color,
    fallbackSecondary: Color
): ArtworkPalette {
    val context = LocalContext.current
    val initialFallback = remember(fallbackPrimary, fallbackSecondary) {
        buildFallbackPalette(fallbackPrimary, fallbackSecondary)
    }
    var extracted by remember(fallbackPrimary, fallbackSecondary) {
        mutableStateOf(initialFallback)
    }

    LaunchedEffect(artworkUri, fallbackPrimary, fallbackSecondary) {
        if (artworkUri.isNullOrBlank()) {
            extracted = buildFallbackPalette(fallbackPrimary, fallbackSecondary)
            return@LaunchedEffect
        }
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(48)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable?.toBitmap(
                    width = 36,
                    height = 36,
                    config = Bitmap.Config.ARGB_8888
                ) ?: return@runCatching null
                extractDominantColors(bitmap, fallbackPrimary, fallbackSecondary)
            }.getOrNull()
        }
        extracted = sampled ?: buildFallbackPalette(fallbackPrimary, fallbackSecondary)
    }

    val smoothPrimary by animateColorAsState(
        targetValue = extracted.primaryGlow,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "art_glow_primary"
    )
    val smoothSecondary by animateColorAsState(
        targetValue = extracted.secondaryGlow,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "art_glow_secondary"
    )
    val smoothTertiary by animateColorAsState(
        targetValue = extracted.tertiaryGlow,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "art_glow_tertiary"
    )
    val smoothAmbient by animateColorAsState(
        targetValue = extracted.ambientGlow,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "art_glow_ambient"
    )
    return ArtworkPalette(
        primaryGlow = smoothPrimary,
        secondaryGlow = smoothSecondary,
        tertiaryGlow = smoothTertiary,
        ambientGlow = smoothAmbient
    )
}

private fun buildFallbackPalette(primary: Color, secondary: Color): ArtworkPalette {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(primary.toArgb(), hsv)
    val tertiary = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf((hsv[0] + 38f) % 360f, max(0.50f, hsv[1]), max(0.68f, hsv[2]))
        )
    )
    val ambient = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(hsv[0], max(0.45f, hsv[1] * 0.85f), 0.28f)
        )
    )
    return ArtworkPalette(
        primaryGlow = primary,
        secondaryGlow = secondary,
        tertiaryGlow = tertiary,
        ambientGlow = ambient
    )
}

private fun hueDistance(a: Float, b: Float): Float {
    val diff = abs(a - b) % 360f
    return min(diff, 360f - diff)
}

private fun extractDominantColors(
    bitmap: Bitmap,
    fallbackPrimary: Color,
    fallbackSecondary: Color
): ArtworkPalette {
    // 24 hue buckets (15° each) to avoid muddy greys & find true vivid dominant tones
    val bucketWeight = FloatArray(24)
    val bucketHueSum = FloatArray(24)
    val bucketSatSum = FloatArray(24)
    val bucketValSum = FloatArray(24)
    val bucketCount = IntArray(24)

    val hsv = FloatArray(3)
    for (y in 0 until bitmap.height step 2) {
        for (x in 0 until bitmap.width step 2) {
            val pixel = bitmap.getPixel(x, y)
            if (android.graphics.Color.alpha(pixel) < 180) continue
            android.graphics.Color.colorToHSV(pixel, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            // Skip near-black, washed-out white, and muddy low-saturation greys
            if (value < 0.20f) continue
            if (value > 0.94f && sat < 0.16f) continue
            if (sat < 0.18f) continue

            val bucket = ((hue / 15f).toInt()).coerceIn(0, 23)
            val midToneBonus = 1f - abs(value - 0.60f) * 0.7f
            val weight = (sat * sat) * midToneBonus.coerceAtLeast(0.25f)

            bucketWeight[bucket] += weight
            bucketHueSum[bucket] += hue * weight
            bucketSatSum[bucket] += sat * weight
            bucketValSum[bucket] += value * weight
            bucketCount[bucket] += 1
        }
    }

    val rankedBuckets = (0 until 24)
        .filter { bucketCount[it] > 0 && bucketWeight[it] > 0f }
        .sortedByDescending { bucketWeight[it] }

    if (rankedBuckets.isEmpty()) {
        return buildFallbackPalette(fallbackPrimary, fallbackSecondary)
    }

    fun bucketToVividColor(bucket: Int, minSat: Float = 0.56f, maxSat: Float = 0.90f, minVal: Float = 0.66f): Color {
        val w = bucketWeight[bucket].coerceAtLeast(0.0001f)
        val avgHue = (bucketHueSum[bucket] / w) % 360f
        val avgSat = (bucketSatSum[bucket] / w).coerceIn(minSat, maxSat)
        val avgVal = (bucketValSum[bucket] / w).coerceIn(minVal, 0.94f)
        return Color(android.graphics.Color.HSVToColor(floatArrayOf(avgHue, avgSat, avgVal)))
    }

    val primaryBucket = rankedBuckets.first()
    val primaryColor = bucketToVividColor(primaryBucket)
    val primaryHue = (bucketHueSum[primaryBucket] / bucketWeight[primaryBucket]) % 360f

    // Pick a distinct vivid secondary hue (at least ~36° apart) for lush aurora contrast
    val secondaryBucket = rankedBuckets.drop(1).firstOrNull { candidate ->
        val candidateHue = (bucketHueSum[candidate] / bucketWeight[candidate]) % 360f
        hueDistance(primaryHue, candidateHue) >= 36f
    }

    val secondaryColor = if (secondaryBucket != null) {
        bucketToVividColor(secondaryBucket, minSat = 0.52f, maxSat = 0.88f, minVal = 0.64f)
    } else {
        Color(
            android.graphics.Color.HSVToColor(
                floatArrayOf((primaryHue + 52f) % 360f, 0.68f, 0.84f)
            )
        )
    }

    val tertiaryBucket = rankedBuckets.drop(1).firstOrNull { candidate ->
        if (candidate == secondaryBucket) return@firstOrNull false
        val ch = (bucketHueSum[candidate] / bucketWeight[candidate]) % 360f
        hueDistance(primaryHue, ch) >= 28f
    }
    val tertiaryColor = if (tertiaryBucket != null) {
        bucketToVividColor(tertiaryBucket, minSat = 0.48f, maxSat = 0.84f, minVal = 0.62f)
    } else {
        Color(
            android.graphics.Color.HSVToColor(
                floatArrayOf((primaryHue + 320f) % 360f, 0.62f, 0.80f)
            )
        )
    }

    val ambientColor = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(primaryHue, 0.60f, 0.28f)
        )
    )

    return ArtworkPalette(
        primaryGlow = primaryColor,
        secondaryGlow = secondaryColor,
        tertiaryGlow = tertiaryColor,
        ambientGlow = ambientColor
    )
}

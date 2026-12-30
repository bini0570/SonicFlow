package com.example.ui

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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Scale
import com.example.model.AudioTrack
import com.example.model.formatDuration
import com.example.ui.theme.SonicColors
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.chromeWordmarkBrush
import com.example.ui.theme.cyanPillBrush
import kotlin.math.abs
import kotlin.math.sin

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

@Composable
fun NexoraAmbientBackground(modifier: Modifier = Modifier) {
    val colors = SonicColors.current
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        val w = size.width
        val h = size.height
        if (colors.isDark) {
            // Subtle cyan nebula glow behind top banner & deck
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A4F66).copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.30f, h * 0.08f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.30f, h * 0.08f)
            )
            // Soft neon magenta glow on upper-right edge
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.neonMagenta.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.94f, h * 0.14f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.94f, h * 0.14f)
            )
            // Subtle cyan glow on mid-left behind presets
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.neonCyan.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.08f, h * 0.42f),
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = Offset(w * 0.08f, h * 0.42f)
            )
            // Soft magenta & cyan nebula glow rising behind bottom dock
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.neonMagenta.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.12f, h * 0.94f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.12f, h * 0.94f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A4F66).copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.92f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.88f, h * 0.92f)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.neonCyan.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.25f, h * 0.08f),
                    radius = w * 0.80f
                ),
                radius = w * 0.80f,
                center = Offset(w * 0.25f, h * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.neonMagenta.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.90f, h * 0.88f),
                    radius = w * 0.75f
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.90f, h * 0.88f)
            )
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun CenteredNexoraBanner(
    modifier: Modifier = Modifier,
    hideWordmark: Boolean = false,
    onWordmarkCenterChanged: (Offset) -> Unit = {}
) {
    val colors = SonicColors.current
    val transition = rememberInfiniteTransition(label = "artBanner")
    val shimmerPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bannerShimmerPhase"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bannerWavePhase"
    )

    val neonCyan = Color(0xFF42EBFF)
    val neonMagenta = Color(0xFFFF3DA8)
    val bannerBg = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF141B26),
            Color(0xFF0A0E16),
            Color(0xFF0E141E)
        )
    )

    val sweepCenter = -200f + shimmerPhase * 1160f
    val chromeWordmarkBrush = chromeWordmarkBrush()

    val currentOnCenterChanged by androidx.compose.runtime.rememberUpdatedState(onWordmarkCenterChanged)
    val currentHideWordmark by androidx.compose.runtime.rememberUpdatedState(hideWordmark)
    var lastReportedCenter by remember { mutableStateOf<Offset?>(null) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = neonCyan.copy(alpha = 0.25f),
                spotColor = neonMagenta.copy(alpha = 0.22f)
            ),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0C1119),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f),
                    neonCyan.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.28f),
                    neonMagenta.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.16f)
                )
            )
        ),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .background(bannerBg)
                .onGloballyPositioned { coords ->
                    if (!currentHideWordmark) return@onGloballyPositioned
                    val pos = coords.positionInRoot()
                    val nextCenter = Offset(
                        x = pos.x + coords.size.width / 2f,
                        y = pos.y + coords.size.height / 2f
                    )
                    val prev = lastReportedCenter
                    if (prev == null ||
                        abs(nextCenter.x - prev.x) >= 0.5f ||
                        abs(nextCenter.y - prev.y) >= 0.5f
                    ) {
                        lastReportedCenter = nextCenter
                        currentOnCenterChanged(nextCenter)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cy = h / 2f

                // Subtle technical studio grid lines
                val step = 18.dp.toPx()
                var gx = step
                while (gx < w) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.045f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, h),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    gx += step
                }
                var gy = step
                while (gy < h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.045f),
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    gy += step
                }

                // Soft ambient neon halos on left/right behind waveform
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(neonMagenta.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(w * 0.14f, cy),
                        radius = h * 1.1f
                    ),
                    radius = h * 1.1f,
                    center = Offset(w * 0.14f, cy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(neonCyan.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.86f, cy),
                        radius = h * 1.1f
                    ),
                    radius = h * 1.1f,
                    center = Offset(w * 0.86f, cy)
                )

                // Continuous neon magenta -> cyan waveform ribbon
                val wavePath = Path()
                val steps = 140
                for (i in 0..steps) {
                    val frac = i.toFloat() / steps.toFloat()
                    val x = frac * w
                    val edgeBoost = when {
                        frac < 0.23f -> 0.45f + 0.55f * (frac / 0.23f)
                        frac > 0.77f -> 0.45f + 0.55f * ((1f - frac) / 0.23f)
                        else -> 0.26f
                    }
                    val carrier = sin(frac * 38f + wavePhase) * 0.55f +
                        sin(frac * 74f - wavePhase * 1.6f) * 0.35f +
                        sin(frac * 120f + wavePhase * 0.8f) * 0.18f
                    val y = cy + carrier * (h * 0.30f) * edgeBoost
                    if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                }

                val waveBrush = Brush.horizontalGradient(
                    colors = listOf(
                        neonMagenta,
                        neonMagenta.copy(alpha = 0.9f),
                        neonCyan,
                        Color(0xFF9E6BFF),
                        neonMagenta,
                        neonCyan
                    )
                )
                // Soft outer neon glow
                drawPath(
                    path = wavePath,
                    brush = waveBrush,
                    alpha = 0.34f,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp inner waveform line
                drawPath(
                    path = wavePath,
                    brush = waveBrush,
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Subtle top specular edge highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            neonCyan.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.16f, 1.dp.toPx()),
                    end = Offset(w * 0.62f, 1.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Subtle diagonal specular sheen gliding over banner
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.045f),
                            neonCyan.copy(alpha = 0.055f),
                            Color.Transparent
                        ),
                        start = Offset(sweepCenter - 100f, 0f),
                        end = Offset(sweepCenter + 100f, h)
                    ),
                    size = size
                )
            }

            // Chrome metallic Space Grotesk NEXORA wordmark with crisp depth shadow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = if (hideWordmark) 0f else 1f
                }
            ) {
                Text(
                    text = "NEXORA",
                    style = TextStyle(
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 35.sp,
                        letterSpacing = 5.5.sp,
                        color = neonCyan.copy(alpha = 0.38f),
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = neonMagenta.copy(alpha = 0.42f),
                            offset = Offset(2f, 3f),
                            blurRadius = 14f
                        )
                    ),
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {}
                )
                Text(
                    text = "NEXORA",
                    style = TextStyle(
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 35.sp,
                        letterSpacing = 5.5.sp,
                        brush = chromeWordmarkBrush,
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 4f),
                            blurRadius = 8f
                        )
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ForestHeroCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = SonicColors.current
    val baseGradient = Brush.linearGradient(
        colors = listOf(colors.heroStart, colors.heroMid, colors.heroEnd),
        start = Offset(0f, 0f),
        end = Offset(980f, 640f)
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.22f),
            colors.neonCyan.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.08f)
        )
    )
    val glowBrush = Brush.radialGradient(
        colors = listOf(
            colors.neonCyan.copy(alpha = 0.11f),
            Color.Transparent
        ),
        center = Offset(120f, 180f),
        radius = 480f
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = rimBrush,
                shape = RoundedCornerShape(cornerRadius)
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(baseGradient)
                .background(glowBrush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun CleanCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = SonicColors.current.surface,
    borderColor: Color = SonicColors.current.lineStrong,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    borderColor.copy(alpha = (borderColor.alpha * 1.15f).coerceAtMost(0.45f)),
                    borderColor.copy(alpha = (borderColor.alpha * 0.55f).coerceAtLeast(0.08f))
                )
            )
        ),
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
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.34.sp
            ),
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
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp
) {
    val colors = SonicColors.current
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else colors.ink,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "pillFg"
    )
    val bgBrush = if (selected) {
        cyanPillBrush()
    } else {
        Brush.verticalGradient(
            colors = if (colors.isDark) {
                listOf(Color(0xD91A2230), Color(0xCC111621))
            } else {
                listOf(colors.surfaceElevated, colors.surfaceMuted)
            }
        )
    }
    val borderBrush = if (selected) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f),
                colors.neonCyan.copy(alpha = 0.55f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                colors.lineStrong.copy(alpha = 0.85f),
                colors.line
            )
        )
    }
    Surface(
        modifier = modifier
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = colors.neonCyan,
                        spotColor = colors.neonCyan
                    )
                } else Modifier
            )
            .tactilePress(pressedScale = 0.94f, onClick = onClick),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(horizontal = horizontalPadding, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = 0.42.sp
                    ),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isAccent: Boolean = false,
    enabled: Boolean = true
) {
    val colors = SonicColors.current
    val fillBrush = when {
        !enabled -> Brush.verticalGradient(
            colors = listOf(colors.surfaceMuted, colors.surfaceMuted)
        )
        isAccent -> cyanPillBrush()
        colors.isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF253042),
                Color(0xFF141B27)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0EA5E9),
                colors.primary
            )
        )
    }
    val borderBrush = when {
        !enabled -> Brush.verticalGradient(
            colors = listOf(colors.line, colors.line)
        )
        isAccent -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f),
                colors.neonCyan.copy(alpha = 0.55f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                colors.neonCyan.copy(alpha = 0.45f),
                colors.line
            )
        )
    }
    val contentColor = when {
        !enabled -> colors.inkMuted
        isAccent -> Color.White
        colors.isDark -> colors.ink
        else -> Color.White
    }

    Surface(
        modifier = modifier
            .height(46.dp)
            .then(
                if (enabled && isAccent) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = colors.neonCyan,
                        spotColor = colors.neonCyan
                    )
                } else Modifier
            )
            .tactilePress(enabled = enabled, pressedScale = 0.955f, onClick = onClick),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(fillBrush)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.42.sp
                    ),
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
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

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (!imageLoaded && size >= 52.dp) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = shape,
                        ambientColor = colors.neonCyan,
                        spotColor = colors.neonCyan
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (!imageLoaded) {
                        listOf(Color(0xFF0C1C26), Color(0xFF0E1522))
                    } else {
                        listOf(colors.surfaceMuted, colors.surfaceElevated)
                    }
                )
            )
            .border(
                width = if (!imageLoaded && size >= 52.dp) 1.6.dp else 0.8.dp,
                color = if (!imageLoaded) colors.neonCyan.copy(alpha = if (size >= 52.dp) 0.92f else 0.55f) else colors.lineStrong.copy(alpha = 0.65f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!imageLoaded) {
            val iconSize = (size * 0.44f).coerceIn(16.dp, 68.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.neonCyan.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = colors.neonCyan,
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
                thickness = 0.6.dp,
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
 * Recessed hardware slide switch with integrated ON/OFF cavity readout,
 * machined sliding grip block (LED dot, 3 vertical ridges, metallic rivet),
 * and smooth spring transition matching the FX console aesthetic.
 */
@Composable
fun HardwareSlideSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    val haptics = LocalHapticFeedback.current
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hardwareSwitchProgress"
    )
    val trackWidth = 82.dp
    val trackHeight = 32.dp
    val thumbWidth = 42.dp
    val thumbInset = 2.dp
    val offThumbX = trackWidth - thumbWidth - thumbInset
    val onThumbX = thumbInset
    val thumbX = onThumbX * progress + offThumbX * (1f - progress)

    val onAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(160),
        label = "hardwareSwitchOnAlpha"
    )
    val offAlpha by animateFloatAsState(
        targetValue = if (checked) 0f else 1f,
        animationSpec = tween(160),
        label = "hardwareSwitchOffAlpha"
    )

    Box(
        modifier = modifier
            .size(width = trackWidth, height = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .clip(CircleShape)
                .background(
                    if (colors.isDark) Color(0xFF0E131D) else Color(0xFF1A2230)
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.Black.copy(alpha = 0.55f)
                        )
                    ),
                    shape = CircleShape
                )
        ) {
            // Glowing ON cavity on the right
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = onAlpha }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.primary,
                                colors.primaryBright,
                                colors.primary.copy(alpha = 0.92f)
                            )
                        )
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "ON",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = colors.onPrimary,
                    modifier = Modifier.padding(end = 11.dp)
                )
            }

            // Warm muted OFF cavity on the left
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = offAlpha }
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.neonMagenta.copy(alpha = 0.30f),
                                Color(0xFF232B3A),
                                Color(0xFF141A26)
                            )
                        )
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "OFF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = colors.ink,
                    modifier = Modifier.padding(start = 9.dp)
                )
            }

            // Sliding dark metallic grip block
            Box(
                modifier = Modifier
                    .offset(x = thumbX, y = thumbInset)
                    .size(width = thumbWidth, height = trackHeight - thumbInset * 2)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF394457),
                                Color(0xFF1A212E)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.Black.copy(alpha = 0.65f)
                            )
                        ),
                        shape = CircleShape
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height / 2f
                    val ledColor = if (checked) colors.primaryBright else colors.accent.copy(alpha = 0.88f)
                    val ledX = if (checked) size.width * 0.22f else size.width * 0.78f
                    val rivetX = if (checked) size.width * 0.79f else size.width * 0.21f

                    // Glowing status LED dot
                    drawCircle(
                        color = ledColor.copy(alpha = if (checked) 0.34f else 0.22f),
                        radius = 5.5.dp.toPx(),
                        center = Offset(ledX, cy)
                    )
                    drawCircle(
                        color = ledColor,
                        radius = 2.6.dp.toPx(),
                        center = Offset(ledX, cy)
                    )

                    // Three vertical grip ridges in the center
                    val ridgeSpacing = 4.dp.toPx()
                    val ridgeHalfH = 5.5.dp.toPx()
                    val centerX = size.width * 0.50f
                    for (r in -1..1) {
                        val rx = centerX + r * ridgeSpacing
                        drawLine(
                            color = Color.Black.copy(alpha = 0.68f),
                            start = Offset(rx - 0.5.dp.toPx(), cy - ridgeHalfH),
                            end = Offset(rx - 0.5.dp.toPx(), cy + ridgeHalfH),
                            strokeWidth = 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(rx + 0.6.dp.toPx(), cy - ridgeHalfH),
                            end = Offset(rx + 0.6.dp.toPx(), cy + ridgeHalfH),
                            strokeWidth = 0.9.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Machined metallic rivet dot
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.78f),
                        radius = 2.4.dp.toPx(),
                        center = Offset(rivetX, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = 1.dp.toPx(),
                        center = Offset(rivetX - 0.5.dp.toPx(), cy - 0.6.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Recessed circular hardware rotary dial with glowing outer progress arc,
 * raised dark metallic knob cap, glowing orbiting LED indicator dot,
 * and smooth vertical/horizontal drag + double-tap reset support.
 */
@Composable
fun HardwareRotaryKnob(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    activeTint: Color,
    secondaryTint: Color = activeTint,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    enabled: Boolean = true,
    isActive: Boolean = true,
    detentValue: Float? = null,
    contentDescription: String? = null
) {
    val colors = SonicColors.current
    val haptics = LocalHapticFeedback.current
    val minVal = valueRange.start
    val maxVal = valueRange.endInclusive
    val span = (maxVal - minVal).coerceAtLeast(1e-5f)
    val clamped = value.coerceIn(minVal, maxVal)
    val normalized = ((clamped - minVal) / span).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(normalized) }
    val currentOnValueChange by androidx.compose.runtime.rememberUpdatedState(onValueChange)
    val currentNormalized by androidx.compose.runtime.rememberUpdatedState(normalized)

    val glowAlpha by animateFloatAsState(
        targetValue = when {
            !enabled -> 0.10f
            isDragging -> 0.58f
            isActive -> 0.36f
            else -> 0.18f
        },
        animationSpec = tween(160),
        label = "knobGlowAlpha"
    )
    val capScale by animateFloatAsState(
        targetValue = if (isDragging) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "knobCapScale"
    )

    val sensitivityPx = with(LocalDensity.current) { 128.dp.toPx() }.coerceAtLeast(1f)
    val startAngleDeg = 135f
    val totalSweepDeg = 270f
    val activeSweepDeg = totalSweepDeg * normalized

    val activeBrush = Brush.sweepGradient(
        0.0f to secondaryTint,
        0.5f to activeTint,
        1.0f to secondaryTint
    )

    val a11yModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(a11yModifier)
            .size(size)
            .alpha(if (enabled) 1f else 0.48f)
            .pointerInput(enabled, minVal, maxVal, detentValue) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onDoubleTap = {
                        val resetVal = detentValue ?: minVal
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnValueChange(resetVal.coerceIn(minVal, maxVal))
                    }
                )
            }
            .pointerInput(enabled, minVal, maxVal, detentValue) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragFrac = currentNormalized
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val prevVal = minVal + dragFrac * span
                        val delta = (-dragAmount.y + dragAmount.x * 0.65f) / sensitivityPx
                        dragFrac = (dragFrac + delta).coerceIn(0f, 1f)
                        var mapped = minVal + dragFrac * span
                        if (detentValue != null && abs(mapped - detentValue) < span * 0.024f) {
                            if (abs(prevVal - detentValue) >= span * 0.024f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            mapped = detentValue
                        }
                        currentOnValueChange(mapped.coerceIn(minVal, maxVal))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = capScale
                    scaleY = capScale
                }
        ) {
            val d = this.size.minDimension
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val center = Offset(cx, cy)

            val ringStroke = 3.5.dp.toPx()
            val ringRadius = d * 0.5f - ringStroke * 1.4f
            val ringTopLeft = Offset(cx - ringRadius, cy - ringRadius)
            val ringSize = Size(ringRadius * 2f, ringRadius * 2f)

            // Recessed outer dark cavity track
            drawCircle(
                color = if (colors.isDark) Color(0xFF0A0E17) else Color(0xFF182230),
                radius = d * 0.5f,
                center = center
            )

            // Unfilled arc track
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = startAngleDeg,
                sweepAngle = totalSweepDeg,
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(width = ringStroke, cap = StrokeCap.Round)
            )

            // Outer glowing aura arc
            if (activeSweepDeg > 1f) {
                drawArc(
                    color = activeTint.copy(alpha = glowAlpha),
                    startAngle = startAngleDeg,
                    sweepAngle = activeSweepDeg,
                    useCenter = false,
                    topLeft = ringTopLeft,
                    size = ringSize,
                    style = Stroke(width = ringStroke + 5.dp.toPx(), cap = StrokeCap.Round)
                )
                // Crisp inner neon progress arc
                drawArc(
                    brush = activeBrush,
                    startAngle = startAngleDeg,
                    sweepAngle = activeSweepDeg,
                    useCenter = false,
                    topLeft = ringTopLeft,
                    size = ringSize,
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                )
            }

            // Optional detent notch tick (e.g. 1.00x on Slowed)
            if (detentValue != null) {
                val detentFrac = ((detentValue - minVal) / span).coerceIn(0f, 1f)
                val detentRad = Math.toRadians((startAngleDeg + totalSweepDeg * detentFrac).toDouble())
                val innerR = ringRadius - 3.dp.toPx()
                val outerR = ringRadius + 2.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(
                        cx + (kotlin.math.cos(detentRad) * innerR).toFloat(),
                        cy + (kotlin.math.sin(detentRad) * innerR).toFloat()
                    ),
                    end = Offset(
                        cx + (kotlin.math.cos(detentRad) * outerR).toFloat(),
                        cy + (kotlin.math.sin(detentRad) * outerR).toFloat()
                    ),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner knob drop shadow
            val knobRadius = ringRadius - 6.dp.toPx()
            drawCircle(
                color = Color.Black.copy(alpha = 0.58f),
                radius = knobRadius + 1.5.dp.toPx(),
                center = Offset(cx, cy + 2.dp.toPx())
            )

            // Raised dark metallic circular knob body
            val topColor = if (colors.isDark) Color(0xFF364152) else Color(0xFF475569)
            val bottomColor = if (colors.isDark) Color(0xFF161D29) else Color(0xFF1E293B)
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor),
                    startY = cy - knobRadius,
                    endY = cy + knobRadius
                ),
                radius = knobRadius,
                center = center
            )

            // Metallic bevel rim
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDragging) 0.36f else 0.20f),
                        Color.Black.copy(alpha = 0.52f)
                    ),
                    startY = cy - knobRadius,
                    endY = cy + knobRadius
                ),
                radius = knobRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Subtle inner glowing crescent arc mirroring reference dial
            if (isActive && activeSweepDeg > 8f) {
                val innerArcR = knobRadius * 0.64f
                val innerSweep = (activeSweepDeg * 0.36f).coerceIn(18f, 92f)
                val innerStart = (startAngleDeg + activeSweepDeg - innerSweep)
                drawArc(
                    color = secondaryTint.copy(alpha = if (isDragging) 0.72f else 0.42f),
                    startAngle = innerStart,
                    sweepAngle = innerSweep,
                    useCenter = false,
                    topLeft = Offset(cx - innerArcR, cy - innerArcR),
                    size = Size(innerArcR * 2f, innerArcR * 2f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Orbiting glowing LED indicator dot on knob face
            val pointerRad = Math.toRadians((startAngleDeg + activeSweepDeg).toDouble())
            val dotDist = knobRadius * 0.66f
            val dotX = cx + (kotlin.math.cos(pointerRad) * dotDist).toFloat()
            val dotY = cy + (kotlin.math.sin(pointerRad) * dotDist).toFloat()
            val dotColor = if (isActive && enabled) activeTint else colors.inkMuted
            drawCircle(
                color = dotColor.copy(alpha = if (isDragging) 0.48f else 0.28f),
                radius = 6.dp.toPx(),
                center = Offset(dotX, dotY)
            )
            drawCircle(
                color = dotColor,
                radius = 3.dp.toPx(),
                center = Offset(dotX, dotY)
            )
            if (isActive && enabled) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f),
                    radius = 1.1.dp.toPx(),
                    center = Offset(dotX - 0.6.dp.toPx(), dotY - 0.6.dp.toPx())
                )
            }
        }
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
    val currentOnValueChange by androidx.compose.runtime.rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by androidx.compose.runtime.rememberUpdatedState(onValueChangeFinished)
    val currentClamped by androidx.compose.runtime.rememberUpdatedState(clamped)

    fun mapOffsetToValue(x: Float): Float {
        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val rawFrac = ((x - padPx) / usable).coerceIn(0f, 1f)
        var mapped = minVal + rawFrac * span
        if (detentValue != null && abs(mapped - detentValue) < span * 0.024f) {
            if (abs(currentClamped - detentValue) >= span * 0.024f) {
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
                    currentOnValueChange(mapOffsetToValue(offset.x))
                    currentOnValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, minVal, maxVal, detentValue) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        currentOnValueChange(mapOffsetToValue(offset.x))
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        currentOnValueChangeFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnValueChange(mapOffsetToValue(change.position.x))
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

/**
 * Recessed hardware studio mixer vertical fader with glowing rising level bar,
 * side graduation tick marks, and machined rectangular two-line grip cap.
 */
@Composable
fun HardwareVerticalFader(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    activeTint: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isActive: Boolean = true,
    highlightCenterTick: Boolean = true,
    detentValue: Float? = null
) {
    val colors = SonicColors.current
    val minVal = valueRange.start
    val maxVal = valueRange.endInclusive
    val span = (maxVal - minVal).coerceAtLeast(1e-5f)
    val clamped = value.coerceIn(minVal, maxVal)
    val normalized = ((clamped - minVal) / span).coerceIn(0f, 1f)
    val detentNormalized = detentValue?.let { ((it.coerceIn(minVal, maxVal) - minVal) / span).coerceIn(0f, 1f) }
    val snapFraction: (Float) -> Float = { frac ->
        val raw = (minVal + frac * span).coerceIn(minVal, maxVal)
        if (detentValue != null && kotlin.math.abs(raw - detentValue) <= span * 0.025f) {
            detentValue
        } else {
            raw
        }
    }

    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    val currentOnValueChange by androidx.compose.runtime.rememberUpdatedState(onValueChange)
    val currentSnapFraction by androidx.compose.runtime.rememberUpdatedState(snapFraction)
    val capHighlightAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.42f else 0.18f,
        animationSpec = tween(160),
        label = "faderCapHighlight"
    )

    Column(
        modifier = modifier.alpha(if (enabled) 1f else 0.55f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = if (isActive) colors.ink else colors.inkMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    trackHeightPx = size.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(enabled, minVal, maxVal, detentValue) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val frac = 1f - (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        currentOnValueChange(currentSnapFraction(frac))
                    }
                }
                .pointerInput(enabled, minVal, maxVal, detentValue) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val frac = 1f - (offset.y / trackHeightPx).coerceIn(0f, 1f)
                            currentOnValueChange(currentSnapFraction(frac))
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val frac = 1f - (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                            currentOnValueChange(currentSnapFraction(frac))
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.44f
                val trackW = 5.dp.toPx()
                val capW = 22.dp.toPx().coerceAtMost(size.width * 0.62f)
                val capH = 15.dp.toPx()
                val topPad = capH * 0.5f + 2.dp.toPx()
                val bottomPad = capH * 0.5f + 2.dp.toPx()
                val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val bottomY = topPad + usableH
                val thumbY = topPad + usableH * (1f - normalized)

                // Right-side graduation tick marks
                val tickCount = 9
                val tickStartX = cx + capW * 0.5f + 4.dp.toPx()
                for (t in 0 until tickCount) {
                    val frac = t.toFloat() / (tickCount - 1)
                    val ty = topPad + usableH * frac
                    val isCenter = highlightCenterTick && t == tickCount / 2
                    val tickLen = if (isCenter) 7.dp.toPx() else 4.5.dp.toPx()
                    drawLine(
                        color = if (isCenter) {
                            colors.inkMuted.copy(alpha = 0.68f)
                        } else {
                            colors.inkMuted.copy(alpha = 0.28f)
                        },
                        start = Offset(tickStartX, ty),
                        end = Offset((tickStartX + tickLen).coerceAtMost(size.width - 1.dp.toPx()), ty),
                        strokeWidth = if (isCenter) 1.4.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Explicit detent tick marker (e.g. 1.00x on Speed fader)
                if (detentNormalized != null) {
                    val dy = topPad + usableH * (1f - detentNormalized)
                    val dLen = 7.5.dp.toPx()
                    drawLine(
                        color = activeTint.copy(alpha = 0.80f),
                        start = Offset(tickStartX, dy),
                        end = Offset((tickStartX + dLen).coerceAtMost(size.width - 1.dp.toPx()), dy),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Recessed dark vertical slot
                val slotColor = if (colors.isDark) Color(0xFF080C14) else Color(0xFF1A2332)
                drawRoundRect(
                    color = slotColor,
                    topLeft = Offset(cx - trackW / 2f, topPad),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Soft glowing aura behind filled bar
                val fillH = (bottomY - thumbY).coerceAtLeast(2.dp.toPx())
                if (enabled && normalized > 0.005f) {
                    val glowW = trackW + if (isDragging) 6.dp.toPx() else 4.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                activeTint.copy(alpha = if (isDragging) 0.36f else 0.24f),
                                activeTint.copy(alpha = 0.08f)
                            ),
                            startY = thumbY,
                            endY = bottomY
                        ),
                        topLeft = Offset(cx - glowW / 2f, thumbY),
                        size = Size(glowW, fillH),
                        cornerRadius = CornerRadius(glowW / 2f, glowW / 2f)
                    )
                }

                // Glowing inner level bar rising from bottom
                val innerBarW = trackW * 0.78f
                if (normalized > 0.005f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                activeTint,
                                activeTint.copy(alpha = 0.62f)
                            ),
                            startY = thumbY,
                            endY = bottomY
                        ),
                        topLeft = Offset(cx - innerBarW / 2f, thumbY),
                        size = Size(innerBarW, fillH),
                        cornerRadius = CornerRadius(innerBarW / 2f, innerBarW / 2f)
                    )
                }

                // Drop shadow under hardware fader cap
                val capLeft = cx - capW / 2f
                val capTop = thumbY - capH / 2f
                val capCorner = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(capLeft, capTop + 2.5.dp.toPx()),
                    size = Size(capW, capH),
                    cornerRadius = capCorner
                )

                // Machined metallic rectangular fader cap
                val capTopColor = if (colors.isDark) Color(0xFF3B4759) else Color(0xFF475569)
                val capBottomColor = if (colors.isDark) Color(0xFF19202D) else Color(0xFF1E293B)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(capTopColor, capBottomColor),
                        startY = capTop,
                        endY = capTop + capH
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = capCorner
                )

                // Bevel rim around fader cap
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = capHighlightAlpha),
                            Color.Black.copy(alpha = 0.45f)
                        ),
                        startY = capTop,
                        endY = capTop + capH
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = capCorner,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Signature double horizontal grip lines on the fader cap
                val lineHalfW = capW * 0.28f
                val lineOffset = 2.dp.toPx()
                val gripColor = if (isDragging) activeTint else Color.White.copy(alpha = 0.52f)
                drawLine(
                    color = Color.Black.copy(alpha = 0.65f),
                    start = Offset(cx - lineHalfW, thumbY - lineOffset - 0.6.dp.toPx()),
                    end = Offset(cx + lineHalfW, thumbY - lineOffset - 0.6.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = gripColor,
                    start = Offset(cx - lineHalfW, thumbY - lineOffset + 0.5.dp.toPx()),
                    end = Offset(cx + lineHalfW, thumbY - lineOffset + 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.65f),
                    start = Offset(cx - lineHalfW, thumbY + lineOffset - 0.6.dp.toPx()),
                    end = Offset(cx + lineHalfW, thumbY + lineOffset - 0.6.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = gripColor,
                    start = Offset(cx - lineHalfW, thumbY + lineOffset + 0.5.dp.toPx()),
                    end = Offset(cx + lineHalfW, thumbY + lineOffset + 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
            ),
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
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
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                PrimaryPillButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

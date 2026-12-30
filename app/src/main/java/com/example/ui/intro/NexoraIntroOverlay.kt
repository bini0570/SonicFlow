package com.example.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.chromeWordmarkBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val IntroCanvasBg = Color(0xFF07090F)
private val IntroAuraCyan = Color(0xFF0A4F66)
private val IntroCyan = Color(0xFF42EBFF)
private val IntroMagenta = Color(0xFFFF3DA8)
private val IntroSilver = Color(0xFFE5E7EB)

private val ExpressiveEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val SnapEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val FlightEase = CubicBezierEasing(0.25f, 0.90f, 0.25f, 1f)

/**
 * Pure shape-choreographed floating brand mark intro (no boxed or square icon).
 * Sweeps organic rounded strokes into the slanted Nexora wave mark with a living
 * beat dot, reveals the exact poster-art NEXORA wordmark matching the Home banner,
 * then smoothly dissolves the mark while flowing the wordmark directly up into
 * the top banner for a seamless handoff.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun NexoraIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    targetWordmarkCenter: Offset? = null
) {
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()

    // 0 -> 1: orbital arc gather & uncurl into the slanted Nexora mark
    val orbitProgress = remember { Animatable(0f) }
    val snapProgress = remember { Animatable(0f) }
    val dotPop = remember { Animatable(0f) }
    val dotOrbit = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffset = remember { Animatable(14f) }
    // 0 -> 1: collapse mark & fly wordmark directly into top banner
    val collapseProgress = remember { Animatable(0f) }
    val markFade = remember { Animatable(1f) }
    val backdropAlpha = remember { Animatable(1f) }
    val flyProgress = remember { Animatable(0f) }

    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var wordmarkBaseCenter by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(Unit) {
        // Beat 1: organic orbital sweep into slanted sonic strokes
        launch {
            orbitProgress.animateTo(1f, tween(460, easing = ExpressiveEase))
        }
        launch {
            dotOrbit.animateTo(1f, tween(520, easing = ExpressiveEase))
        }
        launch {
            delay(170L)
            snapProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = 290f
                )
            )
        }
        // Beat 2: playful beat-dot settle + bold banner wordmark reveal
        launch {
            delay(340L)
            dotPop.animateTo(1f, tween(210, easing = FastOutSlowInEasing))
            dotPop.animateTo(0f, tween(220, easing = ExpressiveEase))
        }
        launch {
            delay(360L)
            wordmarkAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360L)
            wordmarkOffset.animateTo(0f, tween(340, easing = SnapEase))
        }

        // Brief confident hold on the floating mark + bold NEXORA lettering
        delay(1080L)

        // Beat 3: dissolve strokes & backdrop while flowing NEXORA right into the top banner
        launch {
            collapseProgress.animateTo(1f, tween(280, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
        }
        launch {
            delay(100L)
            markFade.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        }
        launch {
            delay(60L)
            backdropAlpha.animateTo(0f, tween(420, easing = ExpressiveEase))
        }
        flyProgress.animateTo(1f, tween(580, easing = FlightEase))

        // Tiny settle beat so the live banner wordmark takes over seamlessly
        delay(20L)
        onFinished()
    }

    val wordmarkBrush = chromeWordmarkBrush()

    val fly = flyProgress.value
    val fallbackTarget = with(density) {
        Offset(
            x = overlaySize.width / 2f,
            y = statusBarTopPx + (8.dp + 6.dp + 42.dp).toPx()
        )
    }
    val dest = targetWordmarkCenter ?: fallbackTarget
    val base = wordmarkBaseCenter
    val flightDx = if (base != null && overlaySize.width > 0) (dest.x - base.x) * fly else 0f
    val flightDy = if (base != null && overlaySize.height > 0) (dest.y - base.y) * fly else 0f
    val introScale = lerpFloat(1.06f, 1.0f, fly)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { overlaySize = it },
        contentAlignment = Alignment.Center
    ) {
        // Obsidian canvas backdrop with cyan/magenta ambient glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
                .background(
                    Brush.radialGradient(
                        colors = listOf(IntroAuraCyan.copy(alpha = 0.48f), IntroCanvasBg),
                        radius = 780f
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 164.dp, height = 92.dp)
                    .graphicsLayer {
                        alpha = markFade.value
                        translationY = -fly * 26.dp.toPx()
                        val s = 1f - fly * 0.25f
                        scaleX = s
                        scaleY = s
                    }
            ) {
                val tOrbit = orbitProgress.value.coerceIn(0f, 1f)
                val tSnap = snapProgress.value.coerceIn(0f, 1.15f)
                val tCollapse = collapseProgress.value.coerceIn(0f, 1f)

                val cx = size.width / 2f
                val cy = size.height / 2f
                val strokeW = 15.dp.toPx() * (1f - tCollapse * 0.18f)

                // Phase A: curved orbiting ribbons (visible while gathering)
                val arcAlpha = (1f - (tSnap * 1.18f).coerceIn(0f, 1f)) * (1f - tCollapse)
                if (arcAlpha > 0.01f) {
                    val arcSize = 68.dp.toPx()
                    val arcTopLeft = Offset(cx - arcSize / 2f, cy - arcSize / 2f)
                    val spin = tOrbit * 135f
                    drawArc(
                        color = IntroMagenta.copy(alpha = arcAlpha),
                        startAngle = 150f + spin,
                        sweepAngle = 52f + 22f * tOrbit,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = Size(arcSize, arcSize),
                        style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = IntroCyan.copy(alpha = arcAlpha),
                        startAngle = 250f + spin * 0.85f,
                        sweepAngle = 48f + 16f * tOrbit,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = Size(arcSize, arcSize),
                        style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = IntroSilver.copy(alpha = arcAlpha * 0.92f),
                        startAngle = 335f + spin * 1.1f,
                        sweepAngle = 60f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = Size(arcSize, arcSize),
                        style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round)
                    )
                }

                // Target dot resting position nestled beside the floating mark
                val dotFinal = Offset(cx + 46.dp.toPx(), cy + 16.dp.toPx())
                val dotCollapseTarget = Offset(cx, cy)

                // Phase B: floating parallel slanted Nexora sonic strokes (no box, no border!)
                val markAlpha = (tSnap.coerceIn(0f, 1f)) * (1f - tCollapse * 0.92f)
                if (markAlpha > 0.01f) {
                    val grow = (0.35f + 0.65f * tSnap.coerceIn(0f, 1.08f)) * (1f - tCollapse)
                    val slope = 0.46f * (1f - tCollapse * 0.72f)
                    val dy1 = 22.dp.toPx() * grow
                    val dy2 = 29.dp.toPx() * grow
                    val dy3 = 20.dp.toPx() * grow

                    drawMorphStroke(
                        centerStart = Offset(cx - 38.dp.toPx(), cy + 3.dp.toPx()),
                        collapseCenter = dotCollapseTarget,
                        collapse = tCollapse,
                        halfDx = dy1 * slope,
                        halfDy = dy1,
                        strokeWidth = strokeW,
                        color = IntroMagenta.copy(alpha = markAlpha)
                    )
                    drawMorphStroke(
                        centerStart = Offset(cx - 8.dp.toPx(), cy - 2.dp.toPx()),
                        collapseCenter = dotCollapseTarget,
                        collapse = tCollapse,
                        halfDx = dy2 * slope,
                        halfDy = dy2,
                        strokeWidth = strokeW,
                        color = IntroCyan.copy(alpha = markAlpha)
                    )
                    drawMorphStroke(
                        centerStart = Offset(cx + 22.dp.toPx(), cy + 4.dp.toPx()),
                        collapseCenter = dotCollapseTarget,
                        collapse = tCollapse,
                        halfDx = dy3 * slope,
                        halfDy = dy3,
                        strokeWidth = strokeW,
                        color = IntroSilver.copy(alpha = markAlpha)
                    )
                }

                // Floating live beat dot — orbits, lands beside mark, pulls to center and dissolves
                val tDot = dotOrbit.value.coerceIn(0f, 1f)
                val orbitAngle = (-1.1 + tDot * 1.1) * PI
                val orbitRadius = 34.dp.toPx() * (1f - tDot)
                val orbitingCenter = Offset(
                    x = lerpFloat(cx + (cos(orbitAngle) * orbitRadius).toFloat(), dotFinal.x, tDot),
                    y = lerpFloat(cy + (sin(orbitAngle) * orbitRadius).toFloat(), dotFinal.y, tDot)
                )
                val activeDotCenter = Offset(
                    x = lerpFloat(orbitingCenter.x, dotCollapseTarget.x, tCollapse),
                    y = lerpFloat(orbitingCenter.y, dotCollapseTarget.y, tCollapse)
                )
                val baseRadius = 8.2.dp.toPx()
                val radius = baseRadius *
                    (0.70f + 0.30f * tOrbit + 0.24f * dotPop.value) *
                    (1f - tCollapse * 0.28f)

                drawCircle(
                    color = IntroCyan.copy(alpha = 0.28f + 0.24f * tCollapse),
                    radius = radius * (1.85f + 0.35f * tCollapse),
                    center = activeDotCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, IntroCyan),
                        center = Offset(activeDotCenter.x - radius * 0.25f, activeDotCenter.y - radius * 0.25f),
                        radius = radius * 1.4f
                    ),
                    radius = radius,
                    center = activeDotCenter
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Anchor container captures the wordmark's natural pre-flight center cleanly
            Box(
                modifier = Modifier.onGloballyPositioned { coords ->
                    if (wordmarkBaseCenter == null) {
                        val pos = coords.positionInRoot()
                        wordmarkBaseCenter = Offset(
                            x = pos.x + coords.size.width / 2f,
                            y = pos.y + coords.size.height / 2f
                        )
                    }
                },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "NEXORA",
                    style = TextStyle(
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 35.sp,
                        letterSpacing = 5.5.sp,
                        brush = wordmarkBrush,
                        shadow = Shadow(
                            color = IntroCyan.copy(alpha = 0.45f),
                            offset = Offset(0f, 3f),
                            blurRadius = 12f
                        )
                    ),
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        alpha = wordmarkAlpha.value
                        translationX = flightDx
                        translationY = lerpFloat(wordmarkOffset.value.dp.toPx(), 0f, fly) + flightDy
                        scaleX = introScale
                        scaleY = introScale
                    }
                )
            }
        }
    }
}

private fun DrawScope.drawMorphStroke(
    centerStart: Offset,
    collapseCenter: Offset,
    collapse: Float,
    halfDx: Float,
    halfDy: Float,
    strokeWidth: Float,
    color: Color
) {
    val cx = lerpFloat(centerStart.x, collapseCenter.x, collapse)
    val cy = lerpFloat(centerStart.y, collapseCenter.y, collapse)
    drawLine(
        color = color,
        start = Offset(cx - halfDx, cy + halfDy),
        end = Offset(cx + halfDx, cy - halfDy),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

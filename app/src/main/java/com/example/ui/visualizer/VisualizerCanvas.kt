package com.example.ui.visualizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.VisualizerFrame
import com.example.model.VisualizerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private class ParticleSeed(
    val baseAngle: Float,
    val baseRadiusFrac: Float,
    val speedFactor: Float,
    val baseSize: Float,
    val bandIndex: Int
)

@Composable
fun AudioVisualizerCanvas(
    frame: VisualizerFrame,
    style: VisualizerStyle,
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
    tertiaryColor: Color = MaterialTheme.colorScheme.tertiary,
    isMini: Boolean = false
) {
    val peakHolds = remember { FloatArray(48) }
    val particles = remember {
        List(72) { idx ->
            ParticleSeed(
                baseAngle = (idx * 137.508f) % 360f,
                baseRadiusFrac = ((idx * 29) % 100) / 100f,
                speedFactor = 0.4f + ((idx * 17) % 10) * 0.12f,
                baseSize = if (isMini) 2.2f + (idx % 3) * 1.1f else 3.2f + (idx % 4) * 1.8f,
                bandIndex = idx % 48
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val spectrum = frame.spectrum
        val waveform = frame.waveform
        val barCount = if (isMini) 32 else spectrum.size

        // Update peak holds smoothly
        for (i in spectrum.indices) {
            if (spectrum[i] >= peakHolds[i]) {
                peakHolds[i] = spectrum[i]
            } else {
                peakHolds[i] = (peakHolds[i] - 0.018f).coerceAtLeast(0f)
            }
        }

        when (style) {
            VisualizerStyle.SPECTRUM_BARS, VisualizerStyle.BARS -> {
                val isCleanBars = style == VisualizerStyle.BARS
                val count = if (isCleanBars) (if (isMini) 20 else 28) else barCount
                val gap = if (isCleanBars) 5.dp.toPx() else if (isMini) 3.dp.toPx() else 4.dp.toPx()
                val totalGap = gap * (count - 1)
                val barWidth = ((w - totalGap) / count).coerceAtLeast(2f)
                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                val barBrush = Brush.verticalGradient(
                    colors = listOf(secondaryColor, primaryColor, tertiaryColor.copy(alpha = 0.85f))
                )

                for (i in 0 until count) {
                    val specIdx = (i * spectrum.size) / count
                    val amp = spectrum[specIdx].coerceIn(0.03f, 1f)
                    val barH = (amp * h * 0.92f).coerceAtLeast(3.dp.toPx())
                    val x = i * (barWidth + gap)
                    val top = h - barH

                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, top),
                        size = Size(barWidth, barH),
                        cornerRadius = radius
                    )

                    if (!isMini && !isCleanBars) {
                        val peakY = (h - peakHolds[specIdx].coerceIn(0.03f, 1f) * h * 0.92f) - 4.dp.toPx()
                        if (peakY >= 0f) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.78f),
                                topLeft = Offset(x, peakY),
                                size = Size(barWidth, 2.5.dp.toPx()),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }

            VisualizerStyle.MIRRORED_SPECTRUM -> {
                val halfBars = if (isMini) 20 else 28
                val gap = if (isMini) 2.5.dp.toPx() else 3.5.dp.toPx()
                val totalBars = halfBars * 2
                val barWidth = ((w - gap * (totalBars - 1)) / totalBars).coerceAtLeast(2f)
                val centerY = h * 0.5f
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
                val brush = Brush.horizontalGradient(
                    colors = listOf(tertiaryColor, primaryColor, secondaryColor, primaryColor, tertiaryColor)
                )

                for (i in 0 until halfBars) {
                    val specIdx = ((i.toFloat() / halfBars) * (spectrum.size - 1)).toInt()
                    val amp = spectrum[specIdx].coerceIn(0.04f, 1f)
                    val halfH = (amp * h * 0.46f).coerceAtLeast(2.dp.toPx())

                    // Mirror outward from center
                    val rightX = w * 0.5f + gap * 0.5f + i * (barWidth + gap)
                    val leftX = w * 0.5f - gap * 0.5f - (i + 1) * barWidth - i * gap

                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(rightX, centerY - halfH),
                        size = Size(barWidth, halfH * 2f),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(leftX, centerY - halfH),
                        size = Size(barWidth, halfH * 2f),
                        cornerRadius = corner
                    )
                }
            }

            VisualizerStyle.WAVEFORM -> {
                val centerY = h * 0.5f
                val maxAmp = h * 0.42f
                val path = Path()
                val glowPath = Path()
                val stepX = w / (waveform.size - 1).coerceAtLeast(1)

                for (i in waveform.indices) {
                    val x = i * stepX
                    val y = centerY + waveform[i] * maxAmp
                    if (i == 0) {
                        path.moveTo(x, y)
                        glowPath.moveTo(x, y)
                    } else {
                        val prevX = (i - 1) * stepX
                        val prevY = centerY + waveform[i - 1] * maxAmp
                        val midX = (prevX + x) * 0.5f
                        path.cubicTo(midX, prevY, midX, y, x, y)
                        glowPath.cubicTo(midX, prevY, midX, y, x, y)
                    }
                }

                val waveBrush = Brush.horizontalGradient(
                    colors = listOf(primaryColor, secondaryColor, tertiaryColor)
                )
                drawPath(
                    path = glowPath,
                    brush = waveBrush,
                    alpha = 0.28f,
                    style = Stroke(width = if (isMini) 7.dp.toPx() else 12.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    brush = waveBrush,
                    style = Stroke(width = if (isMini) 2.2.dp.toPx() else 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            VisualizerStyle.CIRCULAR_SPECTRUM -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val minDim = min(w, h)
                val baseRadius = minDim * (if (isMini) 0.26f else 0.28f) + frame.bassEnergy * (minDim * 0.05f)
                val maxBarLen = minDim * 0.21f
                val radialCount = if (isMini) 40 else 64

                drawCircle(
                    color = primaryColor.copy(alpha = 0.22f + frame.bassEnergy * 0.35f),
                    radius = baseRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )

                for (i in 0 until radialCount) {
                    val angleRad = (i.toDouble() / radialCount) * 2.0 * PI - PI / 2.0
                    val specIdx = ((i % (radialCount / 2)) * spectrum.size) / (radialCount / 2)
                    val amp = spectrum[specIdx.coerceIn(0, spectrum.lastIndex)].coerceIn(0.05f, 1f)
                    val barLen = amp * maxBarLen

                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val start = Offset(cx + cosA * baseRadius, cy + sinA * baseRadius)
                    val end = Offset(cx + cosA * (baseRadius + barLen), cy + sinA * (baseRadius + barLen))

                    val color = if (i % 2 == 0) primaryColor else secondaryColor
                    drawLine(
                        color = color.copy(alpha = 0.55f + amp * 0.45f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMini) 2.dp.toPx() else 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            VisualizerStyle.PARTICLES -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val tSec = (frame.timestampMs % 60000L) / 1000f
                val energy = (frame.bassEnergy * 0.6f + frame.midEnergy * 0.3f + frame.rms * 0.4f).coerceIn(0f, 1.4f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.24f * (0.3f + frame.bassEnergy)),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = min(w, h) * 0.48f
                    ),
                    radius = min(w, h) * 0.48f,
                    center = Offset(cx, cy)
                )

                for (p in particles) {
                    val bandAmp = spectrum[p.bandIndex].coerceIn(0f, 1f)
                    val angle = Math.toRadians((p.baseAngle + tSec * 14f * p.speedFactor).toDouble())
                    val radialDist = ((p.baseRadiusFrac + energy * 0.22f + bandAmp * 0.18f) % 1.0f) *
                        (min(w, h) * 0.48f)

                    val px = cx + cos(angle).toFloat() * radialDist
                    val py = cy + sin(angle).toFloat() * radialDist
                    val radius = (p.baseSize + bandAmp * (if (isMini) 4f else 9f)).dp.toPx() * 0.5f

                    val color = when (p.bandIndex % 3) {
                        0 -> primaryColor
                        1 -> secondaryColor
                        else -> tertiaryColor
                    }
                    drawCircle(
                        color = color.copy(alpha = 0.22f + bandAmp * 0.72f),
                        radius = radius * 1.9f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f + bandAmp * 0.5f),
                        radius = radius * 0.65f,
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.model.VisualizerFrame
import com.example.model.VisualizerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private class ParticleSeed(
    val baseAngleDeg: Float,
    val baseRadiusFrac: Float,
    val orbitSpeed: Float,
    val radialDriftSpeed: Float,
    val baseSize: Float,
    val bandIndex: Int,
    val layer: Int // 0 = bass ember, 1 = mid star, 2 = high spark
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
    // Internal peak fallback buffer used smoothly when frame.peakHold is shorter/empty
    val fallbackPeaks = remember { FloatArray(64) }
    // Reusable Path & coordinate buffers to keep 60fps draws allocation-light
    val primaryPath = remember { Path() }
    val harmonicPath = remember { Path() }
    val fillPath = remember { Path() }
    val particleCount = if (isMini) 36 else 72
    val particleX = remember(particleCount) { FloatArray(particleCount) }
    val particleY = remember(particleCount) { FloatArray(particleCount) }
    val particleAmp = remember(particleCount) { FloatArray(particleCount) }

    val particles = remember(particleCount, isMini) {
        List(particleCount) { idx ->
            ParticleSeed(
                baseAngleDeg = (idx * 137.508f) % 360f,
                baseRadiusFrac = 0.14f + (((idx * 29) % 100) / 100f) * 0.86f,
                orbitSpeed = (if (idx % 2 == 0) 1f else -1f) * (0.28f + ((idx * 17) % 10) * 0.08f),
                radialDriftSpeed = 0.18f + ((idx * 13) % 7) * 0.05f,
                baseSize = if (isMini) 1.8f + (idx % 3) * 0.9f else 2.6f + (idx % 4) * 1.4f,
                bandIndex = idx % 48,
                layer = idx % 3
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val spectrum = frame.spectrum
        val waveform = frame.waveform
        val peakInput = frame.peakHold
        val specLen = spectrum.size

        // Update smooth fallback peak buffer in case caller provides empty/shorter peakHold
        val trackedLen = min(specLen, fallbackPeaks.size)
        for (i in 0 until trackedLen) {
            val s = spectrum[i].coerceIn(0f, 1f)
            val extPeak = if (i < peakInput.size) peakInput[i].coerceIn(0f, 1f) else 0f
            val candidate = if (extPeak >= s && extPeak > 0.005f) extPeak else s
            if (candidate >= fallbackPeaks[i]) {
                fallbackPeaks[i] = candidate
            } else {
                fallbackPeaks[i] = (fallbackPeaks[i] - 0.015f).coerceAtLeast(s)
            }
        }

        fun peakAt(idx: Int): Float {
            if (specLen == 0) return 0f
            val safeIdx = idx.coerceIn(0, specLen - 1)
            val ext = if (safeIdx < peakInput.size) peakInput[safeIdx].coerceIn(0f, 1f) else 0f
            val fb = if (safeIdx < fallbackPeaks.size) fallbackPeaks[safeIdx] else spectrum[safeIdx]
            return if (ext > 0.01f) ext else fb
        }

        fun specAt(idx: Int): Float {
            if (specLen == 0) return 0.04f
            return spectrum[idx.coerceIn(0, specLen - 1)].coerceIn(0.03f, 1f)
        }

        when (style) {
            VisualizerStyle.SPECTRUM_BARS -> drawSpectrumBarsWithReflection(
                w = w,
                h = h,
                specLen = specLen,
                specAt = ::specAt,
                peakAt = ::peakAt,
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                isMini = isMini
            )

            VisualizerStyle.BARS -> drawClubLedBars(
                w = w,
                h = h,
                specLen = specLen,
                specAt = ::specAt,
                peakAt = ::peakAt,
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                isMini = isMini
            )

            VisualizerStyle.MIRRORED_SPECTRUM -> drawMirroredSpectrum(
                w = w,
                h = h,
                specLen = specLen,
                specAt = ::specAt,
                peakAt = ::peakAt,
                bassEnergy = frame.bassEnergy,
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                isMini = isMini
            )

            VisualizerStyle.WAVEFORM -> drawHarmonicWaveform(
                w = w,
                h = h,
                waveform = waveform,
                bassEnergy = frame.bassEnergy,
                primaryPath = primaryPath,
                harmonicPath = harmonicPath,
                fillPath = fillPath,
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                isMini = isMini
            )

            VisualizerStyle.CIRCULAR_SPECTRUM -> drawCircularReactor(
                w = w,
                h = h,
                specLen = specLen,
                specAt = ::specAt,
                peakAt = ::peakAt,
                bassEnergy = frame.bassEnergy,
                midEnergy = frame.midEnergy,
                timestampMs = frame.timestampMs,
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                isMini = isMini
            )

            VisualizerStyle.PARTICLES -> drawConstellationNebula(
                w = w,
                h = h,
                particles = particles,
                particleX = particleX,
                particleY = particleY,
                particleAmp = particleAmp,
                specLen = specLen,
                specAt = ::specAt,
                bassEnergy = frame.bassEnergy,
                midEnergy = frame.midEnergy,
                highEnergy = frame.highEnergy,
                rms = frame.rms,
                timestampMs = frame.timestampMs,
                primary = primaryColor,
                secondary = secondaryColor,
                tertiary = tertiaryColor,
                isMini = isMini
            )
        }
    }
}

private fun DrawScope.drawSpectrumBarsWithReflection(
    w: Float,
    h: Float,
    specLen: Int,
    specAt: (Int) -> Float,
    peakAt: (Int) -> Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isMini: Boolean
) {
    val count = if (isMini) 30 else specLen.coerceIn(32, 48)
    val gap = if (isMini) 2.5.dp.toPx() else 3.8.dp.toPx()
    val totalGap = gap * (count - 1)
    val barWidth = ((w - totalGap) / count).coerceAtLeast(2f)
    val radius = CornerRadius(barWidth * 0.48f, barWidth * 0.48f)

    // Reserve clean floor space for subtle reflection in full mode
    val baselineY = if (isMini) h else h * 0.78f
    val maxBarH = if (isMini) h * 0.90f else baselineY * 0.92f
    val capHeight = if (isMini) 2.dp.toPx() else 3.dp.toPx()
    val capOffset = if (isMini) 2.5.dp.toPx() else 4.dp.toPx()

    val barBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.95f),
        0.12f to secondary,
        0.58f to primary,
        1.0f to tertiary.copy(alpha = 0.78f),
        startY = baselineY - maxBarH,
        endY = baselineY
    )

    val reflectionBrush = Brush.verticalGradient(
        0.0f to primary.copy(alpha = 0.24f),
        0.65f to tertiary.copy(alpha = 0.06f),
        1.0f to Color.Transparent,
        startY = baselineY + 1.dp.toPx(),
        endY = h
    )

    // Hairline obsidian mirror axis
    if (!isMini) {
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent)
            ),
            start = Offset(0f, baselineY),
            end = Offset(w, baselineY),
            strokeWidth = 1.dp.toPx()
        )
    }

    for (i in 0 until count) {
        val specIdx = if (specLen > 0) (i * specLen) / count else 0
        val amp = specAt(specIdx)
        val peak = peakAt(specIdx).coerceAtLeast(amp)
        val barH = (amp * maxBarH).coerceAtLeast(3.dp.toPx())
        val x = i * (barWidth + gap)
        val top = baselineY - barH

        // Subtle vertical aura glow behind louder bars
        if (!isMini && amp > 0.28f) {
            drawRoundRect(
                color = primary.copy(alpha = (amp - 0.22f) * 0.24f),
                topLeft = Offset(x - barWidth * 0.18f, top - 2.dp.toPx()),
                size = Size(barWidth * 1.36f, barH + 2.dp.toPx()),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
        }

        // Main gradient bar
        drawRoundRect(
            brush = barBrush,
            topLeft = Offset(x, top),
            size = Size(barWidth, barH),
            cornerRadius = radius
        )

        // Subtle reflection floor
        if (!isMini) {
            val reflH = (barH * 0.34f).coerceAtMost(h - baselineY - 2.dp.toPx())
            if (reflH > 1.dp.toPx()) {
                drawRoundRect(
                    brush = reflectionBrush,
                    topLeft = Offset(x, baselineY + 2.dp.toPx()),
                    size = Size(barWidth, reflH),
                    cornerRadius = radius
                )
            }
        }

        // Floating glowing peak-hold cap
        val peakY = (baselineY - peak * maxBarH - capOffset - capHeight).coerceAtLeast(0f)
        if (peak > 0.06f) {
            drawRoundRect(
                color = secondary.copy(alpha = 0.42f),
                topLeft = Offset(x - 1.dp.toPx(), peakY - 1.dp.toPx()),
                size = Size(barWidth + 2.dp.toPx(), capHeight + 2.dp.toPx()),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Color.White.copy(alpha = if (isMini) 0.72f else 0.92f),
                topLeft = Offset(x, peakY),
                size = Size(barWidth, capHeight),
                cornerRadius = radius
            )
        }
    }
}

private fun DrawScope.drawClubLedBars(
    w: Float,
    h: Float,
    specLen: Int,
    specAt: (Int) -> Float,
    peakAt: (Int) -> Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isMini: Boolean
) {
    val count = if (isMini) 18 else 26
    val gapX = if (isMini) 3.dp.toPx() else 5.dp.toPx()
    val barWidth = ((w - gapX * (count - 1)) / count).coerceAtLeast(3f)
    val maxSegments = if (isMini) 10 else 20
    val gapY = if (isMini) 1.8.dp.toPx() else 3.dp.toPx()
    val segHeight = ((h * 0.94f - gapY * (maxSegments - 1)) / maxSegments).coerceAtLeast(2f)
    val segRadius = CornerRadius(segHeight * 0.35f, segHeight * 0.35f)
    val baseY = h * 0.97f

    for (i in 0 until count) {
        val specIdx = if (specLen > 0) (i * specLen) / count else 0
        val amp = specAt(specIdx)
        val peak = peakAt(specIdx).coerceAtLeast(amp)
        val activeSegs = (amp * maxSegments).toInt().coerceIn(1, maxSegments)
        val peakSeg = (peak * maxSegments).toInt().coerceIn(0, maxSegments - 1)
        val x = i * (barWidth + gapX)

        for (seg in 0 until maxSegments) {
            val y = baseY - (seg + 1) * segHeight - seg * gapY
            val heightFrac = seg.toFloat() / (maxSegments - 1).coerceAtLeast(1)

            when {
                seg < activeSegs -> {
                    val segColor = when {
                        heightFrac > 0.78f -> tertiary
                        heightFrac > 0.42f -> secondary
                        else -> primary
                    }
                    // Faint glow halo for upper energized LEDs
                    if (!isMini && heightFrac > 0.55f) {
                        drawRoundRect(
                            color = segColor.copy(alpha = 0.24f),
                            topLeft = Offset(x - 1.5.dp.toPx(), y - 1.dp.toPx()),
                            size = Size(barWidth + 3.dp.toPx(), segHeight + 2.dp.toPx()),
                            cornerRadius = segRadius
                        )
                    }
                    drawRoundRect(
                        color = segColor.copy(alpha = 0.75f + heightFrac * 0.25f),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, segHeight),
                        cornerRadius = segRadius
                    )
                }

                seg == peakSeg && peak > 0.08f -> {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.90f),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, segHeight),
                        cornerRadius = segRadius
                    )
                }

                !isMini -> {
                    // Subtle unlit obsidian LED matrix cell for authentic studio hardware feel
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.038f),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, segHeight),
                        cornerRadius = segRadius
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMirroredSpectrum(
    w: Float,
    h: Float,
    specLen: Int,
    specAt: (Int) -> Float,
    peakAt: (Int) -> Float,
    bassEnergy: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isMini: Boolean
) {
    val halfBars = if (isMini) 18 else 28
    val gap = if (isMini) 2.2.dp.toPx() else 3.4.dp.toPx()
    val totalBars = halfBars * 2
    val barWidth = ((w - gap * (totalBars - 1)) / totalBars).coerceAtLeast(2f)
    val centerY = h * 0.5f
    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
    val maxHalfH = h * 0.44f

    val hBrush = Brush.horizontalGradient(
        colors = listOf(tertiary, primary, secondary, Color.White.copy(alpha = 0.92f), secondary, primary, tertiary)
    )

    // Shimmering center spine reacting to bass
    val spineAlpha = (0.18f + bassEnergy * 0.42f).coerceAtMost(0.70f)
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, primary.copy(alpha = spineAlpha), Color.White.copy(alpha = spineAlpha), primary.copy(alpha = spineAlpha), Color.Transparent)
        ),
        start = Offset(0f, centerY),
        end = Offset(w, centerY),
        strokeWidth = (1.dp.toPx() + bassEnergy * 2.dp.toPx())
    )

    for (i in 0 until halfBars) {
        val specIdx = if (specLen > 1) ((i.toFloat() / halfBars) * (specLen - 1)).toInt() else 0
        val amp = specAt(specIdx)
        val peak = peakAt(specIdx).coerceAtLeast(amp)
        val halfH = (amp * maxHalfH).coerceAtLeast(2.dp.toPx())
        val peakHalfH = (peak * maxHalfH + if (isMini) 2.dp.toPx() else 4.dp.toPx()).coerceAtMost(h * 0.48f)

        val rightX = w * 0.5f + gap * 0.5f + i * (barWidth + gap)
        val leftX = w * 0.5f - gap * 0.5f - (i + 1) * barWidth - i * gap

        drawRoundRect(
            brush = hBrush,
            topLeft = Offset(rightX, centerY - halfH),
            size = Size(barWidth, halfH * 2f),
            cornerRadius = corner
        )
        drawRoundRect(
            brush = hBrush,
            topLeft = Offset(leftX, centerY - halfH),
            size = Size(barWidth, halfH * 2f),
            cornerRadius = corner
        )

        if (!isMini && peak > 0.08f) {
            val capH = 2.4.dp.toPx()
            val capColor = Color.White.copy(alpha = 0.78f)
            // Top & bottom mirrored peak caps
            drawRoundRect(capColor, Offset(rightX, centerY - peakHalfH), Size(barWidth, capH), corner)
            drawRoundRect(capColor, Offset(rightX, centerY + peakHalfH - capH), Size(barWidth, capH), corner)
            drawRoundRect(capColor, Offset(leftX, centerY - peakHalfH), Size(barWidth, capH), corner)
            drawRoundRect(capColor, Offset(leftX, centerY + peakHalfH - capH), Size(barWidth, capH), corner)
        }
    }
}

private fun DrawScope.drawHarmonicWaveform(
    w: Float,
    h: Float,
    waveform: FloatArray,
    bassEnergy: Float,
    primaryPath: Path,
    harmonicPath: Path,
    fillPath: Path,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isMini: Boolean
) {
    if (waveform.size < 2) return
    val centerY = h * 0.5f
    val maxAmp = h * (if (isMini) 0.42f else 0.39f)
    val stepX = w / (waveform.size - 1).coerceAtLeast(1)

    primaryPath.reset()
    harmonicPath.reset()
    fillPath.reset()

    fillPath.moveTo(0f, centerY)
    for (i in waveform.indices) {
        val x = i * stepX
        val y = centerY + waveform[i].coerceIn(-1f, 1f) * maxAmp
        val echoSample = waveform[(i + 4).coerceAtMost(waveform.lastIndex)].coerceIn(-1f, 1f)
        val hy = centerY - echoSample * maxAmp * 0.56f

        if (i == 0) {
            primaryPath.moveTo(x, y)
            harmonicPath.moveTo(x, hy)
            fillPath.lineTo(x, y)
        } else {
            val prevX = (i - 1) * stepX
            val prevY = centerY + waveform[i - 1].coerceIn(-1f, 1f) * maxAmp
            val prevEcho = waveform[(i + 3).coerceAtMost(waveform.lastIndex)].coerceIn(-1f, 1f)
            val prevHy = centerY - prevEcho * maxAmp * 0.56f
            val midX = (prevX + x) * 0.5f

            primaryPath.cubicTo(midX, prevY, midX, y, x, y)
            harmonicPath.cubicTo(midX, prevHy, midX, hy, x, hy)
            fillPath.cubicTo(midX, prevY, midX, y, x, y)
        }
    }
    fillPath.lineTo(w, centerY)
    fillPath.close()

    val waveBrush = Brush.horizontalGradient(
        colors = listOf(tertiary, primary, secondary, primary, tertiary)
    )

    // Delicate center baseline
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent)
        ),
        start = Offset(0f, centerY),
        end = Offset(w, centerY),
        strokeWidth = 1.dp.toPx()
    )

    // Translucent ribbon aura fill
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            listOf(primary.copy(alpha = 0.20f + bassEnergy * 0.14f), secondary.copy(alpha = 0.04f))
        )
    )

    // Secondary counter-phase harmonic echo ribbon
    drawPath(
        path = harmonicPath,
        brush = Brush.horizontalGradient(
            listOf(secondary.copy(alpha = 0.45f), tertiary.copy(alpha = 0.55f), secondary.copy(alpha = 0.45f))
        ),
        style = Stroke(width = if (isMini) 1.4.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round),
        blendMode = BlendMode.Plus
    )

    // Soft wide additive bloom pass
    drawPath(
        path = primaryPath,
        brush = waveBrush,
        alpha = (0.30f + bassEnergy * 0.18f).coerceAtMost(0.55f),
        style = Stroke(width = if (isMini) 7.dp.toPx() else 14.dp.toPx(), cap = StrokeCap.Round),
        blendMode = BlendMode.Plus
    )

    // Primary luminous ribbon
    drawPath(
        path = primaryPath,
        brush = waveBrush,
        style = Stroke(width = if (isMini) 2.4.dp.toPx() else 3.8.dp.toPx(), cap = StrokeCap.Round)
    )

    // Razor-sharp pearl core filament
    drawPath(
        path = primaryPath,
        color = Color.White.copy(alpha = 0.72f),
        style = Stroke(width = if (isMini) 0.9.dp.toPx() else 1.4.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawCircularReactor(
    w: Float,
    h: Float,
    specLen: Int,
    specAt: (Int) -> Float,
    peakAt: (Int) -> Float,
    bassEnergy: Float,
    midEnergy: Float,
    timestampMs: Long,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isMini: Boolean
) {
    val cx = w * 0.5f
    val cy = h * 0.5f
    val minDim = min(w, h)
    val bass = bassEnergy.coerceIn(0f, 1.2f)
    val baseRadius = minDim * (if (isMini) 0.25f else 0.27f) + bass * (minDim * 0.045f)
    val maxBarLen = minDim * (if (isMini) 0.19f else 0.21f)
    val radialCount = if (isMini) 40 else 64
    val tSec = (timestampMs % 120_000L) / 1000f

    // Inner bass pulse aura core
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to primary.copy(alpha = 0.28f + bass * 0.34f),
            0.52f to secondary.copy(alpha = 0.10f + midEnergy * 0.14f),
            1.0f to Color.Transparent,
            center = Offset(cx, cy),
            radius = baseRadius * 1.45f
        ),
        radius = baseRadius * 1.45f,
        center = Offset(cx, cy)
    )

    // Counter-rotating dual reactor halos
    if (!isMini) {
        val outerHaloR = baseRadius * 0.88f
        val innerHaloR = baseRadius * 0.76f
        val arcSpan = 52f
        val rotOuter = (tSec * 22f) % 360f
        val rotInner = -(tSec * 31f) % 360f

        for (k in 0 until 4) {
            drawArc(
                color = secondary.copy(alpha = 0.34f + bass * 0.28f),
                startAngle = rotOuter + k * 90f,
                sweepAngle = arcSpan,
                useCenter = false,
                topLeft = Offset(cx - outerHaloR, cy - outerHaloR),
                size = Size(outerHaloR * 2f, outerHaloR * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = tertiary.copy(alpha = 0.26f + midEnergy * 0.26f),
                startAngle = rotInner + k * 90f,
                sweepAngle = 36f,
                useCenter = false,
                topLeft = Offset(cx - innerHaloR, cy - innerHaloR),
                size = Size(innerHaloR * 2f, innerHaloR * 2f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }

    // Crisp luminous base ring
    drawCircle(
        brush = Brush.sweepGradient(
            listOf(primary, secondary, tertiary, primary),
            center = Offset(cx, cy)
        ),
        radius = baseRadius,
        center = Offset(cx, cy),
        style = Stroke(width = if (isMini) 1.6.dp.toPx() else 2.2.dp.toPx())
    )

    val strokeW = if (isMini) 2.dp.toPx() else 3.2.dp.toPx()
    val halfRadial = (radialCount / 2).coerceAtLeast(1)

    for (i in 0 until radialCount) {
        val angleRad = (i.toDouble() / radialCount) * 2.0 * PI - PI / 2.0 + tSec * 0.12
        val mirroredIdx = i % halfRadial
        val specIdx = if (specLen > 0) (mirroredIdx * specLen) / halfRadial else 0
        val amp = specAt(specIdx)
        val peak = peakAt(specIdx).coerceAtLeast(amp)
        val barLen = amp * maxBarLen

        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()
        val start = Offset(cx + cosA * baseRadius, cy + sinA * baseRadius)
        val end = Offset(cx + cosA * (baseRadius + barLen), cy + sinA * (baseRadius + barLen))

        val barColor = when (i % 3) {
            0 -> primary
            1 -> secondary
            else -> tertiary
        }

        // Subtle inner counter-tick on loud hits
        if (!isMini && amp > 0.25f) {
            val innerLen = (amp * minDim * 0.045f)
            drawLine(
                color = barColor.copy(alpha = 0.28f),
                start = Offset(cx + cosA * (baseRadius - 3.dp.toPx()), cy + sinA * (baseRadius - 3.dp.toPx())),
                end = Offset(cx + cosA * (baseRadius - 3.dp.toPx() - innerLen), cy + sinA * (baseRadius - 3.dp.toPx() - innerLen)),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Main radial bar
        drawLine(
            color = barColor.copy(alpha = 0.56f + amp * 0.44f),
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Orbiting peak-hold pearl dot
        if (!isMini && peak > 0.10f) {
            val dotDist = baseRadius + peak * maxBarLen + 5.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = 1.6.dp.toPx(),
                center = Offset(cx + cosA * dotDist, cy + sinA * dotDist)
            )
        }
    }
}

private fun DrawScope.drawConstellationNebula(
    w: Float,
    h: Float,
    particles: List<ParticleSeed>,
    particleX: FloatArray,
    particleY: FloatArray,
    particleAmp: FloatArray,
    specLen: Int,
    specAt: (Int) -> Float,
    bassEnergy: Float,
    midEnergy: Float,
    highEnergy: Float,
    rms: Float,
    timestampMs: Long,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isMini: Boolean
) {
    val cx = w * 0.5f
    val cy = h * 0.5f
    val maxRadius = min(w, h) * 0.48f
    val tSec = (timestampMs % 120_000L) / 1000f
    val bass = bassEnergy.coerceIn(0f, 1.3f)
    val mid = midEnergy.coerceIn(0f, 1.3f)
    val high = highEnergy.coerceIn(0f, 1.3f)
    val overall = (bass * 0.55f + mid * 0.25f + rms * 0.35f).coerceIn(0f, 1.4f)

    // Deep core nebula bloom
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to primary.copy(alpha = (0.28f * (0.4f + bass)).coerceAtMost(0.55f)),
            0.48f to secondary.copy(alpha = (0.12f * (0.35f + mid)).coerceAtMost(0.30f)),
            1.0f to Color.Transparent,
            center = Offset(cx, cy),
            radius = maxRadius * (1.0f + bass * 0.14f)
        ),
        radius = maxRadius * (1.0f + bass * 0.14f),
        center = Offset(cx, cy)
    )

    // Compute orbital positions for all particles
    for (i in particles.indices) {
        val p = particles[i]
        val bandAmp = if (specLen > 0) specAt(p.bandIndex % specLen) else 0.1f
        val layerEnergy = when (p.layer) {
            0 -> bass
            1 -> mid
            else -> high
        }
        val angleDeg = p.baseAngleDeg + tSec * (11f + layerEnergy * 18f) * p.orbitSpeed
        val angleRad = angleDeg * (PI / 180.0)
        val drift = (p.baseRadiusFrac + tSec * 0.045f * p.radialDriftSpeed + overall * 0.16f + bandAmp * 0.14f) % 1.0f
        val radialDist = (0.10f + drift * 0.90f) * maxRadius

        particleX[i] = cx + cos(angleRad).toFloat() * radialDist
        particleY[i] = cy + sin(angleRad).toFloat() * radialDist
        particleAmp[i] = (bandAmp * 0.7f + layerEnergy * 0.45f).coerceIn(0f, 1.2f)
    }

    // Subtle constellation filaments linking nearby energetic particles
    val linkLimit = if (isMini) min(particles.size, 18) else min(particles.size, 40)
    val maxLinkDist = maxRadius * (if (isMini) 0.44f else 0.34f)
    for (i in 0 until linkLimit) {
        val ax = particleX[i]
        val ay = particleY[i]
        for (j in i + 1 until linkLimit) {
            val dist = hypot(particleX[j] - ax, particleY[j] - ay)
            if (dist < maxLinkDist) {
                val strength = (1f - dist / maxLinkDist) * (0.12f + (particleAmp[i] + particleAmp[j]) * 0.14f)
                val lineColor = if ((i + j) % 2 == 0) primary else secondary
                drawLine(
                    color = lineColor.copy(alpha = strength.coerceAtMost(0.42f)),
                    start = Offset(ax, ay),
                    end = Offset(particleX[j], particleY[j]),
                    strokeWidth = if (isMini) 0.8.dp.toPx() else 1.1.dp.toPx()
                )
            }
        }
    }

    // Render glowing ember halos + bright cores
    for (i in particles.indices) {
        val p = particles[i]
        val px = particleX[i]
        val py = particleY[i]
        val amp = particleAmp[i]
        val radius = (p.baseSize + amp * (if (isMini) 3.4f else 7.5f)).dp.toPx() * 0.5f

        val color = when (p.layer) {
            0 -> primary
            1 -> secondary
            else -> tertiary
        }
        drawCircle(
            color = color.copy(alpha = (0.18f + amp * 0.44f).coerceAtMost(0.75f)),
            radius = radius * 2.2f,
            center = Offset(px, py)
        )
        drawCircle(
            color = color.copy(alpha = (0.45f + amp * 0.50f).coerceAtMost(0.96f)),
            radius = radius * 1.0f,
            center = Offset(px, py)
        )
        drawCircle(
            color = Color.White.copy(alpha = (0.40f + amp * 0.55f).coerceAtMost(0.98f)),
            radius = radius * 0.48f,
            center = Offset(px, py)
        )
    }
}

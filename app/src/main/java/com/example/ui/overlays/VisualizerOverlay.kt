package com.example.ui.overlays

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioTrack
import com.example.model.VisualizerBackground
import com.example.model.VisualizerFrame
import com.example.model.VisualizerStyle
import com.example.ui.ArtworkBox
import com.example.ui.MonoTag
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.BoneInk
import com.example.ui.theme.CarbonBg
import com.example.ui.theme.CarbonLine
import com.example.ui.theme.CarbonLineStrong
import com.example.ui.theme.CarbonRaised
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.PewterInk
import com.example.ui.theme.SignalRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun VisualizerOverlay(
    track: AudioTrack?,
    isPlaying: Boolean,
    frame: VisualizerFrame,
    style: VisualizerStyle,
    background: VisualizerBackground,
    showClock: Boolean,
    showArtwork: Boolean,
    showSongInfo: Boolean,
    keepScreenOn: Boolean,
    onRegisterVisualizer: () -> Unit,
    onUnregisterVisualizer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onStyleChange: (VisualizerStyle) -> Unit,
    onCycleBackground: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary

    DisposableEffect(Unit) {
        onRegisterVisualizer()
        onDispose { onUnregisterVisualizer() }
    }

    DisposableEffect(context, keepScreenOn) {
        val window = context.findActivity()?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    var hudVisible by remember { mutableStateOf(true) }
    var hudPing by remember { mutableIntStateOf(0) }

    LaunchedEffect(hudVisible, hudPing) {
        if (hudVisible) {
            delay(3600L)
            hudVisible = false
        }
    }

    var clockText by remember { mutableStateOf("") }
    LaunchedEffect(showClock) {
        if (showClock) {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            while (true) {
                clockText = fmt.format(Date())
                delay(1000L)
            }
        }
    }

    val bgBase = when (background) {
        VisualizerBackground.PURE_OLED -> Color.Black
        VisualizerBackground.CRIMSON_PULSE -> Color(0xFF0C0707)
        else -> CarbonBg
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBase)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                hudVisible = !hudVisible
                if (hudVisible) hudPing++
            }
    ) {
        // Full-bleed reactive canvas (60fps)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawVisualizerBackground(background, accent, frame)

            val padH = 22.dp.toPx()
            val padTop = 96.dp.toPx()
            val padBottom = 132.dp.toPx()
            val drawW = (size.width - padH * 2f).coerceAtLeast(1f)
            val drawH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            when (style) {
                VisualizerStyle.SPECTRUM_BARS -> drawSpectrumBars(
                    frame = frame,
                    accent = accent,
                    left = padH,
                    top = padTop,
                    width = drawW,
                    height = drawH
                )
                VisualizerStyle.BARS -> drawLedMatrixBars(
                    frame = frame,
                    accent = accent,
                    left = padH,
                    top = padTop,
                    width = drawW,
                    height = drawH
                )
                VisualizerStyle.MIRRORED_SPECTRUM -> drawMirroredSpectrum(
                    frame = frame,
                    accent = accent,
                    left = padH,
                    top = padTop,
                    width = drawW,
                    height = drawH
                )
                VisualizerStyle.WAVEFORM -> drawOscilloscopeWaveform(
                    frame = frame,
                    accent = accent,
                    left = padH,
                    top = padTop,
                    width = drawW,
                    height = drawH
                )
                VisualizerStyle.CIRCULAR_SPECTRUM -> drawGlyphRing(
                    frame = frame,
                    accent = accent,
                    center = Offset(size.width / 2f, size.height / 2f),
                    maxRadius = min(drawW, drawH) * 0.44f
                )
                VisualizerStyle.PARTICLES -> drawDotMatrixField(
                    frame = frame,
                    accent = accent,
                    left = padH,
                    top = padTop,
                    width = drawW,
                    height = drawH
                )
            }
        }

        // Optional giant tabular clock
        if (showClock && clockText.isNotEmpty()) {
            Text(
                text = clockText,
                style = TextStyle(
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 78.sp,
                    letterSpacing = (-3.0).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = BoneInk.copy(alpha = 0.22f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 84.dp)
            )
        }

        // Auto-hiding HUD
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top corner HUD
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showArtwork && track != null) {
                        ArtworkBox(
                            uri = track.artworkUriString,
                            shape = RoundedCornerShape(3.dp),
                            sizePx = 128,
                            modifier = Modifier
                                .size(40.dp)
                                .border(1.dp, CarbonLineStrong, RoundedCornerShape(3.dp))
                        )
                    }

                    if (showSongInfo && track != null) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFont),
                                color = BoneInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                color = PewterInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    MonoTag(
                        text = background.label.uppercase(),
                        active = false,
                        accent = accent,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hudPing++
                            onCycleBackground()
                        }
                    )

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = CarbonSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, CarbonLineStrong),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExit()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = BoneInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom corner HUD
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 6 Visualizer style selector tags
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VisualizerStyle.entries.forEach { candidate ->
                            MonoTag(
                                text = candidate.label.uppercase(),
                                active = candidate == style,
                                accent = accent,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    hudPing++
                                    onStyleChange(candidate)
                                }
                            )
                        }
                    }

                    // Compact hardware transport strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CarbonSurface.copy(alpha = 0.90f), RoundedCornerShape(4.dp))
                            .border(1.dp, CarbonLine, RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isPlaying) "LIVE" else "HOLD",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                            color = if (isPlaying) accent else PewterInk
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VisKey(
                                icon = Icons.Rounded.SkipPrevious,
                                active = false,
                                accent = accent,
                                onClick = {
                                    hudPing++
                                    onPrevious()
                                }
                            )
                            VisKey(
                                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                active = isPlaying,
                                accent = accent,
                                onClick = {
                                    hudPing++
                                    onTogglePlayPause()
                                }
                            )
                            VisKey(
                                icon = Icons.Rounded.SkipNext,
                                active = false,
                                accent = accent,
                                onClick = {
                                    hudPing++
                                    onNext()
                                }
                            )
                        }

                        Text(
                            text = String.format("%02d%%", (frame.rms * 100f).toInt().coerceIn(0, 99)),
                            style = TextStyle(
                                fontFamily = MonoFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PewterInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (active) accent else CarbonRaised,
        border = BorderStroke(1.dp, if (active) accent else CarbonLineStrong),
        modifier = Modifier
            .size(width = 44.dp, height = 38.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else BoneInk,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun DrawScope.drawVisualizerBackground(
    bg: VisualizerBackground,
    accent: Color,
    frame: VisualizerFrame
) {
    when (bg) {
        VisualizerBackground.OBSIDIAN_GLOW -> {
            val step = 24.dp.toPx()
            val dotR = 1.dp.toPx()
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(color = CarbonLine, radius = dotR, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        VisualizerBackground.AURORA_NEBULA -> {
            val radius = (min(size.width, size.height) * (0.48f + frame.bassEnergy * 0.28f)).coerceAtLeast(10f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.20f + frame.bassEnergy * 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width * 0.5f, size.height * 0.5f)
            )
        }
        VisualizerBackground.CRIMSON_PULSE -> {
            val radius = (min(size.width, size.height) * (0.52f + frame.bassEnergy * 0.30f)).coerceAtLeast(10f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SignalRed.copy(alpha = 0.22f + frame.bassEnergy * 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.56f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width * 0.5f, size.height * 0.56f)
            )
        }
        VisualizerBackground.PURE_OLED -> Unit
    }
}

private fun DrawScope.drawSpectrumBars(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val count = min(36, frame.spectrum.size)
    val gap = 3.dp.toPx()
    val barW = ((width - gap * (count - 1)) / count).coerceAtLeast(2f)
    val capH = 2.5.dp.toPx()
    val bottomY = top + height

    // Subtle baseline ruler
    drawLine(
        color = CarbonLineStrong,
        start = Offset(left, bottomY + 4.dp.toPx()),
        end = Offset(left + width, bottomY + 4.dp.toPx()),
        strokeWidth = 1.dp.toPx()
    )

    for (i in 0 until count) {
        val srcIdx = (i * frame.spectrum.size) / count
        val mag = frame.spectrum[srcIdx].coerceIn(0f, 1f)
        val peak = frame.peakHold[srcIdx].coerceIn(mag, 1f)
        val x = left + i * (barW + gap)

        val bh = (mag * height).coerceAtLeast(3.dp.toPx())
        drawRect(
            color = if (mag > 0.78f) accent else BoneInk.copy(alpha = 0.24f + mag * 0.76f),
            topLeft = Offset(x, bottomY - bh),
            size = Size(barW, bh)
        )

        val py = (bottomY - peak * height - capH - 2.dp.toPx()).coerceIn(top, bottomY - capH)
        drawRect(
            color = if (peak > 0.85f) accent else BoneInk,
            topLeft = Offset(x, py),
            size = Size(barW, capH)
        )
    }
}

private fun DrawScope.drawLedMatrixBars(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val cols = 20
    val rows = 24
    val gapX = 4.dp.toPx()
    val gapY = 3.dp.toPx()
    val cellW = ((width - gapX * (cols - 1)) / cols).coerceAtLeast(2f)
    val cellH = ((height - gapY * (rows - 1)) / rows).coerceAtLeast(2f)

    for (c in 0 until cols) {
        val srcIdx = (c * frame.spectrum.size) / cols
        val litRows = (frame.spectrum[srcIdx].coerceIn(0f, 1f) * rows).toInt()
        val peakRow = (frame.peakHold[srcIdx].coerceIn(0f, 1f) * rows).toInt().coerceIn(0, rows - 1)
        val x = left + c * (cellW + gapX)

        for (r in 0 until rows) {
            val y = top + (rows - 1 - r) * (cellH + gapY)
            val isLit = r < litRows
            val isPeak = r == peakRow && litRows > 0
            val color = when {
                isPeak -> BoneInk
                isLit && r >= rows - 4 -> SignalRed
                isLit && r >= rows - 8 -> AccentAmber
                isLit -> accent
                else -> CarbonLine.copy(alpha = 0.55f)
            }
            drawRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(cellW, cellH)
            )
        }
    }
}

private fun DrawScope.drawMirroredSpectrum(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val count = min(40, frame.spectrum.size)
    val gap = 3.dp.toPx()
    val barW = ((width - gap * (count - 1)) / count).coerceAtLeast(2f)
    val midY = top + height / 2f
    val halfH = (height / 2f) - 4.dp.toPx()

    // Razor center spine
    drawLine(
        color = CarbonLineStrong,
        start = Offset(left, midY),
        end = Offset(left + width, midY),
        strokeWidth = 1.dp.toPx()
    )

    for (i in 0 until count) {
        val srcIdx = (i * frame.spectrum.size) / count
        val mag = frame.spectrum[srcIdx].coerceIn(0f, 1f)
        val peak = frame.peakHold[srcIdx].coerceIn(mag, 1f)
        val x = left + i * (barW + gap)
        val bh = (mag * halfH).coerceAtLeast(2.dp.toPx())

        // Upper bar
        drawRect(
            color = if (mag > 0.72f) accent else BoneInk.copy(alpha = 0.35f + mag * 0.65f),
            topLeft = Offset(x, midY - bh - 1.dp.toPx()),
            size = Size(barW, bh)
        )
        // Lower reflection
        drawRect(
            color = (if (mag > 0.72f) accent else BoneInk).copy(alpha = 0.25f + mag * 0.45f),
            topLeft = Offset(x, midY + 1.dp.toPx()),
            size = Size(barW, bh)
        )
        // Peak caps
        val py = peak * halfH
        drawRect(
            color = accent,
            topLeft = Offset(x, midY - py - 4.dp.toPx()),
            size = Size(barW, 2.dp.toPx())
        )
        drawRect(
            color = accent.copy(alpha = 0.6f),
            topLeft = Offset(x, midY + py + 2.dp.toPx()),
            size = Size(barW, 2.dp.toPx())
        )
    }
}

private fun DrawScope.drawOscilloscopeWaveform(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val midY = top + height / 2f
    val amp = height * 0.42f
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)

    // Subtle oscilloscope graticule
    for (g in -2..2) {
        val gy = midY + g * (height * 0.18f)
        drawLine(
            color = if (g == 0) CarbonLineStrong else CarbonLine,
            start = Offset(left, gy),
            end = Offset(left + width, gy),
            strokeWidth = 1.dp.toPx(),
            pathEffect = if (g == 0) null else dash
        )
    }

    val vLines = 8
    for (i in 0..vLines) {
        val gx = left + width * (i.toFloat() / vLines)
        drawLine(
            color = CarbonLine,
            start = Offset(gx, top + height * 0.12f),
            end = Offset(gx, top + height * 0.88f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dash
        )
        // Baseline ruler ticks
        drawLine(
            color = CarbonLineStrong,
            start = Offset(gx, midY - 4.dp.toPx()),
            end = Offset(gx, midY + 4.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }

    val samples = frame.waveform
    if (samples.isEmpty()) return

    val path = Path()
    val stepX = width / (samples.size - 1).coerceAtLeast(1)
    for (i in samples.indices) {
        val x = left + i * stepX
        val y = midY - samples[i].coerceIn(-1f, 1f) * amp
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }

    // Accent outer trace
    drawPath(
        path = path,
        color = accent,
        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
    )
    // Razor bone core trace
    drawPath(
        path = path,
        color = BoneInk,
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
    )
}

private fun DrawScope.drawGlyphRing(
    frame: VisualizerFrame,
    accent: Color,
    center: Offset,
    maxRadius: Float
) {
    val segCount = 48
    val innerR = maxRadius * (0.48f + frame.bassEnergy * 0.08f)
    val maxLen = maxRadius * 0.50f

    // Hairline inner reference ring
    drawCircle(
        color = CarbonLineStrong,
        radius = innerR - 8.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )

    // Bass-reactive core circle
    drawCircle(
        color = accent.copy(alpha = 0.16f + frame.bassEnergy * 0.25f),
        radius = innerR * (0.45f + frame.bassEnergy * 0.32f),
        center = center
    )
    drawCircle(
        color = accent,
        radius = 4.dp.toPx() + frame.bassEnergy * 6.dp.toPx(),
        center = center
    )

    // Segmented Nothing OS Glyph radial ticks
    for (i in 0 until segCount) {
        val angle = (i.toDouble() / segCount) * 2.0 * PI - PI / 2.0
        val srcIdx = if (i < segCount / 2) {
            (i * frame.spectrum.size) / (segCount / 2)
        } else {
            ((segCount - 1 - i) * frame.spectrum.size) / (segCount / 2)
        }.coerceIn(0, frame.spectrum.lastIndex)

        val mag = frame.spectrum[srcIdx].coerceIn(0f, 1f)
        val len = 6.dp.toPx() + mag * maxLen
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()

        val start = Offset(center.x + cosA * innerR, center.y + sinA * innerR)
        val end = Offset(center.x + cosA * (innerR + len), center.y + sinA * (innerR + len))
        drawLine(
            color = if (mag > 0.65f) accent else BoneInk.copy(alpha = 0.30f + mag * 0.70f),
            start = start,
            end = end,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Butt
        )

        // Outer peak dot
        val peakR = innerR + 10.dp.toPx() + frame.peakHold[srcIdx].coerceIn(mag, 1f) * maxLen
        drawRect(
            color = if (mag > 0.65f) BoneInk else accent.copy(alpha = 0.7f),
            topLeft = Offset(center.x + cosA * peakR - 1.5.dp.toPx(), center.y + sinA * peakR - 1.5.dp.toPx()),
            size = Size(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

private fun DrawScope.drawDotMatrixField(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val cols = 16
    val rows = 20
    val stepX = width / cols
    val stepY = height / rows
    val maxBox = min(stepX, stepY) * 0.72f
    val cx = cols / 2f
    val cy = rows / 2f
    val maxDist = kotlin.math.sqrt(cx * cx + cy * cy).coerceAtLeast(1f)

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val dx = c + 0.5f - cx
            val dy = r + 0.5f - cy
            val normDist = (kotlin.math.sqrt(dx * dx + dy * dy) / maxDist).coerceIn(0f, 1f)
            val specIdx = ((c.toFloat() / cols) * frame.spectrum.size).toInt().coerceIn(0, frame.spectrum.lastIndex)

            val bandEnergy = when {
                normDist < 0.38f -> frame.bassEnergy
                normDist < 0.72f -> frame.midEnergy
                else -> frame.highEnergy
            }
            val energy = (bandEnergy * 0.65f + frame.spectrum[specIdx] * 0.55f).coerceIn(0f, 1f)
            val boxSize = (2.dp.toPx() + energy * maxBox).coerceAtLeast(2.dp.toPx())

            val x = left + c * stepX + (stepX - boxSize) / 2f
            val y = top + r * stepY + (stepY - boxSize) / 2f

            val color = when {
                energy > 0.72f -> accent
                energy > 0.38f -> BoneInk.copy(alpha = 0.45f + energy * 0.55f)
                else -> CarbonLineStrong.copy(alpha = 0.6f)
            }
            drawRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(boxSize, boxSize)
            )
        }
    }
}

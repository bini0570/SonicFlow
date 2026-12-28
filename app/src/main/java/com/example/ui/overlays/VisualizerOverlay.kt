package com.example.ui.overlays

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.BodyFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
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
    val accent = when (background) {
        VisualizerBackground.EMERALD_GLOW -> Color(0xFF28D68D)
        VisualizerBackground.FOREST_DEPTH -> Color(0xFF4DE0A8)
        VisualizerBackground.OBSIDIAN_GLOW -> Color(0xFF1CC080)
        VisualizerBackground.PURE_OLED -> Color(0xFF1CE090)
    }

    DisposableEffect(Unit) {
        onRegisterVisualizer()
        onDispose { onUnregisterVisualizer() }
    }

    DisposableEffect(context, keepScreenOn) {
        val window = context.findActivity()?.window
        if (keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            if (keepScreenOn) window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var hudVisible by remember { mutableStateOf(true) }
    var hudPing by remember { mutableIntStateOf(0) }

    LaunchedEffect(hudVisible, hudPing) {
        if (hudVisible) {
            delay(4000L)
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
        VisualizerBackground.EMERALD_GLOW -> Color(0xFF062116)
        VisualizerBackground.FOREST_DEPTH -> Color(0xFF08261E)
        VisualizerBackground.OBSIDIAN_GLOW -> Color(0xFF0A110F)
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
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawVisBg(background, accent, frame)

            val padH = 22.dp.toPx()
            val padTop = 96.dp.toPx()
            val padBottom = 148.dp.toPx()
            val drawW = (size.width - padH * 2f).coerceAtLeast(1f)
            val drawH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            when (style) {
                VisualizerStyle.SPECTRUM_BARS -> drawEmeraldBars(frame, accent, padH, padTop, drawW, drawH, 36)
                VisualizerStyle.BARS -> drawEmeraldBars(frame, accent, padH, padTop, drawW, drawH, 20)
                VisualizerStyle.MIRRORED_SPECTRUM -> drawMirroredBars(frame, accent, padH, padTop, drawW, drawH)
                VisualizerStyle.WAVEFORM -> drawWavePath(frame, accent, padH, padTop, drawW, drawH)
                VisualizerStyle.CIRCULAR_SPECTRUM -> drawRadialRing(
                    frame, accent, Offset(size.width / 2f, size.height / 2f), min(drawW, drawH) * 0.44f
                )
                VisualizerStyle.PARTICLES -> drawMatrixDots(frame, accent, padH, padTop, drawW, drawH)
            }
        }

        if (showClock && clockText.isNotEmpty()) {
            Text(
                text = clockText,
                style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 54.sp),
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp)
            )
        }

        // Top HUD
        androidx.compose.animation.AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable {
                            hudPing++
                            onCycleBackground()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = background.label,
                        style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                        color = Color.White
                    )
                }
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close visualizer", tint = Color.White)
                }
            }
        }

        // Bottom HUD
        androidx.compose.animation.AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualizerStyle.entries.forEach { st ->
                        val active = st == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) accent else Color.White.copy(alpha = 0.14f))
                                .clickable {
                                    hudPing++
                                    onStyleChange(st)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = st.label,
                                style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                                color = if (active) Color(0xFF052115) else Color.White
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showArtwork && track != null) {
                        ArtworkBox(
                            uriString = track.artworkUriString,
                            contentDescription = track.title,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    if (showSongInfo) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "Ready",
                                style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track?.artist ?: "SonicFlow",
                                style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp),
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    IconButton(onClick = { hudPing++; onPrevious() }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .clickable { hudPing++; onTogglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = Color(0xFF052115),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(onClick = { hudPing++; onNext() }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawVisBg(bg: VisualizerBackground, accent: Color, frame: VisualizerFrame) {
    val boost = (frame.bassEnergy * 0.25f).coerceIn(0f, 0.25f)
    when (bg) {
        VisualizerBackground.PURE_OLED -> Unit
        VisualizerBackground.EMERALD_GLOW -> {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.20f + boost), Color(0xFF051C12)),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * 0.7f
                )
            )
        }
        VisualizerBackground.FOREST_DEPTH -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B3C27), Color(0xFF061A14), Color(0xFF030D0A))
                )
            )
        }
        VisualizerBackground.OBSIDIAN_GLOW -> {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.14f + boost), Color(0xFF0A110F)),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.maxDimension * 0.65f
                )
            )
        }
    }
}

private fun DrawScope.drawEmeraldBars(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    count: Int
) {
    val gap = 5.dp.toPx()
    val barW = ((width - gap * (count - 1)) / count).coerceAtLeast(3f)
    val spec = frame.spectrum
    for (i in 0 until count) {
        val idx = ((i.toFloat() / count) * (spec.size - 1)).toInt().coerceIn(0, spec.lastIndex)
        val e = spec[idx].coerceIn(0.04f, 1f)
        val h = (height * e).coerceAtLeast(6.dp.toPx())
        val x = left + i * (barW + gap)
        val y = top + height - h
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), accent), startY = y, endY = top + height),
            topLeft = Offset(x, y),
            size = Size(barW, h),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
    }
}

private fun DrawScope.drawMirroredBars(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val count = 32
    val gap = 5.dp.toPx()
    val barW = ((width - gap * (count - 1)) / count).coerceAtLeast(3f)
    val cy = top + height / 2f
    val spec = frame.spectrum
    for (i in 0 until count) {
        val idx = ((i.toFloat() / count) * (spec.size - 1)).toInt().coerceIn(0, spec.lastIndex)
        val e = spec[idx].coerceIn(0.05f, 1f)
        val halfH = (height * 0.48f * e).coerceAtLeast(4.dp.toPx())
        val x = left + i * (barW + gap)
        drawRoundRect(
            color = accent.copy(alpha = 0.35f + 0.65f * e),
            topLeft = Offset(x, cy - halfH),
            size = Size(barW, halfH * 2f),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
    }
}

private fun DrawScope.drawWavePath(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val wave = frame.waveform
    val cy = top + height / 2f
    val amp = height * 0.42f
    val path = Path()
    for (i in wave.indices) {
        val x = left + (i.toFloat() / (wave.size - 1).coerceAtLeast(1)) * width
        val y = cy + wave[i].coerceIn(-1f, 1f) * amp
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color = accent.copy(alpha = 0.3f), style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, color = accent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawRadialRing(
    frame: VisualizerFrame,
    accent: Color,
    center: Offset,
    maxRadius: Float
) {
    val inner = maxRadius * 0.56f
    val spec = frame.spectrum
    val bars = 48
    for (i in 0 until bars) {
        val angle = (i.toFloat() / bars) * 2.0 * PI - PI / 2.0
        val e = spec[i % spec.size].coerceIn(0.05f, 1f)
        val rEnd = inner + (maxRadius - inner) * e
        val start = Offset(center.x + cos(angle).toFloat() * inner, center.y + sin(angle).toFloat() * inner)
        val end = Offset(center.x + cos(angle).toFloat() * rEnd, center.y + sin(angle).toFloat() * rEnd)
        drawLine(accent.copy(alpha = 0.45f + 0.55f * e), start, end, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
    }
    drawCircle(color = accent.copy(alpha = 0.22f), radius = inner - 6.dp.toPx(), center = center, style = Stroke(width = 2.dp.toPx()))
}

private fun DrawScope.drawMatrixDots(
    frame: VisualizerFrame,
    accent: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val cols = 16
    val rows = 14
    val cellW = width / cols
    val cellH = height / rows
    val r = min(cellW, cellH) * 0.28f
    val spec = frame.spectrum
    for (c in 0 until cols) {
        val idx = ((c.toFloat() / cols) * (spec.size - 1)).toInt().coerceIn(0, spec.lastIndex)
        val litRows = (spec[idx].coerceIn(0f, 1f) * rows).toInt()
        for (row in 0 until rows) {
            val lit = row < litRows
            val cx = left + c * cellW + cellW / 2f
            val cy = top + height - (row * cellH + cellH / 2f)
            drawCircle(
                color = if (lit) accent.copy(alpha = 0.45f + 0.55f * (row.toFloat() / rows)) else Color.White.copy(alpha = 0.08f),
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }
}

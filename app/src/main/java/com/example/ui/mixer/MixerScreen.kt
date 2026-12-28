package com.example.ui.mixer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.DspTelemetry
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import com.example.model.ReverbMode
import com.example.model.VisualizerFrame
import com.example.model.normalizeEqBands
import com.example.model.speedToSemitones
import com.example.ui.ArtworkBox
import com.example.ui.CleanCard
import com.example.ui.CleanSwitch
import com.example.ui.EmeraldSlider
import com.example.ui.FilterChipPill
import com.example.ui.HeroGradientCard
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun MixerScreen(
    effectsState: AudioEffectsState,
    playbackState: PlaybackUiState,
    visualizerFrame: VisualizerFrame,
    dspTelemetry: DspTelemetry,
    bottomContentPadding: Dp,
    onSetVisualizerActive: (Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onMasterEnabledChange: (Boolean) -> Unit,
    onEqEnabledChange: (Boolean) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onEqPreampChange: (Float) -> Unit,
    onBassEnabledChange: (Boolean) -> Unit,
    onBassIntensityChange: (Float) -> Unit,
    onReverbEnabledChange: (Boolean) -> Unit,
    onReverbModeSelect: (ReverbMode) -> Unit,
    onReverbIntensityChange: (Float) -> Unit,
    onSlowedEnabledChange: (Boolean) -> Unit,
    onSlowedSpeedChange: (Float) -> Unit
) {
    val colors = SonicColors.current
    val masterAlpha = if (effectsState.masterEnabled) 1f else 0.56f

    DisposableEffect(Unit) {
        onSetVisualizerActive(true)
        onDispose {
            onSetVisualizerActive(false)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Main Controls: Master FX ON/OFF + Now Playing Track Bar + Waveform + Embedded Spectrum
        item(key = "fx_main_controls") {
            HeroGradientCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "FX Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        if (dspTelemetry.isClippingGuardActive) {
                            Surface(
                                shape = CircleShape,
                                color = colors.warning.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "LIMITER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.warning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (effectsState.masterEnabled) "Master ON" else "Bypassed",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectsState.masterEnabled) colors.primaryBright else Color.White.copy(alpha = 0.6f)
                        )
                        CleanSwitch(
                            checked = effectsState.masterEnabled,
                            onCheckedChange = onMasterEnabledChange
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Now Playing Track Bar inside FX Studio
                val track = playbackState.currentTrack
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkBox(
                            artworkUri = track?.artworkUri,
                            size = 42.dp,
                            cornerRadius = 11.dp,
                            isPlaying = playbackState.isPlaying,
                            contentDescription = track?.title
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "No Track Playing",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track?.artist ?: "Play a song to monitor live DSP",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (track != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .tactilePress(pressedScale = 0.90f, onClick = onTogglePlayPause),
                                shape = CircleShape,
                                color = colors.primaryBright
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                        tint = Color(0xFF04140E),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Real-Time Waveform
                Text(
                    text = "Real-Time Waveform",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.64f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                FxWaveformView(
                    waveform = visualizerFrame.waveform,
                    accent = colors.primaryBright,
                    isActive = playbackState.isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Embedded Audio Spectrum Analyzer (No fullscreen, stays compact inside FX Studio)
                Text(
                    text = "Audio Spectrum Analyzer",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.64f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                FxSpectrumAnalyzerView(
                    spectrum = visualizerFrame.spectrum,
                    peakHold = visualizerFrame.peakHold,
                    accent = colors.primaryBright,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )
            }
        }

        // 2. Equalizer (8 profiles, 10 bands 32Hz..16kHz, Preamp)
        item(key = "fx_equalizer") {
            val bands = remember(effectsState.eqBandsDb) { normalizeEqBands(effectsState.eqBandsDb) }
            CleanCard(modifier = Modifier.alpha(masterAlpha)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "10-Band Equalizer",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Text(
                            text = effectsState.eqPreset.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryBright
                        )
                    }
                    CleanSwitch(
                        checked = effectsState.eqEnabled,
                        onCheckedChange = onEqEnabledChange
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EqPreset.entries, key = { it.name }) { preset ->
                        FilterChipPill(
                            label = preset.label,
                            selected = effectsState.eqPreset == preset,
                            onClick = { onSelectEqPreset(preset) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TenBandEqualizerBank(
                    bandsDb = bands,
                    enabled = effectsState.masterEnabled && effectsState.eqEnabled,
                    onBandChange = onEqBandChange
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Preamp",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = String.format(Locale.US, "%+.1f dB", effectsState.eqPreampDb),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryBright
                    )
                }
                EmeraldSlider(
                    value = effectsState.eqPreampDb,
                    onValueChange = onEqPreampChange,
                    valueRange = -6f..6f,
                    enabled = effectsState.masterEnabled
                )
            }
        }

        // 3. Bass Boost (1 intensity slider)
        item(key = "fx_bass_boost") {
            CleanCard(modifier = Modifier.alpha(masterAlpha)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Bass Boost",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Text(
                            text = "${(effectsState.bassIntensity * 100).toInt()}% low-end gain",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryBright
                        )
                    }
                    CleanSwitch(
                        checked = effectsState.bassBoostEnabled,
                        onCheckedChange = onBassEnabledChange
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                EmeraldSlider(
                    value = effectsState.bassIntensity,
                    onValueChange = onBassIntensityChange,
                    valueRange = 0f..1f,
                    enabled = effectsState.masterEnabled
                )
            }
        }

        // 4. Reverb (4 styles: Room, Hall, Ambient, Deep Space + 1 intensity slider)
        item(key = "fx_reverb") {
            CleanCard(modifier = Modifier.alpha(masterAlpha)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Reverb",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Text(
                            text = "${effectsState.reverbMode.label} • ${(effectsState.reverbIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryBright
                        )
                    }
                    CleanSwitch(
                        checked = effectsState.reverbEnabled,
                        onCheckedChange = onReverbEnabledChange
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReverbMode.entries.forEach { mode ->
                        val selected = effectsState.reverbMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .tactilePress(onClick = { onReverbModeSelect(mode) }),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.primary else colors.surfaceMuted,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) colors.primaryBright.copy(alpha = 0.5f) else colors.line
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) colors.onPrimary else colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                EmeraldSlider(
                    value = effectsState.reverbIntensity,
                    onValueChange = onReverbIntensityChange,
                    valueRange = 0f..1f,
                    enabled = effectsState.masterEnabled
                )
            }
        }

        // 5. Slowed (1 speed slider 0.50x-1.00x, pitch automatically lowers)
        item(key = "fx_slowed") {
            val spd = effectsState.speed.coerceIn(0.50f, 1.00f)
            val semitones = speedToSemitones(spd)
            CleanCard(modifier = Modifier.alpha(masterAlpha)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Slowed",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        val pitchLabel = if (abs(semitones) < 0.05f) {
                            "Normal pitch"
                        } else {
                            String.format(Locale.US, "%+.1f st linked", semitones)
                        }
                        Text(
                            text = String.format(Locale.US, "%.2fx • %s", spd, pitchLabel),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryBright
                        )
                    }
                    CleanSwitch(
                        checked = effectsState.slowedEnabled,
                        onCheckedChange = onSlowedEnabledChange
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                EmeraldSlider(
                    value = spd,
                    onValueChange = onSlowedSpeedChange,
                    valueRange = 0.50f..1.00f,
                    enabled = effectsState.masterEnabled
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "0.50x",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                    Text(
                        text = "0.75x",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                    Text(
                        text = "1.00x",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun FxWaveformView(
    waveform: FloatArray,
    accent: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        val midY = size.height / 2f
        drawLine(
            color = Color.White.copy(alpha = 0.12f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )
        if (waveform.isEmpty()) return@Canvas
        val stepX = size.width / (waveform.size - 1).coerceAtLeast(1)
        val path = Path()
        for (i in waveform.indices) {
            val sample = waveform[i].coerceIn(-1f, 1f)
            val x = i * stepX
            val y = midY - sample * (size.height * 0.44f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = if (isActive) accent else accent.copy(alpha = 0.45f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun FxSpectrumAnalyzerView(
    spectrum: FloatArray,
    peakHold: FloatArray,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        val count = spectrum.size.coerceAtMost(32)
        if (count <= 0) return@Canvas
        val slot = size.width / count
        val barWidth = (slot * 0.64f).coerceAtLeast(2f)
        val xOffset = (slot - barWidth) / 2f
        val brush = Brush.verticalGradient(
            colors = listOf(accent, accent.copy(alpha = 0.35f))
        )
        for (i in 0 until count) {
            val amp = spectrum[i].coerceIn(0f, 1f)
            val barH = (size.height * amp).coerceAtLeast(2.dp.toPx())
            val x = i * slot + xOffset
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, size.height - barH),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
            if (i < peakHold.size) {
                val peak = peakHold[i].coerceIn(0f, 1f)
                val peakY = (size.height - size.height * peak).coerceIn(0f, size.height - 2.dp.toPx())
                drawRect(
                    color = Color.White.copy(alpha = 0.78f),
                    topLeft = Offset(x, peakY),
                    size = Size(barWidth, 1.5.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun TenBandEqualizerBank(
    bandsDb: List<Float>,
    enabled: Boolean,
    onBandChange: (Int, Float) -> Unit
) {
    val colors = SonicColors.current
    Column {
        // Response curve preview bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceMuted)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            val midY = size.height / 2f
            drawLine(
                color = colors.lineStrong,
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )
            if (bandsDb.size >= 2) {
                val path = Path()
                val step = size.width / (bandsDb.size - 1)
                bandsDb.forEachIndexed { idx, db ->
                    val x = idx * step
                    val y = midY - (db.coerceIn(-12f, 12f) / 12f) * (size.height * 0.44f)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = if (enabled) colors.primaryBright else colors.inkMuted,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            bandsDb.forEachIndexed { index, db ->
                VerticalEqFader(
                    label = EQ_BAND_LABELS.getOrElse(index) { "" },
                    gainDb = db,
                    enabled = true,
                    activeTint = if (enabled) colors.primaryBright else colors.inkSecondary,
                    onGainChange = { newDb -> onBandChange(index, newDb) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun VerticalEqFader(
    label: String,
    gainDb: Float,
    enabled: Boolean,
    activeTint: Color,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    val normalized = ((gainDb.coerceIn(-12f, 12f) + 12f) / 24f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (abs(gainDb) < 0.05f) "0" else String.format(Locale.US, "%+.0f", gainDb),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (abs(gainDb) >= 0.5f) activeTint else colors.inkMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    trackHeightPx = size.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(enabled) {
                    detectTapGestures { offset ->
                        val frac = 1f - (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        onGainChange((-12f + frac * 24f).coerceIn(-12f, 12f))
                    }
                }
                .pointerInput(enabled) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = 1f - (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                        onGainChange((-12f + frac * 24f).coerceIn(-12f, 12f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val trackW = 4.dp.toPx()
                drawRoundRect(
                    color = colors.surfaceMuted,
                    topLeft = Offset(cx - trackW / 2f, 4.dp.toPx()),
                    size = Size(trackW, (size.height - 8.dp.toPx()).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )
                val usableH = (size.height - 16.dp.toPx()).coerceAtLeast(1f)
                val topPad = 8.dp.toPx()
                val midY = topPad + usableH * 0.5f
                val thumbY = topPad + usableH * (1f - normalized)

                val fillTop = minOf(midY, thumbY)
                val fillBottom = maxOf(midY, thumbY)
                drawRoundRect(
                    color = activeTint.copy(alpha = 0.72f),
                    topLeft = Offset(cx - trackW / 2f, fillTop),
                    size = Size(trackW, (fillBottom - fillTop).coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                drawCircle(
                    color = colors.surface,
                    radius = 7.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
                drawCircle(
                    color = activeTint,
                    radius = 5.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.inkMuted,
            maxLines = 1
        )
    }
}

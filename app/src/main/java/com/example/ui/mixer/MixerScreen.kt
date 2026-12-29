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
import androidx.compose.material3.HorizontalDivider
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
import com.example.model.MAX_PLAYBACK_SPEED
import com.example.model.MIN_PLAYBACK_SPEED
import com.example.model.ReverbMode
import com.example.model.VisualizerFrame
import com.example.model.normalizeEqBands
import com.example.model.speedToSemitones
import com.example.ui.ArtworkBox
import com.example.ui.CleanCard
import com.example.ui.CleanSwitch
import com.example.ui.FilterChipPill
import com.example.ui.VelvetSlider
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
    val masterAlpha = if (effectsState.masterEnabled) 1f else 0.52f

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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Console Header + Master FX Switch
        item(key = "fx_header") {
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
                        color = colors.ink
                    )
                    if (dspTelemetry.isClippingGuardActive) {
                        Surface(
                            shape = CircleShape,
                            color = colors.warning.copy(alpha = 0.16f),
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
                        color = if (effectsState.masterEnabled) colors.primaryBright else colors.inkMuted
                    )
                    CleanSwitch(
                        checked = effectsState.masterEnabled,
                        onCheckedChange = onMasterEnabledChange
                    )
                }
            }
        }

        // Recessed Instrument Monitor Bay: Now Playing Bar + Waveform + Compact Spectrum
        item(key = "fx_monitor_bay") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.consoleBg,
                border = BorderStroke(1.dp, colors.lineStrong)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val track = playbackState.currentTrack
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkBox(
                            artworkUri = track?.artworkUri,
                            size = 40.dp,
                            cornerRadius = 9.dp,
                            isPlaying = playbackState.isPlaying,
                            contentDescription = track?.title
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "No Track Playing",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track?.artist ?: "Start playback to monitor DSP",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (track != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .tactilePress(pressedScale = 0.90f, onClick = onTogglePlayPause),
                                shape = CircleShape,
                                color = colors.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.line)

                    FxWaveformView(
                        waveform = visualizerFrame.waveform,
                        accent = colors.primaryBright,
                        gridColor = colors.line,
                        isActive = playbackState.isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )

                    FxSpectrumAnalyzerView(
                        spectrum = visualizerFrame.spectrum,
                        peakHold = visualizerFrame.peakHold,
                        accent = colors.primaryBright,
                        gridColor = colors.line,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    )
                }
            }
        }

        // 10-Band Equalizer Console
        item(key = "fx_equalizer") {
            val bands = remember(effectsState.eqBandsDb) { normalizeEqBands(effectsState.eqBandsDb) }
            CleanCard(
                modifier = Modifier.alpha(masterAlpha),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Equalizer",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Surface(
                            shape = CircleShape,
                            color = colors.primarySoft
                        ) {
                            Text(
                                text = effectsState.eqPreset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    CleanSwitch(
                        checked = effectsState.eqEnabled,
                        onCheckedChange = onEqEnabledChange
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(EqPreset.entries, key = { it.name }) { preset ->
                        FilterChipPill(
                            label = preset.label,
                            selected = effectsState.eqPreset == preset,
                            onClick = { onSelectEqPreset(preset) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TenBandEqualizerBank(
                    bandsDb = bands,
                    enabled = effectsState.masterEnabled && effectsState.eqEnabled,
                    onBandChange = onEqBandChange
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.line)
                Spacer(modifier = Modifier.height(10.dp))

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
                VelvetSlider(
                    value = effectsState.eqPreampDb,
                    onValueChange = onEqPreampChange,
                    valueRange = -6f..6f,
                    detentValue = 0f,
                    enabled = effectsState.masterEnabled
                )
            }
        }

        // Unified Studio Modules Rack: Bass Boost | Reverb | Slowed (0.2x - 2.0x)
        item(key = "fx_dsp_rack") {
            val activeSpeed = effectsState.effectiveSpeed
            val semitones = speedToSemitones(activeSpeed)
            CleanCard(
                modifier = Modifier.alpha(masterAlpha),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                // Bass Boost Module
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Bass Boost",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Text(
                            text = "${(effectsState.bassIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectsState.bassBoostEnabled) colors.primaryBright else colors.inkMuted
                        )
                    }
                    CleanSwitch(
                        checked = effectsState.bassBoostEnabled,
                        onCheckedChange = onBassEnabledChange
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                VelvetSlider(
                    value = effectsState.bassIntensity,
                    onValueChange = onBassIntensityChange,
                    valueRange = 0f..1f,
                    enabled = effectsState.masterEnabled
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.line)
                Spacer(modifier = Modifier.height(12.dp))

                // Reverb Module
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Reverb",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Text(
                            text = "${effectsState.reverbMode.label} • ${(effectsState.reverbIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectsState.reverbEnabled) colors.primaryBright else colors.inkMuted
                        )
                    }
                    CleanSwitch(
                        checked = effectsState.reverbEnabled,
                        onCheckedChange = onReverbEnabledChange
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReverbMode.entries.forEach { mode ->
                        val selected = effectsState.reverbMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .tactilePress(onClick = { onReverbModeSelect(mode) }),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) colors.primary else colors.surfaceMuted,
                            border = if (selected) null else BorderStroke(1.dp, colors.line)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 3.dp),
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
                Spacer(modifier = Modifier.height(6.dp))
                VelvetSlider(
                    value = effectsState.reverbIntensity,
                    onValueChange = onReverbIntensityChange,
                    valueRange = 0f..1f,
                    enabled = effectsState.masterEnabled
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colors.line)
                Spacer(modifier = Modifier.height(12.dp))

                // Slowed Module (0.2x - 2.0x with automatic pitch lock)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Slowed",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        val pitchInfo = if (abs(semitones) < 0.05f) {
                            "1.00x"
                        } else {
                            String.format(Locale.US, "%.2fx • %+.1f st", activeSpeed, semitones)
                        }
                        Text(
                            text = pitchInfo,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectsState.slowedEnabled) colors.primaryBright else colors.inkMuted
                        )
                    }
                    CleanSwitch(
                        checked = effectsState.slowedEnabled,
                        onCheckedChange = onSlowedEnabledChange
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                VelvetSlider(
                    value = activeSpeed,
                    onValueChange = onSlowedSpeedChange,
                    valueRange = MIN_PLAYBACK_SPEED..MAX_PLAYBACK_SPEED,
                    detentValue = 1.00f,
                    enabled = effectsState.masterEnabled
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0.2x", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                    Text("1.0x", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                    Text("2.0x", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                }
            }
        }
    }
}

@Composable
private fun FxWaveformView(
    waveform: FloatArray,
    accent: Color,
    gridColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        val midY = size.height / 2f
        drawLine(
            color = gridColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )
        if (!isActive || waveform.isEmpty()) return@Canvas
        val stepX = size.width / (waveform.size - 1).coerceAtLeast(1)
        val path = Path()
        for (i in waveform.indices) {
            val sample = waveform[i].coerceIn(-1f, 1f)
            val x = i * stepX
            val y = midY - sample * (size.height * 0.45f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = accent,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun FxSpectrumAnalyzerView(
    spectrum: FloatArray,
    peakHold: FloatArray,
    accent: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        // Horizontal reference gridline
        drawLine(
            color = gridColor,
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 0.75.dp.toPx()
        )
        val count = spectrum.size.coerceAtMost(32)
        if (count <= 0) return@Canvas
        val slot = size.width / count
        val barWidth = (slot * 0.62f).coerceAtLeast(2f)
        val xOffset = (slot - barWidth) / 2f
        val brush = Brush.verticalGradient(
            colors = listOf(accent, accent.copy(alpha = 0.30f))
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
            if (i < peakHold.size && peakHold[i] > 0.01f) {
                val peak = peakHold[i].coerceIn(0f, 1f)
                val peakY = (size.height - size.height * peak).coerceIn(0f, size.height - 2.dp.toPx())
                drawRect(
                    color = accent.copy(alpha = 0.85f),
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
        // Recessed spline response preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.consoleBg)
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
                val strokePath = Path()
                val fillPath = Path()
                val step = size.width / (bandsDb.size - 1)
                bandsDb.forEachIndexed { idx, db ->
                    val x = idx * step
                    val y = midY - (db.coerceIn(-12f, 12f) / 12f) * (size.height * 0.44f)
                    if (idx == 0) {
                        strokePath.moveTo(x, y)
                        fillPath.moveTo(x, midY)
                        fillPath.lineTo(x, y)
                    } else {
                        strokePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == bandsDb.lastIndex) {
                        fillPath.lineTo(x, midY)
                        fillPath.close()
                    }
                }
                val tint = if (enabled) colors.primaryBright else colors.inkMuted
                drawPath(
                    path = fillPath,
                    color = tint.copy(alpha = 0.16f)
                )
                drawPath(
                    path = strokePath,
                    color = tint,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            bandsDb.forEachIndexed { index, db ->
                VerticalEqFader(
                    label = EQ_BAND_LABELS.getOrElse(index) { "" },
                    gainDb = db,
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
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = 1f - (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        onGainChange((-12f + frac * 24f).coerceIn(-12f, 12f))
                    }
                }
                .pointerInput(Unit) {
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
                val trackW = 3.5.dp.toPx()
                val usableH = (size.height - 16.dp.toPx()).coerceAtLeast(1f)
                val topPad = 8.dp.toPx()
                val midY = topPad + usableH * 0.5f
                val thumbY = topPad + usableH * (1f - normalized)

                drawRoundRect(
                    color = colors.surfaceElevated,
                    topLeft = Offset(cx - trackW / 2f, topPad),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Zero dB center tick
                drawLine(
                    color = colors.inkMuted.copy(alpha = 0.45f),
                    start = Offset(cx - 5.dp.toPx(), midY),
                    end = Offset(cx + 5.dp.toPx(), midY),
                    strokeWidth = 1.dp.toPx()
                )

                val fillTop = minOf(midY, thumbY)
                val fillBottom = maxOf(midY, thumbY)
                drawRoundRect(
                    color = activeTint.copy(alpha = 0.80f),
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

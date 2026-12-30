package com.example.ui.mixer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.DspTelemetry
import com.example.model.EqPreset
import com.example.model.MAX_PLAYBACK_SPEED
import com.example.model.MIN_PLAYBACK_SPEED
import com.example.model.RepeatModeOption
import com.example.model.ReverbMode
import com.example.model.VisualizerFrame
import com.example.model.formatDuration
import com.example.model.normalizeEqBands
import com.example.model.speedToSemitones
import com.example.ui.ArtworkBox
import com.example.ui.CleanCard
import com.example.ui.FilterChipPill
import com.example.ui.ForestHeroCard
import com.example.ui.HardwareRotaryKnob
import com.example.ui.HardwareSlideSwitch
import com.example.ui.HardwareVerticalFader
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
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onMasterEnabledChange: (Boolean) -> Unit,
    onEqEnabledChange: (Boolean) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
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
            .background(Color.Transparent),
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
                HardwareSlideSwitch(
                    checked = effectsState.masterEnabled,
                    onCheckedChange = onMasterEnabledChange
                )
            }
        }

        // Unified Top Now Playing Console + Live Swing Wave & Spectrum
        item(key = "fx_monitor_bay") {
            val track = playbackState.currentTrack
            val hasTrack = track != null
            val durationMs = playbackState.durationMs.coerceAtLeast(1L)
            var isScrubbing by remember { mutableStateOf(false) }
            var scrubMs by remember { mutableFloatStateOf(0f) }
            val displayPosMs = if (isScrubbing) {
                scrubMs.toLong()
            } else {
                playbackState.positionMs.coerceIn(0L, durationMs)
            }

            ForestHeroCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                // Row 1: Artwork + Track Info + Shuffle / Repeat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkBox(
                        artworkUri = track?.artworkUri,
                        size = 44.dp,
                        cornerRadius = 11.dp,
                        isPlaying = playbackState.isPlaying,
                        contentDescription = track?.title
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track?.title ?: "No Track",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.heroInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (track != null) {
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.heroInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) colors.accent else colors.heroInkSecondary.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (playbackState.repeatMode != RepeatModeOption.OFF) {
                                colors.accent
                            } else {
                                colors.heroInkSecondary.copy(alpha = 0.72f)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Row 2: Inline Seek Slide Bar with flanking timestamps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatDuration(if (hasTrack) displayPosMs else 0L),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (hasTrack) colors.heroInk else colors.heroInkSecondary
                    )
                    VelvetSlider(
                        value = if (hasTrack) displayPosMs.toFloat() else 0f,
                        onValueChange = { value ->
                            isScrubbing = true
                            scrubMs = value
                        },
                        onValueChangeFinished = {
                            onSeekTo(scrubMs.toLong())
                            isScrubbing = false
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        enabled = hasTrack && playbackState.durationMs > 0L,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatDuration(if (hasTrack) playbackState.durationMs else 0L),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.heroInkSecondary
                    )
                }

                // Row 3: Compact Transport Controls (Prev | Play/Pause | Next | Stop)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .tactilePress(enabled = hasTrack, pressedScale = 0.90f, onClick = onPrevious),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = if (hasTrack) 0.12f else 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = if (hasTrack) 0.18f else 0.06f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = colors.heroInk.copy(alpha = if (hasTrack) 1f else 0.38f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .tactilePress(enabled = hasTrack, pressedScale = 0.88f, onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (hasTrack) Color.White.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.12f)
                            ),
                            shadowElevation = if (hasTrack) 6.dp else 0.dp
                        ) {
                            Box(
                                modifier = Modifier.background(
                                    if (hasTrack) {
                                        com.example.ui.theme.cyanPillBrush()
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.08f))
                                        )
                                    }
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) {
                                        Icons.Rounded.Pause
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                    tint = if (hasTrack) Color.White else colors.heroInk.copy(alpha = 0.42f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .tactilePress(enabled = hasTrack, pressedScale = 0.90f, onClick = onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = if (hasTrack) 0.12f else 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = if (hasTrack) 0.18f else 0.06f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Next",
                                    tint = colors.heroInk.copy(alpha = if (hasTrack) 1f else 0.38f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .tactilePress(enabled = hasTrack, pressedScale = 0.90f, onClick = onStop),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = if (hasTrack) 0.12f else 0.05f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = if (hasTrack) 0.18f else 0.06f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop",
                                    tint = colors.heroInk.copy(alpha = if (hasTrack) 1f else 0.38f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Segmented Instrument Visualizer: 2 kick | 2 snare | 1 hat | 3 vocal | 1 smooth bass guitar | 5 other
                FxInstrumentBarsView(
                    bars = visualizerFrame.instrumentBars,
                    accent = colors.accent,
                    primary = colors.primaryBright,
                    cream = colors.heroInk,
                    gridColor = Color.White.copy(alpha = 0.10f),
                    isActive = playbackState.isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                )
            }
        }

        // 5-Band Equalizer Console (adjustments collapsed by default)
        item(key = "fx_equalizer") {
            val bands = remember(effectsState.eqBandsDb) { normalizeEqBands(effectsState.eqBandsDb) }
            var eqExpanded by rememberSaveable { mutableStateOf(false) }
            val chevronRotation by animateFloatAsState(
                targetValue = if (eqExpanded) 180f else 0f,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "eqChevronRotation"
            )
            CleanCard(
                modifier = Modifier.alpha(masterAlpha),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .tactilePress(pressedScale = 0.98f, onClick = { eqExpanded = !eqExpanded }),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HardwareSlideSwitch(
                            checked = effectsState.eqEnabled,
                            onCheckedChange = onEqEnabledChange
                        )
                        IconButton(
                            onClick = { eqExpanded = !eqExpanded },
                            modifier = Modifier.testTag("eq_expand_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (eqExpanded) "Collapse Equalizer" else "Expand Equalizer",
                                tint = colors.inkSecondary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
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

                AnimatedVisibility(
                    visible = eqExpanded,
                    enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(14.dp))

                        FiveBandEqualizerBank(
                            bandsDb = bands,
                            enabled = effectsState.masterEnabled && effectsState.eqEnabled,
                            onBandChange = onEqBandChange
                        )
                    }
                }
            }
        }

        // Unified Studio Modules Rack: Bass Boost | Reverb | Slowed (0.2x - 2.0x)
        item(key = "fx_dsp_rack") {
            val activeSpeed = effectsState.effectiveSpeed
            val semitones = speedToSemitones(activeSpeed)
            CleanCard(
                modifier = Modifier.alpha(masterAlpha),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                // Bass Boost Module
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HardwareRotaryKnob(
                        value = effectsState.bassIntensity,
                        onValueChange = onBassIntensityChange,
                        valueRange = 0f..1f,
                        activeTint = colors.neonCyan,
                        secondaryTint = colors.neonMagenta,
                        size = 74.dp,
                        enabled = effectsState.masterEnabled,
                        isActive = effectsState.bassBoostEnabled && effectsState.bassIntensity > 0.01f,
                        contentDescription = "Bass Boost level"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Bass Boost",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(effectsState.bassIntensity * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (effectsState.bassBoostEnabled) colors.accent else colors.inkMuted,
                                    maxLines = 1
                                )
                            }
                            HardwareSlideSwitch(
                                checked = effectsState.bassBoostEnabled,
                                onCheckedChange = onBassEnabledChange
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.line)
                Spacer(modifier = Modifier.height(12.dp))

                // Reverb Module
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HardwareRotaryKnob(
                        value = effectsState.reverbIntensity,
                        onValueChange = onReverbIntensityChange,
                        valueRange = 0f..1f,
                        activeTint = colors.primaryBright,
                        secondaryTint = colors.primary,
                        size = 74.dp,
                        enabled = effectsState.masterEnabled,
                        isActive = effectsState.reverbEnabled && effectsState.reverbIntensity > 0.01f,
                        contentDescription = "Reverb level"
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Reverb",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${effectsState.reverbMode.label} • ${(effectsState.reverbIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (effectsState.reverbEnabled) colors.primaryBright else colors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HardwareSlideSwitch(
                            checked = effectsState.reverbEnabled,
                            onCheckedChange = onReverbEnabledChange
                        )
                    }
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

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.line)
                Spacer(modifier = Modifier.height(12.dp))

                // Slowed Module (0.2x - 2.0x with automatic pitch lock)
                val pitchInfo = if (abs(semitones) < 0.05f) {
                    "1.00x"
                } else {
                    String.format(Locale.US, "%.2fx • %+.1f st", activeSpeed, semitones)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HardwareRotaryKnob(
                        value = activeSpeed,
                        onValueChange = onSlowedSpeedChange,
                        valueRange = MIN_PLAYBACK_SPEED..MAX_PLAYBACK_SPEED,
                        activeTint = colors.primaryBright,
                        secondaryTint = colors.accent,
                        detentValue = 1.00f,
                        size = 74.dp,
                        enabled = effectsState.masterEnabled,
                        isActive = effectsState.slowedEnabled && abs(activeSpeed - 1.00f) >= 0.015f,
                        contentDescription = "Slowed speed and pitch"
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Slowed",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pitchInfo,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (effectsState.slowedEnabled) colors.primaryBright else colors.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HardwareSlideSwitch(
                            checked = effectsState.slowedEnabled,
                            onCheckedChange = onSlowedEnabledChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FxInstrumentBarsView(
    bars: FloatArray,
    accent: Color,
    primary: Color,
    cream: Color,
    gridColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val neonMagenta = SonicColors.current.neonMagenta
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.24f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        val count = 14
        val innerGap = 3.5.dp.toPx()
        val groupGap = 8.dp.toPx()
        // Extra group gaps after indices: 1 (kick|snare), 3 (snare|hat), 4 (hat|vocal), 7 (vocal|bass guitar), 8 (bass guitar|other)
        val groupBreakCount = 5
        // Smooth bass guitar stick [8] is slightly wider for clear visual identity
        val bassWeight = 1.45f
        val kickWeight = 1.2f
        val totalWeight = kickWeight * 2f + 1f * 2f + 0.9f + 1f * 3f + bassWeight + 0.85f * 5f
        val availWidth = (size.width - innerGap * (count - 1 - groupBreakCount) - groupGap * groupBreakCount)
            .coerceAtLeast(count.toFloat())
        val unitWidth = availWidth / totalWeight

        val baselineY = size.height
        val minBarH = 3.dp.toPx()
        val usableH = (size.height - minBarH).coerceAtLeast(1f)

        // Subtle baseline
        drawLine(
            color = gridColor,
            start = Offset(0f, baselineY - 1.dp.toPx()),
            end = Offset(size.width, baselineY - 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )

        var x = 0f
        for (i in 0 until count) {
            val weight = when (i) {
                0, 1 -> kickWeight
                4 -> 0.9f
                8 -> bassWeight
                in 9..13 -> 0.85f
                else -> 1f
            }
            val barW = unitWidth * weight
            val rawLevel = if (isActive && i < bars.size) bars[i].coerceIn(0f, 1f) else 0f
            val barH = minBarH + rawLevel * usableH
            val topY = baselineY - barH

            when (i) {
                // First 2 square sticks: Bass Kick
                0, 1 -> {
                    val kickBrush = Brush.verticalGradient(
                        colors = listOf(accent, neonMagenta),
                        startY = topY,
                        endY = baselineY
                    )
                    drawRect(
                        brush = kickBrush,
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH)
                    )
                    // Sharp top cap highlight when hitting
                    if (rawLevel > 0.25f) {
                        drawRect(
                            color = cream.copy(alpha = 0.72f),
                            topLeft = Offset(x, topY),
                            size = Size(barW, 2.dp.toPx().coerceAtMost(barH))
                        )
                    }
                }
                // Next 2 crisp sticks: Snare
                2, 3 -> {
                    val corner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    drawRoundRect(
                        color = cream.copy(alpha = 0.88f),
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = corner
                    )
                }
                // Next 1 stick: Open Hats & Hits
                4 -> {
                    val corner = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    drawRoundRect(
                        color = accent.copy(alpha = 0.95f),
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = corner
                    )
                    if (rawLevel > 0.08f) {
                        drawCircle(
                            color = cream,
                            radius = (barW * 0.42f).coerceAtMost(2.5.dp.toPx()),
                            center = Offset(x + barW * 0.5f, (topY - 2.dp.toPx()).coerceAtLeast(2.dp.toPx()))
                        )
                    }
                }
                // Next 3 sticks: Vocals
                5, 6, 7 -> {
                    val corner = CornerRadius(barW * 0.36f, barW * 0.36f)
                    val vocalBrush = Brush.verticalGradient(
                        colors = listOf(cream, accent.copy(alpha = 0.78f)),
                        startY = topY,
                        endY = baselineY
                    )
                    drawRoundRect(
                        brush = vocalBrush,
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = corner
                    )
                }
                // Next 1 smooth rounded stick: Bass Guitar
                8 -> {
                    val pillRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                    val bassBrush = Brush.verticalGradient(
                        colors = listOf(primary, primary.copy(alpha = 0.48f)),
                        startY = topY,
                        endY = baselineY
                    )
                    drawRoundRect(
                        brush = bassBrush,
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = pillRadius
                    )
                }
                // Remaining sticks on the right: Other instruments & backing voices
                else -> {
                    val fade = 0.78f - (i - 9) * 0.09f
                    val corner = CornerRadius(barW * 0.45f, barW * 0.45f)
                    drawRoundRect(
                        color = primary.copy(alpha = fade.coerceAtLeast(0.38f)),
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = corner
                    )
                }
            }

            val gapAfter = when (i) {
                1, 3, 4, 7, 8 -> groupGap
                else -> innerGap
            }
            if (i == 1 || i == 3 || i == 4 || i == 7 || i == 8) {
                val sepX = x + barW + gapAfter * 0.5f
                drawCircle(
                    color = gridColor.copy(alpha = 0.22f),
                    radius = 1.dp.toPx(),
                    center = Offset(sepX, baselineY - 1.5.dp.toPx())
                )
            }
            x += barW + gapAfter
        }
    }
}

private val FiveBandEqGroups = listOf(
    "60" to (0 to 1),
    "230" to (2 to 3),
    "750" to (4 to 5),
    "3k" to (6 to 7),
    "12k" to (8 to 9)
)

@Composable
private fun FiveBandEqualizerBank(
    bandsDb: List<Float>,
    enabled: Boolean,
    onBandChange: (Int, Float) -> Unit
) {
    val colors = SonicColors.current
    val groupedDb = remember(bandsDb) {
        FiveBandEqGroups.map { (_, pair) ->
            val a = bandsDb.getOrElse(pair.first) { 0f }
            val b = bandsDb.getOrElse(pair.second) { 0f }
            ((a + b) * 0.5f).coerceIn(-12f, 12f)
        }
    }

    Column {
        // Compact spline response preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.consoleBg)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            val midY = size.height / 2f
            drawLine(
                color = colors.lineStrong,
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )
            if (groupedDb.size >= 2) {
                val strokePath = Path()
                val fillPath = Path()
                val step = size.width / (groupedDb.size - 1)
                groupedDb.forEachIndexed { idx, db ->
                    val x = idx * step
                    val y = midY - (db / 12f) * (size.height * 0.42f)
                    if (idx == 0) {
                        strokePath.moveTo(x, y)
                        fillPath.moveTo(x, midY)
                        fillPath.lineTo(x, y)
                    } else {
                        strokePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == groupedDb.lastIndex) {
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

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val bandTints = listOf(
                colors.neonCyan,
                colors.neonCyan,
                Color(0xFF7B6CFF),
                colors.neonMagenta,
                colors.neonMagenta
            )
            FiveBandEqGroups.forEachIndexed { groupIdx, (label, pair) ->
                val gainDb = groupedDb[groupIdx]
                val bandTint = if (enabled) bandTints[groupIdx] else colors.inkMuted
                HardwareVerticalFader(
                    label = label.uppercase(Locale.US),
                    valueText = if (abs(gainDb) < 0.05f) "0 dB" else String.format(Locale.US, "%+.0f dB", gainDb),
                    value = gainDb,
                    valueRange = -12f..12f,
                    activeTint = bandTint,
                    enabled = enabled,
                    isActive = abs(gainDb) >= 0.5f,
                    highlightCenterTick = true,
                    onValueChange = { newDb ->
                        onBandChange(pair.first, newDb)
                        onBandChange(pair.second, newDb)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}



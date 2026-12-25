package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AudioLatencyMode
import com.example.model.DetectedKeyInfo
import com.example.model.HarmonyMode
import com.example.model.HarmonyVoicingPreset
import com.example.model.LiveAudioFxState
import com.example.model.LiveFxTelemetry
import com.example.model.ProcessingQuality
import com.example.model.VocalSeparationQuality
import com.example.ui.components.VelvetPremiumSlider
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.components.VelvetSwitch
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private enum class LiveFxTab(val label: String) {
    HARMONY("Harmony"),
    ADVANCED("Advanced")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveAudioFxScreen(
    playbackState: PlaybackUiState,
    liveFxState: LiveAudioFxState,
    detectedKeyInfo: DetectedKeyInfo,
    telemetry: LiveFxTelemetry,
    onRegisterTelemetry: () -> Unit,
    onUnregisterTelemetry: () -> Unit,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onHarmonyEnabledChange: (Boolean) -> Unit,
    onHarmonyModeChange: (HarmonyMode) -> Unit,
    onApplyVoicingPreset: (HarmonyVoicingPreset) -> Unit = {},
    onHarmonyIntensityChange: (Float) -> Unit,
    onHarmonyVolumeChange: (Float) -> Unit,
    onInstHarmonyIntensityChange: (Float) -> Unit,
    onInstHarmonyVolumeChange: (Float) -> Unit,
    onVocalSepQualityChange: (VocalSeparationQuality) -> Unit,
    onProcessingQualityChange: (ProcessingQuality) -> Unit,
    onLatencyModeChange: (AudioLatencyMode) -> Unit,
    onOutputVolumeChange: (Float) -> Unit,
    onResetAll: () -> Unit
) {
    BackHandler { onClose() }

    DisposableEffect(Unit) {
        onRegisterTelemetry()
        onDispose { onUnregisterTelemetry() }
    }

    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    var activeTab by rememberSaveable { mutableStateOf(LiveFxTab.HARMONY) }

    val ambientAccent by animateColorAsState(
        targetValue = primary,
        animationSpec = tween(320),
        label = "live_fx_ambient"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientAccent.copy(alpha = 0.16f + telemetry.inputLevel * 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.12f)
                )
            }
            .safeDrawingPadding()
            .testTag("live_audio_fx_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // Top Bar: Back · LIVE AUDIO FX · Active Key Badge · Play/Pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(BgCard)
                            .testTag("live_fx_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }

                    Column {
                        Text(
                            text = "LIVE AUDIO FX",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val trackTitle = playbackState.currentTrack?.title ?: "Offline DSP"
                        Text(
                            text = trackTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val keyLabel = if (detectedKeyInfo.isDetected) {
                        "${detectedKeyInfo.key.label} ${detectedKeyInfo.scale.label}"
                    } else {
                        "AUTO KEY"
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgCard,
                        border = BorderStroke(
                            1.dp,
                            if (liveFxState.harmonyEnabled) primary.copy(alpha = 0.55f) else SubtleBorder
                        ),
                        modifier = Modifier.testTag("live_fx_detected_key_pill")
                    ) {
                        Text(
                            text = keyLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (liveFxState.harmonyEnabled) primary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }

                    if (playbackState.currentTrack != null) {
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.16f))
                                .testTag("live_fx_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = primary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Real-Time DSP Signal Meter Strip
            LiveAudioMeterStrip(
                telemetry = telemetry,
                harmonyActive = liveFxState.harmonyEnabled,
                primary = primary
            )

            Spacer(Modifier.height(12.dp))

            // 2 Segmented Navigation Tabs: HARMONY · ADVANCED
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BgSecondary,
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LiveFxTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val tabAccent = primary
                        val isEngineOn = tab == LiveFxTab.HARMONY && liveFxState.harmonyEnabled
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeTab = tab
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) tabAccent.copy(alpha = 0.18f) else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, tabAccent.copy(alpha = 0.5f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("live_fx_tab_${tab.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                val icon = when (tab) {
                                    LiveFxTab.HARMONY -> Icons.Rounded.GraphicEq
                                    LiveFxTab.ADVANCED -> Icons.Rounded.Tune
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) tabAccent else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                                if (isEngineOn) {
                                    Spacer(Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(tabAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Tab Content
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(180, easing = FastOutSlowInEasing))
                        .togetherWith(fadeOut(tween(140)))
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "live_fx_tab_content"
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (tab) {
                        LiveFxTab.HARMONY -> HarmonyTabPanel(
                            state = liveFxState,
                            detectedKeyInfo = detectedKeyInfo,
                            primary = primary,
                            secondary = secondary,
                            onEnabledChange = onHarmonyEnabledChange,
                            onModeChange = onHarmonyModeChange,
                            onApplyVoicingPreset = onApplyVoicingPreset,
                            onIntensityChange = onHarmonyIntensityChange,
                            onVolumeChange = onHarmonyVolumeChange,
                            onInstIntensityChange = onInstHarmonyIntensityChange,
                            onInstVolumeChange = onInstHarmonyVolumeChange
                        )

                        LiveFxTab.ADVANCED -> AdvancedTabPanel(
                            state = liveFxState,
                            primary = primary,
                            secondary = secondary,
                            onVocalSepChange = onVocalSepQualityChange,
                            onProcQualityChange = onProcessingQualityChange,
                            onLatencyChange = onLatencyModeChange,
                            onOutputVolumeChange = onOutputVolumeChange,
                            onResetAll = onResetAll
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveAudioMeterStrip(
    telemetry: LiveFxTelemetry,
    harmonyActive: Boolean,
    primary: Color
) {
    val inLvl by animateFloatAsState(telemetry.inputLevel.coerceIn(0f, 1f), tween(80), label = "m_in")
    val vocLvl by animateFloatAsState(telemetry.vocalLevel.coerceIn(0f, 1f), tween(80), label = "m_voc")
    val harmLvl by animateFloatAsState(telemetry.harmonyLevel.coerceIn(0f, 1f), tween(80), label = "m_harm")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BgCard.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_fx_meter_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MeterBarItem("IN", inLvl, TextPrimary, Modifier.weight(1f))
            MeterBarItem("VOC", vocLvl, primary.copy(alpha = 0.85f), Modifier.weight(1f))
            MeterBarItem("HARM", if (harmonyActive) harmLvl else 0f, primary, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MeterBarItem(
    label: String,
    level: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            drawRoundRect(
                color = BgElevated,
                cornerRadius = CornerRadius(6f, 6f),
                size = size
            )
            if (level > 0.01f) {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(6f, 6f),
                    size = Size(size.width * level.coerceIn(0f, 1f), size.height)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HarmonyTabPanel(
    state: LiveAudioFxState,
    detectedKeyInfo: DetectedKeyInfo,
    primary: Color,
    secondary: Color,
    onEnabledChange: (Boolean) -> Unit,
    onModeChange: (HarmonyMode) -> Unit,
    onApplyVoicingPreset: (HarmonyVoicingPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onInstIntensityChange: (Float) -> Unit,
    onInstVolumeChange: (Float) -> Unit
) {
    val activeKeyLabel = if (detectedKeyInfo.isDetected) {
        detectedKeyInfo.displayLabel
    } else {
        "${state.activeKey.label} ${state.activeScale.label}"
    }

    // Master Harmony Switch Card
    PanelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (state.harmonyEnabled) primary.copy(alpha = 0.18f) else BgElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = if (state.harmonyEnabled) primary else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Harmony Engine",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "Auto-key · $activeKeyLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.harmonyEnabled) primary else TextSecondary,
                        modifier = Modifier.testTag("harmony_active_key_text")
                    )
                }
            }
            VelvetSwitch(
                checked = state.harmonyEnabled,
                onCheckedChange = onEnabledChange,
                accentColor = primary,
                contentDescriptionText = "Toggle Harmony Engine",
                modifier = Modifier.testTag("live_fx_harmony_switch")
            )
        }

        Spacer(Modifier.height(14.dp))

        // 3 Modes: Vocal Only · Full Music · Both
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HarmonyMode.entries.forEach { mode ->
                val selected = state.harmonyMode == mode
                SelectablePill(
                    label = mode.label,
                    selected = selected,
                    accent = primary,
                    onClick = { onModeChange(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("harmony_mode_${mode.name}")
                )
            }
        }

        if (state.harmonyMode == HarmonyMode.FULL_MUSIC) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tip: Use Vocal Only for clean singing harmony without shifting drums or bass.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
    }

    // Musical Harmony Voicings & Mix Sliders
    PanelCard {
        Text(
            text = "Harmony Voicings",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Automatically follows the vocal melody in key ($activeKeyLabel)",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Spacer(Modifier.height(12.dp))

        // Musical Voicing Presets (no manual intervals or raw semitones)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HarmonyVoicingPreset.entries.forEach { preset ->
                val selected = state.selectedIntervals == preset.intervals
                Surface(
                    onClick = { onApplyVoicingPreset(preset) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) secondary.copy(alpha = 0.20f) else BgElevated,
                    border = BorderStroke(1.dp, if (selected) secondary else SubtleBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("harmony_voicing_${preset.name}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) secondary else TextPrimary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = SubtleBorder)
        Spacer(Modifier.height(14.dp))

        SliderControlRow(
            label = if (state.harmonyMode == HarmonyMode.BOTH) "Vocal Intensity" else "Harmony Intensity",
            valueText = "${(state.harmonyIntensity * 100).roundToInt()}%",
            value = state.harmonyIntensity,
            valueRange = 0f..1f,
            accent = primary,
            secondaryAccent = secondary,
            onValueChange = onIntensityChange,
            sliderTag = "harmony_intensity_slider"
        )

        Spacer(Modifier.height(10.dp))

        SliderControlRow(
            label = if (state.harmonyMode == HarmonyMode.BOTH) "Vocal Volume" else "Harmony Volume",
            valueText = "${(state.harmonyVolume * 100).roundToInt()}%",
            value = state.harmonyVolume.coerceIn(0f, 1.3f),
            valueRange = 0f..1.3f,
            accent = primary,
            secondaryAccent = secondary,
            onValueChange = onVolumeChange,
            sliderTag = "harmony_volume_slider"
        )

        AnimatedVisibility(visible = state.harmonyMode == HarmonyMode.BOTH) {
            Column {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = SubtleBorder)
                Spacer(Modifier.height(12.dp))
                SliderControlRow(
                    label = "Music Intensity",
                    valueText = "${(state.instrumentalHarmonyIntensity * 100).roundToInt()}%",
                    value = state.instrumentalHarmonyIntensity,
                    valueRange = 0f..1f,
                    accent = secondary,
                    secondaryAccent = primary,
                    onValueChange = onInstIntensityChange,
                    sliderTag = "inst_harmony_intensity_slider"
                )
                Spacer(Modifier.height(10.dp))
                SliderControlRow(
                    label = "Music Volume",
                    valueText = "${(state.instrumentalHarmonyVolume * 100).roundToInt()}%",
                    value = state.instrumentalHarmonyVolume.coerceIn(0f, 1.3f),
                    valueRange = 0f..1.3f,
                    accent = secondary,
                    secondaryAccent = primary,
                    onValueChange = onInstVolumeChange,
                    sliderTag = "inst_harmony_volume_slider"
                )
            }
        }
    }
}

@Composable
private fun AdvancedTabPanel(
    state: LiveAudioFxState,
    primary: Color,
    secondary: Color,
    onVocalSepChange: (VocalSeparationQuality) -> Unit,
    onProcQualityChange: (ProcessingQuality) -> Unit,
    onLatencyChange: (AudioLatencyMode) -> Unit,
    onOutputVolumeChange: (Float) -> Unit,
    onResetAll: () -> Unit
) {
    PanelCard {
        Text(
            text = "Vocal Separation",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VocalSeparationQuality.entries.forEach { q ->
                SelectablePill(
                    label = q.label,
                    selected = state.vocalSeparationQuality == q,
                    accent = primary,
                    onClick = { onVocalSepChange(q) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vocal_sep_${q.name}")
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Processing Quality",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProcessingQuality.entries.forEach { q ->
                SelectablePill(
                    label = q.label,
                    selected = state.processingQuality == q,
                    accent = primary,
                    onClick = { onProcQualityChange(q) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("proc_quality_${q.name}")
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Audio Latency",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AudioLatencyMode.entries.forEach { mode ->
                SelectablePill(
                    label = mode.label,
                    selected = state.latencyMode == mode,
                    accent = secondary,
                    onClick = { onLatencyChange(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("latency_mode_${mode.name}")
                )
            }
        }
    }

    PanelCard {
        SliderControlRow(
            label = "Output Volume",
            valueText = "${(state.outputVolume * 100).roundToInt()}%",
            value = state.outputVolume.coerceIn(0.2f, 1.5f),
            valueRange = 0.2f..1.5f,
            accent = primary,
            secondaryAccent = secondary,
            onValueChange = onOutputVolumeChange,
            sliderTag = "live_fx_output_volume_slider"
        )

        Spacer(Modifier.height(16.dp))

        VelvetSecondaryButton(
            onClick = onResetAll,
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("live_fx_reset_button")
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Reset Effects")
        }
    }
}

@Composable
private fun PanelCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = BgCard.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.20f) else BgElevated,
        border = BorderStroke(1.dp, if (selected) accent else SubtleBorder),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    secondaryAccent: Color,
    onValueChange: (Float) -> Unit,
    sliderTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Spacer(Modifier.height(2.dp))
        VelvetPremiumSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            accentColor = accent,
            secondaryAccent = secondaryAccent,
            modifier = Modifier.testTag(sliderTag)
        )
    }
}

package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.model.AudioEffectPreset
import com.example.model.AudioEffectsState
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import com.example.model.ReverbMode
import com.example.model.speedToSemitones
import com.example.ui.components.VelvetPremiumSlider
import com.example.ui.components.VelvetSwitch
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioEffectsSheet(
    effectsState: AudioEffectsState,
    onDismiss: () -> Unit,
    onApplyPreset: (AudioEffectPreset) -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onPitchChanged: (Float) -> Unit,
    onTogglePitchLink: (Boolean) -> Unit,
    onResetSpeedPitch: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onSetEqBand: (Int, Float) -> Unit,
    onSetEqPreamp: (Float) -> Unit,
    onToggleReverb: () -> Unit,
    onSetReverbMode: (ReverbMode) -> Unit,
    onSetReverbIntensity: (Float) -> Unit,
    onToggleBassBoost: () -> Unit,
    onSetBassIntensity: (Float) -> Unit,
    onToggleLofi: () -> Unit,
    onSetLofiIntensity: (Float) -> Unit,
    onToggleHardcore: () -> Unit,
    onSetHardcoreIntensity: (Float) -> Unit,
    onToggleLimiter: (Boolean) -> Unit,
    onResetAll: () -> Unit,
    liveFxActive: Boolean = false,
    onOpenLiveFx: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    var showAdvanced by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgSecondary,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("audio_effects_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Compact Header + Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Audio Effects",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenLiveFx != null) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenLiveFx()
                            },
                            shape = RoundedCornerShape(50),
                            color = if (liveFxActive) primary.copy(alpha = 0.22f) else BgCard,
                            border = BorderStroke(1.dp, if (liveFxActive) primary else SubtleBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("effects_open_live_fx_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = "Live Audio FX",
                                    tint = if (liveFxActive) primary else TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Live FX",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (liveFxActive) primary else TextPrimary
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onResetAll()
                        },
                        modifier = Modifier.testTag("effects_reset_all_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BgCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", tint = TextSecondary)
                        }
                    }
                }
            }

            // Compact Selectable Presets: Normal · Nightcore · Slow · Super Slow · Bass · Vocal
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AudioEffectPreset.entries.forEach { preset ->
                    val selected = effectsState.activePreset == preset
                    val bg by animateColorAsState(
                        if (selected) primary.copy(alpha = 0.2f) else BgCard,
                        animationSpec = tween(180),
                        label = "preset_bg"
                    )
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onApplyPreset(preset)
                        },
                        shape = RoundedCornerShape(50),
                        color = bg,
                        border = BorderStroke(1.dp, if (selected) primary else SubtleBorder),
                        modifier = Modifier.testTag("preset_${preset.name}")
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) primary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = SubtleBorder)

            // Primary 1 & 2: Speed & Pitch
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Speed", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = String.format("%.2fx", effectsState.speed),
                            style = MaterialTheme.typography.labelMedium,
                            color = primary
                        )
                        IconButton(onClick = onResetSpeedPitch) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(BgCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset speed", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                VelvetPremiumSlider(
                    value = effectsState.speed.coerceIn(0.50f, 1.50f),
                    onValueChange = onSpeedChanged,
                    valueRange = 0.50f..1.50f,
                    accentColor = primary,
                    secondaryAccent = secondary,
                    modifier = Modifier.testTag("speed_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Pitch", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        IconButton(
                            onClick = { onTogglePitchLink(!effectsState.pitchLinkedToSpeed) }
                        ) {
                            Icon(
                                imageVector = if (effectsState.pitchLinkedToSpeed) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                                contentDescription = "Link pitch to speed",
                                tint = if (effectsState.pitchLinkedToSpeed) primary else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = String.format("%.2fx (%+.1f st)", effectsState.pitch, speedToSemitones(effectsState.pitch)),
                        style = MaterialTheme.typography.labelMedium,
                        color = secondary
                    )
                }
                VelvetPremiumSlider(
                    value = effectsState.pitch.coerceIn(0.50f, 1.50f),
                    onValueChange = onPitchChanged,
                    valueRange = 0.50f..1.50f,
                    accentColor = secondary,
                    secondaryAccent = primary,
                    modifier = Modifier.testTag("pitch_slider")
                )
            }

            HorizontalDivider(color = SubtleBorder)

            // Primary 3: Visual Equalizer (Curve + 5 Bands + Preamp + Presets)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("EQ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    VelvetSwitch(
                        checked = effectsState.eqEnabled,
                        onCheckedChange = onToggleEq,
                        accentColor = primary,
                        contentDescriptionText = "Toggle Equalizer",
                        modifier = Modifier.testTag("eq_toggle_switch")
                    )
                }

                // EQ Presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        val selected = effectsState.eqPreset == preset
                        Surface(
                            onClick = { onApplyEqPreset(preset) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) primary.copy(alpha = 0.16f) else BgCard,
                            border = BorderStroke(1.dp, if (selected) primary.copy(alpha = 0.65f) else SubtleBorder),
                            modifier = Modifier.testTag("eq_preset_${preset.name}")
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) primary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Visual Frequency Curve Canvas
                EqFrequencyCurveCanvas(
                    bandsDb = effectsState.eqBandsDb,
                    preampDb = effectsState.eqPreampDb,
                    enabled = effectsState.eqEnabled,
                    primaryColor = primary,
                    secondaryColor = secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgCard)
                )

                // 5 Frequency Band Vertical Sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (i in 0 until 5) {
                        val db = effectsState.eqBandsDb.getOrElse(i) { 0f }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = String.format("%+.0f", db),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (effectsState.eqEnabled) primary else TextMuted
                            )
                            VerticalEqSlider(
                                value = db,
                                onValueChange = { onSetEqBand(i, it) },
                                valueRange = -12f..12f,
                                accentColor = primary,
                                modifier = Modifier.height(110.dp).testTag("eq_band_$i")
                            )
                            Text(
                                text = EQ_BAND_LABELS[i],
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Preamp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Preamp", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = String.format("%+.1f dB", effectsState.eqPreampDb),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (effectsState.eqEnabled) primary else TextMuted
                    )
                }
                VelvetPremiumSlider(
                    value = effectsState.eqPreampDb.coerceIn(-6f, 6f),
                    onValueChange = onSetEqPreamp,
                    valueRange = -6f..6f,
                    accentColor = primary,
                    secondaryAccent = secondary,
                    modifier = Modifier.testTag("eq_preamp_slider")
                )
            }

            HorizontalDivider(color = SubtleBorder)

            // Primary 4: Reverb (Room · Studio · Hall · Ambient + Visual Rings)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Reverb", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text(
                            text = "${(effectsState.reverbIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectsState.reverbEnabled) secondary else TextMuted
                        )
                    }
                    VelvetSwitch(
                        checked = effectsState.reverbEnabled,
                        onCheckedChange = { onToggleReverb() },
                        accentColor = secondary,
                        contentDescriptionText = "Toggle Reverb",
                        modifier = Modifier.testTag("reverb_toggle_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReverbMode.entries.forEach { mode ->
                        val selected = effectsState.reverbMode == mode && effectsState.reverbEnabled
                        Surface(
                            onClick = { onSetReverbMode(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) secondary.copy(alpha = 0.18f) else BgCard,
                            border = BorderStroke(1.dp, if (selected) secondary else SubtleBorder),
                            modifier = Modifier.weight(1f).testTag("reverb_mode_${mode.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) secondary else TextSecondary
                                )
                            }
                        }
                    }
                }

                ReverbFeedbackVisual(
                    intensity = effectsState.reverbIntensity,
                    mode = effectsState.reverbMode,
                    enabled = effectsState.reverbEnabled,
                    accentColor = secondary
                )

                VelvetPremiumSlider(
                    value = effectsState.reverbIntensity.coerceIn(0f, 1f),
                    onValueChange = onSetReverbIntensity,
                    valueRange = 0f..1f,
                    accentColor = secondary,
                    secondaryAccent = primary,
                    modifier = Modifier.testTag("reverb_intensity_slider")
                )
            }

            HorizontalDivider(color = SubtleBorder)

            // Collapsible Advanced Controls (Hidden until requested)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(vertical = 8.dp)
                    .testTag("effects_advanced_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Advanced", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Icon(
                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Advanced controls",
                    tint = TextSecondary
                )
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bass Boost", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        VelvetSwitch(checked = effectsState.bassBoostEnabled, onCheckedChange = { onToggleBassBoost() }, accentColor = primary)
                    }
                    VelvetPremiumSlider(
                        value = effectsState.bassIntensity,
                        onValueChange = onSetBassIntensity,
                        accentColor = primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lo-Fi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        VelvetSwitch(checked = effectsState.lofiEnabled, onCheckedChange = { onToggleLofi() }, accentColor = primary)
                    }
                    VelvetPremiumSlider(
                        value = effectsState.lofiIntensity,
                        onValueChange = onSetLofiIntensity,
                        accentColor = primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hardcore", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        VelvetSwitch(checked = effectsState.hardcoreEnabled, onCheckedChange = { onToggleHardcore() }, accentColor = secondary)
                    }
                    VelvetPremiumSlider(
                        value = effectsState.hardcoreIntensity,
                        onValueChange = onSetHardcoreIntensity,
                        accentColor = secondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Limiter", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        VelvetSwitch(checked = effectsState.limiterEnabled, onCheckedChange = onToggleLimiter, accentColor = primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun EqFrequencyCurveCanvas(
    bandsDb: List<Float>,
    preampDb: Float,
    enabled: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = 24.dp.toPx()
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val midY = h * 0.5f

        // 0dB reference line
        drawLine(
            color = SubtleBorder,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.dp.toPx()
        )

        val points = (0 until 5).map { idx ->
            val db = if (enabled) (bandsDb.getOrElse(idx) { 0f } + preampDb * 0.4f).coerceIn(-12f, 12f) else 0f
            val x = padX + (idx / 4f) * usableW
            val y = midY - (db / 12f) * (h * 0.36f)
            Offset(x, y)
        }

        val path = Path()
        val fillPath = Path()
        points.forEachIndexed { i, pt ->
            if (i == 0) {
                path.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, h)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                val prev = points[i - 1]
                val cx = (prev.x + pt.x) * 0.5f
                path.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                fillPath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
            }
        }
        fillPath.lineTo(points.last().x, h)
        fillPath.close()

        val curveColor = if (enabled) primaryColor else TextMuted
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(curveColor.copy(alpha = if (enabled) 0.28f else 0.08f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(curveColor, if (enabled) secondaryColor else TextMuted)
            ),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = if (enabled) primaryColor else TextMuted, radius = 3.5.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun VerticalEqSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = BgElevated
                ),
                modifier = Modifier.graphicsLayer { rotationZ = -90f }
            )
        }
    ) { measurables, constraints ->
        val measurable = measurables.first()
        val swappedConstraints = Constraints(
            minWidth = constraints.minHeight,
            maxWidth = constraints.maxHeight,
            minHeight = constraints.minWidth,
            maxHeight = constraints.maxWidth
        )
        val placeable = measurable.measure(swappedConstraints)
        layout(placeable.height, placeable.width) {
            placeable.place(
                x = -(placeable.width - placeable.height) / 2,
                y = (placeable.width - placeable.height) / 2
            )
        }
    }
}

@Composable
private fun ReverbFeedbackVisual(
    intensity: Float,
    mode: ReverbMode,
    enabled: Boolean,
    accentColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BgCard)
    ) {
        val cy = size.height * 0.5f
        val startX = size.width * 0.14f
        val rings = when (mode) {
            ReverbMode.ROOM -> 3
            ReverbMode.STUDIO -> 4
            ReverbMode.HALL -> 6
            ReverbMode.AMBIENT -> 8
        }
        val activeColor = if (enabled) accentColor else TextMuted
        val span = (size.width * 0.72f) * (0.25f + intensity * 0.75f)
        for (i in 0 until rings) {
            val frac = (i + 1) / rings.toFloat()
            val x = startX + frac * span
            val alpha = if (enabled) (1f - frac * 0.72f) * (0.35f + intensity * 0.55f) else 0.16f
            val h = size.height * (0.72f - frac * 0.42f)
            drawLine(
                color = activeColor.copy(alpha = alpha),
                start = Offset(x, cy - h * 0.5f),
                end = Offset(x, cy + h * 0.5f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

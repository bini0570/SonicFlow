package com.example.ui.mixer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioEffectPreset
import com.example.model.AudioEffectsState
import com.example.model.DspTelemetry
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import com.example.model.ReverbMode
import com.example.model.normalizeEqBands
import com.example.ui.CleanCard
import com.example.ui.CleanSwitch
import com.example.ui.EmeraldSlider
import com.example.ui.FilterChipPill
import com.example.ui.HeroGradientCard
import com.example.ui.StatusBadgePill
import com.example.ui.theme.BodyFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SonicColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun MixerScreen(
    effectsState: AudioEffectsState,
    telemetry: DspTelemetry,
    bottomInsetPadding: Dp,
    onRegisterTelemetry: () -> Unit,
    onUnregisterTelemetry: () -> Unit,
    onApplyPreset: (AudioEffectPreset) -> Unit,
    onResetEffects: () -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onSetEqBand: (Int, Float) -> Unit,
    onSetEqPreamp: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onSetPitchLinked: (Boolean) -> Unit,
    onToggleBass: () -> Unit,
    onSetBass: (Float) -> Unit,
    onToggleWidener: () -> Unit,
    onSetWidth: (Float) -> Unit,
    onToggleClarity: () -> Unit,
    onSetClarity: (Float) -> Unit,
    onToggleReverb: () -> Unit,
    onSetReverbMode: (ReverbMode) -> Unit,
    onSetReverb: (Float) -> Unit,
    onToggleLofi: () -> Unit,
    onSetLofi: (Float) -> Unit,
    onToggleHardcore: () -> Unit,
    onSetHardcore: (Float) -> Unit,
    onSetHardcoreDrive: (Float) -> Unit,
    onSetLimiter: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    val bands = remember(effectsState.eqBandsDb) { normalizeEqBands(effectsState.eqBandsDb) }

    DisposableEffect(Unit) {
        onRegisterTelemetry()
        onDispose { onUnregisterTelemetry() }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomInsetPadding + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Audio Effects",
                        style = TextStyle(
                            fontFamily = DisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = palette.ink
                    )
                    Text(
                        text = effectsState.activeSummaryTags().joinToString(" • "),
                        style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp),
                        color = palette.inkSecondary,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onResetEffects,
                    modifier = Modifier.testTag("effects_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset effects", tint = palette.primary)
                }
            }
        }

        // Emerald Live DSP Telemetry Hero Card
        item {
            HeroGradientCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "OUTPUT LEVEL",
                            style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.sp),
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = if (telemetry.rmsDb <= -59f) "Silent" else String.format(Locale.US, "%.1f dB", telemetry.rmsDb),
                            style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 26.sp),
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (telemetry.isClippingGuardActive) Color(0xFFFFD54F).copy(alpha = 0.25f)
                                else Color.White.copy(alpha = 0.16f)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (telemetry.gainReductionDb > 0.2f) {
                                String.format(Locale.US, "GR -%.1f dB", telemetry.gainReductionDb)
                            } else {
                                "Clean Headroom"
                            },
                            style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                HeroMeterBar(label = "L", db = telemetry.peakLeftDb)
                Spacer(Modifier.height(8.dp))
                HeroMeterBar(label = "R", db = telemetry.peakRightDb)
            }
        }

        // Sound Presets Pill Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AudioEffectPreset.entries.forEach { preset ->
                    FilterChipPill(
                        label = preset.label,
                        selected = effectsState.activePreset == preset,
                        onClick = { onApplyPreset(preset) },
                        modifier = Modifier.testTag("effect_preset_${preset.name.lowercase()}")
                    )
                }
            }
        }

        // 10-Band Graphic Equalizer Card (with Finora-style smooth area curve!)
        item {
            CleanCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(
                                    text = "10-Band Equalizer",
                                    style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                                    color = palette.ink
                                )
                                Text(
                                    text = "${effectsState.eqPreset.label} • Preamp ${String.format(Locale.US, "%+.1f", effectsState.eqPreampDb)} dB",
                                    style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp),
                                    color = palette.inkSecondary
                                )
                            }
                        }
                        CleanSwitch(
                            checked = effectsState.eqEnabled,
                            onCheckedChange = onSetEqEnabled,
                            modifier = Modifier.testTag("eq_toggle_switch")
                        )
                    }

                    // EQ Curve Area Preview (styled like Finora's investment curve)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.bg)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        val midY = size.height / 2f
                        drawLine(
                            color = palette.lineStrong,
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 1.dp.toPx()
                        )
                        val stepX = size.width / (bands.size - 1).coerceAtLeast(1)
                        val points = bands.mapIndexed { idx, db ->
                            val norm = ((db + 12f) / 24f).coerceIn(0f, 1f)
                            Offset(idx * stepX, size.height * (1f - norm))
                        }
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                val prev = points[i - 1]
                                val cur = points[i]
                                val cx = (prev.x + cur.x) / 2f
                                cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, size.height)
                            lineTo(points.first().x, size.height)
                            close()
                        }
                        val curveColor = if (effectsState.eqEnabled) palette.primary else palette.inkMuted
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(curveColor.copy(alpha = 0.25f), curveColor.copy(alpha = 0.02f))
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = curveColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // 10 Vertical Rounded Faders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        bands.forEachIndexed { idx, db ->
                            VerticalEqFader(
                                label = EQ_BAND_LABELS[idx],
                                valueDb = db,
                                active = effectsState.eqEnabled,
                                onChange = { onSetEqBand(idx, it) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // EQ Preset Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EqPreset.entries.filter { it != EqPreset.CUSTOM }.forEach { p ->
                            FilterChipPill(
                                label = p.label,
                                selected = effectsState.eqEnabled && effectsState.eqPreset == p,
                                onClick = { onApplyEqPreset(p) }
                            )
                        }
                    }

                    // Preamp Slider
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Preamp Gain", style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp), color = palette.inkSecondary)
                            Text(
                                String.format(Locale.US, "%+.1f dB", effectsState.eqPreampDb),
                                style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                                color = palette.primary
                            )
                        }
                        EmeraldSlider(
                            value = effectsState.eqPreampDb,
                            onValueChange = onSetEqPreamp,
                            valueRange = -6f..6f,
                            bipolar = true
                        )
                    }
                }
            }
        }

        // Speed & Pitch Card
        item {
            CleanCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.chipIndigoBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.chipIndigo, modifier = Modifier.size(20.dp))
                            }
                            Text("Speed & Pitch", style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 16.sp), color = palette.ink)
                        }
                        IconButton(onClick = { onSetPitchLinked(!effectsState.pitchLinkedToSpeed) }) {
                            Icon(
                                imageVector = if (effectsState.pitchLinkedToSpeed) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                                contentDescription = "Link pitch to speed",
                                tint = if (effectsState.pitchLinkedToSpeed) palette.primary else palette.inkMuted
                            )
                        }
                    }

                    SliderValueHeader("Speed", String.format(Locale.US, "%.2fx", effectsState.speed))
                    EmeraldSlider(value = effectsState.speed, onValueChange = onSetSpeed, valueRange = 0.50f..1.50f)

                    SliderValueHeader("Pitch", String.format(Locale.US, "%.2fx", effectsState.pitch))
                    EmeraldSlider(value = effectsState.pitch, onValueChange = onSetPitch, valueRange = 0.50f..1.50f)
                }
            }
        }

        // Spatial & Tone Modules
        item {
            EffectModuleCard(
                icon = Icons.Rounded.Speaker,
                iconTint = palette.chipCoral,
                wellColor = palette.chipCoralBg,
                title = "Bass Boost",
                valueLabel = "${(effectsState.bassIntensity * 100).toInt()}%",
                enabled = effectsState.bassBoostEnabled,
                onToggle = { onToggleBass() }
            ) {
                EmeraldSlider(value = effectsState.bassIntensity, onValueChange = onSetBass, valueRange = 0f..1f)
            }
        }

        item {
            EffectModuleCard(
                icon = Icons.Rounded.SurroundSound,
                iconTint = palette.chipTeal,
                wellColor = palette.chipTealBg,
                title = "Stereo Width",
                valueLabel = "${(effectsState.stereoWidth * 100).toInt()}%",
                enabled = effectsState.stereoWidenerEnabled,
                onToggle = { onToggleWidener() }
            ) {
                EmeraldSlider(value = effectsState.stereoWidth, onValueChange = onSetWidth, valueRange = 0f..2f)
            }
        }

        item {
            EffectModuleCard(
                icon = Icons.Rounded.Hearing,
                iconTint = palette.chipAmber,
                wellColor = palette.chipAmberBg,
                title = "Vocal Clarity",
                valueLabel = "${(effectsState.clarityIntensity * 100).toInt()}%",
                enabled = effectsState.clarityEnabled,
                onToggle = { onToggleClarity() }
            ) {
                EmeraldSlider(value = effectsState.clarityIntensity, onValueChange = onSetClarity, valueRange = 0f..1f)
            }
        }

        item {
            EffectModuleCard(
                icon = Icons.Rounded.Layers,
                iconTint = palette.chipViolet,
                wellColor = palette.chipVioletBg,
                title = "Reverb",
                valueLabel = "${effectsState.reverbMode.label} ${(effectsState.reverbIntensity * 100).toInt()}%",
                enabled = effectsState.reverbEnabled,
                onToggle = { onToggleReverb() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReverbMode.entries.forEach { mode ->
                        FilterChipPill(
                            label = mode.label,
                            selected = effectsState.reverbEnabled && effectsState.reverbMode == mode,
                            onClick = { onSetReverbMode(mode) }
                        )
                    }
                }
                EmeraldSlider(value = effectsState.reverbIntensity, onValueChange = onSetReverb, valueRange = 0f..1f)
            }
        }

        item {
            EffectModuleCard(
                icon = Icons.Rounded.Radio,
                iconTint = palette.chipAmber,
                wellColor = palette.chipAmberBg,
                title = "Lo-Fi Tape",
                valueLabel = "${(effectsState.lofiIntensity * 100).toInt()}%",
                enabled = effectsState.lofiEnabled,
                onToggle = { onToggleLofi() }
            ) {
                EmeraldSlider(value = effectsState.lofiIntensity, onValueChange = onSetLofi, valueRange = 0f..1f)
            }
        }

        item {
            EffectModuleCard(
                icon = Icons.Rounded.Whatshot,
                iconTint = palette.chipRose,
                wellColor = palette.chipRoseBg,
                title = "Hardcore Drive",
                valueLabel = "${(effectsState.hardcoreIntensity * 100).toInt()}%",
                enabled = effectsState.hardcoreEnabled,
                onToggle = { onToggleHardcore() }
            ) {
                SliderValueHeader("Intensity", "${(effectsState.hardcoreIntensity * 100).toInt()}%")
                EmeraldSlider(value = effectsState.hardcoreIntensity, onValueChange = onSetHardcore, valueRange = 0f..1f)
                SliderValueHeader("Saturation Drive", "${(effectsState.hardcoreDrive * 100).toInt()}%")
                EmeraldSlider(value = effectsState.hardcoreDrive, onValueChange = onSetHardcoreDrive, valueRange = 0f..1f)
            }
        }

        // Safety Limiter Toggle Card
        item {
            CleanCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                        }
                        Text("Master Limiter", style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = palette.ink)
                    }
                    CleanSwitch(checked = effectsState.limiterEnabled, onCheckedChange = onSetLimiter)
                }
            }
        }
    }
}

@Composable
private fun HeroMeterBar(label: String, db: Float) {
    val fraction = ((db + 60f) / 60f).coerceIn(0f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.width(14.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.2f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (fraction > 0.9f) Color(0xFFFFD54F) else Color.White)
            )
        }
        Text(
            text = if (db <= -59f) "--" else "${db.toInt()}",
            style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Medium, fontSize = 10.sp),
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.width(24.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun VerticalEqFader(
    label: String,
    valueDb: Float,
    active: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    var heightPx by remember { mutableFloatStateOf(1f) }
    val frac = ((valueDb + 12f) / 24f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(118.dp)
                .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val nextFrac = (1f - offset.y / heightPx).coerceIn(0f, 1f)
                        val db = nextFrac * 24f - 12f
                        onChange(if (abs(db) < 0.6f) 0f else db)
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val nextFrac = (1f - change.position.y / heightPx).coerceIn(0f, 1f)
                        val db = nextFrac * 24f - 12f
                        onChange(if (abs(db) < 0.6f) 0f else db)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackW = 6.dp.toPx()
                val x = (size.width - trackW) / 2f
                drawRoundRect(
                    color = palette.surfaceMuted,
                    topLeft = Offset(x, 0f),
                    size = Size(trackW, size.height),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )
                val fillH = (size.height * frac).coerceAtLeast(trackW)
                val color = if (active) palette.primary else palette.inkMuted.copy(alpha = 0.55f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, size.height - fillH),
                    size = Size(trackW, fillH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )
                val thumbY = (size.height * (1f - frac)).coerceIn(7.dp.toPx(), size.height - 7.dp.toPx())
                drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(size.width / 2f, thumbY))
                drawCircle(color = color, radius = 5.5.dp.toPx(), center = Offset(size.width / 2f, thumbY))
            }
        }
        Text(
            text = label,
            style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Medium, fontSize = 9.sp),
            color = palette.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun SliderValueHeader(label: String, value: String) {
    val palette = SonicColors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp), color = palette.inkSecondary)
        Text(value, style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = palette.primary)
    }
}

@Composable
private fun EffectModuleCard(
    icon: ImageVector,
    iconTint: Color,
    wellColor: Color,
    title: String,
    valueLabel: String,
    enabled: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = SonicColors
    CleanCard(cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(wellColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(title, style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = palette.ink)
                        StatusBadgePill(
                            text = if (enabled) valueLabel else "Off",
                            bg = if (enabled) palette.primarySoft else palette.surfaceMuted,
                            fg = if (enabled) palette.primary else palette.inkMuted
                        )
                    }
                }
                CleanSwitch(checked = enabled, onCheckedChange = { onToggle() })
            }
            content()
        }
    }
}

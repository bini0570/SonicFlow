package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioEffectPreset
import com.example.model.AudioEffectsState
import com.example.model.DspTelemetry
import com.example.model.EQ_BAND_COUNT
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import com.example.model.ReverbMode
import com.example.model.normalizeEqBands
import com.example.model.speedToSemitones
import com.example.ui.components.GlassSurface
import com.example.ui.components.VelvetPremiumSlider
import com.example.ui.components.VelvetSwitch
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleBorderStrong
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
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
    dspTelemetry: DspTelemetry = DspTelemetry.SILENT,
    onRegisterTelemetry: () -> Unit = {},
    onUnregisterTelemetry: () -> Unit = {},
    onToggleStereoWidener: () -> Unit = {},
    onSetStereoWidth: (Float) -> Unit = {},
    onToggleClarity: () -> Unit = {},
    onSetClarityIntensity: (Float) -> Unit = {},
    onSetHardcoreDrive: (Float) -> Unit = {}
) {
    DisposableEffect(Unit) {
        onRegisterTelemetry()
        onDispose { onUnregisterTelemetry() }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val bands10 = remember(effectsState.eqBandsDb) { normalizeEqBands(effectsState.eqBandsDb) }

    var showAdvancedRack by remember { mutableStateOf(false) }

    val activeModuleCount = remember(effectsState) {
        var count = 0
        if (effectsState.eqEnabled) count++
        if (effectsState.reverbEnabled) count++
        if (effectsState.stereoWidenerEnabled) count++
        if (effectsState.clarityEnabled) count++
        if (effectsState.bassBoostEnabled) count++
        if (abs(effectsState.speed - 1f) >= 0.015f || abs(effectsState.pitch - 1f) >= 0.015f) count++
        if (effectsState.lofiEnabled) count++
        if (effectsState.hardcoreEnabled) count++
        count
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgSecondary,
        contentColor = TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 690.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .testTag("audio_effects_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header: "Sound Studio" + Active Count Badge + Master Reset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(primary.copy(alpha = 0.28f), secondary.copy(alpha = 0.22f))
                                )
                            )
                            .border(0.8.dp, primary.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Sound Studio",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (activeModuleCount > 0) primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(
                                    0.75.dp,
                                    if (activeModuleCount > 0) primary.copy(alpha = 0.55f) else SubtleBorder
                                )
                            ) {
                                Text(
                                    text = if (activeModuleCount > 0) "$activeModuleCount ACTIVE" else "FLAT",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeModuleCount > 0) primary else TextMuted,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "32-bit float DSP · 10-band parametric engine",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(BgCard)
                            .border(0.8.dp, SubtleBorderStrong, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset Sound Studio",
                            tint = TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 2. Live Stereo L/R Peak & RMS VU Meters + Limiter / Clip Guard indicator
            StereoVuMeterStrip(
                telemetry = dspTelemetry,
                limiterEnabled = effectsState.limiterEnabled
            )

            // 3. Sound Presets Carousel (all 8 presets)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SOUND PROFILES",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(AudioEffectPreset.entries, key = { it.name }) { preset ->
                        val selected = effectsState.activePreset == preset
                        val bg by animateColorAsState(
                            targetValue = if (selected) primary.copy(alpha = 0.24f) else BgCard.copy(alpha = 0.85f),
                            animationSpec = tween(180),
                            label = "preset_bg_${preset.name}"
                        )
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyPreset(preset)
                            },
                            shape = RoundedCornerShape(50),
                            color = bg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) primary.copy(alpha = 0.82f) else SubtleBorder
                            ),
                            modifier = Modifier.testTag("preset_${preset.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(primary)
                                    )
                                }
                                Text(
                                    text = preset.label,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Interactive 10-Band Equalizer Module
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.72f),
                glowTint = if (effectsState.eqEnabled) primary.copy(alpha = 0.35f) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (effectsState.eqEnabled) primary else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "10-Band Equalizer",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = TextPrimary
                            )
                        }
                        VelvetSwitch(
                            checked = effectsState.eqEnabled,
                            onCheckedChange = onToggleEq,
                            accentColor = primary,
                            contentDescriptionText = "Toggle Equalizer",
                            modifier = Modifier.testTag("eq_toggle_switch")
                        )
                    }

                    // EQ Preset Chips (scrollable)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(EqPreset.entries, key = { it.name }) { preset ->
                            val selected = effectsState.eqPreset == preset
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onApplyEqPreset(preset)
                                },
                                shape = RoundedCornerShape(50),
                                color = if (selected) primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selected) primary.copy(alpha = 0.72f) else SubtleBorder
                                ),
                                modifier = Modifier.testTag("eq_preset_${preset.name}")
                            ) {
                                Text(
                                    text = preset.label,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primary else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Interactive 10-Band Bézier Response Curve (touch & drag to sculpt!)
                    InteractiveEqCurveCanvas(
                        bandsDb = bands10,
                        preampDb = effectsState.eqPreampDb,
                        enabled = effectsState.eqEnabled,
                        primaryColor = primary,
                        secondaryColor = secondary,
                        onBandAdjust = { idx, db ->
                            onSetEqBand(idx, db)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BgMain.copy(alpha = 0.65f))
                            .border(0.75.dp, SubtleBorder, RoundedCornerShape(14.dp))
                    )

                    // 10-Band Vertical Studio Console Faders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (i in 0 until EQ_BAND_COUNT) {
                            val db = bands10[i]
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (abs(db) < 0.5f) "0" else String.format("%+.0f", db),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (effectsState.eqEnabled && abs(db) >= 0.5f) primary else TextMuted,
                                    maxLines = 1
                                )
                                StudioVerticalFader(
                                    value = db,
                                    valueRange = -12f..12f,
                                    enabled = effectsState.eqEnabled,
                                    accentColor = if (db >= 0f) primary else secondary,
                                    onValueChange = { onSetEqBand(i, it) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(112.dp)
                                        .semantics {
                                            contentDescription = "EQ ${EQ_BAND_LABELS[i]} Hz ${db.roundToInt()} dB"
                                        }
                                        .testTag("eq_band_$i")
                                )
                                Text(
                                    text = EQ_BAND_LABELS[i],
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.5.sp,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Preamp Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Preamp Gain",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary
                            )
                            Text(
                                text = String.format("%+.1f dB", effectsState.eqPreampDb),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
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
                }
            }

            // 5. Space Reverb Module
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.72f),
                glowTint = if (effectsState.reverbEnabled) secondary.copy(alpha = 0.35f) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SpatialAudio,
                                contentDescription = null,
                                tint = if (effectsState.reverbEnabled) secondary else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Space Reverb",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "${(effectsState.reverbIntensity * 100).roundToInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReverbMode.entries.forEach { mode ->
                            val selected = effectsState.reverbMode == mode && effectsState.reverbEnabled
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetReverbMode(mode)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) secondary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selected) secondary.copy(alpha = 0.78f) else SubtleBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reverb_mode_${mode.name}")
                            ) {
                                Text(
                                    text = mode.label,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) secondary else TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    ReverbDecayBars(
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
            }

            // 6. Spatial Stage: Stereo Widener + Vocal Clarity / Exciter + Bass Boost
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.72f),
                glowTint = if (effectsState.stereoWidenerEnabled || effectsState.clarityEnabled || effectsState.bassBoostEnabled) {
                    AccentCyan.copy(alpha = 0.28f)
                } else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Stereo Widener
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SurroundSound,
                                    contentDescription = null,
                                    tint = if (effectsState.stereoWidenerEnabled) AccentCyan else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Stereo Widener",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = TextPrimary
                                    )
                                    val widthPct = (effectsState.stereoWidth * 100).roundToInt()
                                    val widthTag = when {
                                        widthPct <= 15 -> "Mono"
                                        widthPct < 90 -> "Focused"
                                        widthPct <= 115 -> "Natural"
                                        widthPct <= 155 -> "Wide"
                                        else -> "Ultra-Wide"
                                    }
                                    Text(
                                        text = "$widthPct% $widthTag · phase-safe bass",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = if (effectsState.stereoWidenerEnabled) AccentCyan else TextMuted
                                    )
                                }
                            }
                            VelvetSwitch(
                                checked = effectsState.stereoWidenerEnabled,
                                onCheckedChange = { onToggleStereoWidener() },
                                accentColor = AccentCyan,
                                contentDescriptionText = "Toggle Stereo Widener",
                                modifier = Modifier.testTag("stereo_widener_switch")
                            )
                        }
                        StereoFieldVisual(
                            width = effectsState.stereoWidth,
                            enabled = effectsState.stereoWidenerEnabled,
                            accentColor = AccentCyan
                        )
                        VelvetPremiumSlider(
                            value = effectsState.stereoWidth.coerceIn(0f, 2f),
                            onValueChange = onSetStereoWidth,
                            valueRange = 0f..2f,
                            accentColor = AccentCyan,
                            secondaryAccent = primary,
                            modifier = Modifier.testTag("stereo_width_slider")
                        )
                    }

                    HorizontalDivider(color = SubtleBorder)

                    // Vocal Clarity / Harmonic Exciter
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (effectsState.clarityEnabled) AccentAmber else TextMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                                Column {
                                    Text(
                                        text = "Vocal Clarity",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Presence & air sheen · ${(effectsState.clarityIntensity * 100).roundToInt()}%",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = if (effectsState.clarityEnabled) AccentAmber else TextMuted
                                    )
                                }
                            }
                            VelvetSwitch(
                                checked = effectsState.clarityEnabled,
                                onCheckedChange = { onToggleClarity() },
                                accentColor = AccentAmber,
                                contentDescriptionText = "Toggle Vocal Clarity",
                                modifier = Modifier.testTag("clarity_switch")
                            )
                        }
                        VelvetPremiumSlider(
                            value = effectsState.clarityIntensity.coerceIn(0f, 1f),
                            onValueChange = onSetClarityIntensity,
                            accentColor = AccentAmber,
                            secondaryAccent = primary,
                            modifier = Modifier.testTag("clarity_intensity_slider")
                        )
                    }

                    HorizontalDivider(color = SubtleBorder)

                    // Sub-Bass Boost
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Bass Boost",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Sub-bass shelf · ${(effectsState.bassIntensity * 100).roundToInt()}%",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = if (effectsState.bassBoostEnabled) primary else TextMuted
                                )
                            }
                            VelvetSwitch(
                                checked = effectsState.bassBoostEnabled,
                                onCheckedChange = { onToggleBassBoost() },
                                accentColor = primary,
                                contentDescriptionText = "Toggle Bass Boost",
                                modifier = Modifier.testTag("bass_boost_switch")
                            )
                        }
                        VelvetPremiumSlider(
                            value = effectsState.bassIntensity.coerceIn(0f, 1f),
                            onValueChange = onSetBassIntensity,
                            accentColor = primary,
                            secondaryAccent = AccentRose
                        )
                    }
                }
            }

            // 7. Speed & Pitch Varispeed Module
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Speed & Pitch",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                onClick = { onTogglePitchLink(!effectsState.pitchLinkedToSpeed) },
                                shape = RoundedCornerShape(50),
                                color = if (effectsState.pitchLinkedToSpeed) primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(
                                    0.75.dp,
                                    if (effectsState.pitchLinkedToSpeed) primary.copy(alpha = 0.55f) else SubtleBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (effectsState.pitchLinkedToSpeed) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                                        contentDescription = "Link pitch to speed",
                                        tint = if (effectsState.pitchLinkedToSpeed) primary else TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (effectsState.pitchLinkedToSpeed) "Linked" else "Unlinked",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.5.sp,
                                        color = if (effectsState.pitchLinkedToSpeed) primary else TextMuted
                                    )
                                }
                            }
                            IconButton(
                                onClick = onResetSpeedPitch,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "Reset speed & pitch",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Playback Speed", fontSize = 12.5.sp, color = TextSecondary)
                        Text(
                            text = String.format("%.2fx", effectsState.speed),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primary
                        )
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pitch Shift", fontSize = 12.5.sp, color = TextSecondary)
                        Text(
                            text = String.format("%.2fx (%+.1f st)", effectsState.pitch, speedToSemitones(effectsState.pitch)),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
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
            }

            // 8. Collapsible Advanced Tone & Mastering Rack (Lo-Fi Tape, Hardcore Punch, Soft-Knee Limiter)
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showAdvancedRack = !showAdvancedRack }
                            .padding(vertical = 4.dp)
                            .testTag("effects_advanced_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Tone & Mastering Rack",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Lo-Fi tape · Hardcore drive · Soft-knee limiter",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                        Icon(
                            imageVector = if (showAdvancedRack) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle Tone Rack",
                            tint = TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedRack) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = SubtleBorder)

                            // Lo-Fi Tape
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Lo-Fi Tape", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = TextPrimary)
                                    Text(
                                        text = "Vintage warmth & flutter · ${(effectsState.lofiIntensity * 100).roundToInt()}%",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = if (effectsState.lofiEnabled) AccentAmber else TextMuted
                                    )
                                }
                                VelvetSwitch(
                                    checked = effectsState.lofiEnabled,
                                    onCheckedChange = { onToggleLofi() },
                                    accentColor = AccentAmber
                                )
                            }
                            VelvetPremiumSlider(
                                value = effectsState.lofiIntensity.coerceIn(0f, 1f),
                                onValueChange = onSetLofiIntensity,
                                accentColor = AccentAmber
                            )

                            HorizontalDivider(color = SubtleBorder)

                            // Hardcore Punch (Intensity + Drive)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Hardcore Punch", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = TextPrimary)
                                    Text(
                                        text = "Harmonic punch ${(effectsState.hardcoreIntensity * 100).roundToInt()}% · Drive ${(effectsState.hardcoreDrive * 100).roundToInt()}%",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = if (effectsState.hardcoreEnabled) AccentRose else TextMuted
                                    )
                                }
                                VelvetSwitch(
                                    checked = effectsState.hardcoreEnabled,
                                    onCheckedChange = { onToggleHardcore() },
                                    accentColor = AccentRose
                                )
                            }
                            Text("Intensity", fontSize = 11.5.sp, color = TextSecondary)
                            VelvetPremiumSlider(
                                value = effectsState.hardcoreIntensity.coerceIn(0f, 1f),
                                onValueChange = onSetHardcoreIntensity,
                                accentColor = AccentRose
                            )
                            Text("Saturation Drive", fontSize = 11.5.sp, color = TextSecondary)
                            VelvetPremiumSlider(
                                value = effectsState.hardcoreDrive.coerceIn(0f, 1f),
                                onValueChange = onSetHardcoreDrive,
                                accentColor = AccentRose,
                                secondaryAccent = AccentAmber
                            )

                            HorizontalDivider(color = SubtleBorder)

                            // Soft-Knee Master Limiter
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = if (effectsState.limiterEnabled) AccentEmerald else TextMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Soft-Knee Master Limiter",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Prevents digital clipping on heavy EQ boosts",
                                            fontSize = 10.5.sp,
                                            color = TextMuted
                                        )
                                    }
                                }
                                VelvetSwitch(
                                    checked = effectsState.limiterEnabled,
                                    onCheckedChange = onToggleLimiter,
                                    accentColor = AccentEmerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StereoVuMeterStrip(
    telemetry: DspTelemetry,
    limiterEnabled: Boolean
) {
    val normL = ((telemetry.peakLeftDb + 60f) / 60f).coerceIn(0f, 1f)
    val normR = ((telemetry.peakRightDb + 60f) / 60f).coerceIn(0f, 1f)
    val normRms = ((telemetry.rmsDb + 60f) / 60f).coerceIn(0f, 1f)

    val animL by animateFloatAsState(targetValue = normL, animationSpec = tween(55), label = "vu_l")
    val animR by animateFloatAsState(targetValue = normR, animationSpec = tween(55), label = "vu_r")
    val animRms by animateFloatAsState(targetValue = normRms, animationSpec = tween(90), label = "vu_rms")

    val clipActive = telemetry.isClippingGuardActive || telemetry.gainReductionDb > 0.3f

    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        backgroundColor = BgMain.copy(alpha = 0.72f),
        glowTint = if (clipActive) AccentAmber.copy(alpha = 0.45f) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OUTPUT METERS",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = TextMuted
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    telemetry.isClippingGuardActive -> AccentRose
                                    telemetry.gainReductionDb > 0.3f -> AccentAmber
                                    limiterEnabled -> AccentEmerald
                                    else -> TextMuted
                                }
                            )
                    )
                    Text(
                        text = when {
                            telemetry.isClippingGuardActive -> "CLIP GUARD"
                            telemetry.gainReductionDb > 0.3f -> String.format("GR -%.1f dB", telemetry.gainReductionDb)
                            limiterEnabled -> "LIMITER READY"
                            else -> "LIMITER OFF"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            telemetry.isClippingGuardActive -> AccentRose
                            telemetry.gainReductionDb > 0.3f -> AccentAmber
                            limiterEnabled -> AccentEmerald
                            else -> TextMuted
                        }
                    )
                }
            }

            VuBarRow(label = "L", peak = animL, rms = animRms, dbValue = telemetry.peakLeftDb)
            VuBarRow(label = "R", peak = animR, rms = animRms, dbValue = telemetry.peakRightDb)
        }
    }
}

@Composable
private fun VuBarRow(
    label: String,
    peak: Float,
    rms: Float,
    dbValue: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary,
            modifier = Modifier.width(12.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(CircleShape)
        ) {
            val w = size.width
            val h = size.height
            val r = h / 2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                cornerRadius = CornerRadius(r, r)
            )

            // Segmented gradient bar (Emerald -> Amber -> Rose)
            val fillW = (w * peak).coerceIn(0f, w)
            if (fillW > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        0.0f to AccentEmerald,
                        0.68f to AccentEmerald,
                        0.84f to AccentAmber,
                        1.0f to AccentRose
                    ),
                    size = Size(fillW, h),
                    cornerRadius = CornerRadius(r, r)
                )
            }

            // RMS white marker tick
            val rmsX = (w * rms).coerceIn(1f, w - 1f)
            if (rms > 0.03f) {
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(rmsX, 0f),
                    end = Offset(rmsX, h),
                    strokeWidth = 1.6.dp.toPx()
                )
            }
        }
        Text(
            text = if (dbValue <= -59f) "-∞" else String.format("%+.0f", dbValue),
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.5.sp,
            color = if (dbValue > -1.5f) AccentRose else TextMuted,
            textAlign = TextAlign.End,
            modifier = Modifier.width(26.dp)
        )
    }
}

@Composable
private fun InteractiveEqCurveCanvas(
    bandsDb: List<Float>,
    preampDb: Float,
    enabled: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    onBandAdjust: (Int, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    fun updateFromTouch(offset: Offset, width: Float, height: Float) {
        val padX = 16f
        val usableW = (width - padX * 2f).coerceAtLeast(1f)
        val fracX = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
        val idx = (fracX * (EQ_BAND_COUNT - 1)).roundToInt().coerceIn(0, EQ_BAND_COUNT - 1)
        val fracY = (1f - (offset.y / height.coerceAtLeast(1f))).coerceIn(0f, 1f)
        val db = (fracY * 24f - 12f).coerceIn(-12f, 12f)
        onBandAdjust(idx, db)
    }

    Canvas(
        modifier = modifier
            .pointerInput(enabled) {
                detectTapGestures { offset ->
                    updateFromTouch(offset, size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(enabled) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromTouch(change.position, size.width.toFloat(), size.height.toFloat())
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val padX = 14.dp.toPx()
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val midY = h * 0.5f

        // Subtle horizontal dB grid lines (+6, 0, -6)
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        listOf(0.25f, 0.75f).forEach { frac ->
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(0f, h * frac),
                end = Offset(w, h * frac),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
        }
        drawLine(
            color = SubtleBorderStrong,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.dp.toPx()
        )

        val points = (0 until EQ_BAND_COUNT).map { idx ->
            val rawDb = bandsDb.getOrElse(idx) { 0f } + preampDb * 0.35f
            val db = if (enabled) rawDb.coerceIn(-12f, 12f) else 0f
            val x = padX + (idx / (EQ_BAND_COUNT - 1).toFloat()) * usableW
            val y = midY - (db / 12f) * (h * 0.38f)
            Offset(x, y)
        }

        val curvePath = Path()
        val fillPath = Path()
        points.forEachIndexed { i, pt ->
            if (i == 0) {
                curvePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, midY)
                fillPath.lineTo(pt.x, pt.y)
            } else {
                val prev = points[i - 1]
                val cx = (prev.x + pt.x) * 0.5f
                curvePath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
                fillPath.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
            }
        }
        fillPath.lineTo(points.last().x, midY)
        fillPath.close()

        val activePrimary = if (enabled) primaryColor else TextMuted
        val activeSecondary = if (enabled) secondaryColor else TextMuted

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(
                    activePrimary.copy(alpha = if (enabled) 0.30f else 0.08f),
                    activeSecondary.copy(alpha = if (enabled) 0.08f else 0.02f)
                )
            )
        )
        // Soft under-glow stroke
        if (enabled) {
            drawPath(
                path = curvePath,
                brush = Brush.horizontalGradient(listOf(primaryColor.copy(alpha = 0.32f), secondaryColor.copy(alpha = 0.32f))),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        drawPath(
            path = curvePath,
            brush = Brush.horizontalGradient(listOf(activePrimary, activeSecondary)),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEachIndexed { idx, pt ->
            val nodeColor = if (enabled) {
                val frac = idx / (EQ_BAND_COUNT - 1).toFloat()
                if (frac < 0.5f) primaryColor else secondaryColor
            } else {
                TextMuted
            }
            if (enabled) {
                drawCircle(color = nodeColor.copy(alpha = 0.28f), radius = 6.dp.toPx(), center = pt)
            }
            drawCircle(color = if (enabled) Color.White else TextMuted, radius = 2.8.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun StudioVerticalFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val zeroFrac = ((0f - valueRange.start) / span).coerceIn(0f, 1f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    fun mapY(y: Float, height: Float): Float {
        val pad = 10f
        val usable = (height - pad * 2f).coerceAtLeast(1f)
        val frac = (1f - ((y - pad) / usable)).coerceIn(0f, 1f)
        return (valueRange.start + frac * span).coerceIn(valueRange.start, valueRange.endInclusive)
    }

    Canvas(
        modifier = modifier
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    onValueChange(mapY(offset.y, size.height.toFloat()))
                }
            }
            .pointerInput(valueRange) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    onValueChange(mapY(change.position.y, size.height.toFloat()))
                }
            }
    ) {
        val cx = size.width / 2f
        val pad = 8.dp.toPx()
        val topY = pad
        val bottomY = size.height - pad
        val usableH = (bottomY - topY).coerceAtLeast(1f)
        val trackW = 4.dp.toPx()

        val zeroY = bottomY - zeroFrac * usableH
        val thumbY = bottomY - norm * usableH

        // Background track slot
        drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(cx - trackW / 2f, topY),
            size = Size(trackW, usableH),
            cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
        )

        // Active glow fill from 0 dB centerline to thumb
        val fillTop = minOf(zeroY, thumbY)
        val fillBottom = maxOf(zeroY, thumbY)
        if (fillBottom - fillTop > 1f) {
            drawRoundRect(
                color = if (enabled) accentColor else TextMuted.copy(alpha = 0.5f),
                topLeft = Offset(cx - trackW / 2f, fillTop),
                size = Size(trackW, fillBottom - fillTop),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
            )
        }

        // Subtle 0 dB centerline tick
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(cx - 7.dp.toPx(), zeroY),
            end = Offset(cx + 7.dp.toPx(), zeroY),
            strokeWidth = 1.dp.toPx()
        )

        // Sleek rectangular glass fader cap
        val capW = 16.dp.toPx()
        val capH = 8.dp.toPx()
        drawRoundRect(
            color = if (enabled) accentColor.copy(alpha = 0.35f) else Color.Transparent,
            topLeft = Offset(cx - capW * 0.65f, thumbY - capH * 0.72f),
            size = Size(capW * 1.3f, capH * 1.44f),
            cornerRadius = CornerRadius(capH, capH)
        )
        drawRoundRect(
            color = if (enabled) Color.White else BgElevated,
            topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawLine(
            color = if (enabled) accentColor else TextMuted,
            start = Offset(cx - capW * 0.3f, thumbY),
            end = Offset(cx + capW * 0.3f, thumbY),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ReverbDecayBars(
    intensity: Float,
    mode: ReverbMode,
    enabled: Boolean,
    accentColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BgMain.copy(alpha = 0.58f))
    ) {
        val cy = size.height * 0.5f
        val startX = size.width * 0.08f
        val bars = when (mode) {
            ReverbMode.ROOM -> 5
            ReverbMode.STUDIO -> 7
            ReverbMode.HALL -> 10
            ReverbMode.AMBIENT -> 13
        }
        val activeColor = if (enabled) accentColor else TextMuted
        val span = (size.width * 0.84f) * (0.28f + intensity.coerceIn(0f, 1f) * 0.72f)
        for (i in 0 until bars) {
            val frac = i / (bars - 1).coerceAtLeast(1).toFloat()
            val x = startX + frac * span
            val alpha = if (enabled) (1f - frac * 0.74f) * (0.35f + intensity * 0.6f) else 0.16f
            val h = size.height * (0.76f - frac * 0.46f)
            drawLine(
                color = activeColor.copy(alpha = alpha.coerceIn(0.08f, 1f)),
                start = Offset(x, cy - h * 0.5f),
                end = Offset(x, cy + h * 0.5f),
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun StereoFieldVisual(
    width: Float,
    enabled: Boolean,
    accentColor: Color
) {
    val normWidth = (width / 2f).coerceIn(0f, 1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BgMain.copy(alpha = 0.58f))
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val spread = (size.width * 0.42f) * normWidth
        val col = if (enabled) accentColor else TextMuted

        // Stereo spread arc/wings
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    col.copy(alpha = if (enabled) 0.42f else 0.14f),
                    col.copy(alpha = if (enabled) 0.72f else 0.22f),
                    col.copy(alpha = if (enabled) 0.42f else 0.14f),
                    Color.Transparent
                ),
                startX = cx - spread - 12f,
                endX = cx + spread + 12f
            ),
            topLeft = Offset(cx - spread, cy - 4.dp.toPx()),
            size = Size((spread * 2f).coerceAtLeast(8.dp.toPx()), 8.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // L & R node markers
        drawCircle(color = if (enabled) col else TextMuted, radius = 3.5.dp.toPx(), center = Offset(cx - spread, cy))
        drawCircle(color = if (enabled) col else TextMuted, radius = 3.5.dp.toPx(), center = Offset(cx + spread, cy))
        // Center anchor dot
        drawCircle(color = Color.White.copy(alpha = if (enabled) 0.85f else 0.35f), radius = 2.dp.toPx(), center = Offset(cx, cy))
    }
}

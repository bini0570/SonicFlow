package com.example.ui.mixer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.ui.Hairline
import com.example.ui.HardwareSlider
import com.example.ui.HardwareSwitch
import com.example.ui.MonoTag
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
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
import com.example.ui.theme.SlateInk
import kotlin.math.abs
import kotlin.math.roundToInt

private val OrderedPresets = listOf(
    AudioEffectPreset.NORMAL to "NORMAL",
    AudioEffectPreset.STUDIO to "STUDIO",
    AudioEffectPreset.BASS to "BASS",
    AudioEffectPreset.VOCAL to "VOCAL",
    AudioEffectPreset.SLOW to "SLOW",
    AudioEffectPreset.SUPER_SLOW to "SUPER",
    AudioEffectPreset.NIGHTCORE to "NIGHTCORE",
    AudioEffectPreset.LOFI to "LO-FI"
)

private val NamedEqPresets = listOf(
    EqPreset.FLAT,
    EqPreset.BASS,
    EqPreset.VOCAL,
    EqPreset.CLUB,
    EqPreset.WARM,
    EqPreset.CINEMATIC,
    EqPreset.ACOUSTIC
)

private val SharpShape = RoundedCornerShape(3.dp)

@Composable
fun MixerScreen(
    effectsState: AudioEffectsState,
    telemetry: DspTelemetry,
    onRegisterTelemetry: () -> Unit,
    onUnregisterTelemetry: () -> Unit,
    onApplyPreset: (AudioEffectPreset) -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onSetEqBand: (Int, Float) -> Unit,
    onSetEqPreamp: (Float) -> Unit,
    onToggleBass: () -> Unit,
    onSetBass: (Float) -> Unit,
    onToggleWidener: () -> Unit,
    onSetWidth: (Float) -> Unit,
    onToggleClarity: () -> Unit,
    onSetClarity: (Float) -> Unit,
    onToggleReverb: () -> Unit,
    onSetReverbMode: (ReverbMode) -> Unit,
    onSetReverb: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onSetPitchLinked: (Boolean) -> Unit,
    onToggleLofi: () -> Unit,
    onSetLofi: (Float) -> Unit,
    onToggleHardcore: () -> Unit,
    onSetHardcore: (Float) -> Unit,
    onSetHardcoreDrive: (Float) -> Unit,
    onSetLimiter: (Boolean) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onRegisterTelemetry()
        onDispose { onUnregisterTelemetry() }
    }

    val haptic = LocalHapticFeedback.current
    val eqBands = if (effectsState.eqBandsDb.size == EQ_BAND_COUNT) {
        effectsState.eqBandsDb
    } else {
        List(EQ_BAND_COUNT) { i -> effectsState.eqBandsDb.getOrElse(i) { 0f } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBg)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 96.dp)
    ) {
        // 1. Top Hardware LED Meter Bar
        HardwareLedMeterBar(
            telemetry = telemetry,
            onReset = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onReset()
            }
        )

        // 2. Preset Rail
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(CarbonBg)
        ) {
            items(OrderedPresets, key = { it.first.name }) { (preset, label) ->
                MonoTag(
                    text = label,
                    active = effectsState.activePreset == preset,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onApplyPreset(preset)
                    }
                )
            }
        }
        Hairline()

        // 3. 10-Band EQ Rack Module
        EqRackModule(
            enabled = effectsState.eqEnabled,
            activePreset = effectsState.eqPreset,
            bandsDb = eqBands,
            preampDb = effectsState.eqPreampDb,
            onToggleEq = onToggleEq,
            onApplyEqPreset = onApplyEqPreset,
            onSetEqBand = onSetEqBand,
            onSetEqPreamp = onSetEqPreamp
        )

        Hairline()

        // 4. Hardware DSP Effect Modules (ZERO descriptions)
        Column(modifier = Modifier.fillMaxWidth().background(CarbonBg)) {
            EffectSliderModule(
                label = "BASS",
                valueText = "${(effectsState.bassIntensity * 100).roundToInt()}%",
                enabled = effectsState.bassBoostEnabled,
                value = effectsState.bassIntensity,
                onToggle = onToggleBass,
                onValueChange = onSetBass
            )
            Hairline()

            EffectSliderModule(
                label = "WIDTH",
                valueText = "${(effectsState.stereoWidth * 100).roundToInt()}%",
                enabled = effectsState.stereoWidenerEnabled,
                value = effectsState.stereoWidth,
                valueRange = 0f..2f,
                onToggle = onToggleWidener,
                onValueChange = onSetWidth
            )
            Hairline()

            EffectSliderModule(
                label = "CLARITY",
                valueText = "${(effectsState.clarityIntensity * 100).roundToInt()}%",
                enabled = effectsState.clarityEnabled,
                value = effectsState.clarityIntensity,
                onToggle = onToggleClarity,
                onValueChange = onSetClarity
            )
            Hairline()

            // REVERB + 4 mode tags
            ReverbModule(
                enabled = effectsState.reverbEnabled,
                mode = effectsState.reverbMode,
                intensity = effectsState.reverbIntensity,
                onToggle = onToggleReverb,
                onSelectMode = onSetReverbMode,
                onValueChange = onSetReverb
            )
            Hairline()

            // SPEED + PITCH + LINK
            SpeedPitchModule(
                speed = effectsState.speed,
                pitch = effectsState.pitch,
                linked = effectsState.pitchLinkedToSpeed,
                onSetSpeed = onSetSpeed,
                onSetPitch = onSetPitch,
                onSetLinked = onSetPitchLinked
            )
            Hairline()

            EffectSliderModule(
                label = "LO-FI",
                valueText = "${(effectsState.lofiIntensity * 100).roundToInt()}%",
                enabled = effectsState.lofiEnabled,
                value = effectsState.lofiIntensity,
                onToggle = onToggleLofi,
                onValueChange = onSetLofi
            )
            Hairline()

            // HARDCORE (INT + DRIVE)
            HardcoreModule(
                enabled = effectsState.hardcoreEnabled,
                intensity = effectsState.hardcoreIntensity,
                drive = effectsState.hardcoreDrive,
                onToggle = onToggleHardcore,
                onSetIntensity = onSetHardcore,
                onSetDrive = onSetHardcoreDrive
            )
            Hairline()

            // LIMITER
            LimiterModule(
                enabled = effectsState.limiterEnabled,
                gainReductionDb = telemetry.gainReductionDb,
                isClippingGuard = telemetry.isClippingGuardActive,
                onToggle = onSetLimiter
            )
            Hairline()
        }
    }
}

@Composable
private fun HardwareLedMeterBar(
    telemetry: DspTelemetry,
    onReset: () -> Unit
) {
    val leftAnim by animateFloatAsState(
        targetValue = dbToNormalized(telemetry.peakLeftDb),
        animationSpec = tween(durationMillis = 70),
        label = "vu_l"
    )
    val rightAnim by animateFloatAsState(
        targetValue = dbToNormalized(telemetry.peakRightDb),
        animationSpec = tween(durationMillis = 70),
        label = "vu_r"
    )
    val grActive = telemetry.isClippingGuardActive || telemetry.gainReductionDb < -0.2f
    val rmsText = if (telemetry.rmsDb <= -59f) "--.-" else String.format("%.1f", telemetry.rmsDb)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                LedStripRow(channel = "L", level = leftAnim)
                LedStripRow(channel = "R", level = rightAnim)
            }

            Surface(
                shape = SharpShape,
                color = CarbonRaised,
                border = BorderStroke(1.dp, CarbonLineStrong),
                modifier = Modifier.clickable(onClick = onReset)
            ) {
                Text(
                    text = "RESET",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = BoneInk,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "RMS $rmsText dB",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                    color = PewterInk
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (grActive) SignalRed else SlateInk.copy(alpha = 0.4f))
                    )
                    Text(
                        text = if (grActive) String.format("GR %.1f", telemetry.gainReductionDb) else "GR",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                        color = if (grActive) SignalRed else SlateInk
                    )
                }
            }
            Text(
                text = "24-SEG",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = SlateInk
            )
        }
    }
    Hairline()
}

@Composable
private fun LedStripRow(channel: String, level: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = channel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFont,
                fontWeight = FontWeight.Bold
            ),
            color = PewterInk,
            modifier = Modifier.width(10.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val segments = 24
            val gap = 2.dp.toPx()
            val segW = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(1f)
            val litCount = (level.coerceIn(0f, 1f) * segments).roundToInt()

            for (i in 0 until segments) {
                val baseColor = when {
                    i < 15 -> AccentEmerald
                    i < 20 -> AccentAmber
                    else -> SignalRed
                }
                val color = if (i < litCount) baseColor else CarbonLine
                drawRect(
                    color = color,
                    topLeft = Offset(i * (segW + gap), 0f),
                    size = Size(segW, size.height)
                )
            }
        }
    }
}

@Composable
private fun EqRackModule(
    enabled: Boolean,
    activePreset: EqPreset,
    bandsDb: List<Float>,
    preampDb: Float,
    onToggleEq: (Boolean) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onSetEqBand: (Int, Float) -> Unit,
    onSetEqPreamp: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonSurface)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header: EQ + Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "EQ",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (enabled) BoneInk else PewterInk
                )
                MonoTag(
                    text = "10-BAND",
                    active = false
                )
                if (activePreset == EqPreset.CUSTOM && enabled) {
                    MonoTag(text = "CUSTOM", active = true)
                }
            }
            HardwareSwitch(checked = enabled, onCheckedChange = onToggleEq)
        }

        // EQ Preset Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NamedEqPresets.forEach { preset ->
                MonoTag(
                    text = preset.label.uppercase(),
                    active = enabled && activePreset == preset,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onApplyEqPreset(preset)
                    }
                )
            }
        }

        // Interactive Drag-to-Sculpt Curve Canvas
        EqCurveCanvas(
            bandsDb = bandsDb,
            enabled = enabled,
            accent = accent,
            onSetBand = onSetEqBand
        )

        // 10 Vertical Fader Sliders
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CarbonBg, SharpShape)
                .border(1.dp, CarbonLine, SharpShape)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 0 until EQ_BAND_COUNT) {
                VerticalEqFader(
                    label = EQ_BAND_LABELS.getOrElse(i) { "$i" },
                    db = bandsDb.getOrElse(i) { 0f },
                    enabled = enabled,
                    accent = accent,
                    onValueChange = { onSetEqBand(i, it) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // PREAMP Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "PREAMP",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold
                ),
                color = if (enabled) BoneInk else SlateInk,
                modifier = Modifier
                    .width(56.dp)
                    .clickable { onSetEqPreamp(0f) }
            )
            HardwareSlider(
                value = preampDb,
                onValueChange = onSetEqPreamp,
                valueRange = -6f..6f,
                accent = if (enabled) accent else SlateInk,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatDb(preampDb),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = if (enabled) BoneInk else SlateInk,
                textAlign = TextAlign.End,
                modifier = Modifier.width(48.dp)
            )
        }
    }
}

@Composable
private fun EqCurveCanvas(
    bandsDb: List<Float>,
    enabled: Boolean,
    accent: Color,
    onSetBand: (Int, Float) -> Unit
) {
    val currentOnSetBand by rememberUpdatedState(onSetBand)
    val strokeColor = if (enabled) accent else SlateInk

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(SharpShape)
            .background(CarbonBg)
            .border(1.dp, if (enabled) CarbonLineStrong else CarbonLine, SharpShape)
            .pointerInput(Unit) {
                fun yToDb(y: Float): Float {
                    val padY = 12.dp.toPx()
                    val usable = (size.height - padY * 2f).coerceAtLeast(1f)
                    val norm = ((y - padY) / usable).coerceIn(0f, 1f)
                    return ((0.5f - norm) * 24f).coerceIn(-12f, 12f)
                }

                fun xToBandFloat(x: Float): Float {
                    val padX = 14.dp.toPx()
                    val usable = (size.width - padX * 2f).coerceAtLeast(1f)
                    return (((x - padX) / usable) * (EQ_BAND_COUNT - 1)).coerceIn(0f, (EQ_BAND_COUNT - 1).toFloat())
                }

                detectTapGestures { offset ->
                    val band = xToBandFloat(offset.x).roundToInt().coerceIn(0, EQ_BAND_COUNT - 1)
                    currentOnSetBand(band, yToDb(offset.y))
                }
            }
            .pointerInput(Unit) {
                var lastBand = -1
                var lastDb = 0f

                fun yToDb(y: Float): Float {
                    val padY = 12.dp.toPx()
                    val usable = (size.height - padY * 2f).coerceAtLeast(1f)
                    val norm = ((y - padY) / usable).coerceIn(0f, 1f)
                    return ((0.5f - norm) * 24f).coerceIn(-12f, 12f)
                }

                fun xToBand(x: Float): Int {
                    val padX = 14.dp.toPx()
                    val usable = (size.width - padX * 2f).coerceAtLeast(1f)
                    val frac = ((x - padX) / usable).coerceIn(0f, 1f)
                    return (frac * (EQ_BAND_COUNT - 1)).roundToInt().coerceIn(0, EQ_BAND_COUNT - 1)
                }

                detectDragGestures(
                    onDragStart = { start ->
                        lastBand = xToBand(start.x)
                        lastDb = yToDb(start.y)
                        currentOnSetBand(lastBand, lastDb)
                    },
                    onDragEnd = { lastBand = -1 },
                    onDragCancel = { lastBand = -1 },
                    onDrag = { change, _ ->
                        change.consume()
                        val b = xToBand(change.position.x)
                        val db = yToDb(change.position.y)
                        if (lastBand in 0 until EQ_BAND_COUNT && abs(b - lastBand) > 1) {
                            val step = if (b > lastBand) 1 else -1
                            val steps = abs(b - lastBand)
                            var cur = lastBand + step
                            var i = 1
                            while (i <= steps) {
                                val t = i.toFloat() / steps.toFloat()
                                currentOnSetBand(cur, lastDb + (db - lastDb) * t)
                                cur += step
                                i++
                            }
                        } else {
                            currentOnSetBand(b, db)
                        }
                        lastBand = b
                        lastDb = db
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = 14.dp.toPx()
            val padY = 12.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
            val zeroY = padY + usableH * 0.5f

            // Horizontal dB gridlines (+12, +6, 0, -6, -12)
            for (step in 0..4) {
                val gy = padY + usableH * (step / 4f)
                val isZero = step == 2
                drawLine(
                    color = if (isZero) CarbonLineStrong else CarbonLine,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = if (isZero) 1.5.dp.toPx() else 1.dp.toPx()
                )
            }

            // Vertical band gridlines
            val points = List(EQ_BAND_COUNT) { i ->
                val bx = padX + usableW * (i.toFloat() / (EQ_BAND_COUNT - 1))
                val db = bandsDb.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
                val by = padY + usableH * (0.5f - db / 24f)
                drawLine(
                    color = CarbonLine.copy(alpha = 0.65f),
                    start = Offset(bx, 0f),
                    end = Offset(bx, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                Offset(bx, by)
            }

            // Smooth cubic curve path
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) * 0.5f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            // Flat subtle fill between curve and 0 dB baseline
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, zeroY)
                lineTo(points.first().x, zeroY)
                close()
            }
            drawPath(
                path = fillPath,
                color = strokeColor.copy(alpha = if (enabled) 0.14f else 0.05f)
            )

            // Crisp curve glow underlay
            if (enabled) {
                drawPath(
                    path = linePath,
                    color = strokeColor.copy(alpha = 0.25f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Square)
                )
            }

            // Main curve line
            drawPath(
                path = linePath,
                color = strokeColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square)
            )

            // Square node markers
            val nodeSize = 6.dp.toPx()
            points.forEach { pt ->
                drawRect(
                    color = if (enabled) BoneInk else PewterInk,
                    topLeft = Offset(pt.x - nodeSize / 2f, pt.y - nodeSize / 2f),
                    size = Size(nodeSize, nodeSize)
                )
                drawRect(
                    color = strokeColor,
                    topLeft = Offset(pt.x - nodeSize / 2f, pt.y - nodeSize / 2f),
                    size = Size(nodeSize, nodeSize),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Minimal corner scale markers
        Text(
            text = "+12",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont, fontSize = 8.sp),
            color = SlateInk,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 2.dp)
        )
        Text(
            text = "0",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont, fontSize = 8.sp),
            color = PewterInk,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)
        )
        Text(
            text = "-12",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont, fontSize = 8.sp),
            color = SlateInk,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 4.dp, bottom = 2.dp)
        )
    }
}

@Composable
private fun VerticalEqFader(
    label: String,
    db: Float,
    enabled: Boolean,
    accent: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val clamped = db.coerceIn(-12f, 12f)
    val activeColor = if (enabled) accent else SlateInk

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = formatShortDb(clamped),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFont,
                fontSize = 8.sp,
                letterSpacing = 0.sp
            ),
            color = if (enabled && abs(clamped) >= 0.1f) BoneInk else SlateInk,
            maxLines = 1
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .pointerInput(Unit) {
                    fun yToDb(y: Float): Float {
                        val pad = 8.dp.toPx()
                        val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                        val norm = ((y - pad) / usable).coerceIn(0f, 1f)
                        return ((0.5f - norm) * 24f).coerceIn(-12f, 12f)
                    }
                    detectTapGestures(
                        onTap = { currentOnValueChange(yToDb(it.y)) },
                        onDoubleTap = { currentOnValueChange(0f) }
                    )
                }
                .pointerInput(Unit) {
                    fun yToDb(y: Float): Float {
                        val pad = 8.dp.toPx()
                        val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                        val norm = ((y - pad) / usable).coerceIn(0f, 1f)
                        return ((0.5f - norm) * 24f).coerceIn(-12f, 12f)
                    }
                    detectDragGestures { change, _ ->
                        change.consume()
                        currentOnValueChange(yToDb(change.position.y))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pad = 8.dp.toPx()
                val usable = (size.height - pad * 2f).coerceAtLeast(1f)
                val zeroY = pad + usable * 0.5f
                val valY = pad + usable * (0.5f - clamped / 24f)

                // Recessed slot
                val slotW = 3.dp.toPx()
                drawRect(
                    color = CarbonLineStrong,
                    topLeft = Offset(cx - slotW / 2f, pad),
                    size = Size(slotW, usable)
                )

                // Tick marks
                for (t in 0..8) {
                    val ty = pad + usable * (t / 8f)
                    val major = t == 4 || t == 0 || t == 8
                    val tw = if (major) 10.dp.toPx() else 6.dp.toPx()
                    drawLine(
                        color = if (t == 4) PewterInk else CarbonLine,
                        start = Offset(cx - tw, ty),
                        end = Offset(cx - slotW - 1.dp.toPx(), ty),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = if (t == 4) PewterInk else CarbonLine,
                        start = Offset(cx + slotW + 1.dp.toPx(), ty),
                        end = Offset(cx + tw, ty),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Active fill from 0 dB center to thumb
                val topY = minOf(zeroY, valY)
                val fillH = abs(zeroY - valY)
                if (fillH > 0.5f) {
                    drawRect(
                        color = activeColor,
                        topLeft = Offset(cx - slotW / 2f, topY),
                        size = Size(slotW, fillH)
                    )
                }

                // Machined fader cap
                val capW = 16.dp.toPx()
                val capH = 7.dp.toPx()
                drawRect(
                    color = if (enabled) BoneInk else PewterInk,
                    topLeft = Offset(cx - capW / 2f, valY - capH / 2f),
                    size = Size(capW, capH)
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFont,
                fontSize = 9.sp,
                letterSpacing = 0.sp
            ),
            color = if (enabled) PewterInk else SlateInk,
            maxLines = 1
        )
    }
}

@Composable
private fun EffectSliderModule(
    label: String,
    valueText: String,
    enabled: Boolean,
    value: Float,
    onToggle: () -> Unit,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (enabled) CarbonSurface else CarbonBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                    color = if (enabled) BoneInk else PewterInk
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                    color = if (enabled) accent else SlateInk
                )
            }
            HardwareSwitch(
                checked = enabled,
                onCheckedChange = { onToggle() }
            )
        }
        HardwareSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            accent = if (enabled) accent else SlateInk
        )
    }
}

@Composable
private fun ReverbModule(
    enabled: Boolean,
    mode: ReverbMode,
    intensity: Float,
    onToggle: () -> Unit,
    onSelectMode: (ReverbMode) -> Unit,
    onValueChange: (Float) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (enabled) CarbonSurface else CarbonBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "REVERB",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                    color = if (enabled) BoneInk else PewterInk
                )
                Text(
                    text = "${(intensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                    color = if (enabled) accent else SlateInk
                )
            }
            HardwareSwitch(
                checked = enabled,
                onCheckedChange = { onToggle() }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReverbMode.entries.forEach { m ->
                MonoTag(
                    text = m.label.uppercase(),
                    active = enabled && mode == m,
                    onClick = { onSelectMode(m) }
                )
            }
        }

        HardwareSlider(
            value = intensity,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            accent = if (enabled) accent else SlateInk
        )
    }
}

@Composable
private fun SpeedPitchModule(
    speed: Float,
    pitch: Float,
    linked: Boolean,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onSetLinked: (Boolean) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val activeSpeed = abs(speed - 1.0f) >= 0.015f
    val activePitch = abs(pitch - 1.0f) >= 0.015f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (activeSpeed || activePitch) CarbonSurface else CarbonBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // SPEED
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable { onSetSpeed(1.0f) }
                ) {
                    Text(
                        text = "SPEED",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                        color = if (activeSpeed) BoneInk else PewterInk
                    )
                    Text(
                        text = String.format("%.2fX", speed),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                        color = if (activeSpeed) accent else SlateInk
                    )
                }
                MonoTag(
                    text = "LINK",
                    active = linked,
                    onClick = { onSetLinked(!linked) }
                )
            }
            HardwareSlider(
                value = speed,
                onValueChange = onSetSpeed,
                valueRange = 0.50f..1.50f,
                accent = if (activeSpeed) accent else SlateInk
            )
        }

        // PITCH
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.clickable { onSetPitch(1.0f) }
            ) {
                Text(
                    text = "PITCH",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                    color = if (activePitch) BoneInk else PewterInk
                )
                Text(
                    text = String.format("%.2fX", pitch),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                    color = if (activePitch) accent else SlateInk
                )
            }
            HardwareSlider(
                value = pitch,
                onValueChange = onSetPitch,
                valueRange = 0.50f..1.50f,
                accent = if (activePitch) accent else SlateInk
            )
        }
    }
}

@Composable
private fun HardcoreModule(
    enabled: Boolean,
    intensity: Float,
    drive: Float,
    onToggle: () -> Unit,
    onSetIntensity: (Float) -> Unit,
    onSetDrive: (Float) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (enabled) CarbonSurface else CarbonBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "HARDCORE",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                color = if (enabled) BoneInk else PewterInk
            )
            HardwareSwitch(
                checked = enabled,
                onCheckedChange = { onToggle() }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "INT",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = if (enabled) PewterInk else SlateInk,
                modifier = Modifier.width(38.dp)
            )
            HardwareSlider(
                value = intensity,
                onValueChange = onSetIntensity,
                valueRange = 0f..1f,
                accent = if (enabled) accent else SlateInk,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(intensity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = if (enabled) accent else SlateInk,
                textAlign = TextAlign.End,
                modifier = Modifier.width(36.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "DRIVE",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = if (enabled) PewterInk else SlateInk,
                modifier = Modifier.width(38.dp)
            )
            HardwareSlider(
                value = drive,
                onValueChange = onSetDrive,
                valueRange = 0f..1f,
                accent = if (enabled) SignalRed else SlateInk,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(drive * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = if (enabled) SignalRed else SlateInk,
                textAlign = TextAlign.End,
                modifier = Modifier.width(36.dp)
            )
        }
    }
}

@Composable
private fun LimiterModule(
    enabled: Boolean,
    gainReductionDb: Float,
    isClippingGuard: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val grActive = isClippingGuard || gainReductionDb < -0.2f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (enabled) CarbonSurface else CarbonBg)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "LIMITER",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                color = if (enabled) BoneInk else PewterInk
            )
            MonoTag(
                text = if (grActive) String.format("GR %.1f", gainReductionDb) else if (enabled) "ON" else "OFF",
                active = grActive,
                accent = if (grActive) SignalRed else MaterialTheme.colorScheme.primary
            )
        }
        HardwareSwitch(checked = enabled, onCheckedChange = onToggle)
    }
}

private fun dbToNormalized(db: Float): Float =
    ((db + 60f) / 60f).coerceIn(0f, 1f)

private fun formatDb(db: Float): String =
    if (abs(db) < 0.05f) "0.0dB" else String.format("%+.1fdB", db)

private fun formatShortDb(db: Float): String =
    if (abs(db) < 0.05f) "0.0" else String.format("%+.1f", db)

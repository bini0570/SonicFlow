package com.example.ui.studio

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StudioEffectsState
import com.example.model.StudioUiState
import com.example.model.formatDuration
import com.example.ui.CleanCard
import com.example.ui.ForestHeroCard
import com.example.ui.HardwareVerticalFader
import com.example.ui.PrimaryPillButton
import com.example.ui.SectionHeader
import com.example.ui.VelvetSlider
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors
import com.example.ui.theme.cyanPillBrush
import java.util.Locale
import kotlin.math.abs

private val CyanHighlight = Color(0xFF63F0FF)
private val CyanShadow = Color(0xFF0E96C7)

@Composable
fun StudioScreen(
    state: StudioUiState,
    onBack: () -> Unit,
    onImportAudio: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onReverbChange: (Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onDeepBassChange: (Float) -> Unit,
    onEchoChange: (Float) -> Unit,
    onResetEffects: () -> Unit,
    onConvertAudio: () -> Unit,
    onCancelExport: () -> Unit,
    onDownloadAudio: () -> Unit,
    bottomContentPadding: Dp = 94.dp
) {
    val colors = SonicColors.current
    val hasAudio = state.importedUriString != null
    val durationMs = state.durationMs.coerceAtLeast(1L)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubMs by remember { mutableFloatStateOf(0f) }
    val displayPosMs = if (isScrubbing) scrubMs.toLong() else state.positionMs.coerceIn(0L, durationMs)
    val progress = if (hasAudio && state.durationMs > 0L) {
        (displayPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Pro Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.lineStrong),
                shadowElevation = 2.dp
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.48f))
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(colors.accent.copy(alpha = 0.22f), colors.accent.copy(alpha = 0.08f))
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "PRO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = if (colors.isDark) CyanHighlight else colors.primary
                        )
                    }
                }
            }
            PrimaryPillButton(
                text = "Import",
                icon = Icons.Rounded.FileOpen,
                isAccent = !hasAudio,
                enabled = !state.isExporting,
                onClick = onImportAudio,
                modifier = Modifier.testTag("studio_import_button")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("studio_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 2.dp,
                bottom = bottomContentPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Flagship Hero Waveform Console
            item(key = "studio_deck") {
                StudioHeroConsole(
                    state = state,
                    hasAudio = hasAudio,
                    displayPosMs = displayPosMs,
                    durationMs = durationMs,
                    progress = progress,
                    onScrub = { value ->
                        isScrubbing = true
                        scrubMs = value
                    },
                    onScrubFinished = {
                        onSeekTo(scrubMs.toLong())
                        isScrubbing = false
                    },
                    onSeekTo = onSeekTo,
                    onPlay = onPlay,
                    onPause = onPause,
                    onStop = onStop,
                    onResetEffects = onResetEffects
                )
            }

            // 2. Mastering Effects Rack (5-channel vertical hardware faders)
            item(key = "studio_effects") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Effects")
                    CleanCard(
                        cornerRadius = 24.dp,
                        borderColor = colors.lineStrong,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp)
                    ) {
                        val fx = state.effects
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            HardwareVerticalFader(
                                label = "Reverb",
                                valueText = "${(fx.reverb * 100).toInt()}%",
                                value = fx.reverb,
                                valueRange = 0f..1f,
                                activeTint = colors.primaryBright,
                                isActive = fx.reverb >= 0.01f,
                                highlightCenterTick = false,
                                onValueChange = onReverbChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            HardwareVerticalFader(
                                label = "Bass Boost",
                                valueText = "${(fx.bassBoost * 100).toInt()}%",
                                value = fx.bassBoost,
                                valueRange = 0f..1f,
                                activeTint = colors.accent,
                                isActive = fx.bassBoost >= 0.01f,
                                highlightCenterTick = false,
                                onValueChange = onBassBoostChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            HardwareVerticalFader(
                                label = "Deep Bass",
                                valueText = "${(fx.deepBass * 100).toInt()}%",
                                value = fx.deepBass,
                                valueRange = 0f..1f,
                                activeTint = if (colors.isDark) CyanHighlight else colors.accent,
                                isActive = fx.deepBass >= 0.01f,
                                highlightCenterTick = false,
                                onValueChange = onDeepBassChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            HardwareVerticalFader(
                                label = "Echo",
                                valueText = "${(fx.echo * 100).toInt()}%",
                                value = fx.echo,
                                valueRange = 0f..1f,
                                activeTint = colors.primaryBright,
                                isActive = fx.echo >= 0.01f,
                                highlightCenterTick = false,
                                onValueChange = onEchoChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            HardwareVerticalFader(
                                label = "Speed",
                                valueText = String.format(Locale.US, "%.2fx", fx.speed),
                                value = fx.speed,
                                valueRange = 0.40f..1.80f,
                                activeTint = if (colors.isDark) CyanHighlight else colors.accent,
                                isActive = abs(fx.speed - 1.00f) >= 0.01f,
                                highlightCenterTick = false,
                                detentValue = 1.00f,
                                onValueChange = onSpeedChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            // 3. Convert / Cancel / Download Audio
            item(key = "studio_export") {
                when {
                    state.isExporting -> {
                        val isSaving = state.isSaving
                        CleanCard(
                            cornerRadius = 22.dp,
                            borderColor = colors.accent.copy(alpha = 0.42f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isSaving) "Downloading" else "Converting",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = if (isSaving && state.convertedSizeBytes > 0L) {
                                            "M4A · ${formatFileSize(state.convertedSizeBytes)}"
                                        } else {
                                            "M4A · 192 kbps"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = colors.inkMuted
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = colors.accentSoft,
                                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "${(state.exportProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (colors.isDark) CyanHighlight else colors.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { state.exportProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = colors.accent,
                                trackColor = colors.surfaceMuted,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.lineStrong),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tactilePress(
                                        enabled = true,
                                        pressedScale = 0.96f,
                                        onClick = onCancelExport
                                    )
                                    .testTag("studio_cancel_export_button")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = colors.ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                    }

                    state.isConvertedReady -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (colors.isDark) CyanHighlight else colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Converted M4A ready",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.ink
                                    )
                                }
                                Text(
                                    text = formatFileSize(state.convertedSizeBytes),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.inkMuted
                                )
                            }
                            PrimaryPillButton(
                                text = "Download",
                                icon = Icons.Rounded.Download,
                                isAccent = true,
                                enabled = true,
                                onClick = onDownloadAudio,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("studio_download_button")
                            )
                        }
                    }

                    else -> {
                        PrimaryPillButton(
                            text = "Convert Audio",
                            icon = Icons.Rounded.Sync,
                            isAccent = true,
                            enabled = hasAudio,
                            onClick = onConvertAudio,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("studio_convert_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioHeroConsole(
    state: StudioUiState,
    hasAudio: Boolean,
    displayPosMs: Long,
    durationMs: Long,
    progress: Float,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onResetEffects: () -> Unit
) {
    val colors = SonicColors.current
    val varispeedActive = abs(state.effects.speed - 1.00f) >= 0.01f
    val activeFxCount = countActiveEffects(state.effects)
    val readout = formatVarispeedReadout(state.effects)

    ForestHeroCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.shadow(
            elevation = if (colors.isDark) 10.dp else 6.dp,
            shape = RoundedCornerShape(22.dp),
            ambientColor = colors.heroEnd,
            spotColor = colors.heroEnd
        )
    ) {
        // Track Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                colors.accent.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.06f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(CyanHighlight.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))
                        ),
                        shape = RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = CyanHighlight,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = if (hasAudio) state.songName else "No Audio",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.heroInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (hasAudio) formatDuration(state.durationMs) else "00:00",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.heroInkSecondary
                    )
                    if (activeFxCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(CyanHighlight.copy(alpha = 0.7f))
                        )
                        Text(
                            text = "$activeFxCount FX",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyanHighlight
                        )
                    }
                }
            }
            // Live Linked Varispeed Telemetry Pill
            Surface(
                shape = CircleShape,
                color = if (varispeedActive) colors.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (varispeedActive) CyanHighlight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
                )
            ) {
                Text(
                    text = readout,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (varispeedActive) CyanHighlight else colors.heroInkSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Compact Recessed Pro Waveform Display Bay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.36f),
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.36f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            CyanHighlight.copy(alpha = 0.26f),
                            Color.White.copy(alpha = 0.06f),
                            CyanHighlight.copy(alpha = 0.16f)
                        )
                    ),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (state.isAnalyzingWaveform) {
                CircularProgressIndicator(
                    color = CyanHighlight,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                StudioWaveformCanvas(
                    peaks = state.waveformPeaks,
                    progress = progress,
                    activeColor = CyanHighlight,
                    activeShadowColor = CyanShadow,
                    inactiveColor = colors.sageBar.copy(alpha = 0.58f),
                    enabled = hasAudio && state.durationMs > 0L,
                    onSeekFraction = { frac ->
                        if (hasAudio && state.durationMs > 0L) {
                            onSeekTo((frac * state.durationMs).toLong())
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Inline Precision Scrub Slider with flanking tabular timestamps
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formatDuration(if (hasAudio) displayPosMs else 0L),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (hasAudio) colors.heroInk else colors.heroInkSecondary
            )
            VelvetSlider(
                value = if (hasAudio) displayPosMs.toFloat() else 0f,
                onValueChange = onScrub,
                onValueChangeFinished = onScrubFinished,
                valueRange = 0f..durationMs.toFloat(),
                enabled = hasAudio && state.durationMs > 0L,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatDuration(if (hasAudio) state.durationMs else 0L),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = colors.heroInkSecondary
            )
        }

        // Compact Machined Transport Controls: Stop | Play/Pause | Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioTransportOrb(
                icon = Icons.Rounded.Stop,
                contentDescription = "Stop",
                enabled = hasAudio,
                onClick = onStop,
                modifier = Modifier.testTag("studio_stop_button")
            )

            StudioPrimaryPlayButton(
                isPlaying = state.isPlaying,
                enabled = hasAudio,
                onClick = { if (state.isPlaying) onPause() else onPlay() },
                modifier = Modifier.testTag("studio_play_pause_button")
            )

            StudioTransportOrb(
                icon = Icons.Rounded.RestartAlt,
                contentDescription = "Reset",
                enabled = !state.effects.isFlat,
                onClick = onResetEffects,
                modifier = Modifier.testTag("studio_reset_button")
            )
        }
    }
}

@Composable
private fun StudioTransportOrb(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    Box(
        modifier = modifier
            .size(48.dp)
            .tactilePress(enabled = enabled, pressedScale = 0.90f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.30f else 0.10f),
                        Color.White.copy(alpha = if (enabled) 0.08f else 0.03f)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (enabled) 0.18f else 0.07f),
                                Color.White.copy(alpha = if (enabled) 0.08f else 0.03f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = colors.heroInk.copy(alpha = if (enabled) 1f else 0.38f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioPrimaryPlayButton(
    isPlaying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonicColors.current
    val pulseScale = if (isPlaying && enabled) {
        val transition = rememberInfiniteTransition(label = "studioPlayPulse")
        val value by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "studioPlayPulseScale"
        )
        value
    } else {
        1.0f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(56.dp)
    ) {
        if (enabled) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                colors.accent.copy(alpha = if (isPlaying) 0.42f else 0.24f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Surface(
            modifier = modifier
                .size(48.dp)
                .tactilePress(enabled = enabled, pressedScale = 0.90f, onClick = onClick),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.72f else 0.16f),
                        colors.neonCyan.copy(alpha = if (enabled) 0.55f else 0.08f)
                    )
                )
            ),
            shadowElevation = if (enabled) 8.dp else 0.dp
        ) {
            Box(
                modifier = Modifier.background(
                    if (enabled) {
                        cyanPillBrush()
                    } else {
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.08f))
                        )
                    }
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = if (enabled) Color.White else colors.heroInk.copy(alpha = 0.42f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun StudioWaveformCanvas(
    peaks: List<Float>,
    progress: Float,
    activeColor: Color,
    activeShadowColor: Color,
    inactiveColor: Color,
    enabled: Boolean,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val displayPeaks = remember(peaks) {
        if (peaks.isNotEmpty()) peaks else List(76) { i ->
            val wave = kotlin.math.sin(i * 0.38).toFloat()
            0.12f + abs(wave) * 0.14f
        }
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onSeekFraction((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeekFraction((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            }
    ) {
        val count = displayPeaks.size
        if (count <= 0) return@Canvas
        val slot = size.width / count
        val barWidth = (slot * 0.56f).coerceAtLeast(1.8f)
        val xOffset = (slot - barWidth) / 2f
        val midY = size.height / 2f
        val playedX = size.width * progress.coerceIn(0f, 1f)

        // Subtle console center baseline
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )

        // Vertical meter tick marks at quarters
        for (q in 1..3) {
            val qx = size.width * (q / 4f)
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(qx, 4.dp.toPx()),
                end = Offset(qx, size.height - 4.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }

        val activeBrush = Brush.verticalGradient(
            colors = listOf(activeColor, activeShadowColor, activeColor),
            startY = 0f,
            endY = size.height
        )

        for (i in 0 until count) {
            val amp = displayPeaks[i].coerceIn(0.08f, 1f)
            val barH = (size.height * amp).coerceAtLeast(4.dp.toPx())
            val x = i * slot + xOffset
            val isPlayed = x + barWidth * 0.5f <= playedX && peaks.isNotEmpty()
            if (isPlayed) {
                drawRoundRect(
                    brush = activeBrush,
                    topLeft = Offset(x, midY - barH / 2f),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            } else {
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(x, midY - barH / 2f),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        if (peaks.isNotEmpty() && progress > 0f) {
            // Soft glow halo around playhead
            drawLine(
                color = activeColor.copy(alpha = 0.34f),
                start = Offset(playedX, 0f),
                end = Offset(playedX, size.height),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Crisp playhead needle
            drawLine(
                color = Color.White.copy(alpha = 0.94f),
                start = Offset(playedX, 0f),
                end = Offset(playedX, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Playhead end caps
            val capRadius = 3.5.dp.toPx()
            drawCircle(
                color = activeColor,
                radius = capRadius,
                center = Offset(playedX, capRadius)
            )
            drawCircle(
                color = activeColor,
                radius = capRadius,
                center = Offset(playedX, size.height - capRadius)
            )
        }
    }
}

private fun formatVarispeedReadout(effects: StudioEffectsState): String {
    val speedStr = String.format(Locale.US, "%.2fx", effects.speed)
    val semi = effects.pitchSemitones
    val semiStr = if (abs(semi) < 0.05f) "0 st" else String.format(Locale.US, "%+.1f st", semi)
    return "$speedStr · $semiStr"
}

private fun countActiveEffects(effects: StudioEffectsState): Int {
    var count = 0
    if (abs(effects.speed - 1.00f) >= 0.01f) count++
    if (effects.reverb >= 0.01f) count++
    if (effects.bassBoost >= 0.01f) count++
    if (effects.deepBass >= 0.01f) count++
    if (effects.echo >= 0.01f) count++
    return count
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        val kb = (bytes / 1024.0).coerceAtLeast(1.0)
        String.format(Locale.US, "%.0f KB", kb)
    }
}

package com.example.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppAccentTheme
import com.example.model.DataSaverMode
import com.example.model.NetworkQuality
import com.example.model.UserSettings
import com.example.model.VisualizerBackground
import com.example.model.VisualizerStyle
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.VelvetLogoMark
import com.example.ui.components.VelvetPremiumSlider
import com.example.ui.components.VelvetSwitch
import com.example.ui.components.pressScale
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.CyberPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.accentTripleFor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onEnsureNotificationPermission: () -> Unit = {},
    modifier: Modifier = Modifier,
    networkQuality: NetworkQuality = NetworkQuality.FAST,
    lyricsCacheCount: Int = 0,
    lyricsCacheBytes: Long = 0L,
    onClearLyricsCache: () -> Unit = {},
    onRefreshLibrary: () -> Unit = {}
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        LiquidAuroraBackground(
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            intensity = 0.22f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.40f to BgMain.copy(alpha = 0.68f),
                        0.78f to BgMain
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .padding(bottom = 148.dp)
                .testTag("settings_screen_root"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_settings),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.7).sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tune appearance, audio engine & offline cache",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
                Spacer(Modifier.width(10.dp))
                NetworkStatusPill(networkQuality = networkQuality)
            }

            // 1. APPEARANCE
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = BgCard.copy(alpha = 0.78f),
                glowTint = primary.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_theme")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsSectionHeader(
                        icon = Icons.Rounded.Palette,
                        title = "Appearance",
                        accentColor = primary
                    )

                    // 5 Accent Theme Swatches
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Accent Theme",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AppAccentTheme.entries.forEach { theme ->
                                val (swatchPrimary, swatchSecondary, _) = accentTripleFor(theme)
                                val selected = settings.accentTheme == theme
                                AccentSwatchButton(
                                    label = theme.label,
                                    primaryColor = swatchPrimary,
                                    secondaryColor = swatchSecondary,
                                    selected = selected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSettings {
                                            it.copy(accentTheme = theme, dynamicArtworkAccent = false)
                                        }
                                    },
                                    modifier = Modifier.testTag("theme_${theme.name}")
                                )
                            }
                        }
                    }

                    GlassHairlineDivider()

                    SettingsSwitchRow(
                        title = "Dynamic Artwork Glow",
                        subtitle = "Match player aurora & accents to album art",
                        checked = settings.dynamicArtworkAccent,
                        switchTag = "settings_dynamic_theme_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(dynamicArtworkAccent = v) }
                        }
                    )

                    GlassHairlineDivider()

                    SettingsSwitchRow(
                        title = "Audio Quality Badges",
                        subtitle = "Show FLAC, WAV, AAC & bitrate pills on tracks",
                        checked = settings.showAudioQualityBadge,
                        switchTag = "settings_quality_badge_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(showAudioQualityBadge = v) }
                        }
                    )
                }
            }

            // 2. SOUND ENGINE
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = BgCard.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_sound_engine")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsSectionHeader(
                        icon = Icons.Rounded.Tune,
                        title = "Sound Engine",
                        accentColor = secondary
                    )

                    SettingsSwitchRow(
                        title = "Gapless Playback",
                        subtitle = "Eliminate silence between consecutive tracks",
                        checked = settings.gaplessPlayback,
                        switchTag = "settings_gapless_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(gaplessPlayback = v) }
                        }
                    )

                    GlassHairlineDivider()

                    // Smooth Crossfade chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Smooth Crossfade",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = TextPrimary
                            )
                            MonoReadoutPill(
                                text = if (settings.crossfadeDurationSec == 0) "OFF" else "${settings.crossfadeDurationSec}s",
                                accentColor = secondary
                            )
                        }
                        val crossfadeSteps = listOf(0, 2, 4, 6, 8)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            crossfadeSteps.forEach { sec ->
                                val selected = settings.crossfadeDurationSec == sec
                                SelectableGlassPill(
                                    label = if (sec == 0) "Off" else "${sec}s",
                                    selected = selected,
                                    accentColor = secondary,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSettings { it.copy(crossfadeDurationSec = sec) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    GlassHairlineDivider()

                    SettingsSwitchRow(
                        title = "Auto-Restore Effects",
                        subtitle = "Keep your EQ, bass & reverb setup on launch",
                        checked = settings.autoRestoreEffects,
                        switchTag = "settings_auto_restore_effects_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(autoRestoreEffects = v) }
                        }
                    )

                    GlassHairlineDivider()

                    // Default Slowed Speed slider (0.50x - 1.25x)
                    SettingsSliderRow(
                        title = "Default Slowed Speed",
                        valueLabel = String.format("%.2fx", settings.defaultSlowedSpeed),
                        value = settings.defaultSlowedSpeed,
                        valueRange = 0.50f..1.25f,
                        accentColor = primary,
                        secondaryColor = secondary,
                        onValueChange = { v ->
                            val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.50f, 1.25f)
                            onUpdateSettings { it.copy(defaultSlowedSpeed = snapped) }
                        }
                    )
                }
            }

            // 3. NETWORK & DATA SAVER
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = BgCard.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_network")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SettingsSectionHeader(
                            icon = Icons.Rounded.SignalCellularAlt,
                            title = "Network & Data Saver",
                            accentColor = networkStatusColor(networkQuality),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        NetworkStatusPill(networkQuality = networkQuality)
                    }

                    // Data Saver Mode Segmented Pills
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Data Saver Mode",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(BgMain.copy(alpha = 0.55f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DataSaverMode.entries.forEach { mode ->
                                val selected = settings.dataSaverMode == mode
                                val bg by animateColorAsState(
                                    targetValue = if (selected) primary.copy(alpha = 0.24f) else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "data_saver_bg"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bg)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    0.9.dp,
                                                    primary.copy(alpha = 0.55f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateSettings { it.copy(dataSaverMode = mode) }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = if (selected) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${settings.dataSaverMode.description}. Automatically adapts lyrics timeouts and retries for slow 2G/3G networks.",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = TextSecondary
                        )
                    }

                    GlassHairlineDivider()

                    // Offline Lyrics Cache row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Offline Lyrics Cache",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "$lyricsCacheCount cached · ${formatCacheBytes(lyricsCacheBytes)}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }

                        val clearInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClearLyricsCache()
                            },
                            enabled = lyricsCacheCount > 0 || lyricsCacheBytes > 0L,
                            interactionSource = clearInteraction,
                            shape = RoundedCornerShape(50),
                            color = BgElevated.copy(alpha = 0.85f),
                            border = BorderStroke(
                                0.9.dp,
                                if (lyricsCacheCount > 0 || lyricsCacheBytes > 0L) {
                                    ErrorRed.copy(alpha = 0.42f)
                                } else {
                                    Color.White.copy(alpha = 0.08f)
                                }
                            ),
                            modifier = Modifier
                                .pressScale(clearInteraction, 0.94f)
                                .testTag("settings_clear_lyrics_cache_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = if (lyricsCacheCount > 0 || lyricsCacheBytes > 0L) ErrorRed else TextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Clear Cache",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (lyricsCacheCount > 0 || lyricsCacheBytes > 0L) TextPrimary else TextMuted
                                )
                            }
                        }
                    }
                }
            }

            // 4. VISUALIZER
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = BgCard.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_visualizer")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsSectionHeader(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Visualizer",
                        accentColor = tertiary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Style",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VisualizerStyle.entries.forEach { style ->
                                SelectableGlassPill(
                                    label = style.label,
                                    selected = settings.visualizerStyle == style,
                                    accentColor = primary,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSettings { it.copy(visualizerStyle = style) }
                                    }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Background",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VisualizerBackground.entries.forEach { bgMode ->
                                SelectableGlassPill(
                                    label = bgMode.label,
                                    selected = settings.visualizerBackground == bgMode,
                                    accentColor = secondary,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSettings { it.copy(visualizerBackground = bgMode) }
                                    }
                                )
                            }
                        }
                    }

                    GlassHairlineDivider()

                    SettingsSwitchRow(
                        title = "Mini Visualizer in Player",
                        subtitle = "Show reactive audio wave beneath artwork",
                        checked = settings.showMiniVisualizerInPlayer,
                        switchTag = "settings_mini_visualizer_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(showMiniVisualizerInPlayer = v) }
                        }
                    )

                    SettingsSliderRow(
                        title = "Sensitivity",
                        valueLabel = String.format("%.2fx", settings.visualizerSensitivity),
                        value = settings.visualizerSensitivity,
                        valueRange = 0.50f..2.20f,
                        accentColor = tertiary,
                        secondaryColor = primary,
                        onValueChange = { v ->
                            val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.50f, 2.20f)
                            onUpdateSettings { it.copy(visualizerSensitivity = snapped) }
                        }
                    )

                    SettingsSliderRow(
                        title = "Height",
                        valueLabel = "${settings.visualizerHeightDp.roundToInt()}dp",
                        value = settings.visualizerHeightDp,
                        valueRange = 40f..120f,
                        accentColor = secondary,
                        secondaryColor = primary,
                        onValueChange = { v ->
                            val snapped = ((v / 2f).roundToInt() * 2f).coerceIn(40f, 120f)
                            onUpdateSettings { it.copy(visualizerHeightDp = snapped) }
                        }
                    )

                    GlassHairlineDivider()

                    SettingsSwitchRow(
                        title = "Keep Screen On",
                        subtitle = "Prevent sleep during full-screen visualizer",
                        checked = settings.keepScreenOnVisualizer,
                        switchTag = "settings_keep_screen_on_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(keepScreenOnVisualizer = v) }
                        }
                    )

                    SettingsSwitchRow(
                        title = "Show Clock",
                        subtitle = "Display minimal time overlay in visualizer",
                        checked = settings.showVisualizerClock,
                        switchTag = "settings_show_clock_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(showVisualizerClock = v) }
                        }
                    )
                }
            }

            // 5. LYRICS
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = BgCard.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_lyrics")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsSectionHeader(
                        icon = Icons.Rounded.Lyrics,
                        title = "Lyrics",
                        accentColor = primary
                    )

                    SettingsSwitchRow(
                        title = "Offline Status Badge",
                        subtitle = "Highlight tracks with locally cached lyrics",
                        checked = settings.showLyricsOfflineBadge,
                        switchTag = "settings_lyrics_offline_badge_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(showLyricsOfflineBadge = v) }
                        }
                    )

                    GlassHairlineDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Default Timing Offset",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Fine-tune synced line lead/lag globally",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StepperIconButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "-100ms",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdateSettings {
                                        it.copy(defaultLyricsOffsetMs = (it.defaultLyricsOffsetMs - 100L).coerceIn(-5000L, 5000L))
                                    }
                                }
                            )
                            val offsetText = when {
                                settings.defaultLyricsOffsetMs > 0L -> "+${settings.defaultLyricsOffsetMs}ms"
                                else -> "${settings.defaultLyricsOffsetMs}ms"
                            }
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 66.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BgElevated.copy(alpha = 0.85f))
                                    .border(0.8.dp, primary.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateSettings { it.copy(defaultLyricsOffsetMs = 0L) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = offsetText,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = primary,
                                    maxLines = 1
                                )
                            }
                            StepperIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "+100ms",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdateSettings {
                                        it.copy(defaultLyricsOffsetMs = (it.defaultLyricsOffsetMs + 100L).coerceIn(-5000L, 5000L))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 6. LIBRARY & SYSTEM
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = BgCard.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_notification_overlay")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsSectionHeader(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Library & System",
                        accentColor = secondary
                    )

                    SettingsSwitchRow(
                        title = "Notification Controls",
                        subtitle = if (settings.notificationOverlayEnabled) {
                            "Artwork & transport controls appear on lock screen"
                        } else {
                            "Media notification overlay is hidden"
                        },
                        checked = settings.notificationOverlayEnabled,
                        switchTag = "settings_notification_overlay_switch",
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(notificationOverlayEnabled = enabled) }
                            if (enabled) {
                                onEnsureNotificationPermission()
                            }
                        }
                    )

                    GlassHairlineDivider()

                    val scanInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .pressScale(scanInteraction, 0.98f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BgElevated.copy(alpha = 0.62f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = scanInteraction,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRefreshLibrary()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("settings_rescan_library_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Rescan Library",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Index newly added local audio files",
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                color = TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Rescan Library",
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 7. FOOTER BADGE (SonicFlow v2.0)
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                backgroundColor = BgCard.copy(alpha = 0.72f),
                glowTint = primary.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_about")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        VelvetLogoMark(size = 44.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = (-0.4).sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Offline Hi-Fi & Studio Audio",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgElevated.copy(alpha = 0.90f),
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(primary.copy(alpha = 0.55f), secondary.copy(alpha = 0.40f))
                            )
                        )
                    ) {
                        Text(
                            text = "v2.0",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(accentColor.copy(alpha = 0.16f))
                .border(0.8.dp, accentColor.copy(alpha = 0.34f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = title.uppercase(),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 1.0.sp,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GlassHairlineDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.09f),
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent
                    )
                )
            )
    )
}

@Composable
private fun AccentSwatchButton(
    label: String,
    primaryColor: Color,
    secondaryColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "swatch_scale"
    )

    Column(
        modifier = modifier
            .pressScale(interaction, 0.90f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(
                    if (selected) {
                        Modifier.shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            ambientColor = primaryColor.copy(alpha = 0.65f),
                            spotColor = secondaryColor.copy(alpha = 0.50f)
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    if (selected) primaryColor.copy(alpha = 0.16f) else Color.Transparent
                )
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) primaryColor else Color.White.copy(alpha = 0.12f),
                    shape = CircleShape
                )
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(primaryColor, secondaryColor))
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF060609),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    switchTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = TextSecondary
                )
            }
        }
        VelvetSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescriptionText = title,
            modifier = Modifier.testTag(switchTag)
        )
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    secondaryColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = TextPrimary
            )
            MonoReadoutPill(text = valueLabel, accentColor = accentColor)
        }
        VelvetPremiumSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            accentColor = accentColor,
            secondaryAccent = secondaryColor
        )
    }
}

@Composable
private fun SelectableGlassPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(50),
        color = if (selected) accentColor.copy(alpha = 0.20f) else BgElevated.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.1.dp else 0.8.dp,
            color = if (selected) accentColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.10f)
        ),
        modifier = modifier
            .heightIn(min = 38.dp)
            .pressScale(interaction, 0.94f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 12.sp,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MonoReadoutPill(
    text: String,
    accentColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.14f))
            .border(0.75.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = accentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun StepperIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = BgElevated.copy(alpha = 0.85f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .size(34.dp)
            .pressScale(interaction, 0.90f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = TextPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun NetworkStatusPill(networkQuality: NetworkQuality) {
    val dotColor = networkStatusColor(networkQuality)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(dotColor.copy(alpha = 0.13f))
            .border(0.8.dp, dotColor.copy(alpha = 0.40f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = networkQuality.label.uppercase(),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.5.sp,
            letterSpacing = 0.5.sp,
            color = dotColor,
            maxLines = 1
        )
    }
}

private fun networkStatusColor(quality: NetworkQuality): Color = when (quality) {
    NetworkQuality.FAST -> EmeraldPrimary
    NetworkQuality.SLOW -> AmberPrimary
    NetworkQuality.METERED -> CyberPrimary
    NetworkQuality.OFFLINE -> ErrorRed
}

private fun formatCacheBytes(bytes: Long): String = when {
    bytes <= 0L -> "0 KB"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024f)
    else -> String.format("%.2f MB", bytes / (1024f * 1024f))
}

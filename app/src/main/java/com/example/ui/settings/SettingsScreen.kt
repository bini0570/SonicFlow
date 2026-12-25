package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppAccentTheme
import com.example.model.UserSettings
import com.example.ui.components.VelvetCard
import com.example.ui.components.VelvetLogoMark
import com.example.ui.components.VelvetSwitch
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CyberPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleBorderStrong
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VelvetPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onEnsureNotificationPermission: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .padding(bottom = 110.dp)
                .testTag("settings_screen_root"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            // 1. Theme
            VelvetCard(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.92f),
                borderColor = SubtleBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_theme")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeaderRow(
                        icon = Icons.Rounded.Palette,
                        title = "Theme"
                    )

                    SwitchRow(
                        title = "Dynamic Artwork Accent",
                        checked = settings.dynamicArtworkAccent,
                        switchTag = "settings_dynamic_theme_switch",
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(dynamicArtworkAccent = v) }
                        }
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppAccentTheme.entries.forEach { theme ->
                            val swatch = when (theme) {
                                AppAccentTheme.VELVET_VIOLET -> VelvetPrimary
                                AppAccentTheme.CYBER_CYAN -> CyberPrimary
                                AppAccentTheme.CRIMSON_BASS -> CrimsonPrimary
                                AppAccentTheme.EMERALD_PULSE -> EmeraldPrimary
                            }
                            val selected = settings.accentTheme == theme
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) swatch.copy(alpha = 0.18f) else BgElevated)
                                    .border(
                                        1.dp,
                                        if (selected) swatch else SubtleBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(accentTheme = theme, dynamicArtworkAccent = false)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("theme_${theme.name}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = theme.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Notification Overlay
            VelvetCard(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.92f),
                borderColor = SubtleBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_notification_overlay")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeaderRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Notification Overlay"
                    )

                    SwitchRow(
                        title = "Lock Screen & Media Overlay",
                        checked = settings.notificationOverlayEnabled,
                        switchTag = "settings_notification_overlay_switch",
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(notificationOverlayEnabled = enabled) }
                            if (enabled) {
                                onEnsureNotificationPermission()
                            }
                        }
                    )

                    Text(
                        text = if (settings.notificationOverlayEnabled) {
                            "Artwork and transport controls appear in notification shade and lock screen"
                        } else {
                            "Media notification overlay is hidden while audio continues cleanly"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // 3. About
            VelvetCard(
                shape = RoundedCornerShape(22.dp),
                backgroundColor = BgCard.copy(alpha = 0.92f),
                borderColor = SubtleBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_section_about")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeaderRow(
                        icon = Icons.Rounded.Info,
                        title = "About"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VelvetLogoMark(size = 36.dp)
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Offline Hi-Fi & Live Audio FX",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BgElevated,
                            border = BorderStroke(
                                1.dp,
                                Brush.horizontalGradient(
                                    listOf(primary.copy(alpha = 0.45f), secondary.copy(alpha = 0.25f))
                                )
                            )
                        ) {
                            Text(
                                text = "v1.0",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = primary
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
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
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        VelvetSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescriptionText = title,
            modifier = Modifier.testTag(switchTag)
        )
    }
}

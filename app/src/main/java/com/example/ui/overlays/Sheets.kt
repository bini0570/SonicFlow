package com.example.ui.overlays

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AppThemeMode
import com.example.model.UserSettings
import com.example.ui.CleanCard
import com.example.ui.CleanSwitch
import com.example.ui.PrimaryPillButton
import com.example.ui.SectionHeader
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors

@Composable
fun SettingsScreen(
    settings: UserSettings,
    hasNotificationPermission: Boolean,
    bottomContentPadding: Dp,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleNotificationOverlay: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenStudio: () -> Unit = {}
) {
    val colors = SonicColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "settings_header") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
        }

        // Studio Menu Item
        item(key = "settings_studio") {
            CleanCard(
                modifier = Modifier
                    .tactilePress(onClick = onOpenStudio)
                    .testTag("settings_studio_item"),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (colors.isDark) colors.primarySoft else colors.primarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = colors.neonCyan,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 1. Theme (Dark default, Light, System)
        item(key = "settings_theme") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Theme")
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.lineStrong)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            val fg by animateColorAsState(
                                targetValue = if (selected) colors.onPrimary else colors.inkSecondary,
                                animationSpec = tween(200),
                                label = "themeFg"
                            )
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .tactilePress(onClick = { onSelectThemeMode(mode) }),
                                shape = CircleShape,
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                border = if (selected) {
                                    BorderStroke(
                                        1.dp,
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f),
                                                colors.primary.copy(alpha = 0.4f)
                                            )
                                        )
                                    )
                                } else null,
                                shadowElevation = if (selected) 4.dp else 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (selected) {
                                                com.example.ui.theme.cyanPillBrush()
                                            } else {
                                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                                    listOf(
                                                        androidx.compose.ui.graphics.Color.Transparent,
                                                        androidx.compose.ui.graphics.Color.Transparent
                                                    )
                                                )
                                            }
                                        )
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Notifications
        item(key = "settings_notifications") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Notifications")
                CleanCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Playback Controls",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        CleanSwitch(
                            checked = settings.notificationOverlayEnabled,
                            onCheckedChange = onToggleNotificationOverlay
                        )
                    }

                    if (settings.notificationOverlayEnabled && !hasNotificationPermission) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = colors.line)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Permission needed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            PrimaryPillButton(
                                text = "Allow",
                                onClick = onRequestNotificationPermission
                            )
                        }
                    }
                }
            }
        }

        // 3. About
        item(key = "settings_about") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "About")
                CleanCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Name",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = "Nexora",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colors.line)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Version",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                    }
                }
            }
        }
    }
}

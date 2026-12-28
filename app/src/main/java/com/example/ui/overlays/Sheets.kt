package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppAccentTheme
import com.example.model.AppThemeMode
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.UserSettings
import com.example.model.VisualizerBackground
import com.example.model.VisualizerStyle
import com.example.model.formatDuration
import com.example.ui.ArtworkBox
import com.example.ui.CleanCard
import com.example.ui.CleanDivider
import com.example.ui.CleanSwitch
import com.example.ui.CleanTrackRow
import com.example.ui.EmeraldSlider
import com.example.ui.EmptyStateCard
import com.example.ui.FilterChipPill
import com.example.ui.HeroGradientCard
import com.example.ui.IndexSearchResults
import com.example.ui.RingProgressBadge
import com.example.ui.theme.BodyFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SonicColors
import com.example.ui.theme.accentSwatchColor
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: UserSettings,
    trackCount: Int,
    playlistCount: Int,
    hasPermission: Boolean,
    bottomInsetPadding: Dp,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onRequestPermission: () -> Unit,
    onRescanLibrary: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    val crossfadeOptions = listOf(0, 2, 4, 6, 8, 12)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomInsetPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = TextStyle(
                    fontFamily = DisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.5).sp
                ),
                color = palette.ink
            )
        }

        // Finora Profile-style Emerald Summary Card
        item {
            HeroGradientCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SonicFlow",
                            style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 21.sp),
                            color = Color.White
                        )
                        Text(
                            text = "$trackCount tracks • $playlistCount playlists",
                            style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp),
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                    RingProgressBadge(
                        progress = if (hasPermission) 1f else 0.4f,
                        label = if (hasPermission) "100%" else "40%",
                        size = 64.dp
                    )
                }
            }
        }

        // Appearance Section
        item {
            SettingsGroupTitle("Appearance")
            Spacer(Modifier.height(8.dp))
            CleanCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsIconWell(Icons.Rounded.Palette, palette.primary, palette.surfaceSoft)
                        Text("Theme Mode", style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp), color = palette.ink)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChipPill(
                                label = mode.label,
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_theme_${mode.name.lowercase()}")
                            )
                        }
                    }

                    CleanDivider()
                    Text("Accent Color", style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = palette.inkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppAccentTheme.entries.forEach { accent ->
                            val swatch = accentSwatchColor(accent)
                            val selected = settings.accentTheme == accent
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) swatch.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable { onUpdateSettings { it.copy(accentTheme = accent) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(if (selected) 2.dp else 0.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = accent.label, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    CleanDivider()
                    SettingsToggleRow(
                        title = "Dynamic Artwork Accent",
                        checked = settings.dynamicArtworkAccent,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicArtworkAccent = v) } }
                    )
                    CleanDivider()
                    SettingsToggleRow(
                        title = "Audio Quality Badge",
                        checked = settings.showAudioQualityBadge,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showAudioQualityBadge = v) } }
                    )
                }
            }
        }

        // Playback Section
        item {
            SettingsGroupTitle("Playback")
            Spacer(Modifier.height(8.dp))
            CleanCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleRow(
                        title = "Gapless Playback",
                        checked = settings.gaplessPlayback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(gaplessPlayback = v) } }
                    )
                    CleanDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Crossfade",
                            style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                            color = palette.ink
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            crossfadeOptions.forEach { sec ->
                                FilterChipPill(
                                    label = if (sec == 0) "Off" else "${sec}s",
                                    selected = settings.crossfadeDurationSec == sec,
                                    onClick = { onUpdateSettings { it.copy(crossfadeDurationSec = sec) } }
                                )
                            }
                        }
                    }
                    CleanDivider()
                    SettingsToggleRow(
                        title = "Auto-Restore Effects",
                        checked = settings.autoRestoreEffects,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoRestoreEffects = v) } }
                    )
                    CleanDivider()
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                Text("Default Slowed Speed", style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = palette.ink)
                            }
                            Text(String.format(Locale.US, "%.2fx", settings.defaultSlowedSpeed), style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = palette.primary)
                        }
                        EmeraldSlider(
                            value = settings.defaultSlowedSpeed,
                            onValueChange = { v -> onUpdateSettings { it.copy(defaultSlowedSpeed = v) } },
                            valueRange = 0.70f..0.95f
                        )
                    }
                }
            }
        }

        // Visualizer Section
        item {
            SettingsGroupTitle("Visualizer")
            Spacer(Modifier.height(8.dp))
            CleanCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleRow(
                        title = "Mini Visualizer",
                        checked = settings.showMiniVisualizerInPlayer,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showMiniVisualizerInPlayer = v) } }
                    )
                    CleanDivider()
                    Text("Style", style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = palette.inkSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VisualizerStyle.entries.forEach { st ->
                            FilterChipPill(
                                label = st.label,
                                selected = settings.visualizerStyle == st,
                                onClick = { onUpdateSettings { it.copy(visualizerStyle = st) } }
                            )
                        }
                    }
                    CleanDivider()
                    Text("Background", style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = palette.inkSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VisualizerBackground.entries.forEach { bg ->
                            FilterChipPill(
                                label = bg.label,
                                selected = settings.visualizerBackground == bg,
                                onClick = { onUpdateSettings { it.copy(visualizerBackground = bg) } }
                            )
                        }
                    }
                    CleanDivider()
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sensitivity", style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = palette.ink)
                            Text(String.format(Locale.US, "%.1fx", settings.visualizerSensitivity), style = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = palette.primary)
                        }
                        EmeraldSlider(
                            value = settings.visualizerSensitivity,
                            onValueChange = { v -> onUpdateSettings { it.copy(visualizerSensitivity = v) } },
                            valueRange = 0.5f..2.2f
                        )
                    }
                    CleanDivider()
                    SettingsToggleRow(
                        title = "Keep Screen On",
                        checked = settings.keepScreenOnVisualizer,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(keepScreenOnVisualizer = v) } }
                    )
                    CleanDivider()
                    SettingsToggleRow(
                        title = "Show Clock",
                        checked = settings.showVisualizerClock,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showVisualizerClock = v) } }
                    )
                }
            }
        }

        // Library & Storage Actions
        item {
            SettingsGroupTitle("Library")
            Spacer(Modifier.height(8.dp))
            CleanCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(6.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Refresh,
                        title = "Rescan Music",
                        tint = palette.primary,
                        well = palette.surfaceSoft,
                        onClick = onRescanLibrary
                    )
                    if (!hasPermission) {
                        CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Storage Permission",
                            tint = palette.chipAmber,
                            well = palette.chipAmberBg,
                            onClick = onRequestPermission
                        )
                    }
                    CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "Clear History",
                        tint = palette.danger,
                        well = palette.chipCoralBg,
                        onClick = onClearHistory
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupTitle(text: String) {
    Text(
        text = text,
        style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp),
        color = SonicColors.inkSecondary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsIconWell(icon: ImageVector, tint: Color, bg: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = SonicColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp),
            color = palette.ink,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        CleanSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    well: Color,
    onClick: () -> Unit
) {
    val palette = SonicColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconWell(icon, tint, well)
        Text(
            title,
            style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp),
            color = palette.ink,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.inkMuted)
    }
}

@Composable
fun SearchOverlay(
    query: String,
    results: IndexSearchResults,
    showQualityBadge: Boolean,
    onQueryChange: (String) -> Unit,
    onPlaySong: (List<AudioTrack>, Int) -> Unit,
    onTrackMenu: (AudioTrack) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = SonicColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = palette.ink)
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search songs, artists, albums...", fontSize = 14.sp, color = palette.inkMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.primary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.inkMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.lineStrong,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink
                ),
                modifier = Modifier.weight(1f).testTag("search_overlay_input")
            )
        }

        if (query.isBlank()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) {
                EmptyStateCard(
                    icon = Icons.Rounded.Search,
                    title = "Search Library"
                )
            }
        } else if (results.isEmpty) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) {
                EmptyStateCard(
                    icon = Icons.Rounded.Search,
                    title = "No Matches"
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (results.songs.isNotEmpty()) {
                    item {
                        SettingsGroupTitle("Songs (${results.songs.size})")
                        Spacer(Modifier.height(6.dp))
                        CleanCard(cornerRadius = 20.dp) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                results.songs.forEachIndexed { idx, track ->
                                    CleanTrackRow(
                                        track = track,
                                        isCurrent = false,
                                        isPlaying = false,
                                        showQualityBadge = showQualityBadge,
                                        onClick = {
                                            onPlaySong(results.songs, idx)
                                            onClose()
                                        },
                                        trailing = {
                                            TextButton(onClick = { onTrackMenu(track) }) {
                                                Text("More", color = palette.primary, fontSize = 12.sp)
                                            }
                                        }
                                    )
                                    if (idx < results.songs.lastIndex) CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QueueOverlay(
    queue: List<AudioTrack>,
    currentIndex: Int,
    isPlaying: Boolean,
    showQualityBadge: Boolean,
    onPlayAt: (Int) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onShuffle: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = SonicColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = palette.ink)
                }
                Column {
                    Text("Playing Queue", style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 20.sp), color = palette.ink)
                    Text("${queue.size} tracks queued", style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp), color = palette.inkSecondary)
                }
            }
            Row {
                IconButton(onClick = onShuffle, enabled = queue.size > 1) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle queue", tint = palette.primary)
                }
                IconButton(onClick = onClear, enabled = queue.isNotEmpty()) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear queue", tint = palette.danger)
                }
            }
        }

        if (queue.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = "Queue Empty"
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(queue, key = { idx, t -> "${idx}_${t.uriString}" }) { idx, track ->
                    CleanCard(cornerRadius = 16.dp) {
                        CleanTrackRow(
                            track = track,
                            isCurrent = idx == currentIndex,
                            isPlaying = isPlaying,
                            showQualityBadge = showQualityBadge,
                            onClick = { onPlayAt(idx) },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (idx > 0) {
                                        IconButton(onClick = { onMove(idx, idx - 1) }) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < queue.lastIndex) {
                                        IconButton(onClick = { onMove(idx, idx + 1) }) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { onRemoveAt(idx) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from queue", tint = palette.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrackOptionsDialog(
    track: AudioTrack,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    val palette = SonicColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ArtworkBox(uriString = track.artworkUriString, contentDescription = track.title, cornerRadius = 12.dp, modifier = Modifier.size(44.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${track.artist} • ${formatDuration(track.durationMs)}", style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp), color = palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DialogActionLine(Icons.Rounded.PlayArrow, "Play Now", palette.primary) { onPlayNow(); onDismiss() }
                DialogActionLine(Icons.AutoMirrored.Rounded.QueueMusic, "Play Next", palette.ink) { onPlayNext(); onDismiss() }
                DialogActionLine(Icons.AutoMirrored.Rounded.PlaylistPlay, "Add to Queue", palette.ink) { onAddToQueue(); onDismiss() }
                DialogActionLine(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                    palette.chipCoral
                ) { onToggleFavorite(); onDismiss() }
                DialogActionLine(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist", palette.primary) { onAddToPlaylist(); onDismiss() }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.primary)
            }
        }
    )
}

@Composable
private fun DialogActionLine(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp), color = SonicColors.ink)
    }
}

@Composable
fun PlaylistNameDialog(
    title: String,
    initialName: String = "",
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    val palette = SonicColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text(title, style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp), color = palette.ink) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Playlist name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.lineStrong,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.inkSecondary) }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text(confirmLabel, color = palette.primary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun PickPlaylistDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPick: (Playlist) -> Unit,
    onCreateNew: () -> Unit
) {
    val palette = SonicColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Add to Playlist", style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp), color = palette.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (playlists.isEmpty()) {
                    Text("No playlists yet. Create one to get started.", style = TextStyle(fontFamily = BodyFont, fontSize = 13.sp), color = palette.inkSecondary)
                } else {
                    playlists.forEach { pl ->
                        DialogActionLine(Icons.AutoMirrored.Rounded.PlaylistPlay, "${pl.name} (${pl.tracks.size})", palette.primary) {
                            onPick(pl)
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCreateNew) { Text("New Playlist", color = palette.primary) }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = palette.inkSecondary) }
        }
    )
}

@Composable
fun PickTracksDialog(
    playlistName: String,
    allTracks: List<AudioTrack>,
    onDismiss: () -> Unit,
    onPick: (AudioTrack) -> Unit
) {
    val palette = SonicColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Add to $playlistName", style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 17.sp), color = palette.ink) },
        text = {
            if (allTracks.isEmpty()) {
                Text("No songs in your library yet.", color = palette.inkSecondary)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(allTracks, key = { it.uriString }) { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPick(track) }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ArtworkBox(uriString = track.artworkUriString, contentDescription = track.title, cornerRadius = 10.dp, modifier = Modifier.size(40.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, style = TextStyle(fontFamily = BodyFont, fontSize = 11.sp), color = palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add", tint = palette.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = palette.primary) }
        }
    )
}

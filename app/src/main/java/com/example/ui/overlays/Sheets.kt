package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppAccentTheme
import com.example.model.AudioTrack
import com.example.model.DataSaverMode
import com.example.model.NetworkQuality
import com.example.model.Playlist
import com.example.model.UserSettings
import com.example.model.VisualizerBackground
import com.example.model.VisualizerStyle
import com.example.model.formatDuration
import com.example.ui.ArtworkBox
import com.example.ui.EmptyPoster
import com.example.ui.Hairline
import com.example.ui.HardwareSlider
import com.example.ui.HardwareSwitch
import com.example.ui.IndexSearchResults
import com.example.ui.IndustrialButton
import com.example.ui.MiniWaveMeter
import com.example.ui.MonoTag
import com.example.ui.formatBytes
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BodyFont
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
import com.example.ui.theme.accentColorFor
import com.example.ui.theme.accentLabelFor

// =========================================================================
// SEARCH OVERLAY
// =========================================================================

@Composable
fun SearchOverlay(
    query: String,
    results: IndexSearchResults,
    favoriteUris: Set<String>,
    currentTrackUri: String?,
    isPlaying: Boolean,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onPlayList: (List<AudioTrack>, Int) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val focusRequester = remember { FocusRequester() }
    val accent = MaterialTheme.colorScheme.primary

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Auto-focused mono search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CarbonSurface)
                    .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "INDEX SEARCH",
                            style = TextStyle(
                                fontFamily = MonoFont,
                                fontSize = 13.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = SlateInk
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = MonoFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = BoneInk
                        ),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = PewterInk,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onQueryChange("") }
                    )
                }
            }

            SheetIconKey(icon = Icons.Rounded.Close, onClick = onClose)
        }

        Hairline(color = CarbonLine)

        when {
            query.isBlank() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyPoster(title = "SEARCH")
                }
            }

            results.isEmpty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyPoster(
                        title = "NO MATCH",
                        actionLabel = "CLEAR",
                        onAction = { onQueryChange("") }
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    if (results.songs.isNotEmpty()) {
                        item(key = "hdr_songs") { IndexSectionHeader("SONGS", results.songs.size) }
                        itemsIndexed(
                            items = results.songs,
                            key = { _, t -> "s_${t.uriString}" }
                        ) { idx, track ->
                            val isCurrent = track.uriString == currentTrackUri
                            val isFav = track.uriString in favoriteUris
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayList(results.songs, idx) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ArtworkBox(
                                    uri = track.artworkUriString,
                                    sizePx = 96,
                                    modifier = Modifier.size(38.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = BodyFont),
                                        color = if (isCurrent) accent else BoneInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                        color = PewterInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isCurrent) {
                                    MiniWaveMeter(
                                        isPlaying = isPlaying,
                                        color = accent,
                                        modifier = Modifier.size(width = 16.dp, height = 14.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFav) accent else SlateInk,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onToggleFavorite(track.uriString) }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = PewterInk,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onAddToQueue(track) }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.PlaylistAdd,
                                    contentDescription = null,
                                    tint = PewterInk,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onAddToPlaylist(track) }
                                )
                                Text(
                                    text = "NEXT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                    color = PewterInk,
                                    modifier = Modifier
                                        .border(1.dp, CarbonLine, RoundedCornerShape(3.dp))
                                        .clickable { onPlayNext(track) }
                                        .padding(horizontal = 5.dp, vertical = 3.dp)
                                )
                            }
                            Hairline(color = CarbonLine)
                        }
                    }

                    if (results.albums.isNotEmpty()) {
                        item(key = "hdr_albums") { IndexSectionHeader("ALBUMS", results.albums.size) }
                        items(
                            items = results.albums,
                            key = { "al_${it.id}_${it.name}" }
                        ) { album ->
                            SimpleIndexRow(
                                title = album.name,
                                meta = "${album.artist.uppercase()} · ${album.tracks.size}",
                                artworkUri = album.artworkUriString,
                                onClick = { if (album.tracks.isNotEmpty()) onPlayList(album.tracks, 0) }
                            )
                            Hairline(color = CarbonLine)
                        }
                    }

                    if (results.artists.isNotEmpty()) {
                        item(key = "hdr_artists") { IndexSectionHeader("ARTISTS", results.artists.size) }
                        items(
                            items = results.artists,
                            key = { "ar_${it.name}" }
                        ) { artist ->
                            SimpleIndexRow(
                                title = artist.name,
                                meta = "${artist.albumCount} ALB · ${artist.tracks.size} TRK",
                                artworkUri = artist.artworkUriString,
                                onClick = { if (artist.tracks.isNotEmpty()) onPlayList(artist.tracks, 0) }
                            )
                            Hairline(color = CarbonLine)
                        }
                    }

                    if (results.playlists.isNotEmpty()) {
                        item(key = "hdr_playlists") { IndexSectionHeader("PLAYLISTS", results.playlists.size) }
                        items(
                            items = results.playlists,
                            key = { "pl_${it.id}" }
                        ) { playlist ->
                            SimpleIndexRow(
                                title = playlist.name,
                                meta = "${playlist.tracks.size} TRK",
                                artworkUri = playlist.tracks.firstOrNull { it.artworkUriString != null }?.artworkUriString,
                                onClick = { if (playlist.tracks.isNotEmpty()) onPlayList(playlist.tracks, 0) }
                            )
                            Hairline(color = CarbonLine)
                        }
                    }

                    if (results.folders.isNotEmpty()) {
                        item(key = "hdr_folders") { IndexSectionHeader("FOLDERS", results.folders.size) }
                        items(
                            items = results.folders,
                            key = { "fd_${it.path}" }
                        ) { folder ->
                            SimpleIndexRow(
                                title = folder.name,
                                meta = "${folder.tracks.size} TRK",
                                artworkUri = folder.artworkUriString,
                                onClick = { if (folder.tracks.isNotEmpty()) onPlayList(folder.tracks, 0) }
                            )
                            Hairline(color = CarbonLine)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndexSectionHeader(label: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonSurface)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = String.format("%02d", count),
            style = TextStyle(
                fontFamily = MonoFont,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                fontFeatureSettings = "tnum"
            ),
            color = PewterInk
        )
    }
    Hairline(color = CarbonLine)
}

@Composable
private fun SimpleIndexRow(
    title: String,
    meta: String,
    artworkUri: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ArtworkBox(
            uri = artworkUri,
            sizePx = 96,
            modifier = Modifier.size(38.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = BodyFont),
                color = BoneInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = PewterInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =========================================================================
// QUEUE OVERLAY
// =========================================================================

@Composable
fun QueueOverlay(
    queue: List<AudioTrack>,
    currentIndex: Int,
    isPlaying: Boolean,
    onClose: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onShuffle: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "QUEUE",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFont),
                color = BoneInk
            )
            Text(
                text = String.format("%02d", queue.size),
                style = TextStyle(
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = accent
            )
            Spacer(Modifier.weight(1f))
            MonoTag(
                text = "SHUFFLE",
                active = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShuffle()
                }
            )
            MonoTag(
                text = "CLEAR",
                active = false,
                accent = SignalRed,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClear()
                }
            )
            SheetIconKey(icon = Icons.Rounded.Close, onClick = onClose)
        }

        Hairline(color = CarbonLine)

        if (queue.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyPoster(title = "EMPTY QUEUE")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                itemsIndexed(
                    items = queue,
                    key = { idx, t -> "${idx}_${t.uriString}" }
                ) { idx, track ->
                    val isCurrent = idx == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrent) CarbonSurface else Color.Transparent)
                            .clickable { onPlayAt(idx) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.width(24.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (isCurrent) {
                                MiniWaveMeter(
                                    isPlaying = isPlaying,
                                    color = accent,
                                    modifier = Modifier.size(width = 16.dp, height = 14.dp)
                                )
                            } else {
                                Text(
                                    text = String.format("%02d", idx + 1),
                                    style = TextStyle(
                                        fontFamily = MonoFont,
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = SlateInk
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = BodyFont),
                                color = if (isCurrent) accent else BoneInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist.uppercase()} · ${formatDuration(track.durationMs)}",
                                style = TextStyle(
                                    fontFamily = MonoFont,
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PewterInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = if (idx > 0) PewterInk else CarbonLineStrong,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(enabled = idx > 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMove(idx, idx - 1)
                                }
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = if (idx < queue.lastIndex) PewterInk else CarbonLineStrong,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable(enabled = idx < queue.lastIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMove(idx, idx + 1)
                                }
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = PewterInk,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRemoveAt(idx)
                                }
                        )
                    }
                    Hairline(color = CarbonLine)
                }
            }
        }
    }
}

// =========================================================================
// SETTINGS OVERLAY — Ultra-minimal 1-line rows, ZERO descriptions
// =========================================================================

@Composable
fun SettingsOverlay(
    settings: UserSettings,
    networkQuality: NetworkQuality,
    lyricsCacheCount: Int,
    lyricsCacheBytes: Long,
    onClose: () -> Unit,
    onUpdate: ((UserSettings) -> UserSettings) -> Unit,
    onClearCache: () -> Unit,
    onRescan: () -> Unit,
    onEnsureNotifPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SETTINGS",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFont),
                color = BoneInk
            )
            SheetIconKey(icon = Icons.Rounded.Close, onClick = onClose)
        }

        Hairline(color = CarbonLine)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // ACCENT
            item(key = "accent") {
                SettingStackedRow(label = "ACCENT") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppAccentTheme.entries.forEach { theme ->
                            val swatch = accentColorFor(theme)
                            val selected = settings.accentTheme == theme
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = if (selected) swatch.copy(alpha = 0.22f) else CarbonSurface,
                                border = BorderStroke(1.dp, if (selected) swatch else CarbonLine),
                                modifier = Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate { it.copy(accentTheme = theme) }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(swatch, RoundedCornerShape(1.dp))
                                    )
                                    Text(
                                        text = accentLabelFor(theme),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFont,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) BoneInk else PewterInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // DYNAMIC COLOR
            item(key = "dyn_color") {
                SettingRow("DYNAMIC COLOR") {
                    HardwareSwitch(
                        checked = settings.dynamicArtworkAccent,
                        onCheckedChange = { v -> onUpdate { it.copy(dynamicArtworkAccent = v) } }
                    )
                }
            }

            // QUALITY BADGE
            item(key = "quality_badge") {
                SettingRow("QUALITY BADGE") {
                    HardwareSwitch(
                        checked = settings.showAudioQualityBadge,
                        onCheckedChange = { v -> onUpdate { it.copy(showAudioQualityBadge = v) } }
                    )
                }
            }

            // GAPLESS
            item(key = "gapless") {
                SettingRow("GAPLESS") {
                    HardwareSwitch(
                        checked = settings.gaplessPlayback,
                        onCheckedChange = { v -> onUpdate { it.copy(gaplessPlayback = v) } }
                    )
                }
            }

            // CROSSFADE
            item(key = "crossfade") {
                SettingStackedRow(label = "CROSSFADE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 2, 4, 6, 8).forEach { sec ->
                            MonoTag(
                                text = "${sec}S",
                                active = settings.crossfadeDurationSec == sec,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate { it.copy(crossfadeDurationSec = sec) }
                                }
                            )
                        }
                    }
                }
            }

            // RESTORE FX
            item(key = "restore_fx") {
                SettingRow("RESTORE FX") {
                    HardwareSwitch(
                        checked = settings.autoRestoreEffects,
                        onCheckedChange = { v -> onUpdate { it.copy(autoRestoreEffects = v) } }
                    )
                }
            }

            // SLOW SPEED
            item(key = "slow_speed") {
                SettingSliderRow(
                    label = "SLOW SPEED",
                    valueText = String.format("%.2fX", settings.defaultSlowedSpeed),
                    value = settings.defaultSlowedSpeed,
                    range = 0.50f..1.25f,
                    onValueChange = { v -> onUpdate { it.copy(defaultSlowedSpeed = v) } }
                )
            }

            // SIGNAL
            item(key = "signal") {
                val (sigColor, sigLabel) = when (networkQuality) {
                    NetworkQuality.FAST -> AccentEmerald to "FAST"
                    NetworkQuality.SLOW -> AccentAmber to "SLOW"
                    NetworkQuality.METERED -> AccentAmber to "METERED"
                    NetworkQuality.OFFLINE -> SignalRed to "OFFLINE"
                }
                SettingRow("SIGNAL") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(sigColor)
                        )
                        Text(
                            text = sigLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                            color = sigColor
                        )
                    }
                }
            }

            // DATA SAVER
            item(key = "data_saver") {
                SettingRow("DATA SAVER") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            DataSaverMode.AUTO to "AUTO",
                            DataSaverMode.ALWAYS_ON to "ON",
                            DataSaverMode.OFF to "OFF"
                        ).forEach { (mode, label) ->
                            MonoTag(
                                text = label,
                                active = settings.dataSaverMode == mode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate { it.copy(dataSaverMode = mode) }
                                }
                            )
                        }
                    }
                }
            }

            // LYRICS CACHE
            item(key = "lyrics_cache") {
                SettingRow("LYRICS CACHE") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "$lyricsCacheCount · ${formatBytes(lyricsCacheBytes)}",
                            style = TextStyle(
                                fontFamily = MonoFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PewterInk
                        )
                        MonoTag(
                            text = "CLEAR",
                            active = false,
                            accent = SignalRed,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClearCache()
                            }
                        )
                    }
                }
            }

            // LYRICS OFFSET
            item(key = "lyrics_offset") {
                SettingRow("LYRICS OFFSET") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .border(1.dp, CarbonLineStrong, RoundedCornerShape(3.dp))
                            .background(CarbonSurface)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 30.dp, height = 28.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate { it.copy(defaultLyricsOffsetMs = it.defaultLyricsOffsetMs - 250L) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("−", color = BoneInk, fontFamily = MonoFont, fontWeight = FontWeight.Bold)
                        }
                        Box(modifier = Modifier.width(1.dp).height(16.dp).background(CarbonLine))
                        Text(
                            text = "${if (settings.defaultLyricsOffsetMs > 0) "+" else ""}${settings.defaultLyricsOffsetMs}MS",
                            style = TextStyle(
                                fontFamily = MonoFont,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (settings.defaultLyricsOffsetMs != 0L) accent else PewterInk,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Box(modifier = Modifier.width(1.dp).height(16.dp).background(CarbonLine))
                        Box(
                            modifier = Modifier
                                .size(width = 30.dp, height = 28.dp)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate { it.copy(defaultLyricsOffsetMs = it.defaultLyricsOffsetMs + 250L) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", color = BoneInk, fontFamily = MonoFont, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // OFFLINE BADGE
            item(key = "offline_badge") {
                SettingRow("OFFLINE BADGE") {
                    HardwareSwitch(
                        checked = settings.showLyricsOfflineBadge,
                        onCheckedChange = { v -> onUpdate { it.copy(showLyricsOfflineBadge = v) } }
                    )
                }
            }

            // VIS STYLE
            item(key = "vis_style") {
                SettingStackedRow(label = "VIS STYLE") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VisualizerStyle.entries.forEach { st ->
                            MonoTag(
                                text = st.label.uppercase(),
                                active = settings.visualizerStyle == st,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate { it.copy(visualizerStyle = st) }
                                }
                            )
                        }
                    }
                }
            }

            // VIS BG
            item(key = "vis_bg") {
                SettingStackedRow(label = "VIS BG") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VisualizerBackground.entries.forEach { bg ->
                            MonoTag(
                                text = bg.label.uppercase(),
                                active = settings.visualizerBackground == bg,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate { it.copy(visualizerBackground = bg) }
                                }
                            )
                        }
                    }
                }
            }

            // SENSITIVITY
            item(key = "sensitivity") {
                SettingSliderRow(
                    label = "SENSITIVITY",
                    valueText = String.format("%.2fX", settings.visualizerSensitivity),
                    value = settings.visualizerSensitivity,
                    range = 0.50f..2.50f,
                    onValueChange = { v -> onUpdate { it.copy(visualizerSensitivity = v) } }
                )
            }

            // CLOCK
            item(key = "clock") {
                SettingRow("CLOCK") {
                    HardwareSwitch(
                        checked = settings.showVisualizerClock,
                        onCheckedChange = { v -> onUpdate { it.copy(showVisualizerClock = v) } }
                    )
                }
            }

            // KEEP ON
            item(key = "keep_on") {
                SettingRow("KEEP ON") {
                    HardwareSwitch(
                        checked = settings.keepScreenOnVisualizer,
                        onCheckedChange = { v -> onUpdate { it.copy(keepScreenOnVisualizer = v) } }
                    )
                }
            }

            // NOTIFICATIONS
            item(key = "notifications") {
                SettingRow("NOTIFICATIONS") {
                    HardwareSwitch(
                        checked = settings.notificationOverlayEnabled,
                        onCheckedChange = { v ->
                            if (v) onEnsureNotifPermission()
                            onUpdate { it.copy(notificationOverlayEnabled = v) }
                        }
                    )
                }
            }

            // LIBRARY
            item(key = "library") {
                SettingRow("LIBRARY") {
                    MonoTag(
                        text = "RESCAN",
                        active = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRescan()
                        }
                    )
                }
            }

            // Tiny mono footer
            item(key = "footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SONICFLOW · 02",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                        color = SlateInk
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
            color = BoneInk
        )
        control()
    }
    Hairline(color = CarbonLine)
}

@Composable
private fun SettingStackedRow(
    label: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
            color = BoneInk
        )
        content()
    }
    Hairline(color = CarbonLine)
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                color = BoneInk
            )
            Text(
                text = valueText,
                style = TextStyle(
                    fontFamily = MonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
        HardwareSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
    Hairline(color = CarbonLine)
}

// =========================================================================
// PLAYLIST DIALOGS
// =========================================================================

@Composable
fun PlaylistNameDialog(
    title: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial) }
    val accent = MaterialTheme.colorScheme.primary
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CarbonSurface)
                .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                    color = BoneInk
                )
                SheetIconKey(icon = Icons.Rounded.Close, onClick = onDismiss)
            }

            Hairline(color = CarbonLine)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CarbonBg)
                    .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (name.isEmpty()) {
                    Text(
                        text = "NAME",
                        style = TextStyle(fontFamily = MonoFont, fontSize = 13.sp),
                        color = SlateInk
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = BoneInk
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IndustrialButton(
                    label = "CANCEL",
                    onClick = onDismiss,
                    primary = false,
                    modifier = Modifier.weight(1f)
                )
                IndustrialButton(
                    label = "OK",
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isNotEmpty()) onConfirm(trimmed)
                    },
                    primary = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun PickPlaylistDialog(
    track: AudioTrack,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPick: (Playlist) -> Unit,
    onCreateNew: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CarbonSurface)
                .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ADD TO PLAYLIST",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                        color = BoneInk
                    )
                    Text(
                        text = track.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                        color = PewterInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SheetIconKey(icon = Icons.Rounded.Close, onClick = onDismiss)
            }

            Hairline(color = CarbonLine)

            if (playlists.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(pl) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = BodyFont),
                                color = BoneInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = String.format("%02d", pl.tracks.size),
                                style = TextStyle(
                                    fontFamily = MonoFont,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = PewterInk
                            )
                        }
                        Hairline(color = CarbonLine)
                    }
                }
            }

            IndustrialButton(
                label = "NEW PLAYLIST",
                onClick = onCreateNew,
                primary = true,
                icon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PickTracksDialog(
    playlistName: String,
    allTracks: List<AudioTrack>,
    onDismiss: () -> Unit,
    onAdd: (List<AudioTrack>) -> Unit
) {
    val selected = remember { mutableStateListOf<String>() }
    val accent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CarbonSurface)
                .border(1.dp, CarbonLineStrong, RoundedCornerShape(4.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlistName.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                        color = BoneInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${selected.size} SELECTED",
                        style = TextStyle(
                            fontFamily = MonoFont,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accent
                    )
                }
                SheetIconKey(icon = Icons.Rounded.Close, onClick = onDismiss)
            }

            Hairline(color = CarbonLine)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                items(allTracks, key = { it.uriString }) { track ->
                    val isChecked = track.uriString in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isChecked) selected.remove(track.uriString)
                                else selected.add(track.uriString)
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isChecked) accent else CarbonBg)
                                .border(1.dp, if (isChecked) accent else CarbonLineStrong, RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = BodyFont),
                                color = BoneInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                                color = PewterInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Hairline(color = CarbonLine)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IndustrialButton(
                    label = "CANCEL",
                    onClick = onDismiss,
                    primary = false,
                    modifier = Modifier.weight(1f)
                )
                IndustrialButton(
                    label = "ADD (${selected.size})",
                    onClick = {
                        val chosen = allTracks.filter { it.uriString in selected }
                        if (chosen.isNotEmpty()) onAdd(chosen) else onDismiss()
                    },
                    primary = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SheetIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonLine),
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BoneInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

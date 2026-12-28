package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.formatDuration
import com.example.model.formatTotalDuration
import com.example.ui.ArtworkBox
import com.example.ui.CleanCard
import com.example.ui.CleanDivider
import com.example.ui.CleanTrackRow
import com.example.ui.EmptyStateCard
import com.example.ui.HeroGradientCard
import com.example.ui.PrimaryPillButton
import com.example.ui.QuickActionTile
import com.example.ui.RingProgressBadge
import com.example.ui.SectionHeader
import com.example.ui.theme.BodyFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SonicColors
import java.util.Calendar

@Composable
fun HomeScreen(
    tracks: List<AudioTrack>,
    favorites: List<AudioTrack>,
    playlists: List<Playlist>,
    recentlyPlayed: List<AudioTrack>,
    totalDurationMs: Long,
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    hasPermission: Boolean,
    showQualityBadge: Boolean,
    bottomInsetPadding: androidx.compose.ui.unit.Dp,
    onRequestPermission: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenFavoritesTab: () -> Unit,
    onOpenPlaylistsTab: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: () -> Unit,
    onShuffleAll: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onTrackMenu: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good Morning"
        in 12..17 -> "Good Afternoon"
        else -> "Good Evening"
    }
    val currentTrack = playbackState.currentTrack
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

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
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Brand + Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.heroBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = greeting,
                            style = TextStyle(
                                fontFamily = BodyFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            color = palette.inkSecondary
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = TextStyle(
                                fontFamily = DisplayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                letterSpacing = (-0.4).sp
                            ),
                            color = palette.ink
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = palette.ink
                    )
                }
            }
        }

        // Signature Deep Emerald Hero Card
        item {
            HeroGradientCard(
                modifier = Modifier
                    .testTag("home_hero_card")
                    .clickable {
                        if (currentTrack != null) onOpenPlayer()
                        else if (tracks.isNotEmpty()) onPlayTracks(tracks, 0)
                        else if (!hasPermission) onRequestPermission()
                    }
            ) {
                if (currentTrack != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (playbackState.isPlaying) "NOW PLAYING" else "PAUSED",
                                style = TextStyle(
                                    fontFamily = MonoFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = currentTrack.title,
                                style = TextStyle(
                                    fontFamily = DisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${currentTrack.artist} • ${formatDuration(playbackState.positionMs)} / ${formatDuration(playbackState.durationMs)}",
                                style = TextStyle(
                                    fontFamily = BodyFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        RingProgressBadge(
                            progress = progress,
                            label = "${(progress * 100).toInt()}%",
                            size = 62.dp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            val tag = effectsState.activeSummaryTags().firstOrNull() ?: "Studio Flat"
                            Text(
                                text = "DSP • $tag",
                                style = TextStyle(
                                    fontFamily = MonoFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("home_hero_play_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = palette.heroStart,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "YOUR LIBRARY",
                                style = TextStyle(
                                    fontFamily = MonoFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp
                                ),
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = if (tracks.isEmpty()) "0 Tracks" else "${tracks.size} Tracks",
                                style = TextStyle(
                                    fontFamily = DisplayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "${formatTotalDuration(totalDurationMs)} • ${playlists.size} playlists • ${favorites.size} favorites",
                                style = TextStyle(
                                    fontFamily = BodyFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (tracks.isNotEmpty()) {
                        PrimaryPillButton(
                            text = "Play All",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            containerColor = Color.White,
                            contentColor = palette.heroStart,
                            onClick = { onPlayTracks(tracks, 0) },
                            modifier = Modifier.testTag("home_play_all_button")
                        )
                    } else if (!hasPermission) {
                        PrimaryPillButton(
                            text = "Allow Storage Access",
                            leadingIcon = Icons.Rounded.LibraryMusic,
                            containerColor = Color.White,
                            contentColor = palette.heroStart,
                            onClick = onRequestPermission,
                            modifier = Modifier.testTag("home_permission_button")
                        )
                    } else {
                        PrimaryPillButton(
                            text = "Rescan Music",
                            leadingIcon = Icons.Rounded.Refresh,
                            containerColor = Color.White,
                            contentColor = palette.heroStart,
                            onClick = onRescanLibrary,
                            modifier = Modifier.testTag("home_rescan_button")
                        )
                    }
                }
            }
        }

        // 4 Quick Action Rounded-Square Tiles (matching reference layout)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Shuffle,
                    label = "Shuffle",
                    onClick = onShuffleAll,
                    iconTint = palette.primary,
                    wellColor = palette.surfaceSoft,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_shuffle")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Favorite,
                    label = "Favorites",
                    onClick = onOpenFavoritesTab,
                    iconTint = palette.chipCoral,
                    wellColor = palette.chipCoralBg,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_favorites")
                )
                QuickActionTile(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    label = "Playlists",
                    onClick = onOpenPlaylistsTab,
                    iconTint = palette.chipIndigo,
                    wellColor = palette.chipIndigoBg,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_playlists")
                )
                QuickActionTile(
                    icon = Icons.Rounded.Tune,
                    label = "Effects",
                    onClick = onOpenEffects,
                    iconTint = palette.chipAmber,
                    wellColor = palette.chipAmberBg,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_effects")
                )
            }
        }

        // Playlists Section (prominent horizontal cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Playlists",
                    actionLabel = "See All",
                    onActionClick = onOpenPlaylistsTab
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        CleanCard(
                            onClick = onCreatePlaylist,
                            cornerRadius = 18.dp,
                            backgroundColor = palette.surfaceSoft,
                            borderColor = palette.primary.copy(alpha = 0.25f),
                            modifier = Modifier
                                .width(136.dp)
                                .height(132.dp)
                                .testTag("home_new_playlist_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = palette.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = "New Playlist",
                                    style = TextStyle(
                                        fontFamily = DisplayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = palette.primary
                                )
                            }
                        }
                    }

                    items(playlists, key = { it.id }) { pl ->
                        CleanCard(
                            onClick = { onOpenPlaylist(pl) },
                            cornerRadius = 18.dp,
                            modifier = Modifier
                                .width(148.dp)
                                .height(132.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    ArtworkBox(
                                        uriString = pl.tracks.firstOrNull()?.artworkUriString,
                                        contentDescription = pl.name,
                                        cornerRadius = 12.dp,
                                        fallbackIcon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "${pl.tracks.size}",
                                        style = TextStyle(
                                            fontFamily = MonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = palette.primary
                                    )
                                }
                                Column {
                                    Text(
                                        text = pl.name,
                                        style = TextStyle(
                                            fontFamily = DisplayFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        ),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatTotalDuration(pl.totalDurationMs),
                                        style = TextStyle(
                                            fontFamily = BodyFont,
                                            fontSize = 11.sp
                                        ),
                                        color = palette.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favorites Highlight Card
        if (favorites.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Favorites",
                        actionLabel = "See All",
                        onActionClick = onOpenFavoritesTab
                    )
                    CleanCard(cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            favorites.take(4).forEachIndexed { idx, track ->
                                CleanTrackRow(
                                    track = track,
                                    isCurrent = currentTrack?.uriString == track.uriString,
                                    isPlaying = playbackState.isPlaying,
                                    showQualityBadge = showQualityBadge,
                                    onClick = { onPlayTracks(favorites, idx) },
                                    trailing = {
                                        IconButton(onClick = { onToggleFavorite(track.uriString) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Favorite,
                                                contentDescription = stringResource(R.string.cd_favorite),
                                                tint = palette.chipCoral,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                )
                                if (idx < favorites.take(4).lastIndex) {
                                    CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently Played Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Recently Played",
                    actionLabel = if (recentlyPlayed.isNotEmpty()) "Shuffle" else null,
                    onActionClick = if (recentlyPlayed.isNotEmpty()) {
                        { onPlayTracks(recentlyPlayed.shuffled(), 0) }
                    } else null
                )
                if (recentlyPlayed.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = "No recent tracks"
                    )
                } else {
                    CleanCard(cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            recentlyPlayed.take(8).forEachIndexed { idx, track ->
                                CleanTrackRow(
                                    track = track,
                                    isCurrent = currentTrack?.uriString == track.uriString,
                                    isPlaying = playbackState.isPlaying,
                                    showQualityBadge = showQualityBadge,
                                    onClick = { onPlayTracks(recentlyPlayed, idx) },
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = formatDuration(track.durationMs),
                                                style = TextStyle(
                                                    fontFamily = MonoFont,
                                                    fontSize = 11.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = palette.inkMuted
                                            )
                                            IconButton(onClick = { onTrackMenu(track) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = stringResource(R.string.cd_more_options),
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                )
                                if (idx < recentlyPlayed.take(8).lastIndex) {
                                    CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

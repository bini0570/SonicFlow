package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.ui.components.ArtworkImage
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.PlayingEqualizerBars
import com.example.ui.components.SkeletonTrackList
import com.example.ui.components.VelvetLogoMark
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.components.pressScale
import com.example.ui.components.rememberArtworkPalette
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    hasPermission: Boolean,
    isScanning: Boolean,
    playbackState: PlaybackUiState,
    allTracks: List<AudioTrack>,
    recentlyPlayed: List<AudioTrack>,
    recentlyAdded: List<AudioTrack>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playlists: List<Playlist>,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestPermission: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onOpenAudioFile: () -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val spotlightTrack = playbackState.currentTrack ?: recentlyPlayed.firstOrNull()
    val palette = rememberArtworkPalette(
        artworkUri = spotlightTrack?.artworkUriString,
        fallbackPrimary = primary,
        fallbackSecondary = secondary
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.primaryGlow.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.maxDimension * 0.52f
                    ),
                    radius = size.maxDimension * 0.52f,
                    center = Offset(size.width * 0.5f, size.height * 0.14f)
                )
            }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            // Top Banner: Stretched System App Name in Warm Backlit Studio Frame
            item(key = "top_bar") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = SubtleBorder
                        ),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_top_banner")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            BgCard.copy(alpha = 0.98f),
                                            com.example.ui.theme.BgSecondary.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VelvetLogoMark(size = 38.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 3.6.sp
                                    ),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_brand_title")
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = onOpenSearch,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_search_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(BgElevated.copy(alpha = 0.85f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = stringResource(R.string.action_search),
                                            tint = TextPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_settings_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(BgElevated.copy(alpha = 0.85f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = stringResource(R.string.action_settings),
                                            tint = TextPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isScanning && allTracks.isEmpty()) {
                item(key = "scanning_skeleton") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SkeletonTrackList(count = 6)
                    }
                }
            } else if (allTracks.isEmpty() && recentlyPlayed.isEmpty()) {
                item(key = "empty_home") {
                    MinimalEmptyHome(
                        hasPermission = hasPermission,
                        onRequestPermission = onRequestPermission,
                        onRefresh = onRefreshLibrary,
                        onOpenFile = onOpenAudioFile
                    )
                }
            } else {
                // 1. Large Recently Played Artwork Hero
                if (recentlyPlayed.isNotEmpty()) {
                    item(key = "recently_played_hero") {
                        val hero = recentlyPlayed.first()
                        val interaction = remember { MutableInteractionSource() }
                        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                            SectionTitle("Recently Played")
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.18f)
                                    .clip(RoundedCornerShape(26.dp))
                                    .pressScale(interaction, 0.985f)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlayTracks(recentlyPlayed, 0)
                                    }
                                    .testTag("home_recent_hero")
                            ) {
                                ArtworkImage(
                                    artworkUri = hero.artworkUriString,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(26.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Black.copy(alpha = 0.86f)
                                                )
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hero.title,
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = hero.artist,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(R.string.cd_play_pause),
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Continue Listening
                val continueTrack = playbackState.currentTrack ?: recentlyPlayed.getOrNull(1)
                if (continueTrack != null) {
                    item(key = "continue_listening") {
                        val isActiveCurrent = playbackState.currentTrack?.uriString == continueTrack.uriString
                        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                            SectionTitle("Continue Listening")
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                onClick = {
                                    if (isActiveCurrent) {
                                        onOpenFullPlayer()
                                    } else {
                                        val idx = recentlyPlayed.indexOfFirst { it.uriString == continueTrack.uriString }
                                            .coerceAtLeast(0)
                                        onPlayTracks(recentlyPlayed, idx)
                                    }
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = BgCard.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth().testTag("home_continue_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkImage(
                                        artworkUri = continueTrack.artworkUriString,
                                        modifier = Modifier.size(64.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = continueTrack.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = continueTrack.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isActiveCurrent && playbackState.isPlaying) {
                                        PlayingEqualizerBars(isPlaying = true, color = primary)
                                        Spacer(Modifier.width(12.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (isActiveCurrent) onTogglePlayPause()
                                            else {
                                                val idx = allTracks.indexOfFirst { it.uriString == continueTrack.uriString }
                                                if (idx >= 0) onPlayTracks(allTracks, idx)
                                                else onPlayTracks(listOf(continueTrack), 0)
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(primary.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isActiveCurrent && playbackState.isPlaying) {
                                                    Icons.Rounded.Pause
                                                } else Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(R.string.cd_play_pause),
                                                tint = primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Recently Added Music
                if (recentlyAdded.isNotEmpty()) {
                    item(key = "recently_added") {
                        Column {
                            SectionTitle("Recently Added", modifier = Modifier.padding(horizontal = 20.dp))
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                itemsIndexed(recentlyAdded, key = { _, t -> "ra_${t.uriString}" }) { idx, track ->
                                    LargeArtworkSquareCard(
                                        artworkUri = track.artworkUriString,
                                        title = track.title,
                                        subtitle = track.artist,
                                        onClick = { onPlayTracks(recentlyAdded, idx) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Albums
                if (albums.isNotEmpty()) {
                    item(key = "home_albums") {
                        Column {
                            SectionTitle("Albums", modifier = Modifier.padding(horizontal = 20.dp))
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(albums.take(14), key = { "ha_${it.id}_${it.name}" }) { album ->
                                    LargeArtworkSquareCard(
                                        artworkUri = album.artworkUriString,
                                        title = album.name,
                                        subtitle = album.artist,
                                        onClick = { onOpenAlbum(album) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Artists
                if (artists.isNotEmpty()) {
                    item(key = "home_artists") {
                        Column {
                            SectionTitle("Artists", modifier = Modifier.padding(horizontal = 20.dp))
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(artists.take(14), key = { "har_${it.name}" }) { artist ->
                                    ArtistCircleCard(
                                        artist = artist,
                                        onClick = { onOpenArtist(artist) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Playlists
                if (playlists.isNotEmpty()) {
                    item(key = "home_playlists") {
                        Column {
                            SectionTitle("Playlists", modifier = Modifier.padding(horizontal = 20.dp))
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(playlists, key = { "hp_${it.id}" }) { playlist ->
                                    val interaction = remember { MutableInteractionSource() }
                                    Column(
                                        modifier = Modifier
                                            .width(148.dp)
                                            .pressScale(interaction, 0.96f)
                                            .clickable(
                                                interactionSource = interaction,
                                                indication = null
                                            ) { onOpenPlaylist(playlist) }
                                    ) {
                                        PlaylistCollageArtwork(
                                            tracks = playlist.tracks,
                                            modifier = Modifier.size(148.dp),
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${playlist.tracks.size} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1
                                        )
                                    }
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
private fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = TextPrimary,
        modifier = modifier
    )
}

@Composable
private fun LargeArtworkSquareCard(
    artworkUri: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(152.dp)
            .pressScale(interaction, 0.96f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        ArtworkImage(
            artworkUri = artworkUri,
            modifier = Modifier.size(152.dp),
            shape = RoundedCornerShape(18.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArtistCircleCard(
    artist: ArtistGroup,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(116.dp)
            .pressScale(interaction, 0.96f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (artist.artworkUriString != null) {
            ArtworkImage(
                artworkUri = artist.artworkUriString,
                modifier = Modifier.size(108.dp),
                shape = CircleShape
            )
        } else {
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .clip(CircleShape)
                    .background(BgElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MinimalEmptyHome(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(BgElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(42.dp)
            )
        }

        Text(
            text = stringResource(R.string.empty_no_music),
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            modifier = Modifier.testTag("empty_no_music_title")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!hasPermission) {
                VelvetPrimaryButton(
                    onClick = onRequestPermission,
                    modifier = Modifier.testTag("empty_grant_permission_button")
                ) {
                    Text(stringResource(R.string.action_grant_permission))
                }
            } else {
                VelvetPrimaryButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("empty_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_refresh))
                }
            }

            VelvetSecondaryButton(
                onClick = onOpenFile,
                modifier = Modifier.testTag("empty_open_file_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_open_file))
            }
        }
    }
}

package com.example.ui.library

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioTrack
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.Playlist
import com.example.model.formatDuration
import com.example.model.formatTotalDuration
import com.example.ui.components.ArtworkImage
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.components.rememberArtworkPalette
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AlbumDetailPage(
    album: AlbumGroup,
    favoriteUris: Set<String>,
    currentPlayingUri: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int) -> Unit,
    onShuffle: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenArtistByName: (String) -> Unit
) {
    BackHandler { onBack() }
    val primary = MaterialTheme.colorScheme.primary
    val palette = rememberArtworkPalette(
        artworkUri = album.artworkUriString,
        fallbackPrimary = primary,
        fallbackSecondary = MaterialTheme.colorScheme.secondary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .testTag("album_detail_page")
    ) {
        if (album.artworkUriString != null) {
            ArtworkImage(
                artworkUri = album.artworkUriString,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .blur(36.dp),
                shape = RoundedCornerShape(0.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.primaryGlow.copy(alpha = 0.28f),
                            BgMain.copy(alpha = 0.65f),
                            BgMain
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(BgCard.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    ArtworkImage(
                        artworkUri = album.artworkUriString,
                        modifier = Modifier.size(216.dp),
                        shape = RoundedCornerShape(24.dp)
                    )

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = album.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = album.artist,
                        style = MaterialTheme.typography.titleSmall,
                        color = primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenArtistByName(album.artist) }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${album.tracks.size} songs  ·  ${formatTotalDuration(album.totalDurationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VelvetPrimaryButton(
                            onClick = { onPlayTrack(album.tracks, 0) },
                            modifier = Modifier.weight(1f).testTag("album_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                        VelvetSecondaryButton(
                            onClick = { onShuffle(album.tracks) },
                            modifier = Modifier.weight(1f).testTag("album_shuffle_button")
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            itemsIndexed(album.tracks, key = { idx, t -> "alb_${idx}_${t.uriString}" }) { idx, track ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.uriString == currentPlayingUri,
                        isPlaying = isPlaying,
                        isFavorite = track.uriString in favoriteUris,
                        onClick = { onPlayTrack(album.tracks, idx) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track.uriString) }
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistDetailPage(
    artist: ArtistGroup,
    artistAlbums: List<AlbumGroup>,
    favoriteUris: Set<String>,
    currentPlayingUri: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int) -> Unit,
    onShuffle: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .testTag("artist_detail_page")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(BgCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (artist.artworkUriString != null) {
                        ArtworkImage(
                            artworkUri = artist.artworkUriString,
                            modifier = Modifier.size(164.dp),
                            shape = CircleShape
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(164.dp).clip(CircleShape).background(BgElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = TextMuted, modifier = Modifier.size(56.dp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${artist.tracks.size} songs  ·  ${artistAlbums.size} albums",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VelvetPrimaryButton(
                            onClick = { onPlayTrack(artist.tracks, 0) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                        VelvetSecondaryButton(
                            onClick = { onShuffle(artist.tracks) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                }
            }

            if (artistAlbums.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 14.dp)) {
                        Text(
                            text = "Albums",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(artistAlbums, key = { "artalb_${it.id}_${it.name}" }) { alb ->
                                Column(
                                    modifier = Modifier
                                        .width(136.dp)
                                        .clickable { onOpenAlbum(alb) }
                                ) {
                                    ArtworkImage(alb.artworkUriString, modifier = Modifier.size(136.dp), shape = RoundedCornerShape(16.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(alb.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${alb.tracks.size} songs", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Songs",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }

            itemsIndexed(artist.tracks, key = { idx, t -> "artt_${idx}_${t.uriString}" }) { idx, track ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.uriString == currentPlayingUri,
                        isPlaying = isPlaying,
                        isFavorite = track.uriString in favoriteUris,
                        onClick = { onPlayTrack(artist.tracks, idx) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track.uriString) }
                    )
                }
            }
        }
    }
}

@Composable
fun FolderOrGenreDetailPage(
    title: String,
    isFolder: Boolean,
    tracks: List<AudioTrack>,
    favoriteUris: Set<String>,
    currentPlayingUri: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int) -> Unit,
    onShuffle: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    BackHandler { onBack() }
    val totalMs = tracks.sumOf { it.durationMs.coerceAtLeast(0L) }

    Box(modifier = Modifier.fillMaxSize().background(BgMain)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(BgCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(BgElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFolder) Icons.Rounded.Folder else Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tracks.size} songs  ·  ${formatTotalDuration(totalMs)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        VelvetPrimaryButton(onClick = { onPlayTrack(tracks, 0) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                        VelvetSecondaryButton(onClick = { onShuffle(tracks) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            itemsIndexed(tracks, key = { idx, t -> "fg_${idx}_${t.uriString}" }) { idx, track ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.uriString == currentPlayingUri,
                        isPlaying = isPlaying,
                        isFavorite = track.uriString in favoriteUris,
                        onClick = { onPlayTrack(tracks, idx) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track.uriString) }
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailPage(
    playlist: Playlist,
    currentPlayingUri: String?,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onAddSongs: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onRemoveAt: (Int) -> Unit,
    onMoveTrack: (Int, Int) -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .testTag("playlist_detail_page")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(BgCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = TextPrimary)
                            }
                        }
                        Row {
                            IconButton(onClick = onAddSongs) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add songs", tint = TextPrimary)
                            }
                            IconButton(onClick = onRename) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = TextSecondary)
                            }
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ErrorRed)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    PlaylistCollageArtwork(
                        tracks = playlist.tracks,
                        modifier = Modifier.size(196.dp),
                        shape = RoundedCornerShape(24.dp)
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${playlist.tracks.size} tracks  ·  ${formatTotalDuration(playlist.totalDurationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VelvetPrimaryButton(
                            onClick = onPlay,
                            enabled = playlist.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                        VelvetSecondaryButton(
                            onClick = onShuffle,
                            enabled = playlist.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            if (playlist.tracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VelvetSecondaryButton(onClick = onAddSongs) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Songs")
                        }
                    }
                }
            } else {
                itemsIndexed(playlist.tracks, key = { idx, t -> "pld_${idx}_${t.uriString}" }) { idx, track ->
                    val isCurrent = track.uriString == currentPlayingUri
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else BgCard.copy(alpha = 0.55f))
                            .clickable { onPlayAt(idx) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(track.artworkUriString, modifier = Modifier.size(44.dp), shape = RoundedCornerShape(10.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium),
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist}  ·  ${formatDuration(track.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { if (idx > 0) onMoveTrack(idx, idx - 1) }, enabled = idx > 0) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) TextSecondary else TextMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { if (idx < playlist.tracks.lastIndex) onMoveTrack(idx, idx + 1) }, enabled = idx < playlist.tracks.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (idx < playlist.tracks.lastIndex) TextSecondary else TextMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRemoveAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

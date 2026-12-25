package com.example.ui.playlists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.formatTotalDuration
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.pressScale
import com.example.ui.library.CreateOrRenamePlaylistDialog
import com.example.ui.library.PickSongsForPlaylistDialog
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    allTracks: List<AudioTrack>,
    onOpenPlaylist: (Playlist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onShufflePlaylist: (Playlist) -> Unit,
    onAddTrackToPlaylist: (Long, AudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var addSongsTarget by remember { mutableStateOf<Playlist?>(null) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        LiquidAuroraBackground(
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            intensity = 0.36f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Sleek Studio Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.nav_playlists),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        letterSpacing = (-0.6).sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, SubtleBorder, RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${playlists.size}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                VelvetPrimaryButton(
                    onClick = { showCreateDialog = true },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "New",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            if (playlists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 148.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        title = stringResource(R.string.empty_no_playlists),
                        subtitle = "Create a playlist to collect your favorite late-night tracks, moods, and sessions.",
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        actionLabel = "Create Playlist",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(154.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 148.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        PlaylistGridCard(
                            playlist = playlist,
                            onOpen = { onOpenPlaylist(playlist) },
                            onPlay = { onPlayPlaylist(playlist) },
                            onShuffle = { onShufflePlaylist(playlist) },
                            onAddSongs = { addSongsTarget = playlist },
                            onRename = { renameTarget = playlist },
                            onDelete = { onDeletePlaylist(playlist.id) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateOrRenamePlaylistDialog(
            title = "New Playlist",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = onCreatePlaylist
        )
    }

    renameTarget?.let { target ->
        CreateOrRenamePlaylistDialog(
            title = "Rename Playlist",
            initialName = target.name,
            confirmLabel = "Save",
            onDismiss = { renameTarget = null },
            onConfirm = { newName -> onRenamePlaylist(target.id, newName) }
        )
    }

    addSongsTarget?.let { target ->
        PickSongsForPlaylistDialog(
            playlistName = target.name,
            allTracks = allTracks,
            onDismiss = { addSongsTarget = null },
            onAddSelected = { picked ->
                picked.forEach { track -> onAddTrackToPlaylist(target.id, track) }
            }
        )
    }
}

@Composable
internal fun PlaylistGridCard(
    playlist: Playlist,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onAddSongs: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val haptics = LocalHapticFeedback.current
    val playInteraction = remember { MutableInteractionSource() }

    GlassSurface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        backgroundColor = BgCard.copy(alpha = 0.78f),
        borderTopAlpha = 0.14f,
        modifier = modifier
            .fillMaxWidth()
            .testTag("playlist_card_${playlist.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                PlaylistCollageArtwork(
                    tracks = playlist.tracks,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(15.dp)
                )

                // Track count glass pill on top-left
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BgMain.copy(alpha = 0.72f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${playlist.tracks.size}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = TextPrimary
                    )
                }

                // Floating glowing play button on bottom-right when playlist has tracks
                if (playlist.tracks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(36.dp)
                            .pressScale(playInteraction, 0.90f)
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                ambientColor = primary.copy(alpha = 0.55f),
                                spotColor = secondary.copy(alpha = 0.45f)
                            )
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(primary, secondary)))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPlay()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${playlist.name}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    val meta = if (playlist.tracks.isEmpty()) {
                        "Empty playlist"
                    } else {
                        "${playlist.tracks.size} tracks · ${formatTotalDuration(playlist.totalDurationMs)}"
                    }
                    Text(
                        text = meta,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = BgSecondary,
                        border = BorderStroke(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))
                            )
                        )
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play", color = TextPrimary, fontFamily = PlusJakartaSansFamily) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = primary) },
                            onClick = {
                                menuOpen = false
                                onPlay()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Shuffle", color = TextPrimary, fontFamily = PlusJakartaSansFamily) },
                            leadingIcon = { Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = secondary) },
                            onClick = {
                                menuOpen = false
                                onShuffle()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Songs", color = TextPrimary, fontFamily = PlusJakartaSansFamily) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = TextSecondary) },
                            onClick = {
                                menuOpen = false
                                onAddSongs()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Rename", color = TextPrimary, fontFamily = PlusJakartaSansFamily) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = TextSecondary) },
                            onClick = {
                                menuOpen = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = ErrorRed, fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = ErrorRed) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

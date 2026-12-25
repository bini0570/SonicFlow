package com.example.ui.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.model.LibraryLayoutMode
import com.example.model.LibrarySortOption
import com.example.model.LibrarySubTab
import com.example.model.Playlist
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SkeletonTrackList
import com.example.ui.components.TrackRowItem
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    hasPermission: Boolean,
    isScanning: Boolean,
    tracks: List<AudioTrack>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    folders: List<FolderGroup>,
    genres: List<GenreGroup>,
    playlists: List<Playlist>,
    favoriteUris: Set<String>,
    currentPlayingUri: String?,
    isPlaying: Boolean,
    sortOption: LibrarySortOption,
    layoutMode: LibraryLayoutMode,
    onRequestPermission: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onOpenAudioFile: () -> Unit,
    onOpenSearch: () -> Unit,
    onSortOptionChange: (LibrarySortOption) -> Unit,
    onLayoutModeChange: (LibraryLayoutMode) -> Unit,
    onPlayTrackFromList: (List<AudioTrack>, Int) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddTrackToPlaylist: (Long, AudioTrack) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenFolder: (FolderGroup) -> Unit,
    onOpenGenre: (GenreGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(LibrarySubTab.SONGS) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showLayoutMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var addTrackTarget by remember { mutableStateOf<AudioTrack?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Top Bar: Library + Search + Layout Switcher + Sort + More
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("library_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.action_search), tint = TextPrimary)
                    }

                    Box {
                        val layoutIcon = when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> Icons.AutoMirrored.Rounded.ViewList
                            LibraryLayoutMode.GRID -> Icons.Rounded.GridView
                            LibraryLayoutMode.LARGE_ARTWORK -> Icons.Rounded.ViewAgenda
                        }
                        IconButton(
                            onClick = { showLayoutMenu = true },
                            modifier = Modifier.testTag("library_layout_button")
                        ) {
                            Icon(layoutIcon, contentDescription = "Switch layout", tint = TextSecondary)
                        }
                        DropdownMenu(
                            expanded = showLayoutMenu,
                            onDismissRequest = { showLayoutMenu = false },
                            containerColor = BgCard
                        ) {
                            LibraryLayoutMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    LibraryLayoutMode.COMPACT_LIST -> Icons.AutoMirrored.Rounded.ViewList
                                    LibraryLayoutMode.GRID -> Icons.Rounded.GridView
                                    LibraryLayoutMode.LARGE_ARTWORK -> Icons.Rounded.ViewAgenda
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            color = if (mode == layoutMode) MaterialTheme.colorScheme.primary else TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (mode == layoutMode) MaterialTheme.colorScheme.primary else TextSecondary
                                        )
                                    },
                                    onClick = {
                                        onLayoutModeChange(mode)
                                        showLayoutMenu = false
                                    },
                                    modifier = Modifier.testTag("layout_mode_${mode.name}")
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("library_sort_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = TextSecondary)
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = BgCard
                        ) {
                            LibrarySortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (option == sortOption) "✓ ${option.label}" else option.label,
                                            color = if (option == sortOption) MaterialTheme.colorScheme.primary else TextPrimary
                                        )
                                    },
                                    onClick = {
                                        onSortOptionChange(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true }
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = TextSecondary)
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = BgCard
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_refresh)) },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onRefreshLibrary()
                                },
                                modifier = Modifier.testTag("library_refresh_button")
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_open_file)) },
                                leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenAudioFile()
                                },
                                modifier = Modifier.testTag("library_open_file_button")
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Sub-tabs: Songs · Albums · Artists · Folders · Genres
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LibrarySubTab.entries) { subTab ->
                    val selected = selectedSubTab == subTab
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else BgSecondary,
                        animationSpec = tween(180),
                        label = "subtab_bg"
                    )
                    val border by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else SubtleBorder,
                        animationSpec = tween(180),
                        label = "subtab_border"
                    )
                    Surface(
                        onClick = { selectedSubTab = subTab },
                        shape = RoundedCornerShape(50),
                        color = bg,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.testTag("library_subtab_${subTab.name}")
                    ) {
                        Text(
                            text = subTab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (!hasPermission && tracks.isEmpty()) {
                EmptyOrPermissionBox(
                    hasPermission = false,
                    onRequestPermission = onRequestPermission,
                    onRefresh = onRefreshLibrary,
                    onOpenAudioFile = onOpenAudioFile
                )
            } else if (isScanning && tracks.isEmpty()) {
                SkeletonTrackList(count = 7)
            } else if (tracks.isEmpty()) {
                EmptyOrPermissionBox(
                    hasPermission = true,
                    onRequestPermission = onRequestPermission,
                    onRefresh = onRefreshLibrary,
                    onOpenAudioFile = onOpenAudioFile
                )
            } else {
                when (selectedSubTab) {
                    LibrarySubTab.SONGS -> {
                        when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    itemsIndexed(tracks, key = { idx, t -> "ls_${idx}_${t.uriString}" }) { idx, track ->
                                        TrackRowItem(
                                            track = track,
                                            isCurrent = track.uriString == currentPlayingUri,
                                            isPlaying = isPlaying,
                                            isFavorite = track.uriString in favoriteUris,
                                            onClick = { onPlayTrackFromList(tracks, idx) },
                                            onPlayNext = { onPlayNext(track) },
                                            onAddToQueue = { onAddToQueue(track) },
                                            onAddToPlaylist = { addTrackTarget = track },
                                            onToggleFavorite = { onToggleFavorite(track.uriString) },
                                            modifier = Modifier.testTag("song_row_$idx")
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.GRID -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(152.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    itemsIndexed(tracks, key = { idx, t -> "lg_${idx}_${t.uriString}" }) { idx, track ->
                                        GridArtworkCard(
                                            artworkUri = track.artworkUriString,
                                            title = track.title,
                                            subtitle = track.artist,
                                            highlight = track.uriString == currentPlayingUri,
                                            onClick = { onPlayTrackFromList(tracks, idx) },
                                            modifier = Modifier.testTag("song_row_$idx")
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.LARGE_ARTWORK -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    itemsIndexed(tracks, key = { idx, t -> "ll_${idx}_${t.uriString}" }) { idx, track ->
                                        LargeArtworkBannerCard(
                                            artworkUri = track.artworkUriString,
                                            title = track.title,
                                            subtitle = track.artist,
                                            onClick = { onPlayTrackFromList(tracks, idx) },
                                            modifier = Modifier.testTag("song_row_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LibrarySubTab.ALBUMS -> {
                        when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(albums, key = { "al_${it.id}_${it.name}" }) { album ->
                                        CompactGroupRow(
                                            artworkUri = album.artworkUriString,
                                            fallbackIcon = Icons.Rounded.MusicNote,
                                            title = album.name,
                                            subtitle = "${album.artist}  ·  ${album.tracks.size} songs",
                                            onClick = { onOpenAlbum(album) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.GRID -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(152.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(albums, key = { "ag_${it.id}_${it.name}" }) { album ->
                                        GridArtworkCard(
                                            artworkUri = album.artworkUriString,
                                            title = album.name,
                                            subtitle = album.artist,
                                            onClick = { onOpenAlbum(album) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.LARGE_ARTWORK -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(albums, key = { "alrg_${it.id}_${it.name}" }) { album ->
                                        LargeArtworkBannerCard(
                                            artworkUri = album.artworkUriString,
                                            title = album.name,
                                            subtitle = "${album.artist}  ·  ${album.tracks.size} songs",
                                            onClick = { onOpenAlbum(album) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LibrarySubTab.ARTISTS -> {
                        when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(artists, key = { "arl_${it.name}" }) { artist ->
                                        CompactGroupRow(
                                            artworkUri = artist.artworkUriString,
                                            fallbackIcon = Icons.Rounded.Person,
                                            title = artist.name,
                                            subtitle = "${artist.tracks.size} songs  ·  ${artist.albumCount} albums",
                                            isCircle = true,
                                            onClick = { onOpenArtist(artist) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.GRID -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(152.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(artists, key = { "arg_${it.name}" }) { artist ->
                                        GridArtworkCard(
                                            artworkUri = artist.artworkUriString,
                                            title = artist.name,
                                            subtitle = "${artist.tracks.size} songs",
                                            isCircle = true,
                                            onClick = { onOpenArtist(artist) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.LARGE_ARTWORK -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(artists, key = { "arlrg_${it.name}" }) { artist ->
                                        LargeArtworkBannerCard(
                                            artworkUri = artist.artworkUriString,
                                            title = artist.name,
                                            subtitle = "${artist.tracks.size} songs  ·  ${artist.albumCount} albums",
                                            onClick = { onOpenArtist(artist) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LibrarySubTab.FOLDERS -> {
                        when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(folders, key = { "fdl_${it.path}" }) { folder ->
                                        CompactGroupRow(
                                            artworkUri = null,
                                            fallbackIcon = Icons.Rounded.Folder,
                                            title = folder.name,
                                            subtitle = "${folder.tracks.size} songs",
                                            onClick = { onOpenFolder(folder) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.GRID -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(152.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(folders, key = { "fdg_${it.path}" }) { folder ->
                                        GridArtworkCard(
                                            artworkUri = folder.artworkUriString,
                                            title = folder.name,
                                            subtitle = "${folder.tracks.size} songs",
                                            onClick = { onOpenFolder(folder) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.LARGE_ARTWORK -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(folders, key = { "fdlrg_${it.path}" }) { folder ->
                                        LargeArtworkBannerCard(
                                            artworkUri = folder.artworkUriString,
                                            title = folder.name,
                                            subtitle = "${folder.tracks.size} songs",
                                            onClick = { onOpenFolder(folder) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LibrarySubTab.GENRES -> {
                        when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(genres, key = { "gnl_${it.name}" }) { genre ->
                                        CompactGroupRow(
                                            artworkUri = genre.artworkUriString,
                                            fallbackIcon = Icons.Rounded.LibraryMusic,
                                            title = genre.name,
                                            subtitle = "${genre.tracks.size} songs",
                                            onClick = { onOpenGenre(genre) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.GRID -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(152.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(genres, key = { "gng_${it.name}" }) { genre ->
                                        GridArtworkCard(
                                            artworkUri = genre.artworkUriString,
                                            title = genre.name,
                                            subtitle = "${genre.tracks.size} songs",
                                            onClick = { onOpenGenre(genre) }
                                        )
                                    }
                                }
                            }
                            LibraryLayoutMode.LARGE_ARTWORK -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    contentPadding = PaddingValues(bottom = 110.dp)
                                ) {
                                    items(genres, key = { "gnlrg_${it.name}" }) { genre ->
                                        LargeArtworkBannerCard(
                                            artworkUri = genre.artworkUriString,
                                            title = genre.name,
                                            subtitle = "${genre.tracks.size} songs",
                                            onClick = { onOpenGenre(genre) }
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

    addTrackTarget?.let { track ->
        AddTrackToPlaylistDialog(
            track = track,
            playlists = playlists,
            onDismiss = { addTrackTarget = null },
            onSelectPlaylist = { pid -> onAddTrackToPlaylist(pid, track) },
            onCreateNewPlaylist = { name -> onCreatePlaylist(name) }
        )
    }
}

@Composable
private fun CompactGroupRow(
    artworkUri: String?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isCircle: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val shape = if (isCircle) CircleShape else RoundedCornerShape(12.dp)
        if (artworkUri != null) {
            ArtworkImage(artworkUri = artworkUri, modifier = Modifier.size(50.dp), shape = shape)
        } else {
            Box(
                modifier = Modifier.size(50.dp).clip(shape).background(BgElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(fallbackIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GridArtworkCard(
    artworkUri: String?,
    title: String,
    subtitle: String,
    isCircle: Boolean = false,
    highlight: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        ArtworkImage(
            artworkUri = artworkUri,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            shape = if (isCircle) CircleShape else RoundedCornerShape(18.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlight) MaterialTheme.colorScheme.primary else TextPrimary,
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
private fun LargeArtworkBannerCard(
    artworkUri: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.45f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        ArtworkImage(artworkUri = artworkUri, modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(22.dp))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EmptyOrPermissionBox(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAudioFile: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(72.dp).clip(CircleShape).background(BgElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
            }
            Text(stringResource(R.string.empty_no_music), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasPermission) {
                    VelvetPrimaryButton(onClick = onRequestPermission, modifier = Modifier.testTag("grant_permission_button")) {
                        Text(stringResource(R.string.action_grant_permission))
                    }
                } else {
                    VelvetPrimaryButton(onClick = onRefresh) {
                        Text(stringResource(R.string.action_refresh))
                    }
                }
                VelvetSecondaryButton(onClick = onOpenAudioFile) {
                    Text(stringResource(R.string.action_open_file))
                }
            }
        }
    }
}

package com.example.ui.index

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import com.example.audio.PlaybackUiState
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioTrack
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.LibraryLayoutMode
import com.example.model.LibrarySortOption
import com.example.model.Playlist
import com.example.model.formatDuration
import com.example.model.formatTotalDuration
import com.example.ui.ArtworkBox
import com.example.ui.CleanCard
import com.example.ui.CleanDivider
import com.example.ui.CleanTrackRow
import com.example.ui.EmptyStateCard
import com.example.ui.FilterChipPill
import com.example.ui.HeroGradientCard
import com.example.ui.PrimaryPillButton
import com.example.ui.theme.BodyFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.MonoFont
import com.example.ui.theme.SonicColors

enum class LibraryFilterTab(val label: String) {
    SONGS("Songs"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    GENRES("Genres")
}

sealed interface LibraryDetail {
    data class Album(val group: AlbumGroup) : LibraryDetail
    data class Artist(val group: ArtistGroup) : LibraryDetail
    data class PlaylistDetail(val playlistId: Long) : LibraryDetail
    data class Folder(val group: FolderGroup) : LibraryDetail
    data class Genre(val group: GenreGroup) : LibraryDetail
}

@Composable
fun IndexScreen(
    selectedTab: LibraryFilterTab,
    onSelectTab: (LibraryFilterTab) -> Unit,
    activeDetail: LibraryDetail?,
    onOpenDetail: (LibraryDetail?) -> Unit,
    tracks: List<AudioTrack>,
    favorites: List<AudioTrack>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playlists: List<Playlist>,
    folders: List<FolderGroup>,
    genres: List<GenreGroup>,
    playbackState: PlaybackUiState,
    sortOption: LibrarySortOption,
    layoutMode: LibraryLayoutMode,
    isScanning: Boolean,
    hasPermission: Boolean,
    showQualityBadge: Boolean,
    bottomInsetPadding: Dp,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onSortChange: (LibrarySortOption) -> Unit,
    onLayoutChange: (LibraryLayoutMode) -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onShuffleTracks: (List<AudioTrack>) -> Unit,
    onTrackMenu: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCreatePlaylist: () -> Unit,
    onRenamePlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onAddSongsToPlaylist: (Playlist) -> Unit,
    onRemoveFromPlaylist: (Long, Int) -> Unit,
    onMoveInPlaylist: (Long, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SonicColors
    val currentUri = playbackState.currentTrack?.uriString

    if (activeDetail != null) {
        BackHandler { onOpenDetail(null) }
        val resolvedTitle: String
        val resolvedSubtitle: String
        val resolvedArt: String?
        val detailTracks: List<AudioTrack>
        val activePlaylist: Playlist?

        when (activeDetail) {
            is LibraryDetail.Album -> {
                resolvedTitle = activeDetail.group.name
                resolvedSubtitle = "${activeDetail.group.artist} • ${activeDetail.group.tracks.size} tracks"
                resolvedArt = activeDetail.group.artworkUriString
                detailTracks = activeDetail.group.tracks
                activePlaylist = null
            }
            is LibraryDetail.Artist -> {
                resolvedTitle = activeDetail.group.name
                resolvedSubtitle = "${activeDetail.group.albumCount} albums • ${activeDetail.group.tracks.size} tracks"
                resolvedArt = activeDetail.group.artworkUriString
                detailTracks = activeDetail.group.tracks
                activePlaylist = null
            }
            is LibraryDetail.Folder -> {
                resolvedTitle = activeDetail.group.name
                resolvedSubtitle = "${activeDetail.group.tracks.size} tracks"
                resolvedArt = activeDetail.group.artworkUriString
                detailTracks = activeDetail.group.tracks
                activePlaylist = null
            }
            is LibraryDetail.Genre -> {
                resolvedTitle = activeDetail.group.name
                resolvedSubtitle = "${activeDetail.group.tracks.size} tracks"
                resolvedArt = activeDetail.group.artworkUriString
                detailTracks = activeDetail.group.tracks
                activePlaylist = null
            }
            is LibraryDetail.PlaylistDetail -> {
                val pl = playlists.firstOrNull { it.id == activeDetail.playlistId }
                if (pl == null) {
                    onOpenDetail(null)
                    return
                }
                resolvedTitle = pl.name
                resolvedSubtitle = "${pl.tracks.size} tracks • ${formatTotalDuration(pl.totalDurationMs)}"
                resolvedArt = pl.tracks.firstOrNull()?.artworkUriString
                detailTracks = pl.tracks
                activePlaylist = pl
            }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { onOpenDetail(null) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                if (activePlaylist != null) {
                    Row {
                        IconButton(onClick = { onAddSongsToPlaylist(activePlaylist) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add songs", tint = palette.primary)
                        }
                        IconButton(onClick = { onRenamePlaylist(activePlaylist) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", tint = palette.ink)
                        }
                        IconButton(onClick = {
                            onDeletePlaylist(activePlaylist)
                            onOpenDetail(null)
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = palette.danger)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomInsetPadding + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeroGradientCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ArtworkBox(
                                uriString = resolvedArt,
                                contentDescription = resolvedTitle,
                                cornerRadius = 16.dp,
                                modifier = Modifier.size(68.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedTitle,
                                    style = TextStyle(
                                        fontFamily = DisplayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = resolvedSubtitle,
                                    style = TextStyle(
                                        fontFamily = BodyFont,
                                        fontSize = 12.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryPillButton(
                                text = "Play",
                                leadingIcon = Icons.Rounded.PlayArrow,
                                containerColor = Color.White,
                                contentColor = palette.heroStart,
                                enabled = detailTracks.isNotEmpty(),
                                onClick = { onPlayTracks(detailTracks, 0) }
                            )
                            PrimaryPillButton(
                                text = "Shuffle",
                                leadingIcon = Icons.Rounded.Shuffle,
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White,
                                enabled = detailTracks.isNotEmpty(),
                                onClick = { onShuffleTracks(detailTracks) }
                            )
                        }
                    }
                }

                if (detailTracks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.MusicNote,
                            title = "No Tracks",
                            actionLabel = if (activePlaylist != null) "Add Songs" else null,
                            onAction = if (activePlaylist != null) {
                                { onAddSongsToPlaylist(activePlaylist) }
                            } else null
                        )
                    }
                } else {
                    item {
                        CleanCard(cornerRadius = 20.dp) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                detailTracks.forEachIndexed { idx, track ->
                                    CleanTrackRow(
                                        track = track,
                                        isCurrent = track.uriString == currentUri,
                                        isPlaying = playbackState.isPlaying,
                                        showQualityBadge = showQualityBadge,
                                        onClick = { onPlayTracks(detailTracks, idx) },
                                        trailing = if (activePlaylist != null) {
                                            {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (idx > 0) {
                                                        IconButton(onClick = { onMoveInPlaylist(activePlaylist.id, idx, idx - 1) }) {
                                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    if (idx < detailTracks.lastIndex) {
                                                        IconButton(onClick = { onMoveInPlaylist(activePlaylist.id, idx, idx + 1) }) {
                                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    IconButton(onClick = { onRemoveFromPlaylist(activePlaylist.id, idx) }) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = palette.danger, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        } else {
                                            {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = formatDuration(track.durationMs),
                                                        style = TextStyle(fontFamily = MonoFont, fontSize = 11.sp),
                                                        color = palette.inkMuted
                                                    )
                                                    IconButton(onClick = { onTrackMenu(track) }) {
                                                        Icon(
                                                            Icons.Rounded.MoreVert,
                                                            contentDescription = stringResource(R.string.cd_more_options),
                                                            tint = palette.inkMuted,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    )
                                    if (idx < detailTracks.lastIndex) {
                                        CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Library",
                    style = TextStyle(
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = palette.ink
                )
                Text(
                    text = "${tracks.size} songs • ${playlists.size} playlists",
                    style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp),
                    color = palette.inkSecondary
                )
            }
            Row {
                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("library_search_button")) {
                    Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search), tint = palette.ink)
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("library_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.cd_refresh_library), tint = palette.ink)
                }
                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(Icons.Rounded.Sort, contentDescription = "Sort tracks", tint = palette.ink)
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        LibrarySortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = opt.label,
                                        fontWeight = if (opt == sortOption) FontWeight.Bold else FontWeight.Normal,
                                        color = if (opt == sortOption) palette.primary else palette.ink
                                    )
                                },
                                onClick = {
                                    onSortChange(opt)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (isScanning) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = palette.primary,
                trackColor = palette.primarySoft
            )
        }

        // Emerald Segmented Pill Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryFilterTab.entries.forEach { tab ->
                FilterChipPill(
                    label = tab.label,
                    selected = tab == selectedTab,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Sub-utility row for Songs / Favorites layout switching + Shuffle
        if (selectedTab == LibraryFilterTab.SONGS || selectedTab == LibraryFilterTab.FAVORITES) {
            val activeList = if (selectedTab == LibraryFilterTab.SONGS) tracks else favorites
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${activeList.size} ${if (activeList.size == 1) "track" else "tracks"} • ${sortOption.label}",
                    style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp),
                    color = palette.inkSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeList.isNotEmpty()) {
                        IconButton(onClick = { onShuffleTracks(activeList) }) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle list", tint = palette.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                    IconButton(
                        onClick = {
                            val next = when (layoutMode) {
                                LibraryLayoutMode.COMPACT_LIST -> LibraryLayoutMode.GRID
                                LibraryLayoutMode.GRID -> LibraryLayoutMode.LARGE_ARTWORK
                                LibraryLayoutMode.LARGE_ARTWORK -> LibraryLayoutMode.COMPACT_LIST
                            }
                            onLayoutChange(next)
                        }
                    ) {
                        val icon = when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> Icons.Rounded.ViewList
                            LibraryLayoutMode.GRID -> Icons.Rounded.GridView
                            LibraryLayoutMode.LARGE_ARTWORK -> Icons.Rounded.ViewAgenda
                        }
                        Icon(icon, contentDescription = "Switch layout", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Content area
        if (!hasPermission && tracks.isEmpty() && selectedTab != LibraryFilterTab.PLAYLISTS) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
                EmptyStateCard(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Storage Access Required",
                    actionLabel = "Allow Access",
                    onAction = onRequestPermission
                )
            }
        } else {
            when (selectedTab) {
                LibraryFilterTab.SONGS -> TrackCollectionView(
                    list = tracks,
                    currentUri = currentUri,
                    isPlaying = playbackState.isPlaying,
                    layoutMode = layoutMode,
                    showQualityBadge = showQualityBadge,
                    emptyTitle = "No Songs Found",
                    emptySubtitle = null,
                    bottomInsetPadding = bottomInsetPadding,
                    onPlay = onPlayTracks,
                    onTrackMenu = onTrackMenu
                )

                LibraryFilterTab.FAVORITES -> TrackCollectionView(
                    list = favorites,
                    currentUri = currentUri,
                    isPlaying = playbackState.isPlaying,
                    layoutMode = layoutMode,
                    showQualityBadge = showQualityBadge,
                    emptyTitle = "No Favorites",
                    emptySubtitle = null,
                    bottomInsetPadding = bottomInsetPadding,
                    onPlay = onPlayTracks,
                    onTrackMenu = onTrackMenu,
                    onFavoriteToggle = onToggleFavorite,
                    showFavoriteIcon = true
                )

                LibraryFilterTab.PLAYLISTS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInsetPadding + 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            PrimaryPillButton(
                                text = "Create Playlist",
                                leadingIcon = Icons.Rounded.Add,
                                onClick = onCreatePlaylist,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("library_create_playlist_button")
                            )
                        }
                        if (playlists.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    title = "No Playlists"
                                )
                            }
                        } else {
                            item {
                                CleanCard(cornerRadius = 20.dp) {
                                    Column(modifier = Modifier.padding(6.dp)) {
                                        playlists.forEachIndexed { idx, pl ->
                                            GroupListRow(
                                                title = pl.name,
                                                subtitle = "${pl.tracks.size} tracks • ${formatTotalDuration(pl.totalDurationMs)}",
                                                artworkUri = pl.tracks.firstOrNull()?.artworkUriString,
                                                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                                tint = palette.primary,
                                                well = palette.surfaceSoft,
                                                onClick = { onOpenDetail(LibraryDetail.PlaylistDetail(pl.id)) }
                                            )
                                            if (idx < playlists.lastIndex) {
                                                CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryFilterTab.ALBUMS -> GroupCollectionList(
                    isEmpty = albums.isEmpty(),
                    emptyIcon = Icons.Rounded.Album,
                    emptyTitle = "No Albums",
                    emptySubtitle = null,
                    bottomInsetPadding = bottomInsetPadding
                ) {
                    albums.forEachIndexed { idx, group ->
                        GroupListRow(
                            title = group.name,
                            subtitle = "${group.artist} • ${group.tracks.size} tracks",
                            artworkUri = group.artworkUriString,
                            icon = Icons.Rounded.Album,
                            tint = palette.chipIndigo,
                            well = palette.chipIndigoBg,
                            onClick = { onOpenDetail(LibraryDetail.Album(group)) }
                        )
                        if (idx < albums.lastIndex) CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }

                LibraryFilterTab.ARTISTS -> GroupCollectionList(
                    isEmpty = artists.isEmpty(),
                    emptyIcon = Icons.Rounded.Person,
                    emptyTitle = "No Artists",
                    emptySubtitle = null,
                    bottomInsetPadding = bottomInsetPadding
                ) {
                    artists.forEachIndexed { idx, group ->
                        GroupListRow(
                            title = group.name,
                            subtitle = "${group.albumCount} albums • ${group.tracks.size} tracks",
                            artworkUri = group.artworkUriString,
                            icon = Icons.Rounded.Person,
                            tint = palette.chipTeal,
                            well = palette.chipTealBg,
                            onClick = { onOpenDetail(LibraryDetail.Artist(group)) }
                        )
                        if (idx < artists.lastIndex) CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }

                LibraryFilterTab.FOLDERS -> GroupCollectionList(
                    isEmpty = folders.isEmpty(),
                    emptyIcon = Icons.Rounded.Folder,
                    emptyTitle = "No Folders",
                    emptySubtitle = null,
                    bottomInsetPadding = bottomInsetPadding
                ) {
                    folders.forEachIndexed { idx, group ->
                        GroupListRow(
                            title = group.name,
                            subtitle = "${group.tracks.size} tracks",
                            artworkUri = group.artworkUriString,
                            icon = Icons.Rounded.Folder,
                            tint = palette.chipAmber,
                            well = palette.chipAmberBg,
                            onClick = { onOpenDetail(LibraryDetail.Folder(group)) }
                        )
                        if (idx < folders.lastIndex) CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }

                LibraryFilterTab.GENRES -> GroupCollectionList(
                    isEmpty = genres.isEmpty(),
                    emptyIcon = Icons.Rounded.Category,
                    emptyTitle = "No Genres",
                    emptySubtitle = null,
                    bottomInsetPadding = bottomInsetPadding
                ) {
                    genres.forEachIndexed { idx, group ->
                        GroupListRow(
                            title = group.name,
                            subtitle = "${group.tracks.size} tracks",
                            artworkUri = group.artworkUriString,
                            icon = Icons.Rounded.Category,
                            tint = palette.chipViolet,
                            well = palette.chipVioletBg,
                            onClick = { onOpenDetail(LibraryDetail.Genre(group)) }
                        )
                        if (idx < genres.lastIndex) CleanDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackCollectionView(
    list: List<AudioTrack>,
    currentUri: String?,
    isPlaying: Boolean,
    layoutMode: LibraryLayoutMode,
    showQualityBadge: Boolean,
    emptyTitle: String,
    emptySubtitle: String?,
    bottomInsetPadding: Dp,
    onPlay: (List<AudioTrack>, Int) -> Unit,
    onTrackMenu: (AudioTrack) -> Unit,
    onFavoriteToggle: ((String) -> Unit)? = null,
    showFavoriteIcon: Boolean = false
) {
    val palette = SonicColors
    if (list.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
            EmptyStateCard(
                icon = if (showFavoriteIcon) Icons.Rounded.Favorite else Icons.Rounded.MusicNote,
                title = emptyTitle,
                subtitle = emptySubtitle
            )
        }
        return
    }

    when (layoutMode) {
        LibraryLayoutMode.GRID -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInsetPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(list, key = { _, t -> t.uriString }) { idx, track ->
                    CleanCard(
                        cornerRadius = 18.dp,
                        onClick = { onPlay(list, idx) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArtworkBox(
                                uriString = track.artworkUriString,
                                contentDescription = track.title,
                                cornerRadius = 14.dp,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                            )
                            Text(
                                text = track.title,
                                style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                                color = if (track.uriString == currentUri) palette.primary else palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = TextStyle(fontFamily = BodyFont, fontSize = 11.sp),
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        LibraryLayoutMode.LARGE_ARTWORK -> {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInsetPadding + 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(list, key = { _, t -> t.uriString }) { idx, track ->
                    CleanCard(cornerRadius = 20.dp, onClick = { onPlay(list, idx) }) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ArtworkBox(
                                uriString = track.artworkUriString,
                                contentDescription = track.title,
                                cornerRadius = 16.dp,
                                modifier = Modifier.fillMaxWidth().height(170.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 16.sp),
                                        color = if (track.uriString == currentUri) palette.primary else palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                        style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp),
                                        color = palette.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                                IconButton(onClick = { onTrackMenu(track) }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more_options), tint = palette.inkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
        LibraryLayoutMode.COMPACT_LIST -> {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomInsetPadding + 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    CleanCard(cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            list.forEachIndexed { idx, track ->
                                CleanTrackRow(
                                    track = track,
                                    isCurrent = track.uriString == currentUri,
                                    isPlaying = isPlaying,
                                    showQualityBadge = showQualityBadge,
                                    onClick = { onPlay(list, idx) },
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (showFavoriteIcon && onFavoriteToggle != null) {
                                                IconButton(onClick = { onFavoriteToggle(track.uriString) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Favorite,
                                                        contentDescription = stringResource(R.string.cd_favorite),
                                                        tint = palette.chipCoral,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = formatDuration(track.durationMs),
                                                    style = TextStyle(fontFamily = MonoFont, fontSize = 11.sp, fontFeatureSettings = "tnum"),
                                                    color = if (track.uriString == currentUri) palette.primary else palette.inkMuted
                                                )
                                            }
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
                                if (idx < list.lastIndex) {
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

@Composable
private fun GroupCollectionList(
    isEmpty: Boolean,
    emptyIcon: ImageVector,
    emptyTitle: String,
    emptySubtitle: String?,
    bottomInsetPadding: Dp,
    content: @Composable () -> Unit
) {
    if (isEmpty) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
            EmptyStateCard(icon = emptyIcon, title = emptyTitle, subtitle = emptySubtitle)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInsetPadding + 20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            CleanCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(6.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun GroupListRow(
    title: String,
    subtitle: String,
    artworkUri: String?,
    icon: ImageVector,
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
        if (!artworkUri.isNullOrBlank()) {
            ArtworkBox(
                uriString = artworkUri,
                contentDescription = title,
                cornerRadius = 14.dp,
                fallbackIcon = icon,
                modifier = Modifier.size(48.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(well),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = TextStyle(fontFamily = BodyFont, fontSize = 12.sp),
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.inkMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

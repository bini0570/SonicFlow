package com.example.ui.index

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioTrack
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.LibraryLayoutMode
import com.example.model.LibrarySortOption
import com.example.model.Playlist
import com.example.ui.ArtworkBox
import com.example.ui.EmptyPoster
import com.example.ui.Hairline
import com.example.ui.IndustrialButton
import com.example.ui.MiniWaveMeter
import com.example.ui.MonoTag
import com.example.ui.StatusLed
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

private enum class IndexTab(val label: String) {
    ALL("ALL"),
    ALBUMS("ALBUMS"),
    ARTISTS("ARTISTS"),
    PLAYLISTS("PLAYLISTS"),
    FOLDERS("FOLDERS"),
    GENRES("GENRES")
}

private sealed interface IndexDetail {
    data class Album(val id: Long) : IndexDetail
    data class Artist(val name: String) : IndexDetail
    data class Folder(val path: String) : IndexDetail
    data class Genre(val name: String) : IndexDetail
    data class PlaylistRef(val id: Long) : IndexDetail
}

private val SharpShape = RoundedCornerShape(3.dp)
private val MenuShape = RoundedCornerShape(4.dp)

@Composable
fun IndexScreen(
    hasPermission: Boolean,
    isScanning: Boolean,
    tracks: List<AudioTrack>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playlists: List<Playlist>,
    folders: List<FolderGroup>,
    genres: List<GenreGroup>,
    favoriteUris: Set<String>,
    currentTrackUri: String?,
    isPlaying: Boolean,
    sortOption: LibrarySortOption,
    layoutMode: LibraryLayoutMode,
    showQualityBadge: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: () -> Unit,
    onSortChange: (LibrarySortOption) -> Unit,
    onLayoutChange: (LibraryLayoutMode) -> Unit,
    onPlayList: (List<AudioTrack>, Int) -> Unit,
    onShuffleList: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddTrackToPlaylist: (AudioTrack) -> Unit,
    onCreatePlaylist: () -> Unit,
    onRenamePlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongsToPlaylist: (Playlist) -> Unit,
    onRemoveFromPlaylist: (Long, Int) -> Unit,
    onMoveInPlaylist: (Long, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(IndexTab.ALL) }
    var activeDetail by remember { mutableStateOf<IndexDetail?>(null) }

    BackHandler(enabled = activeDetail != null) {
        activeDetail = null
    }

    val isGrid = layoutMode != LibraryLayoutMode.COMPACT_LIST
    val activeCount = when (activeTab) {
        IndexTab.ALL -> tracks.size
        IndexTab.ALBUMS -> albums.size
        IndexTab.ARTISTS -> artists.size
        IndexTab.PLAYLISTS -> playlists.size
        IndexTab.FOLDERS -> folders.size
        IndexTab.GENRES -> genres.size
    }

    val activePlayableTracks: List<AudioTrack> = when (activeTab) {
        IndexTab.ALL -> tracks
        IndexTab.ALBUMS -> albums.flatMap { it.tracks }
        IndexTab.ARTISTS -> artists.flatMap { it.tracks }
        IndexTab.PLAYLISTS -> playlists.flatMap { it.tracks }
        IndexTab.FOLDERS -> folders.flatMap { it.tracks }
        IndexTab.GENRES -> genres.flatMap { it.tracks }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Filter Rail with sliding accent bottom underline
            IndexFilterRail(
                activeTab = activeTab,
                onSelectTab = { activeTab = it }
            )

            // Compact Utility Bar
            IndexUtilityBar(
                tab = activeTab,
                count = activeCount,
                isScanning = isScanning,
                sortOption = sortOption,
                isGrid = isGrid,
                canPlay = activePlayableTracks.isNotEmpty(),
                onPlay = { if (activePlayableTracks.isNotEmpty()) onPlayList(activePlayableTracks, 0) },
                onShuffle = { if (activePlayableTracks.isNotEmpty()) onShuffleList(activePlayableTracks) },
                onSortChange = onSortChange,
                onToggleLayout = {
                    val next = if (isGrid) LibraryLayoutMode.COMPACT_LIST else LibraryLayoutMode.GRID
                    onLayoutChange(next)
                },
                onRefresh = onRefresh,
                onOpenFile = onOpenFile,
                onCreatePlaylist = onCreatePlaylist
            )

            if (isScanning) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = CarbonLine
                )
            }

            // Content Area
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (!hasPermission && tracks.isEmpty() && activeTab != IndexTab.PLAYLISTS) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        EmptyPoster(
                            title = "AUDIO ACCESS",
                            actionLabel = "GRANT",
                            onAction = onRequestPermission,
                            secondaryLabel = "OPEN FILE",
                            onSecondary = onOpenFile
                        )
                    }
                } else {
                    when (activeTab) {
                        IndexTab.ALL -> AllTracksContent(
                            tracks = tracks,
                            isGrid = isGrid,
                            isScanning = isScanning,
                            favoriteUris = favoriteUris,
                            currentTrackUri = currentTrackUri,
                            isPlaying = isPlaying,
                            showQualityBadge = showQualityBadge,
                            onPlayTrack = { idx -> onPlayList(tracks, idx) },
                            onPlayNext = onPlayNext,
                            onAddToQueue = onAddToQueue,
                            onToggleFavorite = onToggleFavorite,
                            onAddTrackToPlaylist = onAddTrackToPlaylist,
                            onRefresh = onRefresh,
                            onOpenFile = onOpenFile
                        )

                        IndexTab.ALBUMS -> AlbumsContent(
                            albums = albums,
                            onOpenAlbum = { album -> activeDetail = IndexDetail.Album(album.id) },
                            onRefresh = onRefresh
                        )

                        IndexTab.ARTISTS -> ArtistsContent(
                            artists = artists,
                            onOpenArtist = { artist -> activeDetail = IndexDetail.Artist(artist.name) },
                            onRefresh = onRefresh
                        )

                        IndexTab.PLAYLISTS -> PlaylistsContent(
                            playlists = playlists,
                            onCreatePlaylist = onCreatePlaylist,
                            onOpenPlaylist = { pl -> activeDetail = IndexDetail.PlaylistRef(pl.id) },
                            onPlayPlaylist = { pl -> if (pl.tracks.isNotEmpty()) onPlayList(pl.tracks, 0) },
                            onShufflePlaylist = { pl -> if (pl.tracks.isNotEmpty()) onShuffleList(pl.tracks) },
                            onAddSongs = onAddSongsToPlaylist,
                            onRename = onRenamePlaylist,
                            onDelete = onDeletePlaylist
                        )

                        IndexTab.FOLDERS -> FoldersContent(
                            folders = folders,
                            onOpenFolder = { folder -> activeDetail = IndexDetail.Folder(folder.path) },
                            onRefresh = onRefresh
                        )

                        IndexTab.GENRES -> GenresContent(
                            genres = genres,
                            onOpenGenre = { genre -> activeDetail = IndexDetail.Genre(genre.name) },
                            onRefresh = onRefresh
                        )
                    }
                }
            }
        }

        // Inline Full-Bleed Detail Poster Overlay
        AnimatedVisibility(
            visible = activeDetail != null,
            enter = slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn(tween(180)),
            exit = slideOutHorizontally(targetOffsetX = { it / 3 }) + fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            val detail = activeDetail
            if (detail != null) {
                val resolved: DetailData? = when (detail) {
                    is IndexDetail.Album -> albums.find { it.id == detail.id }?.let {
                        DetailData(
                            kind = "ALBUM",
                            title = it.name,
                            artworkUri = it.artworkUriString,
                            tracks = it.tracks,
                            playlist = null
                        )
                    }
                    is IndexDetail.Artist -> artists.find { it.name == detail.name }?.let {
                        DetailData(
                            kind = "ARTIST",
                            title = it.name,
                            artworkUri = it.artworkUriString,
                            tracks = it.tracks,
                            playlist = null
                        )
                    }
                    is IndexDetail.Folder -> folders.find { it.path == detail.path }?.let {
                        DetailData(
                            kind = "FOLDER",
                            title = it.name,
                            artworkUri = it.artworkUriString,
                            tracks = it.tracks,
                            playlist = null
                        )
                    }
                    is IndexDetail.Genre -> genres.find { it.name == detail.name }?.let {
                        DetailData(
                            kind = "GENRE",
                            title = it.name,
                            artworkUri = it.artworkUriString,
                            tracks = it.tracks,
                            playlist = null
                        )
                    }
                    is IndexDetail.PlaylistRef -> playlists.find { it.id == detail.id }?.let {
                        DetailData(
                            kind = "PLAYLIST",
                            title = it.name,
                            artworkUri = it.tracks.firstOrNull { t -> !t.artworkUriString.isNullOrBlank() }?.artworkUriString,
                            tracks = it.tracks,
                            playlist = it
                        )
                    }
                }

                if (resolved != null) {
                    IndexDetailPoster(
                        data = resolved,
                        favoriteUris = favoriteUris,
                        currentTrackUri = currentTrackUri,
                        isPlaying = isPlaying,
                        showQualityBadge = showQualityBadge,
                        onBack = { activeDetail = null },
                        onPlayList = onPlayList,
                        onShuffleList = onShuffleList,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onToggleFavorite = onToggleFavorite,
                        onAddTrackToPlaylist = onAddTrackToPlaylist,
                        onRenamePlaylist = onRenamePlaylist,
                        onDeletePlaylist = { id ->
                            activeDetail = null
                            onDeletePlaylist(id)
                        },
                        onAddSongsToPlaylist = onAddSongsToPlaylist,
                        onRemoveFromPlaylist = onRemoveFromPlaylist,
                        onMoveInPlaylist = onMoveInPlaylist
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CarbonBg)
                            .padding(16.dp)
                    ) {
                        EmptyPoster(
                            title = "MISSING",
                            actionLabel = "BACK",
                            onAction = { activeDetail = null }
                        )
                    }
                }
            }
        }
    }
}

private data class DetailData(
    val kind: String,
    val title: String,
    val artworkUri: String?,
    val tracks: List<AudioTrack>,
    val playlist: Playlist?
)

@Composable
private fun IndexFilterRail(
    activeTab: IndexTab,
    onSelectTab: (IndexTab) -> Unit
) {
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val bounds = remember { mutableStateMapOf<IndexTab, Pair<Float, Float>>() }
    val activeBounds = bounds[activeTab]
    val targetOffset = with(density) { (activeBounds?.first ?: 0f).toDp() }
    val targetWidth = with(density) { (activeBounds?.second ?: 0f).toDp() }

    val indicatorOffset by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "rail_offset"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "rail_width"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IndexTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                bounds[tab] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFont,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) BoneInk else SlateInk,
                            maxLines = 1
                        )
                    }
                }
            }
            if (activeBounds != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = indicatorOffset + 12.dp)
                        .width(indicatorWidth)
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
        Hairline()
    }
}

@Composable
private fun IndexUtilityBar(
    tab: IndexTab,
    count: Int,
    isScanning: Boolean,
    sortOption: LibrarySortOption,
    isGrid: Boolean,
    canPlay: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onSortChange: (LibrarySortOption) -> Unit,
    onToggleLayout: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: () -> Unit,
    onCreatePlaylist: () -> Unit
) {
    var sortExpanded by remember { mutableStateOf(false) }

    val spinAngle by rememberInfiniteTransition(label = "scan_spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "scan_deg"
    )

    Column(modifier = Modifier.fillMaxWidth().background(CarbonSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Mono Count Badge
            Text(
                text = formatIndexCount(count),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .border(1.dp, CarbonLineStrong, SharpShape)
                    .background(CarbonBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            if (tab == IndexTab.PLAYLISTS) {
                MonoTag(
                    text = "+ NEW",
                    active = true,
                    onClick = onCreatePlaylist
                )
            }

            if (canPlay) {
                UtilityActionKey(
                    icon = Icons.Outlined.PlayArrow,
                    label = "PLAY",
                    onClick = onPlay
                )
                UtilityActionKey(
                    icon = Icons.Outlined.Shuffle,
                    label = "SHUF",
                    onClick = onShuffle
                )
            }

            if (tab == IndexTab.ALL) {
                Box {
                    UtilityActionKey(
                        icon = Icons.Outlined.Sort,
                        label = shortSortLabel(sortOption),
                        onClick = { sortExpanded = true }
                    )
                    DropdownMenu(
                        expanded = sortExpanded,
                        onDismissRequest = { sortExpanded = false },
                        modifier = Modifier
                            .background(CarbonRaised)
                            .border(1.dp, CarbonLineStrong, MenuShape)
                    ) {
                        LibrarySortOption.entries.forEach { opt ->
                            val selected = opt == sortOption
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = opt.label.uppercase(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = MonoFont,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.primary else BoneInk
                                    )
                                },
                                onClick = {
                                    sortExpanded = false
                                    onSortChange(opt)
                                }
                            )
                        }
                    }
                }

                UtilityIconKey(
                    icon = if (isGrid) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                    onClick = onToggleLayout
                )
            }

            UtilityIconKey(
                icon = Icons.Outlined.Refresh,
                onClick = onRefresh,
                iconModifier = Modifier.graphicsLayer {
                    rotationZ = if (isScanning) spinAngle else 0f
                }
            )

            UtilityIconKey(
                icon = Icons.Outlined.FileOpen,
                onClick = onOpenFile
            )
        }
        Hairline()
    }
}

@Composable
private fun UtilityActionKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = SharpShape,
        color = CarbonRaised,
        border = BorderStroke(1.dp, CarbonLine),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BoneInk,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = BoneInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UtilityIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier
) {
    Surface(
        shape = SharpShape,
        color = CarbonRaised,
        border = BorderStroke(1.dp, CarbonLine),
        modifier = Modifier
            .size(28.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BoneInk,
                modifier = iconModifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun AllTracksContent(
    tracks: List<AudioTrack>,
    isGrid: Boolean,
    isScanning: Boolean,
    favoriteUris: Set<String>,
    currentTrackUri: String?,
    isPlaying: Boolean,
    showQualityBadge: Boolean,
    onPlayTrack: (Int) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddTrackToPlaylist: (AudioTrack) -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: () -> Unit
) {
    if (tracks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (isScanning) {
                EmptyPoster(title = "SCANNING...")
            } else {
                EmptyPoster(
                    title = "NO TRACKS",
                    actionLabel = "RESCAN",
                    onAction = onRefresh,
                    secondaryLabel = "OPEN FILE",
                    onSecondary = onOpenFile
                )
            }
        }
        return
    }

    if (isGrid) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(tracks, key = { idx, t -> "${t.id}_${t.uriString}_$idx" }) { index, track ->
                val isCurrent = track.uriString == currentTrackUri
                val isFav = track.uriString in favoriteUris
                TrackGridCard(
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isPlaying,
                    isFavorite = isFav,
                    onClick = { onPlayTrack(index) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddTrackToPlaylist(track) },
                    onToggleFavorite = { onToggleFavorite(track.uriString) }
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(tracks, key = { idx, t -> "${t.id}_${t.uriString}_$idx" }) { index, track ->
                TrackHairlineRow(
                    index = index,
                    track = track,
                    isCurrent = track.uriString == currentTrackUri,
                    isPlaying = isPlaying,
                    isFavorite = track.uriString in favoriteUris,
                    showQualityBadge = showQualityBadge,
                    onClick = { onPlayTrack(index) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddTrackToPlaylist(track) },
                    onToggleFavorite = { onToggleFavorite(track.uriString) }
                )
                Hairline()
            }
        }
    }
}

@Composable
private fun TrackHairlineRow(
    index: Int,
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    showQualityBadge: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    playlistControls: (@Composable () -> Unit)? = null
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) CarbonSurface else CarbonBg)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Index or live MiniWaveMeter
        Box(
            modifier = Modifier.width(26.dp),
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
                    text = formatIndexCount(index + 1),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                    color = SlateInk,
                    maxLines = 1
                )
            }
        }

        // Sharp 44dp square artwork
        ArtworkBox(
            uri = track.artworkUriString,
            shape = RoundedCornerShape(2.dp),
            sizePx = 128,
            modifier = Modifier
                .size(44.dp)
                .border(
                    width = 1.dp,
                    color = if (isCurrent) accent else CarbonLine,
                    shape = RoundedCornerShape(2.dp)
                )
        )

        Spacer(Modifier.width(10.dp))

        // Title + Artist
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title.ifBlank { "UNTITLED" },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = BodyFont,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isCurrent) accent else BoneInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = track.artist.ifBlank { "UNKNOWN" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = BodyFont),
                    color = PewterInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val badge = track.qualityBadge
                if (showQualityBadge && !badge.isNullOrBlank()) {
                    MonoTag(
                        text = compactBadge(badge),
                        active = false
                    )
                }
            }
        }

        Spacer(Modifier.width(6.dp))

        // Duration
        Text(
            text = formatMonoDuration(track.durationMs),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
            color = if (isCurrent) BoneInk else SlateInk,
            maxLines = 1
        )

        if (playlistControls != null) {
            playlistControls()
        } else {
            // Heart dot toggle
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isFavorite) accent else CarbonLineStrong)
                )
            }
        }

        // Overflow Menu
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = null,
                    tint = PewterInk,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier
                    .background(CarbonRaised)
                    .border(1.dp, CarbonLineStrong, MenuShape)
            ) {
                TrackMenuItem("PLAY NEXT") {
                    menuOpen = false
                    onPlayNext()
                }
                TrackMenuItem("QUEUE") {
                    menuOpen = false
                    onAddToQueue()
                }
                TrackMenuItem("PLAYLIST") {
                    menuOpen = false
                    onAddToPlaylist()
                }
                TrackMenuItem(if (isFavorite) "UNFAVORITE" else "FAVORITE") {
                    menuOpen = false
                    onToggleFavorite()
                }
            }
        }
    }
}

@Composable
private fun TrackMenuItem(label: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                color = BoneInk
            )
        },
        onClick = onClick
    )
}

@Composable
private fun TrackGridCard(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isCurrent) accent else CarbonLine, SharpShape)
            .background(CarbonSurface)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            ArtworkBox(
                uri = track.artworkUriString,
                shape = RoundedCornerShape(0.dp),
                sizePx = 384,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(CarbonBg.copy(alpha = 0.85f), SharpShape)
                        .border(1.dp, accent, SharpShape)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    MiniWaveMeter(
                        isPlaying = isPlaying,
                        color = accent,
                        modifier = Modifier.size(width = 16.dp, height = 10.dp)
                    )
                }
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(28.dp)
                        .background(CarbonBg.copy(alpha = 0.78f), SharpShape)
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = null,
                        tint = BoneInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    modifier = Modifier
                        .background(CarbonRaised)
                        .border(1.dp, CarbonLineStrong, MenuShape)
                ) {
                    TrackMenuItem("PLAY NEXT") { menuOpen = false; onPlayNext() }
                    TrackMenuItem("QUEUE") { menuOpen = false; onAddToQueue() }
                    TrackMenuItem("PLAYLIST") { menuOpen = false; onAddToPlaylist() }
                    TrackMenuItem(if (isFavorite) "UNFAVORITE" else "FAVORITE") { menuOpen = false; onToggleFavorite() }
                }
            }
        }
        Hairline(color = if (isCurrent) accent else CarbonLine)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = track.title.ifBlank { "UNTITLED" },
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = BodyFont,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isCurrent) accent else BoneInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Text(
                text = formatMonoDuration(track.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                color = SlateInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AlbumsContent(
    albums: List<AlbumGroup>,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onRefresh: () -> Unit
) {
    if (albums.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyPoster(title = "NO ALBUMS", actionLabel = "RESCAN", onAction = onRefresh)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonLine)
    ) {
        items(albums, key = { it.id }) { album ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarbonBg)
                    .clickable { onOpenAlbum(album) }
            ) {
                ArtworkBox(
                    uri = album.artworkUriString,
                    shape = RoundedCornerShape(0.dp),
                    sizePx = 420,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = album.name.ifBlank { "UNTITLED" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DisplayFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BoneInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatIndexCount(album.tracks.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                        color = PewterInk,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistsContent(
    artists: List<ArtistGroup>,
    onOpenArtist: (ArtistGroup) -> Unit,
    onRefresh: () -> Unit
) {
    if (artists.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyPoster(title = "NO ARTISTS", actionLabel = "RESCAN", onAction = onRefresh)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(artists, key = { it.name }) { artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenArtist(artist) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!artist.artworkUriString.isNullOrBlank()) {
                    ArtworkBox(
                        uri = artist.artworkUriString,
                        shape = RoundedCornerShape(2.dp),
                        sizePx = 128,
                        modifier = Modifier
                            .size(44.dp)
                            .border(1.dp, CarbonLine, RoundedCornerShape(2.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(CarbonRaised, RoundedCornerShape(2.dp))
                            .border(1.dp, CarbonLineStrong, RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = monogram(artist.name),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DisplayFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BoneInk
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = artist.name.ifBlank { "UNKNOWN" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = BoneInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${formatIndexCount(artist.tracks.size)} TRK",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                    color = PewterInk,
                    maxLines = 1
                )
            }
            Hairline()
        }
    }
}

@Composable
private fun PlaylistsContent(
    playlists: List<Playlist>,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onShufflePlaylist: (Playlist) -> Unit,
    onAddSongs: (Playlist) -> Unit,
    onRename: (Playlist) -> Unit,
    onDelete: (Long) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "__new_playlist__") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary, SharpShape)
                    .background(CarbonSurface)
                    .clickable(onClick = onCreatePlaylist)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Hairline(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "+ NEW",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFont),
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusLed(active = true, size = 6.dp)
                }
            }
        }

        items(playlists, key = { it.id }) { pl ->
            var menuOpen by remember { mutableStateOf(false) }
            val cover = pl.tracks.firstOrNull { !it.artworkUriString.isNullOrBlank() }?.artworkUriString
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CarbonLine, SharpShape)
                    .background(CarbonSurface)
                    .clickable { onOpenPlaylist(pl) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(CarbonRaised)
                ) {
                    if (cover != null) {
                        ArtworkBox(
                            uri = cover,
                            shape = RoundedCornerShape(0.dp),
                            sizePx = 384,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QueueMusic,
                                contentDescription = null,
                                tint = SlateInk,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.align(Alignment.TopEnd)) {
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(28.dp)
                                .background(CarbonBg.copy(alpha = 0.8f), SharpShape)
                                .clickable { menuOpen = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = null,
                                tint = BoneInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            modifier = Modifier
                                .background(CarbonRaised)
                                .border(1.dp, CarbonLineStrong, MenuShape)
                        ) {
                            TrackMenuItem("PLAY") { menuOpen = false; onPlayPlaylist(pl) }
                            TrackMenuItem("SHUFFLE") { menuOpen = false; onShufflePlaylist(pl) }
                            TrackMenuItem("ADD") { menuOpen = false; onAddSongs(pl) }
                            TrackMenuItem("RENAME") { menuOpen = false; onRename(pl) }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "DELETE",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                                        color = SignalRed
                                    )
                                },
                                onClick = { menuOpen = false; onDelete(pl.id) }
                            )
                        }
                    }
                }
                Hairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pl.name.ifBlank { "UNTITLED" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DisplayFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BoneInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatIndexCount(pl.tracks.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
                        color = PewterInk
                    )
                }
            }
        }
    }
}

@Composable
private fun FoldersContent(
    folders: List<FolderGroup>,
    onOpenFolder: (FolderGroup) -> Unit,
    onRefresh: () -> Unit
) {
    if (folders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyPoster(title = "NO FOLDERS", actionLabel = "RESCAN", onAction = onRefresh)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(folders, key = { it.path }) { folder ->
            SimpleIndexRow(
                icon = Icons.Outlined.Folder,
                title = folder.name,
                count = folder.tracks.size,
                onClick = { onOpenFolder(folder) }
            )
            Hairline()
        }
    }
}

@Composable
private fun GenresContent(
    genres: List<GenreGroup>,
    onOpenGenre: (GenreGroup) -> Unit,
    onRefresh: () -> Unit
) {
    if (genres.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyPoster(title = "NO GENRES", actionLabel = "RESCAN", onAction = onRefresh)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(genres, key = { it.name }) { genre ->
            SimpleIndexRow(
                icon = Icons.Outlined.GraphicEq,
                title = genre.name,
                count = genre.tracks.size,
                onClick = { onOpenGenre(genre) }
            )
            Hairline()
        }
    }
}

@Composable
private fun SimpleIndexRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(CarbonRaised, SharpShape)
                .border(1.dp, CarbonLine, SharpShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title.ifBlank { "UNKNOWN" },
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = DisplayFont,
                fontWeight = FontWeight.SemiBold
            ),
            color = BoneInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${formatIndexCount(count)} TRK",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFont),
            color = PewterInk,
            maxLines = 1
        )
    }
}

@Composable
private fun IndexDetailPoster(
    data: DetailData,
    favoriteUris: Set<String>,
    currentTrackUri: String?,
    isPlaying: Boolean,
    showQualityBadge: Boolean,
    onBack: () -> Unit,
    onPlayList: (List<AudioTrack>, Int) -> Unit,
    onShuffleList: (List<AudioTrack>) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddTrackToPlaylist: (AudioTrack) -> Unit,
    onRenamePlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongsToPlaylist: (Playlist) -> Unit,
    onRemoveFromPlaylist: (Long, Int) -> Unit,
    onMoveInPlaylist: (Long, Int, Int) -> Unit
) {
    val playlist = data.playlist
    val totalMs = data.tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    var plMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonBg)
    ) {
        // Detail Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(CarbonSurface)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = BoneInk
                )
            }
            MonoTag(text = data.kind, active = true)
            Spacer(Modifier.weight(1f))
            if (playlist != null) {
                IconButton(onClick = { onAddSongsToPlaylist(playlist) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                        contentDescription = null,
                        tint = BoneInk
                    )
                }
                Box {
                    IconButton(onClick = { plMenuOpen = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = null,
                            tint = BoneInk
                        )
                    }
                    DropdownMenu(
                        expanded = plMenuOpen,
                        onDismissRequest = { plMenuOpen = false },
                        modifier = Modifier
                            .background(CarbonRaised)
                            .border(1.dp, CarbonLineStrong, MenuShape)
                    ) {
                        TrackMenuItem("ADD") { plMenuOpen = false; onAddSongsToPlaylist(playlist) }
                        TrackMenuItem("RENAME") { plMenuOpen = false; onRenamePlaylist(playlist) }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "DELETE",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFont),
                                    color = SignalRed
                                )
                            },
                            onClick = { plMenuOpen = false; onDeletePlaylist(playlist.id) }
                        )
                    }
                }
            }
        }
        Hairline()

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Split Full-Bleed Poster Header
            item(key = "__detail_header__") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonSurface)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        ArtworkBox(
                            uri = data.artworkUri,
                            shape = RoundedCornerShape(3.dp),
                            sizePx = 512,
                            modifier = Modifier
                                .size(132.dp)
                                .border(1.dp, CarbonLineStrong, RoundedCornerShape(3.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = data.title.ifBlank { "UNTITLED" }.uppercase(),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = DisplayFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = BoneInk,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MonoTag(text = "${formatIndexCount(data.tracks.size)} TRK")
                                if (totalMs > 0L) {
                                    MonoTag(text = formatMonoDuration(totalMs))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IndustrialButton(
                            label = "PLAY",
                            icon = Icons.Outlined.PlayArrow,
                            onClick = { if (data.tracks.isNotEmpty()) onPlayList(data.tracks, 0) },
                            primary = true,
                            modifier = Modifier.weight(1f)
                        )
                        IndustrialButton(
                            label = "SHUFFLE",
                            icon = Icons.Outlined.Shuffle,
                            onClick = { if (data.tracks.isNotEmpty()) onShuffleList(data.tracks) },
                            primary = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Hairline()
            }

            if (data.tracks.isEmpty()) {
                item(key = "__detail_empty__") {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyPoster(
                            title = "EMPTY",
                            actionLabel = if (playlist != null) "ADD" else null,
                            onAction = if (playlist != null) {
                                { onAddSongsToPlaylist(playlist) }
                            } else null
                        )
                    }
                }
            } else {
                itemsIndexed(
                    data.tracks,
                    key = { idx, t -> "${t.id}_${t.uriString}_$idx" }
                ) { index, track ->
                    TrackHairlineRow(
                        index = index,
                        track = track,
                        isCurrent = track.uriString == currentTrackUri,
                        isPlaying = isPlaying,
                        isFavorite = track.uriString in favoriteUris,
                        showQualityBadge = showQualityBadge,
                        onClick = { onPlayList(data.tracks, index) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddTrackToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track.uriString) },
                        playlistControls = if (playlist != null) {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (index > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clickable { onMoveInPlaylist(playlist.id, index, index - 1) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowUpward,
                                                contentDescription = null,
                                                tint = PewterInk,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    if (index < data.tracks.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clickable { onMoveInPlaylist(playlist.id, index, index + 1) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowDownward,
                                                contentDescription = null,
                                                tint = PewterInk,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clickable { onRemoveFromPlaylist(playlist.id, index) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = null,
                                            tint = SignalRed,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        } else null
                    )
                    Hairline()
                }
            }
        }
    }
}

private fun formatIndexCount(count: Int): String =
    if (count < 100) String.format("%02d", count) else count.toString()

private fun formatMonoDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

private fun shortSortLabel(option: LibrarySortOption): String = when (option) {
    LibrarySortOption.TITLE -> "TITLE"
    LibrarySortOption.ARTIST -> "ARTIST"
    LibrarySortOption.DURATION -> "TIME"
    LibrarySortOption.RECENTLY_ADDED -> "NEW"
}

private fun compactBadge(raw: String): String =
    raw.substringBefore(" •").trim().uppercase().take(6)

private fun monogram(name: String): String {
    val clean = name.trim()
    if (clean.isEmpty()) return "?"
    val parts = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
    return if (parts.size >= 2) {
        "${parts[0].first()}${parts[1].first()}".uppercase()
    } else {
        clean.take(2).uppercase()
    }
}

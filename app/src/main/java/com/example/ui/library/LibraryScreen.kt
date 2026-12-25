package com.example.ui.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.model.formatTotalDuration
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioQualityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.PlayingEqualizerIndicator
import com.example.ui.components.SkeletonTrackList
import com.example.ui.components.TrackRowItem
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.components.pressScale
import com.example.ui.playlists.PlaylistGridCard
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgMain
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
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
    modifier: Modifier = Modifier,
    showQualityBadge: Boolean = true,
    onOpenPlaylist: (Playlist) -> Unit = {},
    onRenamePlaylist: (Long, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (Long) -> Unit = {},
    onPlayPlaylist: (Playlist) -> Unit = {},
    onShufflePlaylist: (Playlist) -> Unit = {}
) {
    var selectedSubTab by remember { mutableStateOf(LibrarySubTab.SONGS) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showLayoutMenu by remember { mutableStateOf(false) }
    var addTrackTarget by remember { mutableStateOf<AudioTrack?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistTarget by remember { mutableStateOf<Playlist?>(null) }
    var addSongsPlaylistTarget by remember { mutableStateOf<Playlist?>(null) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val haptics = LocalHapticFeedback.current

    val activeCountText = when (selectedSubTab) {
        LibrarySubTab.SONGS -> "${tracks.size}"
        LibrarySubTab.ALBUMS -> "${albums.size}"
        LibrarySubTab.ARTISTS -> "${artists.size}"
        LibrarySubTab.PLAYLISTS -> "${playlists.size}"
        LibrarySubTab.FOLDERS -> "${folders.size}"
        LibrarySubTab.GENRES -> "${genres.size}"
    }

    val refreshRotation by if (isScanning) {
        val infinite = rememberInfiniteTransition(label = "library_scan_spin")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "refresh_rotation"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val dropdownBorder = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        LiquidAuroraBackground(
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            intensity = 0.34f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Sleek Studio Header: Title + mono count pill + glass action capsule
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.library_title),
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
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(1.dp, SubtleBorder, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = activeCountText,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                // Compact Frosted Glass Action Cluster (Search · Refresh · Open File · Sort · Layout)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BgGlass)
                        .border(1.dp, SubtleBorder, RoundedCornerShape(50))
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("library_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onRefreshLibrary,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("library_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = if (isScanning) primary else TextSecondary,
                            modifier = Modifier
                                .size(19.dp)
                                .graphicsLayer { rotationZ = refreshRotation }
                        )
                    }

                    IconButton(
                        onClick = onOpenAudioFile,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("library_open_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = stringResource(R.string.action_open_file),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("library_sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = BgSecondary,
                            border = dropdownBorder
                        ) {
                            LibrarySortOption.entries.forEach { option ->
                                val isSelected = option == sortOption
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) primary else TextPrimary
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        onSortOptionChange(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        val layoutIcon = when (layoutMode) {
                            LibraryLayoutMode.COMPACT_LIST -> Icons.AutoMirrored.Rounded.ViewList
                            LibraryLayoutMode.GRID -> Icons.Rounded.GridView
                            LibraryLayoutMode.LARGE_ARTWORK -> Icons.Rounded.ViewAgenda
                        }
                        IconButton(
                            onClick = { showLayoutMenu = true },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("library_layout_button")
                        ) {
                            Icon(
                                imageVector = layoutIcon,
                                contentDescription = "Switch layout",
                                tint = TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showLayoutMenu,
                            onDismissRequest = { showLayoutMenu = false },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = BgSecondary,
                            border = dropdownBorder
                        ) {
                            LibraryLayoutMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    LibraryLayoutMode.COMPACT_LIST -> Icons.AutoMirrored.Rounded.ViewList
                                    LibraryLayoutMode.GRID -> Icons.Rounded.GridView
                                    LibraryLayoutMode.LARGE_ARTWORK -> Icons.Rounded.ViewAgenda
                                }
                                val isSelected = mode == layoutMode
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) primary else TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) primary else TextSecondary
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
                }
            }

            Spacer(Modifier.height(12.dp))

            // Animated Sub-Tab Pill Strip: Songs · Albums · Artists · Playlists · Folders · Genres
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LibrarySubTab.entries, key = { it.name }) { subTab ->
                    val selected = selectedSubTab == subTab
                    val pillScale by animateFloatAsState(
                        targetValue = if (selected) 1.03f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "subtab_scale"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) primary.copy(alpha = 0.65f) else SubtleBorder,
                        animationSpec = tween(180),
                        label = "subtab_border"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else TextSecondary,
                        animationSpec = tween(180),
                        label = "subtab_text"
                    )

                    Surface(
                        onClick = {
                            if (selectedSubTab != subTab) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedSubTab = subTab
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .then(
                                if (selected) {
                                    Modifier.shadow(
                                        elevation = 12.dp,
                                        shape = RoundedCornerShape(50),
                                        ambientColor = primary.copy(alpha = 0.48f),
                                        spotColor = secondary.copy(alpha = 0.36f)
                                    )
                                } else Modifier
                            )
                            .testTag("library_subtab_${subTab.name}")
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    if (selected) {
                                        Brush.horizontalGradient(
                                            listOf(
                                                primary.copy(alpha = 0.90f),
                                                secondary.copy(alpha = 0.72f)
                                            )
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                BgCard.copy(alpha = 0.78f),
                                                BgSecondary.copy(alpha = 0.72f)
                                            )
                                        )
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = subTab.label,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = textColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            val showLibraryEmpty = selectedSubTab != LibrarySubTab.PLAYLISTS &&
                ((!hasPermission && tracks.isEmpty()) || (isScanning && tracks.isEmpty()) || tracks.isEmpty())

            if (showLibraryEmpty) {
                when {
                    !hasPermission && tracks.isEmpty() -> {
                        EmptyOrPermissionState(
                            hasPermission = false,
                            onRequestPermission = onRequestPermission,
                            onRefresh = onRefreshLibrary,
                            onOpenAudioFile = onOpenAudioFile
                        )
                    }
                    isScanning && tracks.isEmpty() -> {
                        SkeletonTrackList(count = 7)
                    }
                    else -> {
                        EmptyOrPermissionState(
                            hasPermission = true,
                            onRequestPermission = onRequestPermission,
                            onRefresh = onRefreshLibrary,
                            onOpenAudioFile = onOpenAudioFile
                        )
                    }
                }
            } else {
                AnimatedContent(
                    targetState = selectedSubTab to layoutMode,
                    transitionSpec = {
                        (fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 28 })
                            .togetherWith(fadeOut(tween(110)))
                    },
                    label = "library_content_transition",
                    modifier = Modifier.fillMaxSize()
                ) { (tab, mode) ->
                    when (tab) {
                        LibrarySubTab.SONGS -> {
                            val totalDurationMs = remember(tracks) {
                                tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
                            }
                            when (mode) {
                                LibraryLayoutMode.COMPACT_LIST -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 148.dp)
                                    ) {
                                        item(key = "songs_action_bar") {
                                            SongsActionBar(
                                                trackCount = tracks.size,
                                                totalDurationMs = totalDurationMs,
                                                onPlayAll = { if (tracks.isNotEmpty()) onPlayTrackFromList(tracks, 0) },
                                                onShuffleAll = {
                                                    if (tracks.isNotEmpty()) {
                                                        val shuffled = tracks.shuffled()
                                                        onPlayTrackFromList(shuffled, 0)
                                                    }
                                                }
                                            )
                                            Spacer(Modifier.height(10.dp))
                                        }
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
                                                showQualityBadge = showQualityBadge,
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
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        item(
                                            key = "songs_action_bar_grid",
                                            span = { GridItemSpan(maxLineSpan) }
                                        ) {
                                            SongsActionBar(
                                                trackCount = tracks.size,
                                                totalDurationMs = totalDurationMs,
                                                onPlayAll = { if (tracks.isNotEmpty()) onPlayTrackFromList(tracks, 0) },
                                                onShuffleAll = {
                                                    if (tracks.isNotEmpty()) {
                                                        onPlayTrackFromList(tracks.shuffled(), 0)
                                                    }
                                                }
                                            )
                                        }
                                        itemsIndexed(tracks, key = { idx, t -> "lg_${idx}_${t.uriString}" }) { idx, track ->
                                            val isCurrent = track.uriString == currentPlayingUri
                                            GridArtworkCard(
                                                artworkUri = track.artworkUriString,
                                                title = track.title,
                                                subtitle = track.artist,
                                                badgeText = if (showQualityBadge) track.qualityBadge?.substringBefore(" •") else null,
                                                highlight = isCurrent,
                                                isPlayingNow = isCurrent && isPlaying,
                                                isFavorite = track.uriString in favoriteUris,
                                                onToggleFavorite = { onToggleFavorite(track.uriString) },
                                                onClick = { onPlayTrackFromList(tracks, idx) },
                                                modifier = Modifier.testTag("song_row_$idx")
                                            )
                                        }
                                    }
                                }
                                LibraryLayoutMode.LARGE_ARTWORK -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        item(key = "songs_action_bar_large") {
                                            SongsActionBar(
                                                trackCount = tracks.size,
                                                totalDurationMs = totalDurationMs,
                                                onPlayAll = { if (tracks.isNotEmpty()) onPlayTrackFromList(tracks, 0) },
                                                onShuffleAll = {
                                                    if (tracks.isNotEmpty()) {
                                                        onPlayTrackFromList(tracks.shuffled(), 0)
                                                    }
                                                }
                                            )
                                        }
                                        itemsIndexed(tracks, key = { idx, t -> "ll_${idx}_${t.uriString}" }) { idx, track ->
                                            val isCurrent = track.uriString == currentPlayingUri
                                            LargeArtworkBannerCard(
                                                artworkUri = track.artworkUriString,
                                                title = track.title,
                                                subtitle = track.artist,
                                                badgeText = if (showQualityBadge) track.qualityBadge?.substringBefore(" •") else null,
                                                highlight = isCurrent,
                                                isPlayingNow = isCurrent && isPlaying,
                                                isFavorite = track.uriString in favoriteUris,
                                                onToggleFavorite = { onToggleFavorite(track.uriString) },
                                                onClick = { onPlayTrackFromList(tracks, idx) },
                                                modifier = Modifier.testTag("song_row_$idx")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LibrarySubTab.ALBUMS -> {
                            when (mode) {
                                LibraryLayoutMode.COMPACT_LIST -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(albums, key = { "al_${it.id}_${it.name}" }) { album ->
                                            CompactGroupRow(
                                                artworkUri = album.artworkUriString,
                                                fallbackIcon = Icons.Rounded.MusicNote,
                                                title = album.name,
                                                subtitle = album.artist,
                                                countBadge = "${album.tracks.size}",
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
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(albums, key = { "ag_${it.id}_${it.name}" }) { album ->
                                            GridArtworkCard(
                                                artworkUri = album.artworkUriString,
                                                title = album.name,
                                                subtitle = album.artist,
                                                badgeText = "${album.tracks.size} songs",
                                                onClick = { onOpenAlbum(album) }
                                            )
                                        }
                                    }
                                }
                                LibraryLayoutMode.LARGE_ARTWORK -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(albums, key = { "alrg_${it.id}_${it.name}" }) { album ->
                                            LargeArtworkBannerCard(
                                                artworkUri = album.artworkUriString,
                                                title = album.name,
                                                subtitle = "${album.artist} · ${album.tracks.size} songs",
                                                onClick = { onOpenAlbum(album) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LibrarySubTab.ARTISTS -> {
                            when (mode) {
                                LibraryLayoutMode.COMPACT_LIST -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(artists, key = { "arl_${it.name}" }) { artist ->
                                            CompactGroupRow(
                                                artworkUri = artist.artworkUriString,
                                                fallbackIcon = Icons.Rounded.Person,
                                                title = artist.name,
                                                subtitle = "${artist.tracks.size} songs · ${artist.albumCount} albums",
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
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(artists, key = { "arg_${it.name}" }) { artist ->
                                            ArtistHaloGridCard(
                                                artist = artist,
                                                onClick = { onOpenArtist(artist) }
                                            )
                                        }
                                    }
                                }
                                LibraryLayoutMode.LARGE_ARTWORK -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(artists, key = { "arlrg_${it.name}" }) { artist ->
                                            LargeArtworkBannerCard(
                                                artworkUri = artist.artworkUriString,
                                                title = artist.name,
                                                subtitle = "${artist.tracks.size} songs · ${artist.albumCount} albums",
                                                onClick = { onOpenArtist(artist) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LibrarySubTab.PLAYLISTS -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(154.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(bottom = 148.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(
                                    key = "new_playlist_header",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${playlists.size} playlists",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                        VelvetPrimaryButton(
                                            onClick = { showCreatePlaylistDialog = true },
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("library_new_playlist_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "New Playlist",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                        }
                                    }
                                }

                                if (playlists.isEmpty()) {
                                    item(
                                        key = "empty_playlists",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        EmptyStateCard(
                                            title = stringResource(R.string.empty_no_playlists),
                                            subtitle = "Create a playlist to keep your favorite tracks one tap away.",
                                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                            actionLabel = "Create Playlist",
                                            onAction = { showCreatePlaylistDialog = true },
                                            modifier = Modifier.padding(top = 18.dp)
                                        )
                                    }
                                } else {
                                    items(playlists, key = { "lpl_${it.id}" }) { playlist ->
                                        PlaylistGridCard(
                                            playlist = playlist,
                                            onOpen = { onOpenPlaylist(playlist) },
                                            onPlay = { onPlayPlaylist(playlist) },
                                            onShuffle = { onShufflePlaylist(playlist) },
                                            onAddSongs = { addSongsPlaylistTarget = playlist },
                                            onRename = { renamePlaylistTarget = playlist },
                                            onDelete = { onDeletePlaylist(playlist.id) }
                                        )
                                    }
                                }
                            }
                        }

                        LibrarySubTab.FOLDERS -> {
                            when (mode) {
                                LibraryLayoutMode.COMPACT_LIST -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(folders, key = { "fdl_${it.path}" }) { folder ->
                                            CompactGroupRow(
                                                artworkUri = null,
                                                fallbackIcon = Icons.Rounded.Folder,
                                                title = folder.name,
                                                subtitle = "${folder.tracks.size} songs",
                                                countBadge = "${folder.tracks.size}",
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
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(folders, key = { "fdg_${it.path}" }) { folder ->
                                            IconGroupGridCard(
                                                artworkUri = folder.artworkUriString,
                                                icon = Icons.Rounded.Folder,
                                                title = folder.name,
                                                subtitle = "${folder.tracks.size} songs",
                                                onClick = { onOpenFolder(folder) }
                                            )
                                        }
                                    }
                                }
                                LibraryLayoutMode.LARGE_ARTWORK -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(folders, key = { "fdlrg_${it.path}" }) { folder ->
                                            LargeArtworkBannerCard(
                                                artworkUri = folder.artworkUriString,
                                                title = folder.name,
                                                subtitle = "${folder.tracks.size} songs",
                                                badgeText = "FOLDER",
                                                onClick = { onOpenFolder(folder) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LibrarySubTab.GENRES -> {
                            when (mode) {
                                LibraryLayoutMode.COMPACT_LIST -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(genres, key = { "gnl_${it.name}" }) { genre ->
                                            CompactGroupRow(
                                                artworkUri = genre.artworkUriString,
                                                fallbackIcon = Icons.Rounded.LibraryMusic,
                                                title = genre.name,
                                                subtitle = "${genre.tracks.size} songs",
                                                countBadge = "${genre.tracks.size}",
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
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(genres, key = { "gng_${it.name}" }) { genre ->
                                            IconGroupGridCard(
                                                artworkUri = genre.artworkUriString,
                                                icon = Icons.Rounded.LibraryMusic,
                                                title = genre.name,
                                                subtitle = "${genre.tracks.size} songs",
                                                onClick = { onOpenGenre(genre) }
                                            )
                                        }
                                    }
                                }
                                LibraryLayoutMode.LARGE_ARTWORK -> {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        contentPadding = PaddingValues(bottom = 148.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(genres, key = { "gnlrg_${it.name}" }) { genre ->
                                            LargeArtworkBannerCard(
                                                artworkUri = genre.artworkUriString,
                                                title = genre.name,
                                                subtitle = "${genre.tracks.size} songs",
                                                badgeText = "GENRE",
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

    if (showCreatePlaylistDialog) {
        CreateOrRenamePlaylistDialog(
            title = "New Playlist",
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = onCreatePlaylist
        )
    }

    renamePlaylistTarget?.let { target ->
        CreateOrRenamePlaylistDialog(
            title = "Rename Playlist",
            initialName = target.name,
            confirmLabel = "Save",
            onDismiss = { renamePlaylistTarget = null },
            onConfirm = { newName -> onRenamePlaylist(target.id, newName) }
        )
    }

    addSongsPlaylistTarget?.let { target ->
        PickSongsForPlaylistDialog(
            playlistName = target.name,
            allTracks = tracks,
            onDismiss = { addSongsPlaylistTarget = null },
            onAddSelected = { picked ->
                picked.forEach { track -> onAddTrackToPlaylist(target.id, track) }
            }
        )
    }
}

@Composable
private fun SongsActionBar(
    trackCount: Int,
    totalDurationMs: Long,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit
) {
    GlassSurface(
        shape = RoundedCornerShape(20.dp),
        backgroundColor = BgCard.copy(alpha = 0.72f),
        borderTopAlpha = 0.14f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VelvetPrimaryButton(
                onClick = onPlayAll,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Play All",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
            VelvetSecondaryButton(
                onClick = onShuffleAll,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Shuffle",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
            if (totalDurationMs > 0L) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "$trackCount",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = formatTotalDuration(totalDurationMs),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactGroupRow(
    artworkUri: String?,
    fallbackIcon: ImageVector,
    title: String,
    subtitle: String,
    countBadge: String? = null,
    isCircle: Boolean = false,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val shape = if (isCircle) CircleShape else RoundedCornerShape(14.dp)

    GlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        backgroundColor = BgCard.copy(alpha = 0.72f),
        borderTopAlpha = 0.12f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (artworkUri != null) {
                ArtworkImage(
                    artworkUri = artworkUri,
                    modifier = Modifier.size(50.dp),
                    shape = shape,
                    targetSizePx = 140,
                    showInnerRim = true
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(shape)
                        .background(
                            Brush.linearGradient(
                                listOf(primary.copy(alpha = 0.22f), secondary.copy(alpha = 0.12f))
                            )
                        )
                        .border(1.dp, primary.copy(alpha = 0.30f), shape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!countBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = countBadge,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistHaloGridCard(
    artist: ArtistGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    GlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        backgroundColor = BgCard.copy(alpha = 0.74f),
        borderTopAlpha = 0.13f,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(primary.copy(alpha = 0.65f), secondary.copy(alpha = 0.35f), Color.White.copy(alpha = 0.14f))
                        ),
                        shape = CircleShape
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (artist.artworkUriString != null) {
                    ArtworkImage(
                        artworkUri = artist.artworkUriString,
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        targetSizePx = 280,
                        showInnerRim = true
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(primary.copy(alpha = 0.22f), BgElevated)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = artist.name,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${artist.tracks.size} songs · ${artist.albumCount} alb",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IconGroupGridCard(
    artworkUri: String?,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    GlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        backgroundColor = BgCard.copy(alpha = 0.76f),
        borderTopAlpha = 0.14f,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.12f)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(primary.copy(alpha = 0.22f), BgElevated, secondary.copy(alpha = 0.14f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (artworkUri != null) {
                    ArtworkImage(
                        artworkUri = artworkUri,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(15.dp),
                        targetSizePx = 280,
                        showInnerRim = true
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BgMain.copy(alpha = 0.42f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BgGlass)
                        .border(1.dp, primary.copy(alpha = 0.42f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun GridArtworkCard(
    artworkUri: String?,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    highlight: Boolean = false,
    isPlayingNow: Boolean = false,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    GlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        backgroundColor = BgCard.copy(alpha = if (highlight) 0.90f else 0.76f),
        glowTint = if (highlight) primary.copy(alpha = 0.60f) else null,
        borderTopAlpha = 0.14f,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                ArtworkImage(
                    artworkUri = artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(15.dp),
                    targetSizePx = 320,
                    showInnerRim = true
                )

                if (highlight) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(15.dp))
                            .background(BgMain.copy(alpha = 0.50f)),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayingEqualizerIndicator(
                            isPlaying = isPlayingNow,
                            color = primary,
                            secondaryColor = secondary,
                            barCount = 4
                        )
                    }
                }

                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                    ) {
                        AudioQualityBadge(text = badgeText)
                    }
                }

                if (onToggleFavorite != null) {
                    val favInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .pressScale(favInteraction, 0.88f)
                            .clip(CircleShape)
                            .background(BgMain.copy(alpha = 0.64f))
                            .clickable(
                                interactionSource = favInteraction,
                                indication = null,
                                onClick = onToggleFavorite
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) AccentRose else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(9.dp))

            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = if (highlight) primary else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 11.5.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun LargeArtworkBannerCard(
    artworkUri: String?,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    highlight: Boolean = false,
    isPlayingNow: Boolean = false,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.48f)
            .pressScale(interaction, 0.98f)
            .clip(shape)
            .border(
                width = if (highlight) 1.5.dp else 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (highlight) primary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        ArtworkImage(
            artworkUri = artworkUri,
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            targetSizePx = 720,
            showInnerRim = true
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.18f),
                        1.0f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )

        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            ) {
                AudioQualityBadge(text = badgeText)
            }
        }

        if (onToggleFavorite != null) {
            val favInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(34.dp)
                    .pressScale(favInteraction, 0.88f)
                    .clip(CircleShape)
                    .background(BgGlass)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .clickable(
                        interactionSource = favInteraction,
                        indication = null,
                        onClick = onToggleFavorite
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) AccentRose else Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = if (highlight) primary else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (highlight) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(BgGlass)
                        .border(1.dp, primary.copy(alpha = 0.50f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    PlayingEqualizerIndicator(
                        isPlaying = isPlayingNow,
                        color = primary,
                        secondaryColor = secondary,
                        barCount = 4
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyOrPermissionState(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAudioFile: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 148.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EmptyStateCard(
                title = stringResource(R.string.empty_no_music),
                subtitle = if (!hasPermission) {
                    "Allow audio access so SonicFlow can scan your local tracks, albums, and lossless files."
                } else {
                    "No audio files were found yet. Refresh your library or open a track directly."
                },
                icon = Icons.Rounded.LibraryMusic
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasPermission) {
                    VelvetPrimaryButton(
                        onClick = onRequestPermission,
                        modifier = Modifier.testTag("grant_permission_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_grant_permission),
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    VelvetPrimaryButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_refresh),
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                VelvetSecondaryButton(onClick = onOpenAudioFile) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_open_file),
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

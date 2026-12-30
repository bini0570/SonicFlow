package com.example.ui.index

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.model.AudioTrack
import com.example.model.FolderGroup
import com.example.model.LibrarySortOption
import com.example.ui.CleanTrackRow
import com.example.ui.EmptyStateCard
import com.example.ui.FilterChipPill
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors

private enum class LibraryTab(val label: String) {
    ALL_SONGS("All Songs"),
    FOLDERS("Folders")
}

@Composable
fun IndexScreen(
    hasPermission: Boolean,
    isScanning: Boolean,
    tracks: List<AudioTrack>,
    folders: List<FolderGroup>,
    searchQuery: String,
    sortOption: LibrarySortOption,
    playbackState: PlaybackUiState,
    bottomContentPadding: Dp,
    onRequestPermission: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (LibrarySortOption) -> Unit,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit
) {
    val colors = SonicColors.current
    var activeTab by rememberSaveable { mutableStateOf(LibraryTab.ALL_SONGS) }
    var selectedFolderPath by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedFolder = remember(selectedFolderPath, folders) {
        selectedFolderPath?.let { path -> folders.firstOrNull { it.path == path } }
    }

    if (activeTab == LibraryTab.FOLDERS && selectedFolder != null) {
        BackHandler { selectedFolderPath = null }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "library_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                if (isScanning) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = colors.primaryBright
                        )
                        Text(
                            text = "Scanning",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }

        // Inline Search Bar
        item(key = "library_search") {
            InlineSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange
            )
        }

        // All Songs / Folders selector + Sort row
        item(key = "library_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    border = BorderStroke(1.dp, colors.lineStrong)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LibraryTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .tactilePress(onClick = {
                                        activeTab = tab
                                        if (tab == LibraryTab.ALL_SONGS) {
                                            selectedFolderPath = null
                                        }
                                    }),
                                shape = CircleShape,
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                border = if (selected) {
                                    BorderStroke(
                                        1.dp,
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(
                                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f),
                                                colors.primary.copy(alpha = 0.4f)
                                            )
                                        )
                                    )
                                } else null,
                                shadowElevation = if (selected) 4.dp else 0.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (selected) {
                                                com.example.ui.theme.cyanPillBrush()
                                            } else {
                                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                                    listOf(
                                                        androidx.compose.ui.graphics.Color.Transparent,
                                                        androidx.compose.ui.graphics.Color.Transparent
                                                    )
                                                )
                                            }
                                        )
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) {
                                                androidx.compose.ui.text.font.FontWeight.Bold
                                            } else {
                                                androidx.compose.ui.text.font.FontWeight.SemiBold
                                            }
                                        ),
                                        color = if (selected) colors.onPrimary else colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibrarySortOption.entries.forEach { option ->
                        FilterChipPill(
                            label = option.label,
                            selected = sortOption == option,
                            onClick = { onSortOptionChange(option) },
                            horizontalPadding = 8.dp,
                            modifier = Modifier.weight(
                                if (option == LibrarySortOption.RECENTLY_ADDED) 1.6f else 1f
                            )
                        )
                    }
                }
            }
        }

        if (!hasPermission) {
            item(key = "library_permission") {
                EmptyStateCard(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Audio Access",
                    actionLabel = "Allow Access",
                    onAction = onRequestPermission
                )
            }
            return@LazyColumn
        }

        when (activeTab) {
            LibraryTab.ALL_SONGS -> {
                if (tracks.isEmpty() && !isScanning) {
                    item(key = "all_songs_empty") {
                        EmptyStateCard(
                            icon = Icons.Rounded.LibraryMusic,
                            title = if (searchQuery.isBlank()) "No Songs" else "No Matches"
                        )
                    }
                } else {
                    itemsIndexed(
                        items = tracks,
                        key = { _, it -> "song_${it.id}_${it.uriString}" },
                        contentType = { _, _ -> "track_row" }
                    ) { index, track ->
                        val isCurrent = playbackState.currentTrack?.uriString == track.uriString
                        CleanTrackRow(
                            track = track,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            showDivider = index < tracks.lastIndex,
                            onClick = { onPlayTrack(track, tracks) }
                        )
                    }
                }
            }

            LibraryTab.FOLDERS -> {
                if (selectedFolder == null) {
                    if (folders.isEmpty() && !isScanning) {
                        item(key = "folders_empty") {
                            EmptyStateCard(
                                icon = Icons.Rounded.Folder,
                                title = "No Folders"
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = folders,
                            key = { _, it -> "folder_${it.path}_${it.name}" },
                            contentType = { _, _ -> "folder_row" }
                        ) { index, folder ->
                            FolderRowItem(
                                folder = folder,
                                showDivider = index < folders.lastIndex,
                                onClick = { selectedFolderPath = folder.path }
                            )
                        }
                    }
                } else {
                    item(key = "folder_back_header") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactilePress(onClick = { selectedFolderPath = null }),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceMuted,
                            border = BorderStroke(1.dp, colors.line)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Folders",
                                    tint = colors.primaryBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedFolder.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${selectedFolder.tracks.size} songs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = selectedFolder.tracks,
                        key = { _, it -> "ftrack_${selectedFolder.path}_${it.id}" },
                        contentType = { _, _ -> "track_row" }
                    ) { index, track ->
                        val isCurrent = playbackState.currentTrack?.uriString == track.uriString
                        CleanTrackRow(
                            track = track,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && playbackState.isPlaying,
                            showDivider = index < selectedFolder.tracks.lastIndex,
                            onClick = { onPlayTrack(track, selectedFolder.tracks) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val colors = SonicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.lineStrong)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkMuted
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
                    cursorBrush = SolidColor(if (colors.isDark) colors.accent else colors.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear Search",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderRowItem(
    folder: FolderGroup,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val colors = SonicColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.985f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(colors.primarySoft, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.primaryBright,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (folder.tracks.size == 1) "1 song" else "${folder.tracks.size} songs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = colors.line,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 66.dp, end = 8.dp)
            )
        }
    }
}

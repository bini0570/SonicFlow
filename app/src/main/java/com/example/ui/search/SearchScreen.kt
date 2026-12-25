package com.example.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioTrack
import com.example.model.FolderGroup
import com.example.model.Playlist
import com.example.ui.SearchResults
import com.example.ui.components.ArtworkImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.pressScale
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgMain
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class SearchViewState { EMPTY_QUERY, NO_RESULTS, RESULTS }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    results: SearchResults,
    favoriteUris: Set<String>,
    currentPlayingUri: String?,
    isPlaying: Boolean,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onPlaySongs: (List<AudioTrack>, Int) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenFolder: (FolderGroup) -> Unit
) {
    BackHandler { onClose() }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var isFieldFocused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val glowElevation by animateDpAsState(
        targetValue = if (isFieldFocused || query.isNotEmpty()) 14.dp else 4.dp,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "search_glow_elevation"
    )

    val viewState = when {
        query.isBlank() -> SearchViewState.EMPTY_QUERY
        results.isEmpty -> SearchViewState.NO_RESULTS
        else -> SearchViewState.RESULTS
    }

    val totalCount = results.songs.size +
        results.artists.size +
        results.albums.size +
        results.playlists.size +
        results.folders.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .safeDrawingPadding()
            .testTag("search_screen_root")
    ) {
        LiquidAuroraBackground(
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            intensity = 0.24f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.38f to BgMain.copy(alpha = 0.65f),
                        0.75f to BgMain
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Sleek modal search bar header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClose()
                    },
                    interactionSource = backInteraction,
                    shape = CircleShape,
                    color = BgGlass,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.05f))
                        )
                    ),
                    modifier = Modifier
                        .size(46.dp)
                        .pressScale(backInteraction, 0.92f)
                        .testTag("search_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Glowing frosted glass search field
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .shadow(
                            elevation = glowElevation,
                            shape = RoundedCornerShape(25.dp),
                            ambientColor = primary.copy(alpha = if (isFieldFocused) 0.42f else 0.16f),
                            spotColor = secondary.copy(alpha = if (isFieldFocused) 0.30f else 0.10f)
                        )
                        .clip(RoundedCornerShape(25.dp))
                        .background(BgCard.copy(alpha = 0.90f))
                        .border(
                            width = if (isFieldFocused) 1.2.dp else 1.dp,
                            brush = if (isFieldFocused || query.isNotEmpty()) {
                                Brush.horizontalGradient(
                                    listOf(primary.copy(alpha = 0.72f), secondary.copy(alpha = 0.50f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))
                                )
                            },
                            shape = RoundedCornerShape(25.dp)
                        )
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (isFieldFocused || query.isNotEmpty()) primary else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.library_search_hint),
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            ),
                            cursorBrush = SolidColor(primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFieldFocused = it.isFocused }
                                .testTag("search_query_field")
                        )
                    }
                    AnimatedVisibility(
                        visible = query.isNotEmpty(),
                        enter = fadeIn(tween(150)) + scaleIn(tween(150)),
                        exit = fadeOut(tween(120)) + scaleOut(tween(120))
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(BgElevated.copy(alpha = 0.85f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onQueryChange("")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = viewState,
                transitionSpec = {
                    (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(220)) { 18 }) togetherWith fadeOut(tween(130))
                },
                label = "search_content_state",
                modifier = Modifier.fillMaxSize()
            ) { state ->
                when (state) {
                    SearchViewState.EMPTY_QUERY -> {
                        SearchExplorePrompt(
                            accentColor = primary,
                            secondaryColor = secondary,
                            onSelectHint = { hint ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQueryChange(hint)
                            }
                        )
                    }

                    SearchViewState.NO_RESULTS -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateCard(
                                title = "No matches found",
                                subtitle = "No songs, artists, albums, playlists, or folders matched \"$query\".",
                                icon = Icons.Rounded.SearchOff,
                                actionLabel = "Clear search",
                                onAction = { onQueryChange("") }
                            )
                        }
                    }

                    SearchViewState.RESULTS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 140.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "search_summary") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "RESULTS FOR \"${query.trim().uppercase()}\"",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.8.sp,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    CountMonoBadge(count = totalCount, accentColor = primary)
                                }
                            }

                            if (results.songs.isNotEmpty()) {
                                item(key = "hdr_songs") {
                                    SearchSectionHeader(
                                        title = "Songs",
                                        count = results.songs.size,
                                        accentColor = primary
                                    )
                                }
                                itemsIndexed(
                                    results.songs.take(25),
                                    key = { idx, t -> "ss_${idx}_${t.uriString}" }
                                ) { idx, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = track.uriString == currentPlayingUri,
                                        isPlaying = isPlaying,
                                        isFavorite = track.uriString in favoriteUris,
                                        showQualityBadge = true,
                                        onClick = { onPlaySongs(results.songs, idx) },
                                        onPlayNext = { onPlayNext(track) },
                                        onAddToQueue = { onAddToQueue(track) },
                                        onAddToPlaylist = { onAddToPlaylist(track) },
                                        onToggleFavorite = { onToggleFavorite(track.uriString) }
                                    )
                                }
                            }

                            if (results.artists.isNotEmpty()) {
                                item(key = "hdr_artists") {
                                    SearchSectionHeader(
                                        title = "Artists",
                                        count = results.artists.size,
                                        accentColor = secondary
                                    )
                                }
                                items(results.artists, key = { "sar_${it.name}" }) { artist ->
                                    SearchResultGlassRow(
                                        title = artist.name,
                                        subtitle = "${artist.tracks.size} ${if (artist.tracks.size == 1) "song" else "songs"} · ${artist.albumCount} ${if (artist.albumCount == 1) "album" else "albums"}",
                                        onClick = { onOpenArtist(artist) },
                                        leading = {
                                            if (artist.artworkUriString != null) {
                                                ArtworkImage(
                                                    artist.artworkUriString,
                                                    modifier = Modifier.size(48.dp),
                                                    shape = CircleShape,
                                                    targetSizePx = 140,
                                                    showInnerRim = true
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(CircleShape)
                                                        .background(BgElevated)
                                                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = secondary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            if (results.albums.isNotEmpty()) {
                                item(key = "hdr_albums") {
                                    SearchSectionHeader(
                                        title = "Albums",
                                        count = results.albums.size,
                                        accentColor = tertiary
                                    )
                                }
                                items(results.albums, key = { "sal_${it.id}_${it.name}" }) { album ->
                                    SearchResultGlassRow(
                                        title = album.name,
                                        subtitle = "${album.artist} · ${album.tracks.size} tracks",
                                        onClick = { onOpenAlbum(album) },
                                        leading = {
                                            ArtworkImage(
                                                album.artworkUriString,
                                                modifier = Modifier.size(48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                targetSizePx = 140,
                                                showInnerRim = true
                                            )
                                        }
                                    )
                                }
                            }

                            if (results.playlists.isNotEmpty()) {
                                item(key = "hdr_playlists") {
                                    SearchSectionHeader(
                                        title = "Playlists",
                                        count = results.playlists.size,
                                        accentColor = primary
                                    )
                                }
                                items(results.playlists, key = { "spl_${it.id}" }) { playlist ->
                                    SearchResultGlassRow(
                                        title = playlist.name,
                                        subtitle = "${playlist.tracks.size} ${if (playlist.tracks.size == 1) "track" else "tracks"}",
                                        onClick = { onOpenPlaylist(playlist) },
                                        leading = {
                                            PlaylistCollageArtwork(
                                                playlist.tracks,
                                                modifier = Modifier.size(48.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                        }
                                    )
                                }
                            }

                            if (results.folders.isNotEmpty()) {
                                item(key = "hdr_folders") {
                                    SearchSectionHeader(
                                        title = "Folders",
                                        count = results.folders.size,
                                        accentColor = secondary
                                    )
                                }
                                items(results.folders, key = { "sfd_${it.path}" }) { folder ->
                                    SearchResultGlassRow(
                                        title = folder.name,
                                        subtitle = "${folder.tracks.size} ${if (folder.tracks.size == 1) "song" else "songs"}",
                                        onClick = { onOpenFolder(folder) },
                                        leading = {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(BgElevated)
                                                    .border(0.8.dp, primary.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Folder,
                                                    contentDescription = null,
                                                    tint = primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchExplorePrompt(
    accentColor: Color,
    secondaryColor: Color,
    onSelectHint: (String) -> Unit
) {
    val categoryItems = listOf(
        "Songs" to Icons.Rounded.MusicNote,
        "Artists" to Icons.Rounded.Person,
        "Albums" to Icons.Rounded.Album,
        "Playlists" to Icons.AutoMirrored.Rounded.QueueMusic,
        "Folders" to Icons.Rounded.Folder
    )
    val quickFilters = listOf("FLAC", "Night", "Bass", "Electronic", "Ambient", "Slow")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        GlassSurface(
            shape = RoundedCornerShape(26.dp),
            backgroundColor = BgCard.copy(alpha = 0.72f),
            glowTint = accentColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .shadow(16.dp, CircleShape, ambientColor = accentColor.copy(alpha = 0.45f))
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(accentColor.copy(alpha = 0.24f), secondaryColor.copy(alpha = 0.16f))
                            )
                        )
                        .border(1.dp, accentColor.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = "Explore your library",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = (-0.4).sp,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Instantly search local songs, artists, albums, playlists, and folders offline.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categoryItems.forEach { (label, icon) ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(BgElevated.copy(alpha = 0.72f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = secondaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = label,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "QUICK SUGGESTIONS",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                letterSpacing = 1.1.sp,
                color = TextMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickFilters.forEach { term ->
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { onSelectHint(term) },
                        interactionSource = interaction,
                        shape = RoundedCornerShape(50),
                        color = BgCard.copy(alpha = 0.72f),
                        border = BorderStroke(
                            0.9.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.05f))
                            )
                        ),
                        modifier = Modifier.pressScale(interaction, 0.94f)
                    ) {
                        Text(
                            text = term,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    count: Int,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            letterSpacing = (-0.3).sp,
            color = TextPrimary
        )
        CountMonoBadge(count = count, accentColor = accentColor)
    }
}

@Composable
private fun CountMonoBadge(
    count: Int,
    accentColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accentColor.copy(alpha = 0.14f))
            .border(0.75.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            color = accentColor
        )
    }
}

@Composable
private fun SearchResultGlassRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit
) {
    GlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        backgroundColor = BgCard.copy(alpha = 0.62f),
        borderTopAlpha = 0.10f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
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
        }
    }
}

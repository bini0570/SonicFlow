package com.example.ui.library

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.formatDuration
import com.example.model.formatTotalDuration
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioQualityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.PlayingEqualizerIndicator
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.components.pressScale
import com.example.ui.components.rememberArtworkPalette
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgMain
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
private fun TranslucentCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    glowTint: Color? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .size(44.dp)
            .pressScale(interactionSource, 0.90f)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(BgGlass)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            (glowTint ?: Color.White).copy(alpha = if (glowTint != null) 0.40f else 0.20f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun MetadataMonoPill(
    text: String,
    accentColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (accentColor != null) accentColor.copy(alpha = 0.14f) else BgElevated.copy(alpha = 0.65f)
            )
            .border(
                width = 1.dp,
                color = if (accentColor != null) accentColor.copy(alpha = 0.34f) else SubtleBorder,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 0.3.sp,
            color = accentColor ?: TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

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
    onOpenArtistByName: (String) -> Unit,
    showQualityBadge: Boolean = true
) {
    BackHandler { onBack() }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val palette = rememberArtworkPalette(
        artworkUri = album.artworkUriString,
        fallbackPrimary = primary,
        fallbackSecondary = secondary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .testTag("album_detail_page")
    ) {
        LiquidAuroraBackground(
            primaryColor = palette.primaryGlow,
            secondaryColor = palette.secondaryGlow,
            tertiaryColor = palette.tertiaryGlow,
            intensity = 0.85f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 148.dp)
        ) {
            item(key = "album_hero") {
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
                        TranslucentCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        )
                        MetadataMonoPill(text = "ALBUM")
                        Spacer(Modifier.size(44.dp))
                    }

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.primaryGlow.copy(alpha = 0.44f),
                                            palette.secondaryGlow.copy(alpha = 0.16f),
                                            Color.Transparent
                                        ),
                                        radius = size.maxDimension * 0.78f
                                    ),
                                    radius = size.maxDimension * 0.78f
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ArtworkImage(
                            artworkUri = album.artworkUriString,
                            modifier = Modifier
                                .size(226.dp)
                                .shadow(
                                    elevation = 28.dp,
                                    shape = RoundedCornerShape(28.dp),
                                    ambientColor = palette.primaryGlow.copy(alpha = 0.55f),
                                    spotColor = Color.Black.copy(alpha = 0.75f)
                                ),
                            shape = RoundedCornerShape(28.dp),
                            targetSizePx = 640,
                            showInnerRim = true
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    Text(
                        text = album.name,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        letterSpacing = (-0.6).sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(8.dp))

                    val artistInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .pressScale(artistInteraction, 0.95f)
                            .clip(RoundedCornerShape(50))
                            .background(primary.copy(alpha = 0.14f))
                            .border(1.dp, primary.copy(alpha = 0.34f), RoundedCornerShape(50))
                            .clickable(
                                interactionSource = artistInteraction,
                                indication = null
                            ) { onOpenArtistByName(album.artist) }
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = album.artist,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    MetadataMonoPill(
                        text = "${album.tracks.size} songs  •  ${formatTotalDuration(album.totalDurationMs)}"
                    )

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VelvetPrimaryButton(
                            onClick = { onPlayTrack(album.tracks, 0) },
                            enabled = album.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("album_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold)
                        }
                        VelvetSecondaryButton(
                            onClick = { onShuffle(album.tracks) },
                            enabled = album.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f).testTag("album_shuffle_button")
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                }
            }

            itemsIndexed(album.tracks, key = { idx, t -> "alb_${idx}_${t.uriString}" }) { idx, track ->
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.uriString == currentPlayingUri,
                        isPlaying = isPlaying,
                        isFavorite = track.uriString in favoriteUris,
                        onClick = { onPlayTrack(album.tracks, idx) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track.uriString) },
                        showQualityBadge = showQualityBadge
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
    onOpenAlbum: (AlbumGroup) -> Unit,
    showQualityBadge: Boolean = true
) {
    BackHandler { onBack() }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val palette = rememberArtworkPalette(
        artworkUri = artist.artworkUriString,
        fallbackPrimary = primary,
        fallbackSecondary = secondary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .testTag("artist_detail_page")
    ) {
        LiquidAuroraBackground(
            primaryColor = palette.primaryGlow,
            secondaryColor = palette.secondaryGlow,
            tertiaryColor = palette.tertiaryGlow,
            intensity = 0.80f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 148.dp)
        ) {
            item(key = "artist_hero") {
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
                        TranslucentCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        )
                        MetadataMonoPill(text = "ARTIST")
                        Spacer(Modifier.size(44.dp))
                    }

                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.primaryGlow.copy(alpha = 0.45f),
                                            palette.secondaryGlow.copy(alpha = 0.16f),
                                            Color.Transparent
                                        ),
                                        radius = size.maxDimension * 0.72f
                                    ),
                                    radius = size.maxDimension * 0.72f
                                )
                            }
                            .size(182.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        palette.primaryGlow.copy(alpha = 0.75f),
                                        palette.secondaryGlow.copy(alpha = 0.45f),
                                        Color.White.copy(alpha = 0.18f)
                                    )
                                ),
                                shape = CircleShape
                            )
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (artist.artworkUriString != null) {
                            ArtworkImage(
                                artworkUri = artist.artworkUriString,
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape,
                                targetSizePx = 512,
                                showInnerRim = true
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(BgElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = palette.primaryGlow,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = artist.name,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        letterSpacing = (-0.6).sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(10.dp))

                    MetadataMonoPill(
                        text = "${artist.tracks.size} songs  •  ${artistAlbums.size} albums"
                    )

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VelvetPrimaryButton(
                            onClick = { onPlayTrack(artist.tracks, 0) },
                            enabled = artist.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold)
                        }
                        VelvetSecondaryButton(
                            onClick = { onShuffle(artist.tracks) },
                            enabled = artist.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (artistAlbums.isNotEmpty()) {
                item(key = "artist_albums") {
                    Column(modifier = Modifier.padding(top = 18.dp, bottom = 10.dp)) {
                        SectionHeader(
                            title = "Albums",
                            subtitle = "${artistAlbums.size} releases",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(artistAlbums, key = { "artalb_${it.id}_${it.name}" }) { alb ->
                                GlassSurface(
                                    onClick = { onOpenAlbum(alb) },
                                    shape = RoundedCornerShape(18.dp),
                                    backgroundColor = BgCard.copy(alpha = 0.78f),
                                    modifier = Modifier.width(146.dp)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        ArtworkImage(
                                            artworkUri = alb.artworkUriString,
                                            modifier = Modifier.size(130.dp),
                                            shape = RoundedCornerShape(13.dp),
                                            targetSizePx = 320,
                                            showInnerRim = true
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = alb.name,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${alb.tracks.size} songs",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "artist_songs_header") {
                SectionHeader(
                    title = "Songs",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }

            itemsIndexed(artist.tracks, key = { idx, t -> "artt_${idx}_${t.uriString}" }) { idx, track ->
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.uriString == currentPlayingUri,
                        isPlaying = isPlaying,
                        isFavorite = track.uriString in favoriteUris,
                        onClick = { onPlayTrack(artist.tracks, idx) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track.uriString) },
                        showQualityBadge = showQualityBadge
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
    onToggleFavorite: (String) -> Unit,
    showQualityBadge: Boolean = true
) {
    BackHandler { onBack() }
    val totalMs = tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val leadArtwork = remember(tracks) { tracks.firstOrNull { !it.artworkUriString.isNullOrBlank() }?.artworkUriString }
    val palette = rememberArtworkPalette(
        artworkUri = leadArtwork,
        fallbackPrimary = primary,
        fallbackSecondary = secondary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        LiquidAuroraBackground(
            primaryColor = palette.primaryGlow,
            secondaryColor = palette.secondaryGlow,
            tertiaryColor = palette.tertiaryGlow,
            intensity = 0.72f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 148.dp)
        ) {
            item(key = "fg_hero") {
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
                        TranslucentCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        )
                        MetadataMonoPill(text = if (isFolder) "FOLDER" else "GENRE")
                        Spacer(Modifier.size(44.dp))
                    }

                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.primaryGlow.copy(alpha = 0.42f),
                                            Color.Transparent
                                        ),
                                        radius = size.maxDimension * 0.90f
                                    ),
                                    radius = size.maxDimension * 0.90f
                                )
                            }
                            .shadow(
                                elevation = 20.dp,
                                shape = RoundedCornerShape(32.dp),
                                ambientColor = palette.primaryGlow.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        palette.primaryGlow.copy(alpha = 0.28f),
                                        BgCard.copy(alpha = 0.92f),
                                        palette.secondaryGlow.copy(alpha = 0.18f)
                                    )
                                )
                            )
                            .border(
                                width = 1.2.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.26f),
                                        palette.primaryGlow.copy(alpha = 0.35f)
                                    )
                                ),
                                shape = RoundedCornerShape(32.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFolder) Icons.Rounded.Folder else Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = palette.primaryGlow,
                            modifier = Modifier.size(52.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = title,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.5).sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(10.dp))

                    MetadataMonoPill(
                        text = "${tracks.size} songs  •  ${formatTotalDuration(totalMs)}"
                    )

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VelvetPrimaryButton(
                            onClick = { onPlayTrack(tracks, 0) },
                            enabled = tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold)
                        }
                        VelvetSecondaryButton(
                            onClick = { onShuffle(tracks) },
                            enabled = tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                }
            }

            itemsIndexed(tracks, key = { idx, t -> "fg_${idx}_${t.uriString}" }) { idx, track ->
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.uriString == currentPlayingUri,
                        isPlaying = isPlaying,
                        isFavorite = track.uriString in favoriteUris,
                        onClick = { onPlayTrack(tracks, idx) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleFavorite = { onToggleFavorite(track.uriString) },
                        showQualityBadge = showQualityBadge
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
    onMoveTrack: (Int, Int) -> Unit,
    isPlaying: Boolean = true,
    showQualityBadge: Boolean = true
) {
    BackHandler { onBack() }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val leadArtwork = remember(playlist.tracks) {
        playlist.tracks.firstOrNull { !it.artworkUriString.isNullOrBlank() }?.artworkUriString
    }
    val palette = rememberArtworkPalette(
        artworkUri = leadArtwork,
        fallbackPrimary = primary,
        fallbackSecondary = secondary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgMain)
            .testTag("playlist_detail_page")
    ) {
        LiquidAuroraBackground(
            primaryColor = palette.primaryGlow,
            secondaryColor = palette.secondaryGlow,
            tertiaryColor = palette.tertiaryGlow,
            intensity = 0.80f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 148.dp)
        ) {
            item(key = "playlist_hero") {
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
                        TranslucentCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TranslucentCircleButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Add songs",
                                tint = primary,
                                glowTint = primary,
                                onClick = onAddSongs
                            )
                            TranslucentCircleButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "Rename",
                                tint = TextSecondary,
                                onClick = onRename
                            )
                            TranslucentCircleButton(
                                icon = Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = ErrorRed,
                                glowTint = ErrorRed.copy(alpha = 0.7f),
                                onClick = onDelete
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.primaryGlow.copy(alpha = 0.42f),
                                            palette.secondaryGlow.copy(alpha = 0.14f),
                                            Color.Transparent
                                        ),
                                        radius = size.maxDimension * 0.78f
                                    ),
                                    radius = size.maxDimension * 0.78f
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        PlaylistCollageArtwork(
                            tracks = playlist.tracks,
                            modifier = Modifier
                                .size(212.dp)
                                .shadow(
                                    elevation = 24.dp,
                                    shape = RoundedCornerShape(28.dp),
                                    ambientColor = palette.primaryGlow.copy(alpha = 0.50f),
                                    spotColor = Color.Black.copy(alpha = 0.70f)
                                ),
                            shape = RoundedCornerShape(28.dp)
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = playlist.name,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        letterSpacing = (-0.6).sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(10.dp))

                    MetadataMonoPill(
                        text = "${playlist.tracks.size} tracks  •  ${formatTotalDuration(playlist.totalDurationMs)}"
                    )

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VelvetPrimaryButton(
                            onClick = onPlay,
                            enabled = playlist.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold)
                        }
                        VelvetSecondaryButton(
                            onClick = onShuffle,
                            enabled = playlist.tracks.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                }
            }

            if (playlist.tracks.isEmpty()) {
                item(key = "playlist_empty") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        EmptyStateCard(
                            title = "Your playlist is empty",
                            subtitle = "Tap below to pick tracks from your local library and build your mix.",
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            actionLabel = "Add Songs",
                            onAction = onAddSongs
                        )
                    }
                }
            } else {
                itemsIndexed(playlist.tracks, key = { idx, t -> "pld_${idx}_${t.uriString}" }) { idx, track ->
                    val isCurrent = track.uriString == currentPlayingUri
                    val rowShape = RoundedCornerShape(16.dp)
                    val interaction = remember { MutableInteractionSource() }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .pressScale(interaction, 0.985f)
                            .clip(rowShape)
                            .background(
                                if (isCurrent) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            primary.copy(alpha = 0.20f),
                                            secondary.copy(alpha = 0.08f),
                                            BgCard.copy(alpha = 0.72f)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(
                                            BgCard.copy(alpha = 0.74f),
                                            BgCard.copy(alpha = 0.56f)
                                        )
                                    )
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) primary.copy(alpha = 0.48f) else SubtleBorder,
                                shape = rowShape
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { onPlayAt(idx) }
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(48.dp)) {
                            ArtworkImage(
                                artworkUri = track.artworkUriString,
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(12.dp),
                                targetSizePx = 140,
                                showInnerRim = true
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BgMain.copy(alpha = 0.62f))
                                        .border(1.dp, primary.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PlayingEqualizerIndicator(
                                        isPlaying = isPlaying,
                                        color = primary,
                                        secondaryColor = secondary,
                                        barCount = 4
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = if (isCurrent) primary else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                val badge = track.qualityBadge
                                if (showQualityBadge && !badge.isNullOrBlank()) {
                                    AudioQualityBadge(text = badge.substringBefore(" •"))
                                }
                                Text(
                                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp,
                                    color = if (isCurrent) TextPrimary.copy(alpha = 0.78f) else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }

                        IconButton(
                            onClick = { if (idx > 0) onMoveTrack(idx, idx - 1) },
                            enabled = idx > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Move up",
                                tint = if (idx > 0) TextSecondary else TextMuted.copy(alpha = 0.30f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { if (idx < playlist.tracks.lastIndex) onMoveTrack(idx, idx + 1) },
                            enabled = idx < playlist.tracks.lastIndex,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Move down",
                                tint = if (idx < playlist.tracks.lastIndex) TextSecondary else TextMuted.copy(alpha = 0.30f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onRemoveAt(idx) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioTrack
import com.example.model.Playlist
import com.example.model.formatDuration
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioQualityBadge
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.PlayingEqualizerIndicator
import com.example.ui.components.PlaylistCollageArtwork
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkeletonShimmerBox
import com.example.ui.components.SkeletonTrackList
import com.example.ui.components.VelvetLogoMark
import com.example.ui.components.VelvetPrimaryButton
import com.example.ui.components.VelvetSecondaryButton
import com.example.ui.components.pressScale
import com.example.ui.components.rememberArtworkPalette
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
import java.util.Calendar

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
    modifier: Modifier = Modifier,
    onOpenEffects: () -> Unit = {},
    onOpenVisualizer: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val heroTrack = playbackState.currentTrack
        ?: recentlyPlayed.firstOrNull()
        ?: recentlyAdded.firstOrNull()
        ?: allTracks.firstOrNull()

    val palette = rememberArtworkPalette(
        artworkUri = heroTrack?.artworkUriString,
        fallbackPrimary = primary,
        fallbackSecondary = secondary
    )

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    // Subtle organic breathing pulse for the aurora when playing
    val auroraTransition = rememberInfiniteTransition(label = "home_aurora_pulse")
    val ambientEnergy by auroraTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "home_bass_breath"
    )

    var sectionsVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sectionsVisible = true
    }

    val continueTrack = remember(playbackState.currentTrack, recentlyPlayed, allTracks, heroTrack) {
        val heroUri = heroTrack?.uriString
        recentlyPlayed.firstOrNull { it.uriString != heroUri }
            ?: allTracks.firstOrNull { it.uriString != heroUri }
            ?: heroTrack
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgMain)
    ) {
        // Soft OLED Liquid Aurora ambient glow anchored at top, melting smoothly into BgMain
        LiquidAuroraBackground(
            primaryColor = palette.primaryGlow,
            secondaryColor = palette.secondaryGlow,
            tertiaryColor = palette.tertiaryGlow.takeIf { it != palette.secondaryGlow } ?: tertiary,
            bassEnergy = if (playbackState.isPlaying) ambientEnergy else 0.04f,
            intensity = 0.38f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.32f to BgMain.copy(alpha = 0.38f),
                        0.62f to BgMain.copy(alpha = 0.88f),
                        1.0f to BgMain
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(top = 8.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // 1. Editorial Header
            item(key = "top_bar") {
                HomeEditorialHeader(
                    greeting = greeting,
                    trackCount = allTracks.size,
                    accentColor = palette.primaryGlow,
                    secondaryColor = palette.secondaryGlow,
                    onOpenSearch = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSearch()
                    },
                    onOpenSettings = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettings()
                    }
                )
            }

            if (isScanning && allTracks.isEmpty()) {
                item(key = "scanning_skeleton") {
                    HomeScanningSkeleton()
                }
            } else if (allTracks.isEmpty() && recentlyPlayed.isEmpty()) {
                item(key = "empty_home") {
                    ObsidianEmptyHome(
                        hasPermission = hasPermission,
                        accentColor = primary,
                        secondaryColor = secondary,
                        onRequestPermission = onRequestPermission,
                        onRefresh = onRefreshLibrary,
                        onOpenFile = onOpenAudioFile
                    )
                }
            } else {
                // 2. Cinematic Hero "Now Playing / Jump Back In" Showcase Card
                if (heroTrack != null) {
                    item(key = "hero_showcase") {
                        val isActiveHero = playbackState.currentTrack?.uriString == heroTrack.uriString
                        val isHeroPlaying = isActiveHero && playbackState.isPlaying
                        val heroSourceList = remember(recentlyPlayed, allTracks, heroTrack) {
                            when {
                                recentlyPlayed.any { it.uriString == heroTrack.uriString } -> recentlyPlayed
                                allTracks.isNotEmpty() -> allTracks
                                else -> listOf(heroTrack)
                            }
                        }
                        val heroSourceIndex = remember(heroSourceList, heroTrack) {
                            heroSourceList.indexOfFirst { it.uriString == heroTrack.uriString }.coerceAtLeast(0)
                        }
                        val progressFraction = if (isActiveHero && playbackState.durationMs > 0L) {
                            (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        HeroNowPlayingShowcase(
                            track = heroTrack,
                            isActive = isActiveHero,
                            isPlaying = isHeroPlaying,
                            positionMs = if (isActiveHero) playbackState.positionMs else 0L,
                            durationMs = if (isActiveHero && playbackState.durationMs > 0L) {
                                playbackState.durationMs
                            } else {
                                heroTrack.durationMs
                            },
                            progress = progressFraction,
                            accentColor = palette.primaryGlow,
                            secondaryColor = palette.secondaryGlow,
                            tertiaryColor = palette.tertiaryGlow,
                            onCardClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isActiveHero) {
                                    onOpenFullPlayer()
                                } else {
                                    onPlayTracks(heroSourceList, heroSourceIndex)
                                }
                            },
                            onPlayPauseClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isActiveHero) {
                                    onTogglePlayPause()
                                } else {
                                    onPlayTracks(heroSourceList, heroSourceIndex)
                                }
                            },
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .testTag("home_recent_hero")
                        )
                    }
                }

                // 3. Quick Action Glass Chips Row
                item(key = "quick_actions") {
                    StaggeredHomeSection(visible = sectionsVisible, delayMillis = 40) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "qa_shuffle") {
                                QuickActionGlassChip(
                                    label = "Shuffle All",
                                    icon = Icons.Rounded.Shuffle,
                                    accentTint = primary,
                                    highlighted = true,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (allTracks.isNotEmpty()) {
                                            onPlayTracks(allTracks.shuffled(), 0)
                                        }
                                    }
                                )
                            }
                            item(key = "qa_open_file") {
                                QuickActionGlassChip(
                                    label = stringResource(R.string.action_open_file),
                                    icon = Icons.Rounded.FolderOpen,
                                    accentTint = secondary,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenAudioFile()
                                    }
                                )
                            }
                            item(key = "qa_sound_studio") {
                                QuickActionGlassChip(
                                    label = stringResource(R.string.action_effects),
                                    icon = Icons.Rounded.Tune,
                                    accentTint = tertiary,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenEffects()
                                    }
                                )
                            }
                            item(key = "qa_visualizer") {
                                QuickActionGlassChip(
                                    label = stringResource(R.string.action_visualizer),
                                    icon = Icons.Rounded.GraphicEq,
                                    accentTint = secondary,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenVisualizer()
                                    }
                                )
                            }
                            item(key = "qa_refresh") {
                                QuickActionGlassChip(
                                    label = stringResource(R.string.action_refresh),
                                    icon = Icons.Rounded.Refresh,
                                    accentTint = primary,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRefreshLibrary()
                                    }
                                )
                            }
                        }
                    }
                }

                // 4. Compact Continue Listening / Up Next Strip
                if (continueTrack != null) {
                    item(key = "continue_listening") {
                        StaggeredHomeSection(visible = sectionsVisible, delayMillis = 70) {
                            val isActiveCurrent = playbackState.currentTrack?.uriString == continueTrack.uriString
                            val sectionLabel = if (heroTrack?.uriString != continueTrack.uriString) {
                                "Continue Listening"
                            } else {
                                "Quick Resume"
                            }
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SectionHeader(title = sectionLabel)
                                ContinueListeningStrip(
                                    track = continueTrack,
                                    isActiveCurrent = isActiveCurrent,
                                    isPlaying = isActiveCurrent && playbackState.isPlaying,
                                    accentColor = primary,
                                    secondaryColor = secondary,
                                    onOpen = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isActiveCurrent) {
                                            onOpenFullPlayer()
                                        } else {
                                            val list = if (recentlyPlayed.any { it.uriString == continueTrack.uriString }) {
                                                recentlyPlayed
                                            } else {
                                                allTracks
                                            }
                                            val idx = list.indexOfFirst { it.uriString == continueTrack.uriString }
                                                .coerceAtLeast(0)
                                            onPlayTracks(if (list.isNotEmpty()) list else listOf(continueTrack), idx)
                                        }
                                    },
                                    onTogglePlay = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isActiveCurrent) {
                                            onTogglePlayPause()
                                        } else {
                                            val idx = allTracks.indexOfFirst { it.uriString == continueTrack.uriString }
                                            if (idx >= 0) onPlayTracks(allTracks, idx)
                                            else onPlayTracks(listOf(continueTrack), 0)
                                        }
                                    },
                                    modifier = Modifier.testTag("home_continue_card")
                                )
                            }
                        }
                    }
                }

                // 5. Recently Played Shelf
                if (recentlyPlayed.isNotEmpty()) {
                    item(key = "recently_played_shelf") {
                        StaggeredHomeSection(visible = sectionsVisible, delayMillis = 100) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = "Recently Played",
                                    subtitle = "${recentlyPlayed.size} ${if (recentlyPlayed.size == 1) "track" else "tracks"}",
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(
                                        recentlyPlayed.take(12),
                                        key = { idx, t -> "rp_${idx}_${t.uriString}" }
                                    ) { idx, track ->
                                        val isCurrent = playbackState.currentTrack?.uriString == track.uriString
                                        RecentlyPlayedCard(
                                            track = track,
                                            isCurrent = isCurrent,
                                            isPlaying = isCurrent && playbackState.isPlaying,
                                            accentColor = primary,
                                            secondaryColor = secondary,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlayTracks(recentlyPlayed, idx)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Recently Added Shelf
                if (recentlyAdded.isNotEmpty()) {
                    item(key = "recently_added") {
                        StaggeredHomeSection(visible = sectionsVisible, delayMillis = 130) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = "Recently Added",
                                    subtitle = "Fresh in your library",
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(
                                        recentlyAdded.take(14),
                                        key = { idx, t -> "ra_${idx}_${t.uriString}" }
                                    ) { idx, track ->
                                        RecentlyAddedCard(
                                            track = track,
                                            isNew = idx < 4,
                                            accentColor = secondary,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlayTracks(recentlyAdded, idx)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Your Albums Shelf
                if (albums.isNotEmpty()) {
                    item(key = "home_albums") {
                        StaggeredHomeSection(visible = sectionsVisible, delayMillis = 160) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = "Your Albums",
                                    subtitle = "${albums.size} ${if (albums.size == 1) "album" else "albums"}",
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(albums.take(14), key = { "ha_${it.id}_${it.name}" }) { album ->
                                        AlbumShelfCard(
                                            album = album,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenAlbum(album)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 8. Playlists Shelf
                if (playlists.isNotEmpty()) {
                    item(key = "home_playlists") {
                        StaggeredHomeSection(visible = sectionsVisible, delayMillis = 190) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = "Playlists",
                                    subtitle = "${playlists.size} curated",
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(playlists, key = { "hp_${it.id}" }) { playlist ->
                                        PlaylistShelfCard(
                                            playlist = playlist,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenPlaylist(playlist)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 9. Top Artists Shelf
                if (artists.isNotEmpty()) {
                    item(key = "home_artists") {
                        StaggeredHomeSection(visible = sectionsVisible, delayMillis = 220) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = "Top Artists",
                                    subtitle = "${artists.size} in rotation",
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(artists.take(14), key = { "har_${it.name}" }) { artist ->
                                        ArtistHaloCard(
                                            artist = artist,
                                            accentColor = primary,
                                            secondaryColor = secondary,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenArtist(artist)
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
}

@Composable
private fun StaggeredHomeSection(
    visible: Boolean,
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 360, delayMillis = delayMillis, easing = FastOutSlowInEasing)
        ) + slideInVertically(
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { (it * 0.14f).toInt() }
        )
    ) {
        content()
    }
}

@Composable
private fun HomeEditorialHeader(
    greeting: String,
    trackCount: Int,
    accentColor: Color,
    secondaryColor: Color,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("home_top_banner"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Greeting + Live library count mono pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = greeting.uppercase(),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
                color = TextSecondary
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BgCard.copy(alpha = 0.72f))
                    .border(
                        width = 0.8.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                accentColor.copy(alpha = 0.36f),
                                secondaryColor.copy(alpha = 0.22f)
                            )
                        ),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (trackCount > 0) accentColor else TextMuted)
                    )
                    Text(
                        text = if (trackCount == 1) "1 track" else "$trackCount tracks",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        letterSpacing = 0.3.sp,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Bold SpaceGrotesk wordmark + Logo + Glowing Glass Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VelvetLogoMark(size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                lineHeight = 31.sp,
                letterSpacing = (-0.8).sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_brand_title")
            )

            HeaderGlassIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.action_search),
                glowTint = accentColor,
                onClick = onOpenSearch,
                modifier = Modifier.testTag("home_search_button")
            )
            Spacer(Modifier.width(10.dp))
            HeaderGlassIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.action_settings),
                glowTint = secondaryColor,
                onClick = onOpenSettings,
                modifier = Modifier.testTag("home_settings_button")
            )
        }
    }
}

@Composable
private fun HeaderGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    glowTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = BgGlass,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    glowTint.copy(alpha = 0.26f)
                )
            )
        ),
        modifier = modifier
            .size(44.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = glowTint.copy(alpha = 0.30f),
                spotColor = glowTint.copy(alpha = 0.25f)
            )
            .pressScale(interaction, 0.92f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun HeroNowPlayingShowcase(
    track: AudioTrack,
    isActive: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    accentColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    onCardClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badge = track.qualityBadge
    val statusLabel = when {
        isPlaying -> "NOW PLAYING"
        isActive -> "PAUSED"
        else -> "JUMP BACK IN"
    }

    GlassSurface(
        onClick = onCardClick,
        shape = RoundedCornerShape(28.dp),
        backgroundColor = BgCard.copy(alpha = 0.80f),
        glowTint = accentColor,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = accentColor.copy(alpha = 0.32f),
                spotColor = secondaryColor.copy(alpha = 0.22f)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isPlaying) 0.26f else 0.17f),
                                secondaryColor.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.35f),
                            radius = size.maxDimension * 0.85f
                        ),
                        radius = size.maxDimension * 0.85f,
                        center = Offset(size.width * 0.18f, size.height * 0.35f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tertiaryColor.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.85f),
                            radius = size.maxDimension * 0.55f
                        ),
                        radius = size.maxDimension * 0.55f,
                        center = Offset(size.width * 0.88f, size.height * 0.85f)
                    )
                }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Eyebrow status row + quality badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayingEqualizerIndicator(
                            isPlaying = isPlaying,
                            color = accentColor,
                            secondaryColor = secondaryColor,
                            barCount = 4,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = statusLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            color = accentColor
                        )
                    }
                    if (!badge.isNullOrBlank()) {
                        AudioQualityBadge(text = badge, accentColor = secondaryColor)
                    }
                }

                // Artwork + Metadata + Play/Pause bloom button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(20.dp),
                                ambientColor = accentColor.copy(alpha = 0.45f),
                                spotColor = accentColor.copy(alpha = 0.35f)
                            )
                    ) {
                        ArtworkImage(
                            artworkUri = track.artworkUriString,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(20.dp),
                            targetSizePx = 300,
                            showInnerRim = true
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = track.title,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            letterSpacing = (-0.4).sp,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.album,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Glowing Play/Pause Bloom Button
                    val btnInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .shadow(
                                elevation = if (isPlaying) 18.dp else 12.dp,
                                shape = CircleShape,
                                ambientColor = accentColor.copy(alpha = 0.65f),
                                spotColor = secondaryColor.copy(alpha = 0.50f)
                            )
                            .pressScale(btnInteraction, 0.90f)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(accentColor, secondaryColor)
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                                ),
                                shape = CircleShape
                            )
                            .clickable(
                                interactionSource = btnInteraction,
                                indication = null,
                                onClick = onPlayPauseClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                (scaleIn(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(140))) togetherWith
                                    (scaleOut(tween(100)) + fadeOut(tween(100)))
                            },
                            label = "hero_play_icon"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = Color(0xFF060609),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // Hairline progress bar + mono timestamps
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        if (progress > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(listOf(accentColor, secondaryColor))
                                    )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isActive) formatDuration(positionMs) else "Tap to play",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            color = if (isActive) TextSecondary else TextMuted
                        )
                        Text(
                            text = formatDuration(durationMs),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionGlassChip(
    label: String,
    icon: ImageVector,
    accentTint: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(50),
        color = if (highlighted) accentTint.copy(alpha = 0.18f) else BgCard.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    if (highlighted) accentTint.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                    if (highlighted) accentTint.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f)
                )
            )
        ),
        modifier = Modifier
            .height(42.dp)
            .pressScale(interaction, 0.94f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) accentTint else TextPrimary.copy(alpha = 0.88f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ContinueListeningStrip(
    track: AudioTrack,
    isActiveCurrent: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        backgroundColor = BgCard.copy(alpha = 0.72f),
        glowTint = if (isActiveCurrent) accentColor else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                artworkUri = track.artworkUriString,
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(14.dp),
                targetSizePx = 180,
                showInnerRim = true
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = track.title,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = if (isActiveCurrent) accentColor else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val badge = track.qualityBadge
                    if (!badge.isNullOrBlank()) {
                        AudioQualityBadge(text = badge.substringBefore(" •"))
                    }
                    Text(
                        text = "${track.artist}  ·  ${formatDuration(track.durationMs)}",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isPlaying) {
                Spacer(Modifier.width(8.dp))
                PlayingEqualizerIndicator(
                    isPlaying = true,
                    color = accentColor,
                    secondaryColor = secondaryColor,
                    barCount = 3
                )
            }
            Spacer(Modifier.width(8.dp))
            val btnInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .pressScale(btnInteraction, 0.90f)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape)
                    .clickable(
                        interactionSource = btnInteraction,
                        indication = null,
                        onClick = onTogglePlay
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun RecentlyPlayedCard(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(156.dp)
            .pressScale(interaction, 0.955f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(156.dp)
                .then(
                    if (isCurrent) {
                        Modifier.shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = accentColor.copy(alpha = 0.40f)
                        )
                    } else Modifier
                )
        ) {
            ArtworkImage(
                artworkUri = track.artworkUriString,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(20.dp),
                targetSizePx = 320,
                showInnerRim = true
            )
            // Subtle bottom sheen for crisp play button contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            0.55f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.56f)
                        )
                    )
            )
            // Subtle floating play / eq pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCurrent) accentColor else Color.Black.copy(alpha = 0.58f)
                    )
                    .border(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = if (isCurrent) 0.40f else 0.24f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCurrent && isPlaying) {
                    PlayingEqualizerIndicator(
                        isPlaying = true,
                        color = Color(0xFF060609),
                        secondaryColor = Color(0xFF060609),
                        barCount = 3,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isCurrent) Color(0xFF060609) else Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                listOf(accentColor.copy(alpha = 0.72f), secondaryColor.copy(alpha = 0.30f))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = track.title,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = if (isCurrent) accentColor else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecentlyAddedCard(
    track: AudioTrack,
    isNew: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val badge = track.qualityBadge
    Column(
        modifier = Modifier
            .width(146.dp)
            .pressScale(interaction, 0.955f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(modifier = Modifier.size(146.dp)) {
            ArtworkImage(
                artworkUri = track.artworkUriString,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(18.dp),
                targetSizePx = 300,
                showInnerRim = true
            )
            if (isNew) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(0.75.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = "NEW",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.6.sp,
                        color = TextPrimary
                    )
                }
            }
            if (!badge.isNullOrBlank()) {
                AudioQualityBadge(
                    text = badge.substringBefore(" •"),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AlbumShelfCard(
    album: AlbumGroup,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(148.dp)
            .pressScale(interaction, 0.955f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        ArtworkImage(
            artworkUri = album.artworkUriString,
            modifier = Modifier.size(148.dp),
            shape = RoundedCornerShape(18.dp),
            targetSizePx = 300,
            showInnerRim = true
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.name,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${album.artist} · ${album.tracks.size}",
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlaylistShelfCard(
    playlist: Playlist,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(148.dp)
            .pressScale(interaction, 0.955f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        PlaylistCollageArtwork(
            tracks = playlist.tracks,
            modifier = Modifier.size(148.dp),
            shape = RoundedCornerShape(18.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = playlist.name,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${playlist.tracks.size} ${if (playlist.tracks.size == 1) "track" else "tracks"}",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.5.sp,
            color = TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun ArtistHaloCard(
    artist: ArtistGroup,
    accentColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(108.dp)
            .pressScale(interaction, 0.95f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(102.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    ambientColor = accentColor.copy(alpha = 0.25f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(accentColor.copy(alpha = 0.42f), secondaryColor.copy(alpha = 0.24f), BgElevated)
                    )
                )
                .padding(2.dp)
        ) {
            if (artist.artworkUriString != null) {
                ArtworkImage(
                    artworkUri = artist.artworkUriString,
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    targetSizePx = 220,
                    showInnerRim = true
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(BgCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = artist.name,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "${artist.tracks.size} ${if (artist.tracks.size == 1) "song" else "songs"}",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeScanningSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        SkeletonShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp),
            shape = RoundedCornerShape(28.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonShimmerBox(modifier = Modifier.width(116.dp).height(40.dp), shape = RoundedCornerShape(50))
            SkeletonShimmerBox(modifier = Modifier.width(104.dp).height(40.dp), shape = RoundedCornerShape(50))
            SkeletonShimmerBox(modifier = Modifier.width(124.dp).height(40.dp), shape = RoundedCornerShape(50))
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonShimmerBox(modifier = Modifier.width(150.dp).height(18.dp), shape = RoundedCornerShape(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(3) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonShimmerBox(modifier = Modifier.size(144.dp), shape = RoundedCornerShape(18.dp))
                        SkeletonShimmerBox(modifier = Modifier.width(110.dp).height(12.dp), shape = RoundedCornerShape(6.dp))
                    }
                }
            }
        }
        SkeletonTrackList(count = 4)
    }
}

@Composable
private fun ObsidianEmptyHome(
    hasPermission: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: () -> Unit
) {
    GlassSurface(
        shape = RoundedCornerShape(30.dp),
        backgroundColor = BgCard.copy(alpha = 0.78f),
        glowTint = accentColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.22f),
                                secondaryColor.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.22f),
                            radius = size.maxDimension * 0.60f
                        ),
                        radius = size.maxDimension * 0.60f,
                        center = Offset(size.width * 0.5f, size.height * 0.22f)
                    )
                }
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .shadow(
                        elevation = 22.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = accentColor.copy(alpha = 0.55f),
                        spotColor = secondaryColor.copy(alpha = 0.40f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                VelvetLogoMark(size = 84.dp)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.empty_no_music),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = (-0.5).sp,
                    color = TextPrimary,
                    modifier = Modifier.testTag("empty_no_music_title")
                )
                Text(
                    text = if (!hasPermission) {
                        "Allow local audio access so SonicFlow can organize your songs, albums, and studio playlists offline."
                    } else {
                        "Drop music onto your device or open a local audio file directly to start listening."
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BgElevated.copy(alpha = 0.72f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = secondaryColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Lossless · Synced Lyrics · Studio EQ",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasPermission) {
                    VelvetPrimaryButton(
                        onClick = onRequestPermission,
                        modifier = Modifier.testTag("empty_grant_permission_button")
                    ) {
                        Text(
                            stringResource(R.string.action_grant_permission),
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    VelvetPrimaryButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("empty_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.action_refresh),
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                VelvetSecondaryButton(
                    onClick = onOpenFile,
                    modifier = Modifier.testTag("empty_open_file_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.action_open_file),
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

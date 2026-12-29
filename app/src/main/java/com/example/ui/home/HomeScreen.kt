package com.example.ui.home

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.data.local.ContinueListeningState
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.EqPreset
import com.example.model.MostPlayedTrack
import com.example.model.formatDuration
import com.example.ui.ArtworkBox
import com.example.ui.CenteredNexoraBanner
import com.example.ui.CleanTrackRow
import com.example.ui.EmptyStateCard
import com.example.ui.FilterChipPill
import com.example.ui.SectionHeader
import com.example.ui.rememberDynamicAccent
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors

private val HomeEqShortcuts = listOf(
    EqPreset.ROCK,
    EqPreset.POP,
    EqPreset.HIP_HOP,
    EqPreset.ELECTRONIC,
    EqPreset.JAZZ,
    EqPreset.CLASSICAL,
    EqPreset.ACOUSTIC,
    EqPreset.CUSTOM
)

@Composable
fun HomeScreen(
    hasPermission: Boolean,
    isScanning: Boolean,
    allTracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    continueListening: ContinueListeningState?,
    effectsState: AudioEffectsState,
    recentlyPlayed: List<AudioTrack>,
    recentlyAdded: List<AudioTrack>,
    mostPlayed: List<MostPlayedTrack>,
    bottomContentPadding: Dp,
    onRequestPermission: () -> Unit,
    onResumeContinueListening: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit
) {
    val colors = SonicColors.current
    val currentTrack = playbackState.currentTrack

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "banner") {
            CenteredNexoraBanner()
        }

        if (!hasPermission) {
            item(key = "permission_prompt") {
                EmptyStateCard(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Music Access Needed",
                    subtitle = "Allow audio permission so Nexora can scan local songs on your device.",
                    actionLabel = "Allow Access",
                    onAction = onRequestPermission
                )
            }
        }

        // 1. Continue Listening
        item(key = "section_continue_listening") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Continue Listening")
                ContinueListeningSpotlight(
                    currentTrack = currentTrack,
                    playbackState = playbackState,
                    savedState = continueListening,
                    fallbackTrack = allTracks.firstOrNull(),
                    isScanning = isScanning,
                    onCardClick = {
                        when {
                            currentTrack != null -> onOpenNowPlaying()
                            continueListening != null -> onResumeContinueListening()
                            else -> allTracks.firstOrNull()?.let { onPlayTrack(it, allTracks) }
                        }
                    },
                    onPlayClick = {
                        when {
                            currentTrack != null -> onTogglePlayPause()
                            continueListening != null -> onResumeContinueListening()
                            else -> allTracks.firstOrNull()?.let { onPlayTrack(it, allTracks) }
                        }
                    }
                )
            }
        }

        // 2. Quick Sound Presets (Direct shortcuts to FX Studio Equalizer profiles)
        item(key = "section_quick_presets") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Quick Sound Presets")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 6.dp)
                ) {
                    items(HomeEqShortcuts, key = { it.name }) { preset ->
                        val selected = effectsState.eqEnabled && effectsState.eqPreset == preset
                        FilterChipPill(
                            label = preset.label,
                            selected = selected,
                            onClick = { onSelectEqPreset(preset) }
                        )
                    }
                }
            }
        }

        // 3. Recently Played
        item(key = "section_recently_played") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Recently Played")
                if (recentlyPlayed.isEmpty()) {
                    Text(
                        text = "Tracks you play appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkMuted
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(end = 6.dp)
                    ) {
                        items(
                            items = recentlyPlayed.take(12),
                            key = { "rp_${it.id}_${it.uriString}" }
                        ) { track ->
                            val isCurrent = currentTrack?.uriString == track.uriString
                            EditorialTrackTile(
                                track = track,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && playbackState.isPlaying,
                                onClick = { onPlayTrack(track, recentlyPlayed) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Recently Added
        item(key = "section_recently_added_header") {
            SectionHeader(title = "Recently Added")
        }
        if (recentlyAdded.isEmpty()) {
            item(key = "section_recently_added_empty") {
                Text(
                    text = if (isScanning) "Scanning local music..." else "No recently added songs found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            }
        } else {
            val addedSlice = recentlyAdded.take(5)
            itemsIndexed(
                items = addedSlice,
                key = { _, track -> "ra_${track.id}_${track.uriString}" },
                contentType = { _, _ -> "track_row" }
            ) { index, track ->
                val isCurrent = currentTrack?.uriString == track.uriString
                CleanTrackRow(
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    showDivider = index < addedSlice.lastIndex,
                    onClick = { onPlayTrack(track, recentlyAdded) }
                )
            }
        }

        // 5. Most Played
        item(key = "section_most_played_header") {
            SectionHeader(title = "Most Played")
        }
        if (mostPlayed.isEmpty()) {
            item(key = "section_most_played_empty") {
                Text(
                    text = "Frequently replayed tracks build up here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            }
        } else {
            val topPlayed = mostPlayed.take(6)
            val mostPlayedTracks = topPlayed.map { it.track }
            itemsIndexed(
                items = topPlayed,
                key = { _, entry -> "mp_${entry.track.id}_${entry.track.uriString}" },
                contentType = { _, _ -> "track_row" }
            ) { index, entry ->
                val isCurrent = currentTrack?.uriString == entry.track.uriString
                val badge = if (entry.playCount == 1) "1 play" else "${entry.playCount} plays"
                CleanTrackRow(
                    track = entry.track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    trailingBadge = badge,
                    showDivider = index < topPlayed.lastIndex,
                    onClick = { onPlayTrack(entry.track, mostPlayedTracks) }
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningSpotlight(
    currentTrack: AudioTrack?,
    playbackState: PlaybackUiState,
    savedState: ContinueListeningState?,
    fallbackTrack: AudioTrack?,
    isScanning: Boolean,
    onCardClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    val colors = SonicColors.current
    val title = currentTrack?.title ?: savedState?.title ?: fallbackTrack?.title
        ?: if (isScanning) "Scanning Audio Library..." else "Ready to Listen"
    val artist = currentTrack?.artist ?: savedState?.artist ?: fallbackTrack?.artist
        ?: "Select a track in Library"
    val artworkUri: Uri? = currentTrack?.artworkUri
        ?: savedState?.artworkUriString?.let(Uri::parse)
        ?: fallbackTrack?.artworkUri
    val posMs = when {
        currentTrack != null -> playbackState.positionMs
        savedState != null -> savedState.positionMs
        else -> 0L
    }
    val durMs = when {
        currentTrack != null -> playbackState.durationMs.coerceAtLeast(currentTrack.durationMs)
        savedState != null -> savedState.durationMs
        else -> fallbackTrack?.durationMs ?: 0L
    }
    val progress = if (durMs > 0L) (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f) else 0f
    val hasActionableTrack = currentTrack != null || savedState != null || fallbackTrack != null
    val isPlaying = currentTrack != null && playbackState.isPlaying
    val dynamicAccent = rememberDynamicAccent(artworkUri = artworkUri, defaultColor = colors.primary)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (hasActionableTrack) Modifier.tactilePress(onClick = onCardClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.lineStrong)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            dynamicAccent.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                            colors.surface
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkBox(
                        artworkUri = artworkUri,
                        size = 62.dp,
                        cornerRadius = 14.dp,
                        isPlaying = isPlaying,
                        contentDescription = title
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasActionableTrack) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .tactilePress(pressedScale = 0.90f, onClick = onPlayClick),
                            shape = CircleShape,
                            color = colors.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Resume",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
                if (durMs > 0L) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape),
                        color = colors.primaryBright,
                        trackColor = colors.surfaceElevated,
                        strokeCap = StrokeCap.Round
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(posMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = formatDuration(durMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialTrackTile(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val colors = SonicColors.current
    Column(
        modifier = Modifier
            .width(124.dp)
            .tactilePress(onClick = onClick)
    ) {
        ArtworkBox(
            artworkUri = track.artworkUri,
            size = 124.dp,
            cornerRadius = 14.dp,
            isPlaying = isPlaying,
            contentDescription = track.title,
            modifier = if (isCurrent) {
                Modifier.border(1.5.dp, colors.primaryBright, RoundedCornerShape(14.dp))
            } else Modifier
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isCurrent) colors.primaryBright else colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

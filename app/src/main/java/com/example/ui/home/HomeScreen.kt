package com.example.ui.home

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.data.local.ContinueListeningState
import com.example.model.AudioEffectsState
import com.example.model.AudioTrack
import com.example.model.MostPlayedTrack
import com.example.model.QuickSoundPreset
import com.example.model.formatDuration
import com.example.ui.ArtworkBox
import com.example.ui.CenteredNexoraBanner
import com.example.ui.CleanCard
import com.example.ui.CleanTrackRow
import com.example.ui.EmptyStateCard
import com.example.ui.HeroGradientCard
import com.example.ui.SectionHeader
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors

@Composable
fun HomeScreen(
    hasPermission: Boolean,
    isScanning: Boolean,
    allTracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    continueListening: ContinueListeningState?,
    effectsState: AudioEffectsState,
    activePreset: QuickSoundPreset?,
    recentlyPlayed: List<AudioTrack>,
    recentlyAdded: List<AudioTrack>,
    mostPlayed: List<MostPlayedTrack>,
    bottomContentPadding: Dp,
    onRequestPermission: () -> Unit,
    onResumeContinueListening: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onSelectQuickPreset: (QuickSoundPreset) -> Unit,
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
                    subtitle = "Allow audio access so Nexora can scan songs stored on your device automatically.",
                    actionLabel = "Allow Access",
                    onAction = onRequestPermission
                )
            }
        }

        // 1. Continue Listening
        item(key = "section_continue_listening") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Continue Listening")
                ContinueListeningCard(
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

        // 2. Quick Sound Presets
        item(key = "section_quick_presets") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Quick Sound Presets")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 6.dp)
                ) {
                    items(QuickSoundPreset.entries, key = { it.name }) { preset ->
                        QuickPresetTile(
                            preset = preset,
                            selected = activePreset == preset,
                            onClick = { onSelectQuickPreset(preset) }
                        )
                    }
                }
            }
        }

        // 3. Recently Played
        item(key = "section_recently_played") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Recently Played")
                if (recentlyPlayed.isEmpty()) {
                    CleanCard(contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = "Tracks you play will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 6.dp)
                    ) {
                        items(recentlyPlayed.take(12), key = { "rp_${it.id}_${it.uriString}" }) { track ->
                            val isCurrent = currentTrack?.uriString == track.uriString
                            CompactTrackCard(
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
                CleanCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = if (isScanning) "Scanning local music..." else "No recently added tracks found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                }
            }
        } else {
            itemsIndexed(
                items = recentlyAdded.take(6),
                key = { _, track -> "ra_${track.id}" }
            ) { _, track ->
                val isCurrent = currentTrack?.uriString == track.uriString
                CleanTrackRow(
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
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
                CleanCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Your most replayed tracks will build up automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                }
            }
        } else {
            val mostPlayedList = mostPlayed.take(8).map { it.track }
            itemsIndexed(
                items = mostPlayed.take(8),
                key = { _, entry -> "mp_${entry.track.id}_${entry.track.uriString}" }
            ) { _, entry ->
                val isCurrent = currentTrack?.uriString == entry.track.uriString
                val badge = if (entry.playCount == 1) "1 play" else "${entry.playCount} plays"
                CleanTrackRow(
                    track = entry.track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    trailingBadge = badge,
                    onClick = { onPlayTrack(entry.track, mostPlayedList) }
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningCard(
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
        ?: "Select a track from Library to start playing"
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

    HeroGradientCard(
        modifier = if (hasActionableTrack) Modifier.tactilePress(onClick = onCardClick) else Modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkBox(
                artworkUri = artworkUri,
                size = 64.dp,
                cornerRadius = 16.dp,
                isPlaying = isPlaying,
                contentDescription = title
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.74f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasActionableTrack) {
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    modifier = Modifier
                        .size(46.dp)
                        .tactilePress(pressedScale = 0.92f, onClick = onPlayClick),
                    shape = CircleShape,
                    color = colors.primaryBright
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Resume",
                            tint = Color(0xFF04140E),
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
                    .height(4.dp)
                    .clip(CircleShape),
                color = colors.primaryBright,
                trackColor = Color.White.copy(alpha = 0.16f),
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
                    color = Color.White.copy(alpha = 0.70f)
                )
                Text(
                    text = formatDuration(durMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.70f)
                )
            }
        }
    }
}

@Composable
private fun QuickPresetTile(
    preset: QuickSoundPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = SonicColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) colors.primarySoft else colors.surface,
        animationSpec = tween(220),
        label = "presetBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.line,
        animationSpec = tween(220),
        label = "presetBorder"
    )
    Surface(
        modifier = Modifier.tactilePress(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.GraphicEq else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (selected) colors.primaryBright else colors.inkSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = preset.label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (selected) colors.primaryBright else colors.ink,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactTrackCard(
    track: AudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val colors = SonicColors.current
    Surface(
        modifier = Modifier
            .width(136.dp)
            .tactilePress(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (isCurrent) colors.primarySoft else colors.surface,
        border = BorderStroke(1.dp, if (isCurrent) colors.primary.copy(alpha = 0.5f) else colors.line),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            ArtworkBox(
                artworkUri = track.artworkUri,
                size = 116.dp,
                cornerRadius = 14.dp,
                isPlaying = isPlaying,
                contentDescription = track.title
            )
            Spacer(modifier = Modifier.height(10.dp))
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
}

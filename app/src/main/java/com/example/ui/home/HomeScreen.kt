package com.example.ui.home

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.ForestHeroCard
import com.example.ui.MiniEqualizerBars
import com.example.ui.PrimaryPillButton
import com.example.ui.SectionHeader
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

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
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    hideBannerWordmark: Boolean = false,
    onBannerWordmarkCenter: (Offset) -> Unit = {}
) {
    val colors = SonicColors.current
    val currentTrack = playbackState.currentTrack

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "banner") {
            StaggeredEntrance(delayMillis = 0L) {
                CenteredNexoraBanner(
                    hideWordmark = hideBannerWordmark,
                    onWordmarkCenterChanged = onBannerWordmarkCenter
                )
            }
        }

        if (!hasPermission) {
            item(key = "permission_prompt") {
                StaggeredEntrance(delayMillis = 60L) {
                    EmptyStateCard(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "Music Access",
                        actionLabel = "Allow Access",
                        onAction = onRequestPermission
                    )
                }
            }
        }

        // 1. Continue Listening
        item(key = "section_continue_listening") {
            StaggeredEntrance(delayMillis = 70L) {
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
        }

        // 2. Quick Sound Presets (Direct shortcuts to FX Studio Equalizer profiles)
        item(key = "section_quick_presets") {
            StaggeredEntrance(delayMillis = 130L) {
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
        }

        // 3. Recently Played
        item(key = "section_recently_played") {
            StaggeredEntrance(delayMillis = 190L) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Recently Played")
                    if (recentlyPlayed.isEmpty()) {
                        Text(
                            text = "None",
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
        }

        // 4. Recently Added
        item(key = "section_recently_added_header") {
            SectionHeader(title = "Recently Added")
        }
        if (recentlyAdded.isEmpty()) {
            item(key = "section_recently_added_empty") {
                Text(
                    text = if (isScanning) "Scanning..." else "None",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            }
        } else {
            val addedSlice = recentlyAdded.take(5)
            item(key = "section_recently_added_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.lineStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        addedSlice.forEachIndexed { index, track ->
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
                }
            }
        }

        // 5. Most Played
        item(key = "section_most_played_header") {
            SectionHeader(title = "Most Played")
        }
        if (mostPlayed.isEmpty()) {
            item(key = "section_most_played_empty") {
                Text(
                    text = "None",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            }
        } else {
            val topPlayed = mostPlayed.take(6)
            val mostPlayedTracks = topPlayed.map { it.track }
            item(key = "section_most_played_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.lineStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        topPlayed.forEachIndexed { index, entry ->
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
        ?: if (isScanning) "Scanning..." else "No Track Loaded"
    val artist = currentTrack?.artist ?: savedState?.artist ?: fallbackTrack?.artist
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
    val statusLabel = when {
        isPlaying -> "NOW PLAYING"
        currentTrack != null -> "PAUSED"
        savedState != null -> "LAST SESSION"
        else -> "READY"
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "heroProgress"
    )
    val badgeBg by animateColorAsState(
        targetValue = if (isPlaying) colors.accent else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(260),
        label = "heroBadgeBg"
    )
    val badgeFg by animateColorAsState(
        targetValue = if (isPlaying) colors.onAccent else colors.heroInk,
        animationSpec = tween(260),
        label = "heroBadgeFg"
    )

    ForestHeroCard(
        modifier = if (hasActionableTrack) Modifier.tactilePress(onClick = onCardClick) else Modifier,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle ambient floating bars on the right when playing (zero overhead when paused)
            if (isPlaying) {
                HeroAmbientBars(
                    color = colors.accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 34.dp, end = 4.dp)
                        .size(width = 76.dp, height = 46.dp)
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                if (hasActionableTrack) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ON DECK",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.heroInkSecondary
                        )
                        Surface(
                            shape = CircleShape,
                            color = badgeBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isPlaying) {
                                    MiniEqualizerBars(
                                        color = badgeFg,
                                        modifier = Modifier.size(12.dp, 10.dp)
                                    )
                                }
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    Spacer(modifier = Modifier.height(22.dp))
                }

                val artworkScale by animateFloatAsState(
                    targetValue = if (isPlaying) 1.03f else 1.0f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    label = "heroArtScale"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkBox(
                        artworkUri = artworkUri,
                        size = 64.dp,
                        cornerRadius = 16.dp,
                        isPlaying = isPlaying,
                        contentDescription = title,
                        modifier = Modifier.graphicsLayer {
                            scaleX = artworkScale
                            scaleY = artworkScale
                        }
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (isPlaying) 76.dp else 0.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.heroInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!artist.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.heroInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (!hasActionableTrack) {
                    Spacer(modifier = Modifier.height(22.dp))
                }

                if (durMs > 0L) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = colors.accent,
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
                            color = colors.heroInkSecondary
                        )
                        Text(
                            text = formatDuration(durMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.heroInkSecondary
                        )
                    }
                }

                if (hasActionableTrack) {
                    Spacer(modifier = Modifier.height(14.dp))
                    PrimaryPillButton(
                        text = if (isPlaying) "Pause" else "Play",
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        isAccent = true,
                        onClick = onPlayClick,
                        modifier = Modifier.fillMaxWidth()
                    )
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
    val borderColor by animateColorAsState(
        targetValue = if (isCurrent) colors.primaryBright else Color.Transparent,
        animationSpec = tween(240),
        label = "tileBorder"
    )
    val tileScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.03f else 1.0f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "tileScale"
    )
    Column(
        modifier = Modifier
            .width(124.dp)
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
            .tactilePress(onClick = onClick)
    ) {
        ArtworkBox(
            artworkUri = track.artworkUri,
            size = 124.dp,
            cornerRadius = 14.dp,
            isPlaying = isPlaying,
            contentDescription = track.title,
            modifier = Modifier.border(
                width = 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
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

@Composable
private fun HeroAmbientBars(
    color: Color,
    modifier: Modifier = Modifier
) {
    val ambientTransition = rememberInfiniteTransition(label = "heroAmbient")
    val wavePhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val glowPulse by ambientTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    Canvas(modifier = modifier) {
        val count = 10
        val slot = size.width / count
        val barW = (slot * 0.52f).coerceAtLeast(2.dp.toPx())
        for (i in 0 until count) {
            val raw = ((sin(wavePhase + i * 0.72f) + 1f) * 0.5f)
            val amp = 0.24f + raw * 0.76f
            val barH = size.height * amp
            val x = i * slot + (slot - barW) / 2f
            drawRoundRect(
                color = color.copy(alpha = 0.14f + raw * 0.16f * glowPulse),
                topLeft = Offset(x, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
private fun StaggeredEntrance(
    delayMillis: Long,
    content: @Composable () -> Unit
) {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(14f) }

    LaunchedEffect(Unit) {
        delay(delayMillis)
        launch {
            alpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            offsetY.animateTo(0f, tween(400, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value.dp.toPx()
        }
    ) {
        content()
    }
}

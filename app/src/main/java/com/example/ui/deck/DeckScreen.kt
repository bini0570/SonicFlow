package com.example.ui.deck

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.MAX_PLAYBACK_SPEED
import com.example.model.MIN_PLAYBACK_SPEED
import com.example.model.RepeatModeOption
import com.example.model.VisualizerFrame
import com.example.model.formatDuration
import com.example.model.speedToSemitones
import com.example.ui.ArtworkBox
import com.example.ui.VelvetSlider
import com.example.ui.rememberDynamicAccent
import com.example.ui.tactilePress
import com.example.ui.theme.SonicColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DeckScreen(
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    visualizerFrame: VisualizerFrame,
    onSetVisualizerActive: (Boolean) -> Unit,
    onCollapse: () -> Unit,
    onOpenFxStudio: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSlowedSpeedChange: (Float) -> Unit
) {
    val colors = SonicColors.current
    val track = playbackState.currentTrack
    val adaptiveAccent = rememberDynamicAccent(
        artworkUri = track?.artworkUri,
        defaultColor = colors.primary
    )

    DisposableEffect(Unit) {
        onSetVisualizerActive(true)
        onDispose {
            onSetVisualizerActive(false)
        }
    }

    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "deckDragY"
    )

    val artworkScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.93f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "artworkScale"
    )

    val durationMs = playbackState.durationMs.coerceAtLeast(track?.durationMs ?: 0L).coerceAtLeast(1L)
    var isDraggingSeek by remember { mutableStateOf(false) }
    var seekPreviewMs by remember { mutableFloatStateOf(0f) }
    val displayPosMs = if (isDraggingSeek) seekPreviewMs.toLong() else playbackState.positionMs.coerceIn(0L, durationMs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedDragY.roundToInt()) }
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        adaptiveAccent.copy(alpha = if (colors.isDark) 0.24f else 0.14f),
                        colors.bg,
                        colors.bg
                    )
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetPx > 220f) {
                            onCollapse()
                        }
                        dragOffsetPx = 0f
                    },
                    onDragCancel = { dragOffsetPx = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        val next = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                        dragOffsetPx = next
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Collapse + Now Playing + FX Studio Shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = colors.ink,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "Now Playing",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.inkSecondary
                )
                Surface(
                    modifier = Modifier.tactilePress(onClick = onOpenFxStudio),
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.lineStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = colors.primaryBright,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "FX Studio",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.45f))

            // 1. Album Artwork with crossfade/scale transition on track changes
            AnimatedContent(
                targetState = track?.uriString.orEmpty(),
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.93f, animationSpec = tween(280))) togetherWith
                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
                },
                label = "artworkTransition"
            ) { _ ->
                ArtworkBox(
                    artworkUri = track?.artworkUri,
                    size = 280.dp,
                    cornerRadius = 24.dp,
                    isPlaying = false,
                    contentDescription = track?.title,
                    modifier = Modifier.graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                    }
                )
            }

            Spacer(modifier = Modifier.weight(0.40f))

            // 2. Song Title & Artist
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = track?.title ?: "Nothing Playing",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = track?.artist ?: "Select a song from Library",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Audio-reactive Waveform (zero fake idle motion)
            NowPlayingWaveformBars(
                waveform = visualizerFrame.waveform,
                spectrum = visualizerFrame.spectrum,
                accent = colors.primaryBright,
                muted = colors.surfaceElevated,
                isPlaying = playbackState.isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Seekable Custom Progress Bar
            VelvetSlider(
                value = displayPosMs.toFloat(),
                onValueChange = { value ->
                    isDraggingSeek = true
                    seekPreviewMs = value
                },
                onValueChangeFinished = {
                    onSeekTo(seekPreviewMs.toLong())
                    isDraggingSeek = false
                },
                valueRange = 0f..durationMs.toFloat(),
                enabled = track != null
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(displayPosMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary
                )
                Text(
                    text = formatDuration(durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5 & 6. Shuffle, Previous, Play/Pause, Next, Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) colors.primaryBright else colors.inkMuted,
                        modifier = Modifier.size(23.dp)
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.ink,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(68.dp)
                        .tactilePress(pressedScale = 0.90f, onClick = onTogglePlayPause),
                    shape = CircleShape,
                    color = colors.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = colors.onPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = colors.ink,
                        modifier = Modifier.size(34.dp)
                    )
                }

                IconButton(onClick = onCycleRepeat) {
                    val repeatIcon = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = "Repeat",
                        tint = if (playbackState.repeatMode != RepeatModeOption.OFF) {
                            colors.primaryBright
                        } else {
                            colors.inkMuted
                        },
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7. Playback Speed (0.2x - 2.0x synced directly with Slowed DSP engine)
            val spd = effectsState.effectiveSpeed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
            val semitones = speedToSemitones(spd)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.line)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Playback Speed",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkSecondary
                        )
                        val detail = if (abs(semitones) < 0.05f) {
                            String.format(Locale.US, "%.2fx", spd)
                        } else {
                            String.format(Locale.US, "%.2fx • %+.1f st", spd, semitones)
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryBright
                        )
                    }
                    VelvetSlider(
                        value = spd,
                        onValueChange = onSlowedSpeedChange,
                        valueRange = MIN_PLAYBACK_SPEED..MAX_PLAYBACK_SPEED,
                        detentValue = 1.00f
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.20f))
        }
    }
}

@Composable
private fun NowPlayingWaveformBars(
    waveform: FloatArray,
    spectrum: FloatArray,
    accent: Color,
    muted: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 44
        val slot = size.width / barCount
        val barWidth = (slot * 0.52f).coerceAtLeast(2f)
        val xOffset = (slot - barWidth) / 2f
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val waveIdx = if (waveform.isNotEmpty()) (i * waveform.size / barCount).coerceIn(0, waveform.lastIndex) else 0
            val specIdx = if (spectrum.isNotEmpty()) (i * spectrum.size / barCount).coerceIn(0, spectrum.lastIndex) else 0
            val waveAmp = if (waveform.isNotEmpty()) abs(waveform[waveIdx]) else 0f
            val specAmp = if (spectrum.isNotEmpty()) spectrum[specIdx] else 0f
            val combined = if (isPlaying) {
                (waveAmp * 0.55f + specAmp * 0.75f).coerceIn(0.08f, 1f)
            } else {
                0.08f
            }
            val barHeight = (size.height * combined).coerceAtLeast(3.dp.toPx())
            val x = i * slot + xOffset
            drawRoundRect(
                color = if (isPlaying) accent else muted,
                topLeft = Offset(x, midY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

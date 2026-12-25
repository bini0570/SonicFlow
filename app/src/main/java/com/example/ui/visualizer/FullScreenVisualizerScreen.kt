package com.example.ui.visualizer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.UserSettings
import com.example.model.VisualizerBackground
import com.example.model.VisualizerFrame
import com.example.model.VisualizerStyle
import com.example.ui.components.ArtworkImage
import com.example.ui.components.pressScale
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgMain
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenVisualizerScreen(
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    settings: UserSettings,
    visualizerFrame: VisualizerFrame,
    onRegisterVisualizer: () -> Unit,
    onUnregisterVisualizer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onChangeStyle: (VisualizerStyle) -> Unit,
    onCycleBackground: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val view = LocalView.current
    val context = LocalContext.current

    DisposableEffect(settings.keepScreenOnVisualizer) {
        onRegisterVisualizer()
        val window = context.findActivity()?.window
        val controller = window?.let { runCatching { WindowCompat.getInsetsController(it, view) }.getOrNull() }
        controller?.let {
            it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(WindowInsetsCompat.Type.systemBars())
        }
        if (settings.keepScreenOnVisualizer) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        onDispose {
            onUnregisterVisualizer()
            controller?.show(WindowInsetsCompat.Type.systemBars())
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var hudVisible by remember { mutableStateOf(true) }
    var clockText by remember { mutableStateOf("") }

    LaunchedEffect(settings.showVisualizerClock) {
        if (settings.showVisualizerClock) {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            while (true) {
                clockText = fmt.format(Date())
                delay(15_000L)
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val infinite = rememberInfiniteTransition(label = "vis_bg")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
        label = "vis_bg_phase"
    )

    val bgBrush = when (settings.visualizerBackground) {
        VisualizerBackground.OBSIDIAN_GLOW -> Brush.verticalGradient(
            listOf(
                Color(0xFF05060A),
                primary.copy(alpha = 0.14f + visualizerFrame.bassEnergy * 0.16f),
                Color(0xFF06070B)
            )
        )
        VisualizerBackground.AURORA_NEBULA -> Brush.linearGradient(
            listOf(
                Color(0xFF050A14),
                secondary.copy(alpha = 0.15f + phase * 0.08f),
                primary.copy(alpha = 0.17f + visualizerFrame.midEnergy * 0.15f),
                Color(0xFF06050E)
            )
        )
        VisualizerBackground.CRIMSON_PULSE -> Brush.verticalGradient(
            listOf(
                Color(0xFF0B0408),
                Color(0xFFFF3355).copy(alpha = 0.15f + visualizerFrame.bassEnergy * 0.22f),
                Color(0xFF060509)
            )
        )
        VisualizerBackground.PURE_OLED -> Brush.verticalGradient(
            listOf(Color.Black, Color.Black)
        )
    }

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) (1f + visualizerFrame.bassEnergy * 0.07f) else 1f,
        animationSpec = spring(stiffness = 400f),
        label = "vis_art_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { hudVisible = !hudVisible }
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("fullscreen_visualizer_root")
    ) {
        // Full-Screen Real-Time Visualizer Canvas
        AudioVisualizerCanvas(
            frame = visualizerFrame,
            style = settings.visualizerStyle,
            primaryColor = primary,
            secondaryColor = secondary,
            tertiaryColor = tertiary,
            isMini = false,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 48.dp)
        )

        // Centered Track Info + Optional Album Artwork
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (settings.showArtwork && settings.visualizerStyle != VisualizerStyle.CIRCULAR_SPECTRUM) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .scale(artScale)
                        .shadow(24.dp, CircleShape, ambientColor = primary.copy(alpha = 0.6f))
                        .clip(CircleShape)
                        .border(1.5.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                ) {
                    ArtworkImage(
                        artworkUri = playbackState.currentTrack?.artworkUriString,
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape
                    )
                }
                Spacer(Modifier.height(18.dp))
            }

            if (settings.showSongInfo) {
                val track = playbackState.currentTrack
                if (track != null) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                val tags = effectsState.activeSummaryTags()
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgCard.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Text(
                            text = tags.joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium,
                            color = secondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Top Bar: Clock + Minimal HUD Exit/Settings Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (settings.showVisualizerClock && clockText.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BgCard.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            AnimatedVisibility(
                visible = hudVisible,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(180))
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onCycleBackground,
                        shape = RoundedCornerShape(50),
                        color = BgCard.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Cycle background",
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = settings.visualizerBackground.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(BgCard.copy(alpha = 0.72f))
                                .border(1.dp, SubtleBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = TextPrimary
                            )
                        }
                    }

                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("exit_fullscreen_visualizer_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(BgElevated.copy(alpha = 0.82f))
                                .border(1.dp, SubtleBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_exit_visualizer),
                                tint = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Bottom HUD: Style Selector + Minimal Transport Controls
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = BgCard.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VisualizerStyle.entries.forEach { style ->
                            val selected = settings.visualizerStyle == style
                            Surface(
                                onClick = { onChangeStyle(style) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) primary.copy(alpha = 0.2f) else BgElevated.copy(alpha = 0.75f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) primary.copy(alpha = 0.65f) else SubtleBorder
                                )
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) primary else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous),
                                tint = TextPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        val playInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onTogglePlayPause,
                            interactionSource = playInteraction,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(54.dp)
                                .pressScale(playInteraction, 0.93f)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(primary, secondary)))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = BgMain,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next),
                                tint = TextPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

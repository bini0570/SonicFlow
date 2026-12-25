package com.example.ui.visualizer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.GlassSurface
import com.example.ui.components.LiquidAuroraBackground
import com.example.ui.components.pressScale
import com.example.ui.theme.BgElevated
import com.example.ui.theme.BgGlass
import com.example.ui.theme.BgMain
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.CrimsonSecondary
import com.example.ui.theme.CrimsonTertiary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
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
    val haptics = LocalHapticFeedback.current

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
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf("") }

    // Auto-hide HUD smoothly after inactivity
    LaunchedEffect(hudVisible, hudInteractionTick) {
        if (hudVisible) {
            delay(5_500L)
            hudVisible = false
        }
    }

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

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) (1f + visualizerFrame.bassEnergy.coerceIn(0f, 1.1f) * 0.08f) else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 380f
        ),
        label = "vis_art_scale"
    )
    val clockAlpha by animateFloatAsState(
        targetValue = if (hudVisible) 0.96f else 0.56f,
        animationSpec = tween(420),
        label = "vis_clock_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                hudVisible = !hudVisible
                if (hudVisible) hudInteractionTick++
            }
            .testTag("fullscreen_visualizer_root")
    ) {
        // Edge-to-edge reactive aurora / pure OLED backdrop
        when (settings.visualizerBackground) {
            VisualizerBackground.PURE_OLED -> {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            }

            VisualizerBackground.OBSIDIAN_GLOW -> {
                LiquidAuroraBackground(
                    primaryColor = primary,
                    secondaryColor = secondary,
                    tertiaryColor = primary,
                    bassEnergy = visualizerFrame.bassEnergy,
                    intensity = 0.58f
                )
            }

            VisualizerBackground.AURORA_NEBULA -> {
                LiquidAuroraBackground(
                    primaryColor = primary,
                    secondaryColor = secondary,
                    tertiaryColor = tertiary,
                    bassEnergy = visualizerFrame.bassEnergy,
                    intensity = 1.05f
                )
            }

            VisualizerBackground.CRIMSON_PULSE -> {
                LiquidAuroraBackground(
                    primaryColor = CrimsonPrimary,
                    secondaryColor = CrimsonSecondary,
                    tertiaryColor = CrimsonTertiary,
                    bassEnergy = visualizerFrame.bassEnergy,
                    intensity = 1.10f
                )
            }
        }

        // Full-Screen Real-Time 60fps Visualizer Canvas
        AudioVisualizerCanvas(
            frame = visualizerFrame,
            style = settings.visualizerStyle,
            primaryColor = if (settings.visualizerBackground == VisualizerBackground.CRIMSON_PULSE) CrimsonPrimary else primary,
            secondaryColor = if (settings.visualizerBackground == VisualizerBackground.CRIMSON_PULSE) CrimsonSecondary else secondary,
            tertiaryColor = if (settings.visualizerBackground == VisualizerBackground.CRIMSON_PULSE) CrimsonTertiary else tertiary,
            isMini = false,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 56.dp)
        )

        // Centered Track Info + Vinyl Glow Artwork Badge
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (settings.showArtwork && settings.visualizerStyle != VisualizerStyle.CIRCULAR_SPECTRUM) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.graphicsLayer {
                        scaleX = artScale
                        scaleY = artScale
                    }
                ) {
                    // Ambient pulsing halo ring
                    Box(
                        modifier = Modifier
                            .size(182.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.28f + visualizerFrame.bassEnergy * 0.25f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .shadow(
                                elevation = 26.dp,
                                shape = CircleShape,
                                ambientColor = primary.copy(alpha = 0.55f),
                                spotColor = secondary.copy(alpha = 0.45f)
                            )
                            .clip(CircleShape)
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        primary.copy(alpha = 0.42f),
                                        secondary.copy(alpha = 0.24f)
                                    )
                                ),
                                shape = CircleShape
                            )
                    ) {
                        ArtworkImage(
                            artworkUri = playbackState.currentTrack?.artworkUriString,
                            modifier = Modifier.fillMaxSize(),
                            shape = CircleShape,
                            showInnerRim = true
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            if (settings.showSongInfo) {
                val track = playbackState.currentTrack
                if (track != null) {
                    Text(
                        text = track.title,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        letterSpacing = (-0.5).sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = track.artist,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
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
                        color = BgGlass,
                        border = BorderStroke(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
                            )
                        )
                    ) {
                        Text(
                            text = tags.joinToString(" • "),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            color = secondary,
                            letterSpacing = 0.3.sp,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Top Bar: Floating Clock + Auto-hiding Glass Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (settings.showVisualizerClock && clockText.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BgGlass.copy(alpha = clockAlpha * 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f * clockAlpha)),
                    modifier = Modifier.graphicsLayer { alpha = clockAlpha }
                ) {
                    Text(
                        text = clockText,
                        style = TextStyle(
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            letterSpacing = 0.8.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            AnimatedVisibility(
                visible = hudVisible,
                enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { -it / 3 },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 3 }
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bgInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hudInteractionTick++
                            onCycleBackground()
                        },
                        interactionSource = bgInteraction,
                        shape = RoundedCornerShape(50),
                        color = BgGlass,
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.05f))
                            )
                        ),
                        modifier = Modifier.pressScale(bgInteraction, 0.94f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Cycle background",
                                tint = secondary,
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
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hudInteractionTick++
                            onOpenSettings()
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(BgGlass)
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExit()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("exit_fullscreen_visualizer_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(BgElevated.copy(alpha = 0.88f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_exit_visualizer),
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Floating Glass HUD: Style Selector Pills + Transport Controls
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 3 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 3 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            GlassSurface(
                shape = RoundedCornerShape(26.dp),
                backgroundColor = BgGlass,
                borderTopAlpha = 0.18f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VisualizerStyle.entries.forEach { style ->
                            val selected = settings.visualizerStyle == style
                            val pillInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    hudInteractionTick++
                                    onChangeStyle(style)
                                },
                                interactionSource = pillInteraction,
                                shape = RoundedCornerShape(50),
                                color = if (selected) primary.copy(alpha = 0.24f) else BgElevated.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) primary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.09f)
                                ),
                                modifier = Modifier
                                    .pressScale(pillInteraction, 0.94f)
                                    .then(
                                        if (selected) {
                                            Modifier.shadow(
                                                elevation = 10.dp,
                                                shape = RoundedCornerShape(50),
                                                ambientColor = primary.copy(alpha = 0.48f),
                                                spotColor = secondary.copy(alpha = 0.32f)
                                            )
                                        } else Modifier
                                    )
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(26.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                hudInteractionTick++
                                onPrevious()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous),
                                tint = TextPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        val playInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                hudInteractionTick++
                                onTogglePlayPause()
                            },
                            interactionSource = playInteraction,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(58.dp)
                                .pressScale(playInteraction, 0.92f)
                                .shadow(
                                    elevation = 16.dp,
                                    shape = CircleShape,
                                    ambientColor = primary.copy(alpha = 0.58f),
                                    spotColor = secondary.copy(alpha = 0.46f)
                                )
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(primary, secondary)))
                                .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = BgMain,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                hudInteractionTick++
                                onNext()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next),
                                tint = TextPrimary,
                                modifier = Modifier.size(32.dp)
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

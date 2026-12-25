package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppAccentTheme

fun accentTripleFor(accent: AppAccentTheme): Triple<Color, Color, Color> = when (accent) {
    AppAccentTheme.VELVET_VIOLET -> Triple(VelvetPrimary, VelvetSecondary, VelvetTertiary)
    AppAccentTheme.CYBER_CYAN -> Triple(CyberPrimary, CyberSecondary, CyberTertiary)
    AppAccentTheme.CRIMSON_BASS -> Triple(CrimsonPrimary, CrimsonSecondary, CrimsonTertiary)
    AppAccentTheme.EMERALD_PULSE -> Triple(EmeraldPrimary, EmeraldSecondary, EmeraldTertiary)
    AppAccentTheme.AMBER_GOLD -> Triple(AmberPrimary, AmberSecondary, AmberTertiary)
}

private fun buildColorScheme(
    accent: AppAccentTheme,
    dynamicPrimary: Color? = null,
    dynamicSecondary: Color? = null
): ColorScheme {
    val (basePrimary, baseSecondary, baseTertiary) = accentTripleFor(accent)
    val primary = dynamicPrimary ?: basePrimary
    val secondary = dynamicSecondary ?: baseSecondary

    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF060609),
        primaryContainer = primary.copy(alpha = 0.20f),
        onPrimaryContainer = primary.copy(alpha = 0.98f),
        secondary = secondary,
        onSecondary = Color(0xFF060609),
        secondaryContainer = secondary.copy(alpha = 0.18f),
        onSecondaryContainer = secondary,
        tertiary = baseTertiary,
        onTertiary = Color(0xFF060609),
        background = BgMain,
        onBackground = TextPrimary,
        surface = BgSecondary,
        onSurface = TextPrimary,
        surfaceVariant = BgCard,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = BgMain,
        surfaceContainerLow = BgSecondary,
        surfaceContainer = BgCard,
        surfaceContainerHigh = BgElevated,
        surfaceContainerHighest = Color(0xFF25293E),
        outline = TextMuted,
        outlineVariant = SubtleBorder,
        error = ErrorRed,
        onError = Color.White
    )
}

val VelvetShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VelvetWaveTheme(
    accentTheme: AppAccentTheme = AppAccentTheme.VELVET_VIOLET,
    dynamicPrimary: Color? = null,
    dynamicSecondary: Color? = null,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = buildColorScheme(accentTheme, dynamicPrimary, dynamicSecondary),
        typography = VelvetTypography,
        shapes = VelvetShapes,
        content = content
    )
}

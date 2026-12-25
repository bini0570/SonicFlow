package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppAccentTheme

private fun buildColorScheme(
    accent: AppAccentTheme,
    dynamicPrimary: Color? = null,
    dynamicSecondary: Color? = null
): ColorScheme {
    val (basePrimary, baseSecondary, baseTertiary) = when (accent) {
        AppAccentTheme.VELVET_VIOLET -> Triple(VelvetPrimary, VelvetSecondary, VelvetTertiary)
        AppAccentTheme.CYBER_CYAN -> Triple(CyberPrimary, CyberSecondary, CyberTertiary)
        AppAccentTheme.CRIMSON_BASS -> Triple(CrimsonPrimary, CrimsonSecondary, CrimsonTertiary)
        AppAccentTheme.EMERALD_PULSE -> Triple(EmeraldPrimary, EmeraldSecondary, EmeraldTertiary)
    }
    val primary = dynamicPrimary ?: basePrimary
    val secondary = dynamicSecondary ?: baseSecondary

    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primary.copy(alpha = 0.12f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondary.copy(alpha = 0.12f),
        onSecondaryContainer = secondary,
        tertiary = baseTertiary,
        onTertiary = Color.White,
        background = BgMain,
        onBackground = TextPrimary,
        surface = BgSecondary,
        onSurface = TextPrimary,
        surfaceVariant = BgCard,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = BgCard,
        surfaceContainerLow = BgSecondary,
        surfaceContainer = BgCard,
        surfaceContainerHigh = BgElevated,
        surfaceContainerHighest = Color(0xFFD4D4DC),
        outline = TextMuted,
        outlineVariant = SubtleBorder,
        error = ErrorRed,
        onError = Color.White
    )
}

val VelvetShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppAccentTheme

// =========================================================================
// SONICFLOW — Industrial Tape & Vinyl Deck Design Tokens
// Matte Carbon · Bone Chalk · Signal Vermilion · Razor 1dp Hairlines
// Zero blur bloat · Zero generic purple/glass gradients · Title-only UI
// =========================================================================

val CarbonBg = Color(0xFF0A0A0B)
val CarbonSurface = Color(0xFF121215)
val CarbonRaised = Color(0xFF1B1B20)
val CarbonLine = Color(0xFF26262C)
val CarbonLineStrong = Color(0xFF3E3E47)

val BoneInk = Color(0xFFF4F2ED)
val PewterInk = Color(0xFF9C9A93)
val SlateInk = Color(0xFF5D5B55)
val SignalRed = Color(0xFFFF3B2F)

// 5 iconic hardware accent skins mapped onto existing AppAccentTheme enum
val AccentVermilion = Color(0xFFFF4D1C) // Teenage Engineering Signal Orange
val AccentLime = Color(0xFFC6FF00)      // Acid Synth Lime
val AccentCobalt = Color(0xFF3A7BFF)    // Braun Studio Cobalt
val AccentEmerald = Color(0xFF00D68F)   // Oscilloscope Mint
val AccentAmber = Color(0xFFFFB000)     // Vintage VU Amber

fun accentColorFor(theme: AppAccentTheme): Color = when (theme) {
    AppAccentTheme.VELVET_VIOLET -> AccentVermilion
    AppAccentTheme.CYBER_CYAN -> AccentCobalt
    AppAccentTheme.CRIMSON_BASS -> AccentLime
    AppAccentTheme.EMERALD_PULSE -> AccentEmerald
    AppAccentTheme.AMBER_GOLD -> AccentAmber
}

fun accentLabelFor(theme: AppAccentTheme): String = when (theme) {
    AppAccentTheme.VELVET_VIOLET -> "ORANGE"
    AppAccentTheme.CYBER_CYAN -> "COBALT"
    AppAccentTheme.CRIMSON_BASS -> "LIME"
    AppAccentTheme.EMERALD_PULSE -> "MINT"
    AppAccentTheme.AMBER_GOLD -> "AMBER"
}

val DisplayFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val MonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val BodyFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val SonicTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 32.sp,
        letterSpacing = (-1.0).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.7).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = MonoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    ),
    labelMedium = TextStyle(
        fontFamily = MonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.8.sp
    )
)

// Sharp industrial geometry
val SonicShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun SonicFlowTheme(
    accentTheme: AppAccentTheme = AppAccentTheme.VELVET_VIOLET,
    dynamicAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val accent = dynamicAccent ?: accentColorFor(accentTheme)
    val onAccent = if (accent.luminance() > 0.45f) CarbonBg else BoneInk

    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        secondary = BoneInk,
        onSecondary = CarbonBg,
        background = CarbonBg,
        onBackground = BoneInk,
        surface = CarbonSurface,
        onSurface = BoneInk,
        surfaceVariant = CarbonRaised,
        onSurfaceVariant = PewterInk,
        outline = SlateInk,
        outlineVariant = CarbonLine,
        error = SignalRed,
        onError = BoneInk
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = SonicTypography,
        shapes = SonicShapes,
        content = content
    )
}

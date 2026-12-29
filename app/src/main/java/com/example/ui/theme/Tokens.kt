package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val InterFont = FontFamily(Font(R.font.inter))

@Immutable
data class SonicPalette(
    val bg: Color,
    val consoleBg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceElevated: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val line: Color,
    val lineStrong: Color,
    val primary: Color,
    val primaryBright: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val positive: Color,
    val positiveSoft: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
    val scrim: Color,
    val glass: Color
)

private val BaseEmeraldDark = Color(0xFF10B981)
private val BaseEmeraldLight = Color(0xFF0B8A60)

fun buildSonicPalette(
    isDark: Boolean = true,
    overrideAccent: Color? = null
): SonicPalette {
    val basePrimary = if (isDark) BaseEmeraldDark else BaseEmeraldLight
    val accent = if (overrideAccent != null) {
        lerp(basePrimary, overrideAccent, 0.45f)
    } else {
        basePrimary
    }
    val bright = lerp(accent, Color.White, if (isDark) 0.24f else 0.12f)
    val soft = if (isDark) {
        lerp(Color(0xFF131519), accent, 0.18f)
    } else {
        lerp(Color(0xFFF0F4F2), accent, 0.12f)
    }

    return if (isDark) {
        SonicPalette(
            bg = Color(0xFF090A0C),
            consoleBg = Color(0xFF060709),
            surface = Color(0xFF121418),
            surfaceMuted = Color(0xFF1A1D23),
            surfaceElevated = Color(0xFF232730),
            ink = Color(0xFFF3F5F8),
            inkSecondary = Color(0xFF9AA3B2),
            inkMuted = Color(0xFF606978),
            line = Color(0x12FFFFFF),
            lineStrong = Color(0x24FFFFFF),
            primary = accent,
            primaryBright = bright,
            primarySoft = soft,
            onPrimary = Color(0xFF03140D),
            positive = Color(0xFF34D399),
            positiveSoft = Color(0xFF0E261E),
            warning = Color(0xFFF59E0B),
            danger = Color(0xFFEF4444),
            isDark = true,
            scrim = Color(0xCC050608),
            glass = Color(0xE8121418)
        )
    } else {
        SonicPalette(
            bg = Color(0xFFF6F7F9),
            consoleBg = Color(0xFFEBEEF2),
            surface = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFEEF1F4),
            surfaceElevated = Color(0xFFE3E7EC),
            ink = Color(0xFF0E1217),
            inkSecondary = Color(0xFF4F5864),
            inkMuted = Color(0xFF7B8592),
            line = Color(0x100E1217),
            lineStrong = Color(0x220E1217),
            primary = accent,
            primaryBright = bright,
            primarySoft = soft,
            onPrimary = Color.White,
            positive = Color(0xFF059669),
            positiveSoft = Color(0xFFE5F6EF),
            warning = Color(0xFFD97706),
            danger = Color(0xFFDC2626),
            isDark = false,
            scrim = Color(0x880E1217),
            glass = Color(0xF2FFFFFF)
        )
    }
}

val LocalSonicPalette = staticCompositionLocalOf { buildSonicPalette(isDark = true) }

object SonicColors {
    val current: SonicPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalSonicPalette.current
}

val SonicTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.7).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum"
    )
)

val SonicShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonicTheme(
    isDark: Boolean = true,
    overrideAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val palette = buildSonicPalette(
        isDark = isDark,
        overrideAccent = overrideAccent
    )
    val scheme = if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primaryBright,
            secondary = palette.positive,
            onSecondary = palette.onPrimary,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.lineStrong,
            outlineVariant = palette.line,
            error = palette.danger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primary,
            secondary = palette.positive,
            onSecondary = Color.White,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.lineStrong,
            outlineVariant = palette.line,
            error = palette.danger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalSonicPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SonicTypography,
            shapes = SonicShapes
        ) {
            ProvideTextStyle(value = SonicTypography.bodyLarge, content = content)
        }
    }
}

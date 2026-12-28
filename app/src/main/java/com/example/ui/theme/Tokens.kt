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
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val isDark: Boolean,
    val scrim: Color,
    val glass: Color
)

private val BaseEmeraldDark = Color(0xFF10B981)
private val BaseEmeraldLight = Color(0xFF0D9468)

fun buildSonicPalette(
    isDark: Boolean = true,
    overrideAccent: Color? = null
): SonicPalette {
    val basePrimary = if (isDark) BaseEmeraldDark else BaseEmeraldLight
    val accent = if (overrideAccent != null) {
        lerp(basePrimary, overrideAccent, 0.55f)
    } else {
        basePrimary
    }
    val bright = lerp(accent, Color.White, if (isDark) 0.24f else 0.14f)
    val soft = if (isDark) {
        lerp(Color(0xFF14171C), accent, 0.20f)
    } else {
        lerp(Color(0xFFF1F5F3), accent, 0.14f)
    }
    val heroStart = if (isDark) lerp(Color(0xFF10181B), accent, 0.24f) else lerp(Color(0xFF0C3B2E), accent, 0.35f)
    val heroMid = if (isDark) lerp(Color(0xFF121D1F), accent, 0.16f) else lerp(Color(0xFF0E4D3B), accent, 0.30f)
    val heroEnd = if (isDark) Color(0xFF0D1014) else lerp(Color(0xFF093126), accent, 0.20f)

    return if (isDark) {
        SonicPalette(
            bg = Color(0xFF0B0C0E),
            surface = Color(0xFF141619),
            surfaceMuted = Color(0xFF1C1F24),
            surfaceElevated = Color(0xFF23272E),
            ink = Color(0xFFF4F6FA),
            inkSecondary = Color(0xFF9EA7B5),
            inkMuted = Color(0xFF667080),
            line = Color(0x14FFFFFF),
            lineStrong = Color(0x26FFFFFF),
            primary = accent,
            primaryBright = bright,
            primarySoft = soft,
            onPrimary = Color(0xFF04140E),
            positive = Color(0xFF34D399),
            positiveSoft = Color(0xFF112921),
            warning = Color(0xFFF59E0B),
            danger = Color(0xFFEF4444),
            heroStart = heroStart,
            heroMid = heroMid,
            heroEnd = heroEnd,
            isDark = true,
            scrim = Color(0xCC060709),
            glass = Color(0xD8141619)
        )
    } else {
        SonicPalette(
            bg = Color(0xFFF6F8F7),
            surface = Color(0xFFFFFFFF),
            surfaceMuted = Color(0xFFEDF1EF),
            surfaceElevated = Color(0xFFE3E9E7),
            ink = Color(0xFF11151A),
            inkSecondary = Color(0xFF535D68),
            inkMuted = Color(0xFF7B8591),
            line = Color(0x1211151A),
            lineStrong = Color(0x2411151A),
            primary = accent,
            primaryBright = bright,
            primarySoft = soft,
            onPrimary = Color.White,
            positive = Color(0xFF059669),
            positiveSoft = Color(0xFFE6F6F0),
            warning = Color(0xFFD97706),
            danger = Color(0xFFDC2626),
            heroStart = heroStart,
            heroMid = heroMid,
            heroEnd = heroEnd,
            isDark = false,
            scrim = Color(0x8811151A),
            glass = Color(0xEBFFFFFF)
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
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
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
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)

val SonicShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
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

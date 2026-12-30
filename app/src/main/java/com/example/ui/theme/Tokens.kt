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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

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
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val neonCyan: Color,
    val neonMagenta: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroInk: Color,
    val heroInkSecondary: Color,
    val sageBar: Color,
    val positive: Color,
    val positiveSoft: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
    val scrim: Color,
    val glass: Color
)

private val CyanCoreDark = Color(0xFF14BFE8)
private val CyanBrightDark = Color(0xFF42EBFF)
private val CyanCoreLight = Color(0xFF0284C7)
private val MagentaNeonDark = Color(0xFFFF3DA8)
private val MagentaNeonLight = Color(0xFFDB2777)
private val ObsidianInk = Color(0xFF03141C)

private val CyanPillGradientColors = listOf(
    Color(0xFF53ECFF),
    Color(0xFF1CC5E8),
    Color(0xFF0E96C7)
)

fun cyanPillBrush(): Brush = Brush.verticalGradient(CyanPillGradientColors)

private val ChromeWordmarkGradientColors = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFD5DCE6),
    Color(0xFF7B8798),
    Color(0xFFE6ECF2),
    Color(0xFF9AA5B4)
)

fun chromeWordmarkBrush(): Brush = Brush.verticalGradient(ChromeWordmarkGradientColors)

fun buildSonicPalette(isDark: Boolean = true): SonicPalette {
    val primary = if (isDark) CyanCoreDark else CyanCoreLight
    val heroStart = if (isDark) Color(0xCC1E2636) else Color(0xFF172133)
    val heroMid = if (isDark) Color(0xCC151B27) else Color(0xFF111A29)
    val heroEnd = if (isDark) Color(0xDC0F141E) else Color(0xFF0D1420)

    return if (isDark) {
        SonicPalette(
            bg = Color(0xFF07090F),
            consoleBg = Color(0xFF05070C),
            surface = Color(0xC9161D2B),
            surfaceMuted = Color(0xCC121824),
            surfaceElevated = Color(0xD9202938),
            ink = Color(0xFFE5E7EB),
            inkSecondary = Color(0xFFB4BCC8),
            inkMuted = Color(0xFF9CA3AF),
            line = Color(0x1EE5E7EB),
            lineStrong = Color(0x3D94A3B8),
            primary = primary,
            primaryBright = CyanBrightDark,
            primarySoft = Color(0xFF0E2C3A),
            onPrimary = Color.White,
            accent = CyanBrightDark,
            accentSoft = Color(0xFF102A38),
            onAccent = ObsidianInk,
            neonCyan = CyanBrightDark,
            neonMagenta = MagentaNeonDark,
            heroStart = heroStart,
            heroMid = heroMid,
            heroEnd = heroEnd,
            heroInk = Color(0xFFE5E7EB),
            heroInkSecondary = Color(0xFF9CA3AF),
            sageBar = Color(0xFF3E4C61),
            positive = Color(0xFF34E5B5),
            positiveSoft = Color(0xFF0F2D29),
            warning = Color(0xFFF5B841),
            danger = Color(0xFFFF5C8A),
            isDark = true,
            scrim = Color(0xD905070B),
            glass = Color(0xE0141C29)
        )
    } else {
        SonicPalette(
            bg = Color(0xFFF1F5F9),
            consoleBg = Color(0xFFE2E8F0),
            surface = Color(0xEBFFFFFF),
            surfaceMuted = Color(0xFFE6ECF4),
            surfaceElevated = Color(0xFFFFFFFF),
            ink = Color(0xFF0F172A),
            inkSecondary = Color(0xFF475569),
            inkMuted = Color(0xFF64748B),
            line = Color(0x140F172A),
            lineStrong = Color(0x2B475569),
            primary = primary,
            primaryBright = Color(0xFF0EA5E9),
            primarySoft = Color(0xFFE0F2FE),
            onPrimary = Color.White,
            accent = Color(0xFF0891B2),
            accentSoft = Color(0xFFCFFAFE),
            onAccent = Color.White,
            neonCyan = Color(0xFF0284C7),
            neonMagenta = MagentaNeonLight,
            heroStart = heroStart,
            heroMid = heroMid,
            heroEnd = heroEnd,
            heroInk = Color(0xFFF1F5F9),
            heroInkSecondary = Color(0xFF94A3B8),
            sageBar = Color(0xFF64748B),
            positive = Color(0xFF059669),
            positiveSoft = Color(0xFFD1FAE5),
            warning = Color(0xFFD97706),
            danger = Color(0xFFE11D48),
            isDark = false,
            scrim = Color(0x880F172A),
            glass = Color(0xF2F8FAFC)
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
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.56.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.44.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.36.sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.34.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.44.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.44.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.38.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.39.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.32.sp,
        fontFeatureSettings = "tnum"
    )
)

val SonicShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SonicTheme(
    isDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = buildSonicPalette(isDark = isDark)
    val scheme = if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primaryBright,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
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
            secondary = palette.accent,
            onSecondary = palette.onAccent,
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

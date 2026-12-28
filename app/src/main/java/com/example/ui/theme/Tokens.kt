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
import com.example.model.AppAccentTheme

val InterFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
    Font(R.font.inter, FontWeight.ExtraBold)
)

val DisplayFont = InterFont
val BodyFont = InterFont
val MonoFont = InterFont

@Immutable
data class SonicPalette(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val surfaceMuted: Color,
    val surfacePressed: Color,
    val line: Color,
    val lineStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val primary: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val navBar: Color,
    val chipCoral: Color,
    val chipCoralBg: Color,
    val chipAmber: Color,
    val chipAmberBg: Color,
    val chipTeal: Color,
    val chipTealBg: Color,
    val chipIndigo: Color,
    val chipIndigoBg: Color,
    val chipViolet: Color,
    val chipVioletBg: Color,
    val chipRose: Color,
    val chipRoseBg: Color
) {
    val heroBrush: Brush
        get() = Brush.linearGradient(listOf(heroStart, heroMid, heroEnd))
}

private fun accentPair(theme: AppAccentTheme, isDark: Boolean): Pair<Color, Color> = when (theme) {
    AppAccentTheme.EMERALD_PULSE -> if (isDark) Color(0xFF1CC080) to Color(0xFF103425) else Color(0xFF0E7A50) to Color(0xFFE7F6EF)
    AppAccentTheme.FOREST_JADE -> if (isDark) Color(0xFF2CB589) to Color(0xFF103329) else Color(0xFF14634D) to Color(0xFFE6F3EF)
    AppAccentTheme.MINT_TEAL -> if (isDark) Color(0xFF26BDBB) to Color(0xFF103133) else Color(0xFF0D7C7B) to Color(0xFFE4F5F5)
    AppAccentTheme.AMBER_GOLD -> if (isDark) Color(0xFFF0AD42) to Color(0xFF352811) else Color(0xFFC2720A) to Color(0xFFFFF3E0)
    AppAccentTheme.COBALT_BLUE -> if (isDark) Color(0xFF5B93F5) to Color(0xFF162742) else Color(0xFF265EC4) to Color(0xFFEAF1FD)
}

private fun heroTriple(theme: AppAccentTheme, isDark: Boolean): Triple<Color, Color, Color> = when (theme) {
    AppAccentTheme.EMERALD_PULSE -> if (isDark) Triple(Color(0xFF083220), Color(0xFF0D593A), Color(0xFF10794F))
    else Triple(Color(0xFF0A3E27), Color(0xFF0F6B46), Color(0xFF0F8D5A))
    AppAccentTheme.FOREST_JADE -> if (isDark) Triple(Color(0xFF092F25), Color(0xFF105242), Color(0xFF146E58))
    else Triple(Color(0xFF0D3D31), Color(0xFF14614C), Color(0xFF188267))
    AppAccentTheme.MINT_TEAL -> if (isDark) Triple(Color(0xFF072E30), Color(0xFF0D5557), Color(0xFF0E7476))
    else Triple(Color(0xFF0A3B3D), Color(0xFF0D686A), Color(0xFF0E8888))
    AppAccentTheme.AMBER_GOLD -> if (isDark) Triple(Color(0xFF382307), Color(0xFF6B430C), Color(0xFF8F590F))
    else Triple(Color(0xFF5C3505), Color(0xFF9C5B09), Color(0xFFC2760D))
    AppAccentTheme.COBALT_BLUE -> if (isDark) Triple(Color(0xFF0E2144), Color(0xFF1A3E7C), Color(0xFF2457AD))
    else Triple(Color(0xFF102A57), Color(0xFF1F4C99), Color(0xFF2B67C9))
}

fun buildSonicPalette(
    isDark: Boolean,
    accentTheme: AppAccentTheme = AppAccentTheme.EMERALD_PULSE,
    overrideAccent: Color? = null
): SonicPalette {
    val (basePrimary, baseSoft) = accentPair(accentTheme, isDark)
    val primary = overrideAccent ?: basePrimary
    val primarySoft = if (overrideAccent != null) overrideAccent.copy(alpha = if (isDark) 0.22f else 0.13f) else baseSoft
    val (hStart, hMid, hEnd) = heroTriple(accentTheme, isDark)

    return if (isDark) {
        SonicPalette(
            isDark = true,
            bg = Color(0xFF0B1210),
            surface = Color(0xFF131D1A),
            surfaceSoft = Color(0xFF192822),
            surfaceMuted = Color(0xFF17221E),
            surfacePressed = Color(0xFF21312B),
            line = Color(0xFF21312B),
            lineStrong = Color(0xFF2F443C),
            ink = Color(0xFFF1F7F4),
            inkSecondary = Color(0xFFA0B3AA),
            inkMuted = Color(0xFF6F837A),
            primary = primary,
            primarySoft = primarySoft,
            onPrimary = Color(0xFF051C12),
            heroStart = hStart,
            heroMid = hMid,
            heroEnd = hEnd,
            positive = Color(0xFF20C885),
            warning = Color(0xFFF0AD42),
            danger = Color(0xFFEF6461),
            navBar = Color(0xFF101916),
            chipCoral = Color(0xFFF27D7A),
            chipCoralBg = Color(0xFF331B1B),
            chipAmber = Color(0xFFF5B653),
            chipAmberBg = Color(0xFF332713),
            chipTeal = Color(0xFF38C9B6),
            chipTealBg = Color(0xFF122F2C),
            chipIndigo = Color(0xFF8192F8),
            chipIndigoBg = Color(0xFF1B203A),
            chipViolet = Color(0xFFB38BF8),
            chipVioletBg = Color(0xFF261C38),
            chipRose = Color(0xFFF472B6),
            chipRoseBg = Color(0xFF351929)
        )
    } else {
        SonicPalette(
            isDark = false,
            bg = Color(0xFFF5F9F7),
            surface = Color(0xFFFFFFFF),
            surfaceSoft = Color(0xFFEAF6F0),
            surfaceMuted = Color(0xFFEDF2F0),
            surfacePressed = Color(0xFFE0ECE6),
            line = Color(0xFFE3ECE7),
            lineStrong = Color(0xFFCBD8D1),
            ink = Color(0xFF101916),
            inkSecondary = Color(0xFF5A6B63),
            inkMuted = Color(0xFF879690),
            primary = primary,
            primarySoft = primarySoft,
            onPrimary = Color(0xFFFFFFFF),
            heroStart = hStart,
            heroMid = hMid,
            heroEnd = hEnd,
            positive = Color(0xFF0E8A58),
            warning = Color(0xFFD98412),
            danger = Color(0xFFD93F3F),
            navBar = Color(0xFFFFFFFF),
            chipCoral = Color(0xFFE04848),
            chipCoralBg = Color(0xFFFDECEC),
            chipAmber = Color(0xFFD98212),
            chipAmberBg = Color(0xFFFFF4E2),
            chipTeal = Color(0xFF0E8E7A),
            chipTealBg = Color(0xFFE5F6F3),
            chipIndigo = Color(0xFF4757D1),
            chipIndigoBg = Color(0xFFECEEFE),
            chipViolet = Color(0xFF7B4CE2),
            chipVioletBg = Color(0xFFF2ECFD),
            chipRose = Color(0xFFD93B85),
            chipRoseBg = Color(0xFFFCEBF3)
        )
    }
}

val LocalSonicPalette = staticCompositionLocalOf { buildSonicPalette(isDark = false) }

val SonicColors: SonicPalette
    @Composable get() = LocalSonicPalette.current

val SonicTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    displayMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    displaySmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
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

fun accentSwatchColor(theme: AppAccentTheme): Color = when (theme) {
    AppAccentTheme.EMERALD_PULSE -> Color(0xFF0E7A50)
    AppAccentTheme.FOREST_JADE -> Color(0xFF14634D)
    AppAccentTheme.MINT_TEAL -> Color(0xFF0D7C7B)
    AppAccentTheme.AMBER_GOLD -> Color(0xFFD98212)
    AppAccentTheme.COBALT_BLUE -> Color(0xFF265EC4)
}

@Composable
fun SonicTheme(
    isDark: Boolean = false,
    accentTheme: AppAccentTheme = AppAccentTheme.EMERALD_PULSE,
    overrideAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val palette = buildSonicPalette(
        isDark = isDark,
        accentTheme = accentTheme,
        overrideAccent = overrideAccent
    )
    val scheme = if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primary,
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

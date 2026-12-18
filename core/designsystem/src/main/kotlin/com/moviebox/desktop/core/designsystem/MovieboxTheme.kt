package com.moviebox.desktop.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moviebox.desktop.core.model.ThemeMode

@Immutable
data class MovieboxColors(
    val isDark: Boolean,
    val ink: Color,
    val inkDeep: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val paper: Color,
    val dim: Color,
    val muted: Color,
    val cyan: Color,
    val cyanInk: Color,
    val glassSubtle: Color,
    val glassProminent: Color,
    val glassAmbient: Color,
    val line: Color,
    val lineSoft: Color,
    val danger: Color,
    val success: Color
)

val DarkMovieboxColors = MovieboxColors(
    isDark = true,
    ink = Color(0xFF07080A),
    inkDeep = Color(0xFF0B0D10),
    surface = Color(0xFF101216),
    surfaceHigh = Color(0xFF171A21),
    paper = Color(0xFFE8E9ED),
    dim = Color(0xFFB8BEC9),
    muted = Color(0xFF7A7E88),
    cyan = Color(0xFF00D2FF),
    cyanInk = Color(0xFF041018),
    glassSubtle = Color(0xCC101216),
    glassProminent = Color(0xEB14171D),
    glassAmbient = Color(0x9907080A),
    line = Color(0x24FFFFFF),
    lineSoft = Color(0x14FFFFFF),
    danger = Color(0xFFFF5C5C),
    success = Color(0xFF2ED573)
)

val LightMovieboxColors = MovieboxColors(
    isDark = false,
    ink = Color(0xFFF6F3EC),
    inkDeep = Color(0xFFECE7DC),
    surface = Color(0xFFE5DFD3),
    surfaceHigh = Color(0xFFDAD3C4),
    paper = Color(0xFF111318),
    dim = Color(0xFF3E4451),
    muted = Color(0xFF636A78),
    cyan = Color(0xFF0084AA),
    cyanInk = Color(0xFFFFFFFF),
    glassSubtle = Color(0xDCF6F3EC),
    glassProminent = Color(0xF0EDE7DC),
    glassAmbient = Color(0x99F6F3EC),
    line = Color(0x29111318),
    lineSoft = Color(0x17111318),
    danger = Color(0xFFC93B3B),
    success = Color(0xFF1E8E4E)
)

object MovieboxSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
}

val LocalMovieboxColors = staticCompositionLocalOf { DarkMovieboxColors }

object MovieboxTheme {
    val colors: MovieboxColors
        @Composable get() = LocalMovieboxColors.current
}

private val DesktopTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun MovieboxTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val colors = if (useDark) DarkMovieboxColors else LightMovieboxColors
    val scheme = if (useDark) {
        darkColorScheme(
            primary = colors.cyan,
            onPrimary = colors.cyanInk,
            secondary = colors.cyan,
            onSecondary = colors.cyanInk,
            background = colors.ink,
            onBackground = colors.paper,
            surface = colors.surface,
            onSurface = colors.paper,
            surfaceVariant = colors.surfaceHigh,
            onSurfaceVariant = colors.muted,
            outline = colors.line,
            error = colors.danger
        )
    } else {
        lightColorScheme(
            primary = colors.cyan,
            onPrimary = colors.cyanInk,
            secondary = colors.cyan,
            onSecondary = colors.cyanInk,
            background = colors.ink,
            onBackground = colors.paper,
            surface = colors.surface,
            onSurface = colors.paper,
            surfaceVariant = colors.surfaceHigh,
            onSurfaceVariant = colors.muted,
            outline = colors.line,
            error = colors.danger
        )
    }

    CompositionLocalProvider(LocalMovieboxColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = DesktopTypography,
            content = content
        )
    }
}

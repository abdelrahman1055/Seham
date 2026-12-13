package com.sihamalislam.quran.core.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode

@Immutable
data class SihamExtendedColors(
    val goldAccent: Color,
    val goldSoft: Color,
    val ornamentBorder: Color,
    val readingPaper: Color,
    val readingInk: Color,
    val selectedAyahSurface: Color,
    val isDarkSurface: Boolean
)

val LocalSihamExtendedColors = staticCompositionLocalOf {
    SihamExtendedColors(
        goldAccent = SihamPalette.Gold500,
        goldSoft = SihamPalette.Gold200,
        ornamentBorder = SihamPalette.Beige300,
        readingPaper = SihamPalette.Ivory50,
        readingInk = SihamPalette.InkPrimary,
        selectedAyahSurface = SihamPalette.Beige100,
        isDarkSurface = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = SihamPalette.Emerald800,
    onPrimary = SihamPalette.Ivory50,
    primaryContainer = SihamPalette.Emerald100,
    onPrimaryContainer = SihamPalette.Emerald900,
    secondary = SihamPalette.Gold600,
    onSecondary = SihamPalette.Ivory50,
    secondaryContainer = SihamPalette.Gold200,
    onSecondaryContainer = SihamPalette.InkPrimary,
    tertiary = SihamPalette.Emerald600,
    background = SihamPalette.Ivory50,
    onBackground = SihamPalette.InkPrimary,
    surface = SihamPalette.Beige100,
    onSurface = SihamPalette.InkPrimary,
    surfaceVariant = SihamPalette.Beige200,
    onSurfaceVariant = SihamPalette.InkSecondary,
    outline = SihamPalette.Beige300,
    error = SihamPalette.ErrorLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SihamPalette.Emerald200,
    onPrimary = SihamPalette.Emerald900,
    primaryContainer = SihamPalette.Emerald700,
    onPrimaryContainer = SihamPalette.Ivory50,
    secondary = SihamPalette.Gold400,
    onSecondary = SihamPalette.Night950,
    secondaryContainer = SihamPalette.Night700,
    onSecondaryContainer = SihamPalette.Gold200,
    tertiary = SihamPalette.Emerald200,
    background = SihamPalette.Night950,
    onBackground = SihamPalette.NightInk,
    surface = SihamPalette.Night900,
    onSurface = SihamPalette.NightInk,
    surfaceVariant = SihamPalette.Night800,
    onSurfaceVariant = SihamPalette.NightInkMuted,
    outline = SihamPalette.Night700,
    error = SihamPalette.ErrorDark,
    onError = SihamPalette.Night950
)

private val WarmNightColorScheme = darkColorScheme(
    primary = SihamPalette.Gold400,
    onPrimary = SihamPalette.WarmNight950,
    primaryContainer = SihamPalette.WarmNight700,
    onPrimaryContainer = SihamPalette.WarmInk,
    secondary = SihamPalette.Gold500,
    onSecondary = SihamPalette.WarmNight950,
    secondaryContainer = SihamPalette.WarmNight800,
    onSecondaryContainer = SihamPalette.Gold200,
    background = SihamPalette.WarmNight950,
    onBackground = SihamPalette.WarmInk,
    surface = SihamPalette.WarmNight900,
    onSurface = SihamPalette.WarmInk,
    surfaceVariant = SihamPalette.WarmNight800,
    onSurfaceVariant = SihamPalette.WarmInkMuted,
    outline = SihamPalette.WarmNight700,
    error = SihamPalette.ErrorDark,
    onError = SihamPalette.WarmNight950
)

@Composable
fun SihamTheme(
    themeMode: ReadingThemeMode = ReadingThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveMode = when (themeMode) {
        ReadingThemeMode.SYSTEM -> if (systemDark) ReadingThemeMode.DARK else ReadingThemeMode.LIGHT
        else -> themeMode
    }

    val colorScheme = when (effectiveMode) {
        ReadingThemeMode.LIGHT -> LightColorScheme
        ReadingThemeMode.DARK -> DarkColorScheme
        ReadingThemeMode.WARM_NIGHT -> WarmNightColorScheme
        ReadingThemeMode.SYSTEM -> LightColorScheme
    }

    val extended = when (effectiveMode) {
        ReadingThemeMode.LIGHT -> SihamExtendedColors(
            goldAccent = SihamPalette.Gold500,
            goldSoft = SihamPalette.Gold200,
            ornamentBorder = SihamPalette.Beige300,
            readingPaper = SihamPalette.Ivory50,
            readingInk = SihamPalette.InkPrimary,
            selectedAyahSurface = Color(0xFFEBE2CE),
            isDarkSurface = false
        )
        ReadingThemeMode.DARK -> SihamExtendedColors(
            goldAccent = SihamPalette.Gold400,
            goldSoft = SihamPalette.Night700,
            ornamentBorder = SihamPalette.Night700,
            readingPaper = SihamPalette.Night950,
            readingInk = SihamPalette.NightInk,
            selectedAyahSurface = SihamPalette.Night800,
            isDarkSurface = true
        )
        ReadingThemeMode.WARM_NIGHT, ReadingThemeMode.SYSTEM -> SihamExtendedColors(
            goldAccent = SihamPalette.Gold400,
            goldSoft = SihamPalette.WarmNight700,
            ornamentBorder = SihamPalette.WarmNight700,
            readingPaper = SihamPalette.WarmNight950,
            readingInk = SihamPalette.WarmInk,
            selectedAyahSurface = SihamPalette.WarmNight800,
            isDarkSurface = true
        )
    }

    CompositionLocalProvider(LocalSihamExtendedColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SihamTypography,
            content = content
        )
    }
}

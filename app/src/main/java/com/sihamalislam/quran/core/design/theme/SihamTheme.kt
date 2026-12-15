package com.sihamalislam.quran.core.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
        goldAccent = SihamPalette.AccentGold,
        goldSoft = SihamPalette.Gold200,
        ornamentBorder = SihamPalette.LightOutline,
        readingPaper = SihamPalette.LightBackground,
        readingInk = SihamPalette.LightInk,
        selectedAyahSurface = SihamPalette.LightSurfaceVariant,
        isDarkSurface = false
    )
}

val SihamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private val LightColorScheme = lightColorScheme(
    primary = SihamPalette.PrimaryEmerald,
    onPrimary = Color.White,
    primaryContainer = SihamPalette.Emerald100,
    onPrimaryContainer = SihamPalette.Emerald900,
    secondary = SihamPalette.AccentGold,
    onSecondary = SihamPalette.LightInk,
    secondaryContainer = SihamPalette.Gold200,
    onSecondaryContainer = SihamPalette.LightInk,
    tertiary = SihamPalette.Emerald600,
    background = SihamPalette.LightBackground,
    onBackground = SihamPalette.LightInk,
    surface = SihamPalette.LightSurface,
    onSurface = SihamPalette.LightInk,
    surfaceVariant = SihamPalette.LightSurfaceVariant,
    onSurfaceVariant = SihamPalette.LightInkMuted,
    outline = SihamPalette.LightOutline,
    error = SihamPalette.ErrorLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SihamPalette.PrimaryEmerald,
    onPrimary = SihamPalette.DarkInk,
    primaryContainer = Color(0xFF19493D),
    onPrimaryContainer = SihamPalette.DarkInk,
    secondary = SihamPalette.AccentGold,
    onSecondary = SihamPalette.DarkBackground,
    secondaryContainer = Color(0xFF332A14),
    onSecondaryContainer = SihamPalette.Gold200,
    tertiary = SihamPalette.PrimaryEmeraldDarkText,
    background = SihamPalette.DarkBackground,
    onBackground = SihamPalette.DarkInk,
    surface = SihamPalette.DarkSurface,
    onSurface = SihamPalette.DarkInk,
    surfaceVariant = SihamPalette.DarkSurfaceVariant,
    onSurfaceVariant = SihamPalette.DarkInkMuted,
    outline = SihamPalette.DarkOutline,
    error = SihamPalette.ErrorDark,
    onError = SihamPalette.DarkBackground
)

private val WarmNightColorScheme = darkColorScheme(
    primary = SihamPalette.AccentGold,
    onPrimary = SihamPalette.WarmNight950,
    primaryContainer = SihamPalette.WarmNight700,
    onPrimaryContainer = SihamPalette.WarmInk,
    secondary = SihamPalette.Gold400,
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
            goldAccent = SihamPalette.AccentGold,
            goldSoft = SihamPalette.Gold200,
            ornamentBorder = SihamPalette.LightOutline,
            readingPaper = SihamPalette.LightBackground,
            readingInk = SihamPalette.LightInk,
            selectedAyahSurface = Color(0xFFEDE5CF),
            isDarkSurface = false
        )
        ReadingThemeMode.DARK -> SihamExtendedColors(
            goldAccent = SihamPalette.AccentGold,
            goldSoft = SihamPalette.DarkOutline,
            ornamentBorder = SihamPalette.DarkOutline,
            readingPaper = SihamPalette.DarkBackground,
            readingInk = SihamPalette.DarkInk,
            selectedAyahSurface = SihamPalette.DarkSurfaceVariant,
            isDarkSurface = true
        )
        ReadingThemeMode.WARM_NIGHT, ReadingThemeMode.SYSTEM -> SihamExtendedColors(
            goldAccent = SihamPalette.AccentGold,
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
            shapes = SihamShapes,
            content = content
        )
    }
}

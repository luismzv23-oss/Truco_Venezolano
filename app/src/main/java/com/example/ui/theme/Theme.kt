package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldFelt,
    onPrimary = Color.White,
    primaryContainer = EmeraldMist,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldBurnished,
    onSecondary = EspressoInk,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Color(0xFF3E2C04),
    tertiary = CrimsonSuit,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonSoft,
    onTertiaryContainer = Color(0xFF410E0B),
    background = Parchment,
    onBackground = EspressoInk,
    surface = Parchment,
    onSurface = EspressoInk,
    surfaceVariant = ParchmentWarm,
    onSurfaceVariant = MutedStone,
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFF6F0E3),
    surfaceContainer = ParchmentWarm,
    surfaceContainerHigh = ParchmentDeep,
    surfaceContainerHighest = Color(0xFFDAD0BA),
    outline = Color(0xFFB5A990),
    outlineVariant = Color(0xFFD8CFBC),
    error = CrimsonSuit,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF52B788),
    onPrimary = Color(0xFF062519),
    primaryContainer = EmeraldFelt,
    onPrimaryContainer = EmeraldMist,
    secondary = GoldBright,
    onSecondary = Color(0xFF2B1E02),
    secondaryContainer = Color(0xFF5B4310),
    onSecondaryContainer = GoldSoft,
    tertiary = Color(0xFFEF6A62),
    onTertiary = Color(0xFF3B0907),
    tertiaryContainer = Color(0xFF681813),
    onTertiaryContainer = CrimsonSoft,
    background = NightFeltBg,
    onBackground = NightTextPrimary,
    surface = NightFeltBg,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurface,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLowest = Color(0xFF09110E),
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceHigh,
    surfaceContainerHigh = NightSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2F4A40),
    outline = NightOutline,
    outlineVariant = Color(0xFF273D34),
    error = Color(0xFFF28B82),
    onError = Color(0xFF3B0907)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode(val label: String) {
    SYSTEM("Seguir sistema"),
    LIGHT("Claro (Fieltro de día)"),
    DARK("Oscuro (Mesa nocturna)")
}

@Composable
fun TrucoCriolloTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

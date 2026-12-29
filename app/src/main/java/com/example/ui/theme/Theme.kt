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
    primary = PawLavenderDeep,
    onPrimary = Color.White,
    primaryContainer = PawLavenderSoft,
    onPrimaryContainer = PawDarkText,
    secondary = PawPinkDeep,
    onSecondary = Color.White,
    secondaryContainer = PawPinkSoft,
    onSecondaryContainer = PawDarkText,
    tertiary = PawMintDeep,
    onTertiary = Color.White,
    tertiaryContainer = PawMintSoft,
    onTertiaryContainer = PawDarkText,
    background = PawCream,
    onBackground = PawDarkText,
    surface = PawCreamSurface,
    onSurface = PawDarkText,
    surfaceVariant = PawCreamVariant,
    onSurfaceVariant = PawMutedText,
    outline = PawOutline,
    outlineVariant = Color(0xFFECE4F4),
    error = PawError,
    onError = Color.White,
    errorContainer = PawErrorSoft,
    onErrorContainer = Color(0xFF7B1F38)
)

private val DarkColorScheme = darkColorScheme(
    primary = PawLavender,
    onPrimary = PawNightBg,
    primaryContainer = Color(0xFF3E3159),
    onPrimaryContainer = PawNightText,
    secondary = PawPink,
    onSecondary = PawNightBg,
    secondaryContainer = Color(0xFF4F2B3B),
    onSecondaryContainer = PawNightText,
    tertiary = PawMint,
    onTertiary = PawNightBg,
    tertiaryContainer = Color(0xFF214237),
    onTertiaryContainer = PawNightText,
    background = PawNightBg,
    onBackground = PawNightText,
    surface = PawNightSurface,
    onSurface = PawNightText,
    surfaceVariant = PawNightVariant,
    onSurfaceVariant = PawNightMuted,
    outline = PawNightOutline,
    outlineVariant = Color(0xFF362E4B),
    error = Color(0xFFFF8DA6),
    onError = PawNightBg,
    errorContainer = Color(0xFF5A2233),
    onErrorContainer = Color(0xFFFFD6DF)
)

val PawBloomShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PawBloomTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = PawBloomTypography,
        shapes = PawBloomShapes,
        content = content
    )
}

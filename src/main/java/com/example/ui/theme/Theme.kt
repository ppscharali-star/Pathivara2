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
    primary = PathivaraGreen,
    onPrimary = Color.White,
    primaryContainer = PathivaraGreenContainer,
    onPrimaryContainer = PathivaraOnGreenContainer,
    secondary = PathivaraGold,
    onSecondary = Color(0xFF2B1F00),
    secondaryContainer = PathivaraGoldContainer,
    onSecondaryContainer = PathivaraOnGoldContainer,
    tertiary = PathivaraBlue,
    onTertiary = Color.White,
    tertiaryContainer = PathivaraBlueContainer,
    onTertiaryContainer = PathivaraOnBlueContainer,
    error = PathivaraRed,
    onError = Color.White,
    errorContainer = PathivaraRedContainer,
    onErrorContainer = PathivaraOnRedContainer,
    background = StudioBackground,
    onBackground = StudioOnSurface,
    surface = StudioSurface,
    onSurface = StudioOnSurface,
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = StudioOnSurfaceVariant,
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = PathivaraGold,
    onSecondary = Color(0xFF2B1F00),
    secondaryContainer = Color(0xFF543C00),
    onSecondaryContainer = PathivaraGoldContainer,
    error = Color(0xFFFFB4AB),
    onError = PathivaraOnRedContainer,
    errorContainer = Color(0xFF7D1616),
    onErrorContainer = PathivaraRedContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF284030)
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun PathivaraStudioTheme(
    isNepali: Boolean = false,
    darkTheme: Boolean = false, // Accountant-first bright clean ledger defaults to crisp light theme
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme && isSystemInDarkTheme()) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildStudioTypography(isNepali),
        shapes = StudioShapes,
        content = content
    )
}

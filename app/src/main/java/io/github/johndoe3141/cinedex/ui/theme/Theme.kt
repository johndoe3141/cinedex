package io.github.johndoe3141.cinedex.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = CineRed,
    onPrimary = Color.White,
    primaryContainer = CineRoseContainer,
    onPrimaryContainer = CineDeepCrimson,
    secondary = CineObsidian,
    onSecondary = Color.White,
    secondaryContainer = CineLightSurfaceHigh,
    onSecondaryContainer = CineObsidian,
    tertiary = CineRedDark,
    onTertiary = Color.White,
    background = CineOffWhite,
    onBackground = CineObsidian,
    surface = CineOffWhite,
    onSurface = CineObsidian,
    surfaceVariant = CineLightSurfaceHigh,
    onSurfaceVariant = CineLightMutedText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = CineLightSurfaceContainer,
    surfaceContainerHigh = CineLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFE0E0E8),
    outline = CineLightOutline,
    outlineVariant = Color(0xFFE4E4EC)
)

private val DarkColors = darkColorScheme(
    primary = CineRedSoft,
    onPrimary = CineDeepCrimson,
    primaryContainer = CineDarkRedContainer,
    onPrimaryContainer = CineDarkOnRedContainer,
    secondary = CineDarkText,
    onSecondary = CineObsidian,
    secondaryContainer = CineDarkSurfaceHigh,
    onSecondaryContainer = CineDarkText,
    tertiary = CineRed,
    onTertiary = Color.White,
    background = CineObsidian,
    onBackground = CineDarkText,
    surface = CineObsidian,
    onSurface = CineDarkText,
    surfaceVariant = CineDarkSurfaceHigh,
    onSurfaceVariant = CineDarkMutedText,
    surfaceContainerLowest = Color(0xFF0E0E11),
    surfaceContainerLow = CineDarkSurfaceLow,
    surfaceContainer = CineDarkSurfaceContainer,
    surfaceContainerHigh = CineDarkSurfaceHigh,
    surfaceContainerHighest = CineDarkSurfaceHighest,
    outline = CineDarkOutline,
    outlineVariant = CineDarkOutlineVariant
)

@Composable
fun CineDexTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

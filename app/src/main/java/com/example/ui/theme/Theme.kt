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

private val LightColors = lightColorScheme(
    primary = PlayGreen,
    onPrimary = Color.White,
    primaryContainer = PlayGreenContainer,
    onPrimaryContainer = PlayOnGreenContainer,
    secondary = PlayTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = PlayBlueContainer,
    onSecondaryContainer = PlayOnBlueContainer,
    tertiary = PlayAmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = PlayAmberContainer,
    onTertiaryContainer = PlayOnAmberContainer,
    error = PlayError,
    onError = PlayOnError,
    errorContainer = PlayErrorContainer,
    onErrorContainer = PlayOnErrorContainer,
    background = PlayBackgroundLight,
    onBackground = PlayOnBackgroundLight,
    surface = PlaySurfaceLight,
    onSurface = PlayOnSurfaceLight,
    surfaceVariant = PlaySurfaceVariantLight,
    onSurfaceVariant = PlayOnSurfaceVariantLight,
    outline = PlayOutlineLight,
    outlineVariant = PlayOutlineVariantLight,
    surfaceContainerLowest = PlaySurfaceContainerLowestLight,
    surfaceContainerLow = PlaySurfaceContainerLowLight,
    surfaceContainer = PlaySurfaceContainerLight,
    surfaceContainerHigh = PlaySurfaceContainerHighLight,
    surfaceContainerHighest = PlaySurfaceContainerHighestLight
)

private val DarkColors = darkColorScheme(
    primary = PlayGreenDarkMode,
    onPrimary = PlayOnGreenDarkMode,
    primaryContainer = PlayGreenContainerDark,
    onPrimaryContainer = PlayOnGreenContainerDark,
    secondary = PlayBlueDarkMode,
    onSecondary = PlayOnBlueContainer,
    secondaryContainer = PlayBlueContainerDark,
    onSecondaryContainer = PlayOnBlueContainerDark,
    tertiary = PlayAmberDarkMode,
    onTertiary = PlayOnAmberContainer,
    tertiaryContainer = PlayAmberContainerDark,
    onTertiaryContainer = PlayOnAmberContainerDark,
    error = PlayError,
    onError = PlayOnError,
    errorContainer = PlayErrorContainer,
    onErrorContainer = PlayOnErrorContainer,
    background = PlayBackgroundDark,
    onBackground = PlayOnBackgroundDark,
    surface = PlaySurfaceDark,
    onSurface = PlayOnSurfaceDark,
    surfaceVariant = PlaySurfaceVariantDark,
    onSurfaceVariant = PlayOnSurfaceVariantDark,
    outline = PlayOutlineDark,
    outlineVariant = PlayOutlineVariantDark,
    surfaceContainerLowest = PlaySurfaceContainerLowestDark,
    surfaceContainerLow = PlaySurfaceContainerLowDark,
    surfaceContainer = PlaySurfaceContainerDark,
    surfaceContainerHigh = PlaySurfaceContainerHighDark,
    surfaceContainerHighest = PlaySurfaceContainerHighestDark
)

val NexoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NexoStoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = NexoShapes,
        content = content
    )
}

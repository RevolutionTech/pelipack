package com.revolutiontech.pelipack.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/** The brand schemes, from the logo's navy, coral and cream (ColorTokens.kt, design/colors). */
internal val PelipackLightColors: ColorScheme = LightTokens.toScheme()
internal val PelipackDarkColors: ColorScheme = DarkTokens.toScheme()

/**
 * Every role is given, so lightColorScheme's defaults never apply and it serves the dark tokens too.
 * (The fixed roles, unused by the app, keep Material's defaults.)
 */
private fun ColorTokens.toScheme(): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    inversePrimary = inversePrimary,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    surfaceTint = surfaceTint,
    inverseSurface = inverseSurface,
    inverseOnSurface = inverseOnSurface,
    error = error,
    onError = onError,
    errorContainer = errorContainer,
    onErrorContainer = onErrorContainer,
    outline = outline,
    outlineVariant = outlineVariant,
    scrim = scrim,
    surfaceBright = surfaceBright,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainerLowest = surfaceContainerLowest,
    surfaceDim = surfaceDim,
)

/**
 * The app theme: the Pelipack brand colors on every Android version (product spec B-4). Dynamic
 * (wallpaper) color is not used, so the app always matches its logo (ADR-0007). Light or dark
 * follows the system setting.
 */
@Composable
fun PelipackTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) PelipackDarkColors else PelipackLightColors, content = content)
}

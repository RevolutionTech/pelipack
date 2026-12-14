package com.packinglist.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors =
    lightColorScheme(
        primary = Teal40,
        onPrimary = Neutral99,
        primaryContainer = Teal90,
        onPrimaryContainer = Teal10,
        secondary = Sand40,
        onSecondary = Neutral99,
        secondaryContainer = Sand90,
        onSecondaryContainer = Sand10,
        background = Neutral99,
        onBackground = Neutral10,
        surface = Neutral99,
        onSurface = Neutral10,
        surfaceVariant = NeutralVariant90,
        onSurfaceVariant = NeutralVariant30,
        outline = NeutralVariant50,
    )

private val DarkColors =
    darkColorScheme(
        primary = Teal80,
        onPrimary = Teal20,
        primaryContainer = Teal30,
        onPrimaryContainer = Teal90,
        secondary = Sand80,
        onSecondary = Sand20,
        secondaryContainer = Sand30,
        onSecondaryContainer = Sand90,
        background = Neutral10,
        onBackground = Neutral90,
        surface = Neutral10,
        onSurface = Neutral90,
        surfaceVariant = NeutralVariant30,
        onSurfaceVariant = NeutralVariant80,
        outline = NeutralVariant50,
    )

/**
 * The app theme: Material 3 with dynamic color on Android 12+ and the branded palette elsewhere.
 * Light or dark follows the system setting.
 */
@Composable
fun PackingListTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                DarkColors
            }

            else -> {
                LightColors
            }
        }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

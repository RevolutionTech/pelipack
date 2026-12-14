package com.revolutiontech.pelipack.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertWithMessage
import kotlin.math.pow
import org.junit.Test

/**
 * Product spec B-5: every text and icon color pair in both brand schemes meets WCAG AA. Coral is
 * too light for text on cream, so this fails the build if a generated or hand-picked tone slips.
 */
class ColorContrastTest {
    @Test
    fun `B5 text pairs reach 4_5 to 1 in light and dark`() {
        forBothSchemes { scheme -> textPairs(scheme) }
    }

    private fun textPairs(scheme: ColorScheme): List<Triple<String, Color, Color>> {
        val surfaces = listOf(
            scheme.surface, scheme.background, scheme.surfaceBright, scheme.surfaceDim,
            scheme.surfaceContainerLowest, scheme.surfaceContainerLow, scheme.surfaceContainer,
            scheme.surfaceContainerHigh, scheme.surfaceContainerHighest,
        )
        return buildList {
            add(Triple("onPrimary / primary", scheme.onPrimary, scheme.primary))
            add(Triple("onPrimaryContainer / primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer))
            add(Triple("onSecondary / secondary", scheme.onSecondary, scheme.secondary))
            add(
                Triple(
                    "onSecondaryContainer / secondaryContainer",
                    scheme.onSecondaryContainer,
                    scheme.secondaryContainer,
                ),
            )
            add(Triple("onTertiary / tertiary", scheme.onTertiary, scheme.tertiary))
            add(
                Triple(
                    "onTertiaryContainer / tertiaryContainer",
                    scheme.onTertiaryContainer,
                    scheme.tertiaryContainer,
                ),
            )
            add(Triple("onError / error", scheme.onError, scheme.error))
            add(Triple("onErrorContainer / errorContainer", scheme.onErrorContainer, scheme.errorContainer))
            add(Triple("inverseOnSurface / inverseSurface", scheme.inverseOnSurface, scheme.inverseSurface))
            add(Triple("onSurfaceVariant / surfaceVariant", scheme.onSurfaceVariant, scheme.surfaceVariant))
            surfaces.forEachIndexed { i, surface ->
                add(Triple("onSurface / surface #$i", scheme.onSurface, surface))
                add(Triple("onSurfaceVariant / surface #$i", scheme.onSurfaceVariant, surface))
                // Text drawn in an accent color: text buttons, the To do heading, quantities.
                add(Triple("primary / surface #$i", scheme.primary, surface))
                add(Triple("tertiary / surface #$i", scheme.tertiary, surface))
            }
        }
    }

    @Test
    fun `B5 icon and outline pairs reach 3 to 1`() {
        forBothSchemes(minimum = 3.0) { scheme ->
            listOf(
                Triple("outline / surface", scheme.outline, scheme.surface),
                Triple("tertiary / surfaceContainerHigh", scheme.tertiary, scheme.surfaceContainerHigh),
                Triple("primary / surfaceContainerHighest", scheme.primary, scheme.surfaceContainerHighest),
            )
        }
    }

    @Test
    fun `B4 the light scheme uses the logo's exact navy, coral and cream`() {
        assertWithMessage("primary").that(PelipackLightColors.primary).isEqualTo(Color(0xFF142840))
        assertWithMessage("surface").that(PelipackLightColors.surface).isEqualTo(Color(0xFFF8F4EB))
        assertWithMessage("tertiaryContainer").that(PelipackLightColors.tertiaryContainer)
            .isEqualTo(Color(0xFFFC6B5A))
    }

    private fun forBothSchemes(minimum: Double = 4.5, pairs: (ColorScheme) -> List<Triple<String, Color, Color>>) {
        val failures = listOf("light" to PelipackLightColors, "dark" to PelipackDarkColors).flatMap { (name, scheme) ->
            pairs(scheme).mapNotNull { (label, foreground, background) ->
                val ratio = contrast(foreground, background)
                if (ratio >= minimum) null else "$name $label: ${"%.2f".format(ratio)}:1"
            }
        }
        assertWithMessage("Pairs below $minimum:1").that(failures).isEmpty()
    }

    /** WCAG 2.x contrast ratio. */
    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }
}

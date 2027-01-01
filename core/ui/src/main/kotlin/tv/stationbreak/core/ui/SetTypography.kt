// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography

private fun TextStyle.inUi(): TextStyle = copy(fontFamily = SetType.Ui)

private fun TextStyle.inJost(): TextStyle = copy(fontFamily = SetType.Jost)

/**
 * The theme's type scale in the set's faces (SPEC §2.2): sizes and weights as [base] has them, Jost for the screen
 * and display titles and `titleLarge`, Plus Jakarta Sans for everything else.
 */
fun setTypography(base: Typography): Typography =
    Typography(
        displayLarge = base.displayLarge.inJost(),
        displayMedium = base.displayMedium.inJost(),
        displaySmall = base.displaySmall.inJost(),
        headlineLarge = base.headlineLarge.inJost(),
        headlineMedium = base.headlineMedium.inJost(),
        headlineSmall = base.headlineSmall.inJost(),
        titleLarge = base.titleLarge.inJost(),
        titleMedium = base.titleMedium.inUi(),
        titleSmall = base.titleSmall.inUi(),
        bodyLarge = base.bodyLarge.inUi(),
        bodyMedium = base.bodyMedium.inUi(),
        bodySmall = base.bodySmall.inUi(),
        labelLarge = base.labelLarge.inUi(),
        labelMedium = base.labelMedium.inUi(),
        labelSmall = base.labelSmall.inUi(),
    )

/** [content] with the theme's type in the set's faces, for a screen whose text is written against the theme. */
@Composable
fun ProvideSetTypography(content: @Composable () -> Unit) =
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = setTypography(MaterialTheme.typography),
        content = content,
    )

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import org.junit.Assert.assertTrue
import org.junit.Test

/** No slot of the app's typography is set under the type scale's floor (#567). */
class TypeScaleTest {
    @Test
    fun everyTypographySlotIsAtLeastTheFloor() {
        val sizes =
            with(StationBreakTypography) {
                listOf(displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall) +
                    listOf(titleLarge, titleMedium, titleSmall, bodyLarge, bodyMedium, bodySmall) +
                    listOf(labelLarge, labelMedium, labelSmall)
            }.map { it.fontSize.value }
        assertTrue("$sizes", sizes.all { it >= TypeScale.Min.value })
    }
}

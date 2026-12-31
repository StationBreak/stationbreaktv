// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No slot of the app's typography is set under the legacy 16 sp minimum until its screens migrate (#567). The set's two
 * floors are 12 and 14.
 */
class TypeScaleTest {
    @Test
    fun everyTypographySlotIsAtLeastTheLegacyMinimum() {
        val sizes =
            with(StationBreakTypography) {
                listOf(displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall) +
                    listOf(titleLarge, titleMedium, titleSmall, bodyLarge, bodyMedium, bodySmall) +
                    listOf(labelLarge, labelMedium, labelSmall)
            }.map { it.fontSize.value }
        assertTrue("$sizes", sizes.all { it >= TypeScale.LegacyMin.value })
    }

    @Test
    fun theSetHasAFloorForLabelsAndAMinimumForSentences() {
        assertEquals(12f, TypeScale.Floor.value, 0f)
        assertEquals(14f, TypeScale.Min.value, 0f)
        assertTrue(TypeScale.Floor.value < TypeScale.Min.value && TypeScale.Min.value < TypeScale.LegacyMin.value)
    }
}

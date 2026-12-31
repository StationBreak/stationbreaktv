// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The set's tokens match SPEC §2.1 / §2.5 and keep the contrast the spec states. */
class SetColorsTest {
    @Test
    fun focusAmberIsTheSpecsInBothAppearances() {
        assertEquals(Color(0xFFFFB838), SetColors.Night.focusAmber)
        assertEquals(Color(0xFFB86A00), SetColors.Day.focusAmber)
        assertEquals(0.18f, SetColors.Night.focusFill.alpha, 0.005f)
        assertEquals(0.16f, SetColors.Day.focusFill.alpha, 0.005f)
        assertEquals(Color(0xFFFFB838), SetColors.Night.focusFill.copy(alpha = 1f))
        assertEquals(Color(0xFFB86A00), SetColors.Day.focusFill.copy(alpha = 1f))
    }

    @Test
    fun theFocusOutlineIsTwoDpInBothAppearances() {
        assertEquals(2f, SetFocus.OutlineWidth.value, 0f)
        assertEquals(1f, SetFocus.SCALE, 0f)
    }

    @Test
    fun focusAndTextHoldTheirContrastOnThePanel() {
        for ((name, c) in listOf("night" to SetColors.Night, "day" to SetColors.Day)) {
            assertContrastAtLeast(3.0, c.focusAmber, c.panel, "$name focus outline on panel")
            assertContrastAtLeast(3.0, c.focusAmber, c.chassis, "$name focus outline on chassis")
            assertContrastAtLeast(4.5, c.textPrimary, c.panel, "$name primary text on panel")
            assertContrastAtLeast(4.5, c.textSecondary, c.panel, "$name secondary text on panel")
            assertContrastAtLeast(3.0, c.jadeProgress, c.panel, "$name progress on panel")
        }
        // The spec's day figures, against the day panel #EBF4F0.
        assertTrue(contrastRatio(SetColors.Day.focusAmber, SetColors.Day.panel) >= 3.6)
        assertTrue(contrastRatio(SetColors.Day.jadeProgress, SetColors.Day.panel) >= 3.9)
    }

    @Test
    fun mutedTextIsSeventyTwoPercentOfPrimary() {
        for (c in listOf(SetColors.Night, SetColors.Day)) {
            assertEquals(0.72f, c.textMuted72.alpha, 0.005f)
            assertEquals(c.textPrimary.red, c.textMuted72.red, 0.01f)
            assertEquals(c.textPrimary.green, c.textMuted72.green, 0.01f)
            assertEquals(c.textPrimary.blue, c.textMuted72.blue, 0.01f)
        }
    }

    @Test
    fun theRimGradientHasTheFiveSpecStops() {
        assertEquals(listOf(0f, 0.18f, 0.54f, 0.88f, 1f), JADE_RIM_STOPS.map { it.first })
        assertEquals(Color(0xFF8DF3D8), JADE_RIM_STOPS.first().second)
        assertEquals(Color(0xFF073128), JADE_RIM_STOPS.last().second)
    }
}

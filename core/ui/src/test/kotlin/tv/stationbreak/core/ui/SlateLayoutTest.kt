// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SlateLayoutTest {
    @Test
    fun aSlatesTextStopsTwentyFourDpInsideTheOpeningsRightEdge() {
        // The opening is x 52.2 to 1707.8 px in the tube (1760 px): 40 + 853.9 dp on the screen, less 24 dp.
        assertEquals(869.9f, SlateLayout.TextRight.value, 0.01f)
        val openingRight = SlateLayout.TubeX.value + (TubeKind.Slate.openingX + TubeKind.Slate.openingWidth) / 2f
        assertEquals(24f, openingRight - SlateLayout.TextRight.value, 0.01f)
    }

    @Test
    fun theTextColumnIsInsideTheSafeAreaAtTheDefaultFit() {
        // The safe area's right edge (912 dp) is past the opening, so the opening is what sets the column's end.
        assertTrue(SlateLayout.TextRight.value < 912f)
    }
}

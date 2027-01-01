// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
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

    @Test
    fun theSignOffRowIsFlushWithTheTubeOnEdgeAndKeepsTheSafeInsetOnSafe() {
        val screen = DpSize(960.dp, 540.dp)
        // Edge's own inset is 14.4 dp: the row takes the tube's 40 dp, so the clock ends at 920, as the tube does.
        val edge = SlateLayout.signOffSpan(screen, ScreenFit.Edge)
        assertEquals(40f, edge.left.value, 0.01f)
        assertEquals(920f, edge.right.value, 0.01f)
        // Safe's 48 dp is already past the tube's.
        val safe = SlateLayout.signOffSpan(screen, ScreenFit.Safe)
        assertEquals(48f, safe.left.value, 0.01f)
        assertEquals(912f, safe.right.value, 0.01f)
        // Vertically the same in both: 485 dp down, 31 dp tall.
        for (row in listOf(edge, safe)) {
            assertEquals(485f, row.top.value, 0.01f)
            assertEquals(516f, row.bottom.value, 0.01f)
        }
    }
}

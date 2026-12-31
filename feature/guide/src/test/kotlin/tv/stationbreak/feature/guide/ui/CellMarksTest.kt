// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.ui.ScreenLayout

/**
 * What a cell draws over its fill (spec 17): the focus ring and the chevrons. On the reference screen the time columns
 * are 696 dp for 120 minutes (the 168 dp channel column comes out of the 864 dp safe width), 5.8 dp a minute, and every
 * cell is inset 0.5 dp, so its own coordinates run from 0 to its width less 1 dp.
 */
class CellMarksTest {
    private val screen = DpSize(960.dp, 540.dp)
    private val geometry = GuideGeometry(screen, ScreenLayout.pictureRect(ScreenLayout.safeArea(screen)))
    private val minute = 60_000L

    // The width of [minutes] on the reference screen: the 864 dp safe width less the 168 dp column is 696 dp for
    // 120 minutes.
    private fun wide(minutes: Int): Dp = (696f * minutes / 120).dp

    private val origin = 1_700_000_000_000L - 1_700_000_000_000L % (30 * minute)

    private fun place(
        fromMin: Long,
        toMin: Long,
    ) = CellPlace(origin + fromMin * minute, origin + toMin * minute, origin, geometry)

    private fun at(min: Long) = origin + min * minute

    // Widths come from float arithmetic: equal to a hundredth of a dp.
    private fun assertDp(
        expected: Dp,
        actual: Dp,
    ) = assertEquals(expected.value, actual.value, 0.01f)

    @Test
    fun aFocusedCellThatRunsPastTheRightEdgeHasItsRingClosedThereAndNoChevron() {
        // From 90 to 150 minutes with the viewport on 0 to 120: 30 minutes (195 dp) of it show.
        val cell = place(90, 150)
        val focused = cell.marks(at(0), focused = true)
        val ring = checkNotNull(focused.ring)
        assertDp(0.dp, ring.start)
        // The fill runs on past the viewport's edge to the screen's, as the cell's surface does; its text and chevron
        // stay inside the safe area.
        assertDp(wide(30) + geometry.bleed - 0.5.dp, ring.endInclusive)
        // The ring owns that edge: no "›" inside it.
        assertFalse(focused.later)

        val plain = cell.marks(at(0), focused = false)
        assertNull(plain.ring)
        assertTrue(plain.later)
    }

    @Test
    fun aFocusedCellThatBeganBeforeTheLeftEdgeHasItsRingClosedThereAndNoChevron() {
        // From 0 to 60 minutes with the viewport scrolled to 30: its second half (195 to 390 dp) shows.
        val cell = place(0, 60)
        val focused = cell.marks(at(30), focused = true)
        val ring = checkNotNull(focused.ring)
        assertDp(wide(30) - 0.5.dp, ring.start)
        assertDp(wide(60) - 1.dp, ring.endInclusive)
        assertFalse(focused.earlier)
        assertTrue(cell.marks(at(30), focused = false).earlier)
    }

    @Test
    fun aFocusedCellInsideTheViewportHasItsRingAllRound() {
        val ring = checkNotNull(place(30, 60).marks(at(0), focused = true).ring)
        assertDp(0.dp, ring.start)
        assertDp(wide(30) - 1.dp, ring.endInclusive)
    }

    @Test
    fun aLongCellScrolledToASliverIsCompactThere() {
        // From 0 to 33 minutes, with the viewport scrolled to 30: 3 minutes (19.5 dp) of it show, too few for a title.
        val cell = place(0, 33)
        assertFalse(cell.compactIn(at(0)))
        assertTrue(cell.compactIn(at(30)))
        assertEquals(CellMarks(ring = null, earlier = false, later = false), cell.marks(at(30), false))
        // At its full width it has its title and its chevron as before.
        assertTrue(place(0, 150).marks(at(0), false).later)
    }

    @Test
    fun aCellWithRoomForItsTitleIsNotCompact() {
        // 9 minutes is 52.2 dp, over the 48 dp least that has a title; 8 minutes (46.4 dp) is compact.
        assertFalse(place(60, 69).compactIn(at(60)))
        assertTrue(place(60, 68).compactIn(at(60)))
        // A long cell scrolled so 5 minutes (29 dp) of it show is compact there: no title, and no "…" either.
        assertTrue(place(0, 35).compactIn(at(30)))
        assertFalse(place(0, 35).compactIn(at(20)))
    }

    @Test
    fun aCompactCellDrawsNothingButItsFill() {
        // Five minutes, and a 4-minute sliver at the left edge: no text, no tick, no chevrons; the gap between cells
        // is their divider.
        assertEquals(CellMarks(ring = null, earlier = false, later = false), place(70, 75).marks(at(0), false))
        assertEquals(CellMarks(ring = null, earlier = false, later = false), place(-26, 4).marks(at(0), false))
    }

    @Test
    fun aCellUnder56DpInsideWritesDotsInPlaceOfATitleAndOneAbove56DoesNot() {
        // 5.8 dp a minute: 9 minutes is 52.2 dp and 10 is 58 dp, which is 57 inside its 0.5 dp insets.
        assertTrue(place(0, 9).dots)
        assertFalse(place(0, 10).dots)
        // A cell too short for a title is a dotted one too (SPEC 4.1), focused or not.
        assertTrue(place(0, 5).compact && place(0, 5).dots)
    }
}

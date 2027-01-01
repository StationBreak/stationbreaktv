// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChannelDialStepTest {
    @Test
    fun aStepInTheMiddleOfTheLineupIsOneRow() {
        assertEquals(1, stepBetween(4, 5, 20))
        assertEquals(-1, stepBetween(5, 4, 20))
    }

    @Test
    fun aStepOverEitherEndOfTheLineupIsStillOneRow() {
        assertEquals(1, stepBetween(19, 0, 20))
        assertEquals(-1, stepBetween(0, 19, 20))
    }

    @Test
    fun aShortLineupDoesNotWrap() {
        assertEquals(-2, stepBetween(2, 0, 3))
    }

    @Test
    fun theFocusedRowIsTheMiddleSlotOfAFullWindowAtEitherEnd() {
        assertEquals(2, pillSlot(first = 18, focused = 0, count = 20))
        assertEquals(2, pillSlot(first = 17, focused = 19, count = 20))
        assertEquals(2, pillSlot(first = 3, focused = 5, count = 20))
    }

    @Test
    fun aShortLineupKeepsThePillOnTheFocusedRowsOwnSlot() {
        assertEquals(0, pillSlot(first = 0, focused = 0, count = 3))
        assertEquals(1, pillSlot(first = 0, focused = 1, count = 3))
        assertEquals(2, pillSlot(first = 0, focused = 2, count = 3))
    }

    @Test
    fun aRowOutOfViewHasNoPill() {
        assertNull(pillSlot(first = 0, focused = 9, count = 20))
    }
}

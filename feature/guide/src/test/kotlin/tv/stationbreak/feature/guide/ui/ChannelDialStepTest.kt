// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import org.junit.Assert.assertEquals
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
}

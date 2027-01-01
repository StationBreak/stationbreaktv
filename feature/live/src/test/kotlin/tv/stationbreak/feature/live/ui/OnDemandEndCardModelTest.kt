// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.feature.live.demand.NextOnChannel

class OnDemandEndCardModelTest {
    private val onNow = program(0, 60, 1)
    private val following = program(60, 120, 2)
    private val next = NextOnChannel(CH7, 7, "Seven", "seven", onNow, following)

    @Test
    fun `the next show to come is the up next line and the card waits for it`() {
        val card = endCardOf(next, T0 + 15 * MIN)
        assertEquals(7, card.number)
        assertEquals("Test Movie 1", card.onNow)
        assertEquals(EndCardShow("Test Movie 2", T0 + 60 * MIN), card.upNext)
    }

    @Test
    fun `the blocks show how far the show on now has gone`() {
        assertEquals(0, endCardOf(next, T0).litBlocks)
        assertEquals(3, endCardOf(next, T0 + 30 * MIN).litBlocks)
        assertEquals(6, endCardOf(next, T0 + 59 * MIN).litBlocks)
    }

    @Test
    fun `once the next show has started it is on now and nothing follows it`() {
        val card = endCardOf(next, T0 + 70 * MIN)
        assertEquals("Test Movie 2", card.onNow)
        assertNull(card.upNext)
        assertEquals(1, card.litBlocks)
    }

    @Test
    fun `an item from no channel has no lines and no blocks`() {
        val card = endCardOf(null, T0)
        assertNull(card.number)
        assertNull(card.onNow)
        assertNull(card.upNext)
        assertEquals(0, card.litBlocks)
    }

    @Test
    fun `a channel with nothing after shows on now only`() {
        val card = endCardOf(next.copy(next = null), T0 + 10 * MIN)
        assertEquals("Test Movie 1", card.onNow)
        assertNull(card.upNext)
    }
}

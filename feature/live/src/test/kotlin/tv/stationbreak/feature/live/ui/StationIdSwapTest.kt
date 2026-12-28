// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.feature.live.PromoBucket

/** #1903: a break swaps its beat in the middle only for a promoted later show, never to repeat the channel's name. */
class StationIdSwapTest {
    private val next = listOf(StationIdSlot("9:00 PM", "The General"))
    private val later = StationIdLater(PromoBucket.Tonight, StationIdSlot("10:30 PM", "Dusk"))

    private fun idOf(
        next: List<StationIdSlot> = this.next,
        later: StationIdLater? = this.later,
    ) = StationId("101", "Front Lines", markKey = null, band = StationIdBand.Adults, next = next, later = later)

    @Test
    fun aPromotedLaterShowSwapsIn() = assertTrue(idOf().swapsBeats)

    @Test
    fun nothingPromotedKeepsUpNextForTheWholeBreak() = assertFalse(idOf(later = null).swapsBeats)

    @Test
    fun nothingOnNextHasNothingToSwapFrom() = assertFalse(idOf(next = emptyList()).swapsBeats)
}

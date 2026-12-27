// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.feature.live.PromoBucket

/** Which look a station-ID bumper gets, and the stagger of the rule-frame lockup. */
class StationIdVariantTest {
    private fun id(
        number: String,
        slots: Int,
        later: Boolean = false,
        time: String = "8:00 PM",
    ) = StationId(
        channelNumber = number,
        channelName = "Front Lines",
        markKey = null,
        band = StationIdBand.Adults,
        next = List(slots) { StationIdSlot(time, "Show $it") },
        later = StationIdLater(PromoBucket.Tonight, StationIdSlot(time, "Late show")).takeIf { later },
    )

    @Test
    fun aChannelKeepsItsLookForASlot() {
        repeat(20) { n ->
            val shown = id((100 + n).toString(), 2, later = true)
            assertEquals(StationIdVariant.of(shown), StationIdVariant.of(shown.copy()))
        }
    }

    @Test
    fun theTeaserNeedsANextShowAndAPromotedOne() {
        val looks =
            (1..200).flatMap { n ->
                listOf(id(n.toString(), 0, later = true), id(n.toString(), 1), id(n.toString(), 2))
                    .map { StationIdVariant.of(it) }
            }

        assertFalse("without both a next and a later show there is no teaser", StationIdVariant.Teaser in looks)
    }

    @Test
    fun everyLookCanComeUpAndTheTeaserOnlyWithAPromotedShow() {
        val looks = (1..200).map { StationIdVariant.of(id(it.toString(), 2, later = true)) }.toSet()

        assertEquals(StationIdVariant.entries.toSet(), looks)
    }

    @Test
    fun theLockupStaggersItsDigits() {
        assertEquals(0f, digitIn(0f, 0, 3), 0f)
        assertTrue(digitIn(0.5f, 0, 3) > digitIn(0.5f, 2, 3))
        (0 until 3).forEach { assertEquals(1f, digitIn(1f, it, 3), 0f) }
    }
}

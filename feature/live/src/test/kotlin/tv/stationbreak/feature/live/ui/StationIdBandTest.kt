// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.LaterPromo
import tv.stationbreak.feature.live.NextProgram
import tv.stationbreak.feature.live.PromoBucket

class StationIdBandTest {
    @Test
    fun aChannelNumberIsInTheBandItsNumbersBelongTo() {
        assertEquals(StationIdBand.Tots, stationBandOf(10))
        assertEquals(StationIdBand.Kids, stationBandOf(40))
        assertEquals(StationIdBand.Teens, stationBandOf(70))
        assertEquals(StationIdBand.Adults, stationBandOf(120))
    }
}

class StationIdForTest {
    private val channel = ChannelTag(241, "Front Lines", "front-lines")

    private fun banner(next: NextProgram?) =
        Banner(
            number = 241,
            channelName = "Front Lines",
            label = BannerLabel.UpNext,
            title = "The General",
            info = null,
            slotStartMs = 1_000L,
            slotEndMs = 2_000L,
            joinedMs = null,
            next = next,
        )

    @Test
    fun theCardNamesTheNextTwoProgramsWithTheirTimes() {
        val id = stationIdFor(channel, banner(NextProgram("Dusk", 2_000L)), null, 1_000L) { "t$it" }

        assertEquals(listOf(StationIdSlot("t1000", "The General"), StationIdSlot("t2000", "Dusk")), id.next)
        assertEquals("241", id.channelNumber)
        assertEquals("front-lines", id.markKey)
        assertEquals(StationIdBand.Adults, id.band)
    }

    @Test
    fun withNothingNamedThereAreNoSlots() {
        assertEquals(emptyList<StationIdSlot>(), stationIdFor(channel, null, null, 0L) { "t$it" }.next)
    }

    @Test
    fun theNextShowIsWordedByTheScheduleAndNeverAsLater() {
        val at = banner(null)

        assertEquals(StationIdLead.UpNext, stationIdFor(channel, at, null, 1_000L) { "" }.lead)
        assertEquals(StationIdLead.UpNext, stationIdFor(channel, at, null, 1_000L - 60_000L) { "" }.lead)
        assertEquals(StationIdLead.UpNextAt, stationIdFor(channel, at, null, 1_000L - 60_001L) { "" }.lead)
    }

    @Test
    fun aPromotedShowKeepsItsBucketAndTime() {
        val later = LaterPromo("Dusk", 5_000L, PromoBucket.Tonight, "k")

        val id = stationIdFor(channel, banner(null), later, 1_000L) { "t$it" }

        assertEquals(StationIdLater(PromoBucket.Tonight, StationIdSlot("t5000", "Dusk")), id.later)
        assertEquals(null, stationIdFor(channel, banner(null), null, 1_000L) { "t$it" }.later)
    }
}

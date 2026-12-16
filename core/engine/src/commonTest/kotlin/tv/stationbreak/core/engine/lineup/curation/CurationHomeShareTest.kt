// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * #1462: a channel is a title's home only where it can air [HOME_SHARE_MIN_PERCENT] per cent of the title's airable
 * hours, so a few short episodes of a long-episode series do not give a runtime-capped channel the series. The rule
 * works inside the band the choice already made.
 */
class CurationHomeShareTest {
    // A series of 20 one-hour episodes. "ch-capped" is an anchor holding the first [capped] of them (as a runtime cap
    // might leave it); "ch-full" can air every episode.
    private class Capped(
        capped: Int,
        kid: Boolean = false,
        rating: String? = null,
        cappedNumber: Int = 102,
    ) {
        val lib = Library()
        val series = lib.show(eps = 20, genres = listOf("Comedy"), rating = rating)
        val episodes = lib.itemsOf(listOf(series))
        val box = idOf(0x0F00)
        val full = channel("ch-full", 150, listOf("Comedy"), episodes)
        val cappedChannel: CurationChannel

        init {
            val held = episodes.take(capped)
            lib.collections += collection(box, episodes = held.mapTo(HashSet()) { it.id })
            val anchors = listOf<Source>(Source.Collection(box))
            cappedChannel = channel("ch-capped", cappedNumber, listOf("Comedy"), held, kid = kid, anchors = anchors)
        }

        fun home() = Curation.homes(lib.snapshot(), listOf(cappedChannel, full)).homeOf(series)
    }

    @Test
    fun theThresholdIsHalfTheAirableHours() {
        assertEquals(50, HOME_SHARE_MIN_PERCENT)
    }

    @Test
    fun aChannelAiringExactlyHalfTheHoursStaysTheHome() {
        val x = Capped(capped = 10)
        assertEquals(x.cappedChannel.id, x.home())
    }

    @Test
    fun aChannelAiringJustUnderHalfLosesTheHomeToOneThatDoes() {
        val x = Capped(capped = 9)
        assertEquals(x.full.id, x.home())
        // Still an anchor channel with its own episodes as guest candidates: the title is only homed elsewhere.
        val pools = Curation.pools(x.lib.snapshot(), listOf(x.cappedChannel, x.full))
        assertEquals(20, pools.getValue(x.full.id).items.count { it.groupId == x.series })
    }

    @Test
    fun withNoChannelAbleToAirHalfTheOriginalHomeStands() {
        val lib = Library()
        val s = lib.show(eps = 18, genres = listOf("Comedy"))
        val eps = lib.itemsOf(listOf(s))
        val box = idOf(0x0F00)
        lib.collections += collection(box, episodes = eps.take(6).mapTo(HashSet()) { it.id })
        val anchor = channel("ch-a", 102, listOf("Comedy"), eps.take(6), anchors = listOf(Source.Collection(box)))
        val b = channel("ch-b", 150, listOf("Comedy"), eps.drop(6).take(6))
        val c = channel("ch-c", 160, listOf("Comedy"), eps.drop(12))
        assertEquals(anchor.id, Curation.homes(lib.snapshot(), listOf(anchor, b, c)).homeOf(s))
    }

    @Test
    fun aTitleNeverLeavesItsBandForTheShare() {
        // A kids channel (22) airs 9 of 20 hours of a TV-Y show; a 100+ channel airs all 20. The kids channel keeps it:
        // the share rule works inside the band (family-band routing is not for it to override).
        val x = Capped(capped = 9, kid = true, rating = "TV-Y", cappedNumber = 22)
        assertEquals(x.cappedChannel.id, x.home())
    }

    @Test
    fun aKidsChannelMovesTheTitleToAnotherKidsChannelThatAirsEnough() {
        val lib = Library()
        val s = lib.show(eps = 20, genres = listOf("Comedy"), rating = "TV-Y")
        val eps = lib.itemsOf(listOf(s))
        val box = idOf(0x0F00)
        lib.collections += collection(box, episodes = eps.take(9).mapTo(HashSet()) { it.id })
        val anchors = listOf<Source>(Source.Collection(box))
        val small = channel("ch-small", 22, listOf("Comedy"), eps.take(9), kid = true, anchors = anchors)
        val big = channel("ch-big", 24, listOf("Comedy"), eps, kid = true)
        val grownUp = channel("ch-grown", 150, listOf("Comedy"), eps)
        assertEquals(big.id, Curation.homes(lib.snapshot(), listOf(small, big, grownUp)).homeOf(s))
    }
}

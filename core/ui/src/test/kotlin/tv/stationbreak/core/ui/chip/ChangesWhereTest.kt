// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** The "where is it now" lines of a Lineup changes row (#1627): carried by and next airing, as separate answers. */
class ChangesWhereTest {
    private val copy =
        object : WhereCopy {
            override val offAir = "off"
            override val nowhere = "nowhere"
            override val notScheduled = "not yet"

            override fun channel(
                number: Int,
                name: String,
            ) = "$number $name"

            override fun on(channels: String) = "on $channels"

            override fun onMore(
                channels: String,
                more: Int,
            ) = "on $channels +$more"

            override fun next(
                time: String,
                channel: String,
            ) = "next $time $channel"

            override fun onNow(channel: String) = "now $channel"
        }
    private val zone = ZoneId.of("UTC")
    private val retro = ChangeChannel(12, "Retro")
    private val movies = ChangeChannel(40, "Movies")

    // 2026-10-19T20:00:00Z, a Monday.
    private val eight = 1_792_440_000_000L

    private fun row(
        what: ChangeWhat = ChangeWhat.Moved,
        title: ChangeTitleKind = ChangeTitleKind.Movie,
        where: ChangeWhere? = null,
    ) = ChangeRow("a", title, what, ChipBand.Kids, "A", null, where)

    private fun lines(row: ChangeRow) = ChangesWhere.lines(row, copy, zone, is24h = true)

    @Test
    fun aHiddenTitleIsOffTheAir_withNoChannel() {
        val where = ChangeWhere(listOf(retro), null)

        assertEquals(listOf("off"), lines(row(ChangeWhat.Hidden, where = where)))
        assertEquals(listOf("off"), lines(row(ChangeWhat.HiddenMarkedExplicit, where = null)))
    }

    @Test
    fun aGoneTitleSaysNothing() {
        assertTrue(lines(row(title = ChangeTitleKind.Gone, where = ChangeWhere(emptyList(), null))).isEmpty())
    }

    @Test
    fun aTitleNoChannelCarriesSaysSo() {
        assertEquals(listOf("nowhere"), lines(row(where = ChangeWhere(emptyList(), null))))
    }

    @Test
    fun anUnreadAnswerSaysNothing() {
        assertTrue(lines(row(where = null)).isEmpty())
    }

    @Test
    fun aCarriedTitleWithNoAiringIsNotOnTheScheduleYet() {
        assertEquals(listOf("on 12 Retro", "not yet"), lines(row(where = ChangeWhere(listOf(retro), null))))
    }

    @Test
    fun carriedAndNextAreTwoLines() {
        val where = ChangeWhere(listOf(retro, movies), ChangeNext(movies, eight, onAirNow = false))

        assertEquals(listOf("on 12 Retro, 40 Movies", "next Mon 20:00 40 Movies"), lines(row(where = where)))
    }

    @Test
    fun aTitleOnAirNowSaysWhere() {
        val where = ChangeWhere(listOf(retro), ChangeNext(retro, eight, onAirNow = true))

        assertEquals(listOf("on 12 Retro", "now 12 Retro"), lines(row(where = where)))
    }

    @Test
    fun moreThanThreeChannelsAreCounted() {
        val many = (1..5).map { ChangeChannel(it, "C$it") }

        assertEquals("on 1 C1, 2 C2, 3 C3 +2", lines(row(where = ChangeWhere(many, null))).first())
    }
}

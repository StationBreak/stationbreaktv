// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OnDemandCatalog
import tv.stationbreak.core.domain.lineup.OnDemandChannel
import tv.stationbreak.core.domain.lineup.OnDemandTitle
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ResumePoint
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class OnDemandBrowseTest {
    private fun title(
        n: Int,
        kind: ScheduleItemKind = ScheduleItemKind.Movie,
        year: Int? = null,
    ) = OnDemandTitle(id(n), kind, n.toLong(), year)

    private fun channel(
        number: Int,
        vararg titles: OnDemandTitle,
    ) = OnDemandChannel(ChannelId("c$number"), number, "Ch$number", null, titles.toList())

    private val show = ScheduleItemKind.Episode

    // Tots 5 carries Bluey-ish (1, a show) and a film (2); Adults 105 carries the film (2) and a drama (3).
    private val catalog =
        OnDemandCatalog(
            channels =
                listOf(
                    channel(5, title(1, show, 2018), title(2, year = 2001)),
                    channel(105, title(3, year = 1999), title(2, year = 2001)),
                ),
            recentlyAdded = emptyList(),
        )

    private val names = mapOf(id(1) to "The Bluey Show", id(2) to "An Apple", id(3) to "Zed")
    private val genres =
        mapOf(id(1) to listOf("Kids"), id(2) to listOf("Comedy", "Family"), id(3) to listOf("Drama", "comedy"))
    private val index = BrowseIndex.of(catalog, names, genres)

    private fun titles(
        view: BrowseView,
        row: Int = 0,
    ) = index
        .state(view, null)
        .rows[row]
        .cards
        .map { it.title }

    @Test
    fun `a title on channels in two bands is in both`() {
        assertEquals(listOf("An Apple"), titles(BrowseView(BrowseMode.Movies, NumberBand.Tots)))
        val adults = BrowseView(BrowseMode.Movies, NumberBand.Adults, BrowseSort.AtoZ)
        assertEquals(listOf("An Apple", "Zed"), titles(adults))
    }

    @Test
    fun `shows and movies keep to their kind`() {
        assertEquals(listOf("The Bluey Show"), titles(BrowseView(BrowseMode.Shows)))
        assertEquals(listOf("An Apple", "Zed"), titles(BrowseView(BrowseMode.Movies, sort = BrowseSort.AtoZ)))
    }

    @Test
    fun `channels mode drops the channels outside the band and what only they carry`() {
        val ready = index.state(BrowseView(band = NumberBand.Adults), null)
        assertEquals(listOf("recent", "channel:c105"), ready.rows.map { it.key })
        assertEquals(listOf("Zed", "An Apple"), ready.rows[0].cards.map { it.title })
    }

    @Test
    fun `a genre rail counts the band, folds spellings, and lists genres with none last`() {
        val tots = index.state(BrowseView(BrowseMode.Movies, NumberBand.Tots), null)
        val counts = tots.rows.map { it.key to it.cards.size }
        assertEquals(listOf("all" to 1, "genre:Comedy" to 1, "genre:Family" to 1, "genre:Drama" to 0), counts)
    }

    @Test
    fun `sort a to z ignores a leading article`() {
        assertEquals(listOf("An Apple", "The Bluey Show", "Zed"), sortedNames(BrowseSort.AtoZ))
        assertEquals("apple", sortKey("An Apple"))
        assertEquals("bluey", sortKey("The Bluey"))
        assertEquals("cafe", sortKey("  Café"))
    }

    @Test
    fun `sort by year puts a title with no year last, then a to z`() {
        val all = arrayOf(title(1, year = 1999), title(2), title(3, year = 2010), title(4))
        val c = OnDemandCatalog(listOf(channel(5, *all)), emptyList())
        val idx = BrowseIndex.of(c, mapOf(id(1) to "B", id(2) to "Z", id(3) to "A", id(4) to "C"), emptyMap())
        val cards = idx.state(BrowseView(BrowseMode.Movies, sort = BrowseSort.YearNewest), null).rows[0].cards
        assertEquals(listOf("A", "B", "C", "Z"), cards.map { it.title })
    }

    @Test
    fun `recently added is newest first`() {
        assertEquals(listOf("Zed", "An Apple", "The Bluey Show"), sortedNames(BrowseSort.RecentlyAdded))
    }

    private fun sortedNames(sort: BrowseSort) = titles(BrowseView(BrowseMode.Channels, sort = sort))

    @Test
    fun `search ignores case and accents, puts the starts first and finds nothing for a blank`() {
        assertEquals(listOf("An Apple"), index.search("  APPLE ", BrowseSort.AtoZ).map { it.card.title })
        assertEquals(listOf("An Apple"), index.search("ápple", BrowseSort.AtoZ).map { it.card.title })
        assertEquals(listOf("The Bluey Show"), index.search("bluey", BrowseSort.AtoZ).map { it.card.title })
        assertEquals(emptyList<String>(), index.search("   ", BrowseSort.AtoZ).map { it.card.title })
        // "e" starts "Zed"? No: it starts none, so all three that contain it come in sort order.
        val withE = index.search("e", BrowseSort.AtoZ).map { it.card.title }
        assertEquals(listOf("An Apple", "The Bluey Show", "Zed"), withE)
    }

    @Test
    fun `a family cap leaves the bands above it off`() {
        assertEquals(listOf(null, NumberBand.Tots), bandsUnder(33))
        assertEquals(listOf(null, NumberBand.Tots, NumberBand.Kids), bandsUnder(66))
        assertEquals(listOf(null, NumberBand.Tots, NumberBand.Kids, NumberBand.Teens), bandsUnder(99))
        assertEquals(BrowseIndex.ALL_BANDS, bandsUnder(null))
    }

    @Test
    fun `the selected row comes back by its key, else the first`() {
        assertEquals(1, index.state(BrowseView(), "channel:c5").selected)
        assertEquals(0, index.state(BrowseView(), "channel:gone").selected)
    }

    @Test
    fun `the first channel that carries a title, in dial order`() {
        assertEquals(5, index.firstChannelOf(id(2))?.number)
        assertEquals(105, index.firstChannelOf(id(3))?.number)
        assertNull(index.firstChannelOf(id(9)))
    }

    private fun point(
        n: Int,
        position: Duration,
        runtime: Duration? = 60.minutes,
    ) = ResumePoint(ItemId(id(n).value), position, runtime)

    private val started =
        BrowseIndex.of(
            catalog,
            names,
            genres,
            listOf(
                point(3, 15.minutes),
                point(9, 15.minutes),
                point(2, 30.seconds),
                point(1, 59.minutes),
                point(2, 40.minutes, 100.minutes),
            ),
        )

    @Test
    fun `continue watching heads the channels rail with the titles in progress`() {
        val ready = started.state(BrowseView(sort = BrowseSort.AtoZ), null)
        assertEquals(listOf("continue", "recent", "channel:c5", "channel:c105"), ready.rows.map { it.key })
        assertEquals(listOf("An Apple", "Zed"), ready.rows[0].cards.map { it.title })
    }

    @Test
    fun `a title not started, nearly finished or not in the catalog is left out, and minutes left are counted`() {
        val progress = started.state(BrowseView(), null).progress
        assertEquals(setOf(id(2), id(3)), progress.keys)
        assertEquals(45, progress[id(3)]?.minutesLeft)
        assertEquals(60, progress[id(2)]?.minutesLeft)
    }

    @Test
    fun `the band filters continue watching and a title with none started has no row`() {
        val tots = started.state(BrowseView(band = NumberBand.Tots), null)
        assertEquals(
            listOf("An Apple"),
            tots.rows
                .first { it.key == "continue" }
                .cards
                .map { it.title },
        )
        val keys = index.state(BrowseView(), null).rows.map { it.key }
        assertEquals(listOf("recent", "channel:c5", "channel:c105"), keys)
    }
}

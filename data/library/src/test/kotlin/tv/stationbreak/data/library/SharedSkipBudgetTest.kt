// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.PagedMediaServer
import tv.stationbreak.core.domain.SeriesSource
import tv.stationbreak.core.domain.SyncFailure
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.data.library.SyncWorld.session
import tv.stationbreak.data.library.SyncWorld.shows
import kotlin.time.Duration.Companion.hours

/**
 * Issue 280: a series entry that will not decode is skipped like an item, and both count against the one
 * `maxSkippedItems` budget of a run. Two bad items and two bad series are four skips: a budget of three fails the run,
 * a budget of four does not (the items alone, or the series alone, would fit in three).
 */
class SharedSkipBudgetTest {
    private val clock = FakeClock()
    private val repository = TestLibraries.inMemory(clock)
    private val episodes = SyncWorld.source("e", 50, SHOWS)
    private val seriesSource = SeriesSource((1..20).map { series(seriesId(it)) }.toMutableList())
    private val server = PagedMediaServer(listOf(shows), mapOf(SHOWS to episodes))

    private val badItems = setOf(SyncWorld.item("e", 7, SHOWS).id, SyncWorld.item("e", 31, SHOWS).id)
    private val badSeries = setOf(ItemId("s004"), ItemId("s015"))

    init {
        server.seriesSources[SHOWS] = seriesSource
    }

    private fun seriesId(n: Int) = "s%03d".format(java.util.Locale.ROOT, n)

    @After
    fun close() = repository.close()

    private suspend fun firstSync(maxSkipped: Int): SyncOutcome {
        repository.useAccount(ALICE)
        return SyncWorld.engine(repository, server, clock, maxSkipped = maxSkipped).run(session, ALICE, setOf(SHOWS))
    }

    // A first sync with nothing malformed, then the four entries saved since it and malformed.
    private suspend fun incremental(maxSkipped: Int): SyncOutcome {
        assertEquals(SyncOutcome.Completed, firstSync(LibraryPass.MAX_SKIPPED_ITEMS))
        clock.instant += 1.hours
        badItems.forEach { episodes.saved[it] = clock.instant }
        badSeries.forEach { seriesSource.saved[it] = clock.instant }
        server.malformed = badItems + badSeries
        val engine = StayCurrentEngine(repository, server, clock, pageSize = 100, maxSkippedItems = maxSkipped)
        return engine.incremental(session, ALICE, setOf(SHOWS)).outcome
    }

    @Test
    fun theFirstSyncFailsWhenItemAndSeriesSkipsTogetherPassTheBudget() =
        runBlocking {
            server.malformed = badItems + badSeries

            assertEquals(SyncOutcome.Failed(SyncFailure.Server), firstSync(maxSkipped = 3))
        }

    @Test
    fun theFirstSyncCompletesWhenItemAndSeriesSkipsTogetherFitTheBudget() =
        runBlocking {
            server.malformed = badItems + badSeries

            assertEquals(SyncOutcome.Completed, firstSync(maxSkipped = 4))
            assertEquals(48, repository.currentRows(ALICE).size)
            assertEquals(18, repository.currentSeries(ALICE).size)
        }

    @Test
    fun theIncrementalPassFailsWhenItemAndSeriesSkipsTogetherPassTheBudget() =
        runBlocking {
            assertEquals(SyncOutcome.Failed(SyncFailure.Server), incremental(maxSkipped = 3))
        }

    @Test
    fun theIncrementalPassCompletesWhenItemAndSeriesSkipsTogetherFitTheBudget() =
        runBlocking {
            assertEquals(SyncOutcome.Completed, incremental(maxSkipped = 4))
        }
}

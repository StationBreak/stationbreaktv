// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.PagedMediaServer
import tv.stationbreak.core.domain.SeriesSource
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.SyncFailure
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryItemsPage
import tv.stationbreak.core.model.SeriesPage
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.library.SyncWorld.movies
import tv.stationbreak.data.library.SyncWorld.session
import tv.stationbreak.data.library.SyncWorld.shows
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The page walks of the stay-current engine end for a server that never ends a listing (#465): past the first total
 * plus a page, or past the fixed request cap when the total is false, and the pass fails instead of running until
 * WorkManager's window ends it. [Endless] hands out the same real pages again and again, so every page decodes.
 */
class WalkGuardTest {
    private val clock = FakeClock()
    private val repository = TestLibraries.inMemory(clock)
    private val chosen = setOf(MOVIES, SHOWS)
    private val films = SyncWorld.source("m", 30)
    private val episodes = SyncWorld.source("e", 20, SHOWS)
    private val honest =
        PagedMediaServer(listOf(movies, shows), mapOf(MOVIES to films, SHOWS to episodes)).also {
            it.seriesSources[SHOWS] = SeriesSource(mutableListOf(series("s1", "TV-G"), series("s2", "TV-G")))
        }

    @After
    fun close() = repository.close()

    /**
     * [honest] with its listings made endless: page 0 says [claimedTotal], and every page repeats the real ones,
     * whatever was asked since.
     */
    private inner class Endless(
        private val claimedTotal: Int?,
        private val items: Boolean = true,
        private val series: Boolean = true,
    ) : MediaServer by honest {
        override suspend fun libraryItems(
            session: Session,
            library: Library,
            startIndex: Int,
            limit: Int,
            changedSince: Instant?,
        ): ServerResult<LibraryItemsPage> {
            if (!items) return honest.libraryItems(session, library, startIndex, limit, changedSince)
            return honest.libraryItems(session, library, startIndex % REAL, limit, null).map {
                LibraryItemsPage(startIndex, claimedTotal.takeIf { startIndex == 0 }, it.items)
            }
        }

        override suspend fun librarySeries(
            session: Session,
            library: Library,
            startIndex: Int,
            limit: Int,
            changedSince: Instant?,
        ): ServerResult<SeriesPage> {
            if (!series) return honest.librarySeries(session, library, startIndex, limit, changedSince)
            return honest.librarySeries(session, library, startIndex % SERIES, limit, null).map {
                SeriesPage(startIndex, claimedTotal.takeIf { startIndex == 0 }, it.series)
            }
        }
    }

    private suspend fun firstSyncDone() {
        repository.useAccount(ALICE)
        assertEquals(SyncOutcome.Completed, SyncWorld.engine(repository, honest, clock).run(session, ALICE, chosen))
        honest.calls.clear()
        clock.instant += 1.hours
    }

    private fun engine(
        server: MediaServer,
        maxWalkRequests: Int = WALK_REQUESTS_MAX,
    ) = StayCurrentEngine(repository, server, clock, pageSize = 10, maxWalkRequests = maxWalkRequests)

    private fun itemCalls() = honest.calls.count { !it.series }

    private fun seriesCalls() = honest.calls.count { it.series }

    @Test
    fun anItemListingPastItsFirstTotalPlusAPageFailsThePass() =
        runBlocking {
            firstSyncDone()

            val result = engine(Endless(claimedTotal = REAL, series = false)).incremental(session, ALICE, chosen)

            assertEquals(SyncOutcome.Failed(SyncFailure.Server), result.outcome)
            // Asks at 0, 10, 20 and 30 (the total) and 40 (one page past it), and no further.
            assertEquals(5, itemCalls())
        }

    @Test
    fun aFalseTotalIsStoppedByTheRequestCap() =
        runBlocking {
            firstSyncDone()

            val server = Endless(Int.MAX_VALUE, series = false)

            val result = engine(server, maxWalkRequests = 20).incremental(session, ALICE, chosen)

            assertEquals(SyncOutcome.Failed(SyncFailure.Server), result.outcome)
            assertEquals(20, itemCalls())
        }

    @Test
    fun aListingWithNoTotalIsStoppedByTheRequestCap() =
        runBlocking {
            firstSyncDone()

            val result = engine(Endless(null, series = false), maxWalkRequests = 15).incremental(session, ALICE, chosen)

            assertEquals(SyncOutcome.Failed(SyncFailure.Server), result.outcome)
            assertEquals(15, itemCalls())
        }

    @Test
    fun aSeriesListingThatNeverEndsFailsThePassToo() =
        runBlocking {
            firstSyncDone()

            val result = engine(Endless(SERIES, items = false)).incremental(session, ALICE, chosen)

            assertEquals(SyncOutcome.Failed(SyncFailure.Server), result.outcome)
            // A couple of series a page: it stops a page or so past the total, not at the end of time.
            assertTrue(seriesCalls() in 2..8)
        }

    @Test
    fun theBackfillIsGuardedToo() =
        runBlocking {
            firstSyncDone()
            repository.dao.ensureMetaRow(ALICE.server.value, ALICE.user.value, clock.nowMs)
            repository.dao.setBackfillPending(ALICE.server.value, ALICE.user.value, true)

            val result = engine(Endless(REAL, series = false)).backfill(session, ALICE, chosen)

            assertEquals(SyncOutcome.Failed(SyncFailure.Server), result.outcome)
            assertEquals(5, itemCalls())
        }

    @Test
    fun anHonestLibraryOfAnySizeUnderTheCapStillCompletes() =
        runBlocking {
            firstSyncDone()

            val result = engine(honest, maxWalkRequests = 10).incremental(session, ALICE, chosen)

            assertEquals(SyncOutcome.Completed, result.outcome)
        }

    private companion object {
        const val REAL = 30
        const val SERIES = 2
    }
}

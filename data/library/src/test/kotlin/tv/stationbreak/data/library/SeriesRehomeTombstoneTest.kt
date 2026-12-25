// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.model.ItemId

/**
 * Unticking a library re-homes its series row to a staying library that names it (#651). A live episode wins, as it
 * always did; failing that, a tombstoned episode of a staying library still names the series, because an as-of read of
 * that episode needs the series row. A series no staying row names goes with the cascade. Invented libraries only.
 */
class SeriesRehomeTombstoneTest {
    private val clock = FakeClock()
    private val repository = TestLibraries.inMemory(clock, signedIn = listOf(ALICE))
    private val show = hexId(0x5E01)

    @After
    fun close() = repository.close()

    private suspend fun select(keep: Set<ItemId>) = repository.applySelection(ALICE, keep, nowMs = clock.nowMs)

    private suspend fun ownerOfShow() = repository.currentSeries(ALICE).find { it.seriesId == show }?.libraryId

    @Test
    fun seriesNamedOnlyByATombstonedEpisodeMovesAndIsReadAsOf() =
        runBlocking {
            select(setOf(MOVIES, SHOWS))
            repository.putSeries(ALICE, MOVIES, series(show, rating = "PG"))
            repository.put(ALICE, SHOWS, sepisode(1, show))
            clock.stepMs(10_000)
            val before = clock.nowMs
            clock.stepMs(10_000)
            repository.tombstone(ALICE, listOf(ItemId(hexId(1))))

            select(setOf(SHOWS))

            assertEquals(SHOWS.value, ownerOfShow())
            val snapshot = repository.ruleSnapshot(ALICE, setOf(SHOWS), at(before))
            assertEquals("PG", snapshot.series.getValue(canon(0x5E01)).officialRating)
        }

    @Test
    fun liveEpisodeInALargerLibraryStillBeatsATombstoneInASmallerOne() =
        runBlocking {
            select(setOf(MOVIES, SHOWS, MORE))
            repository.putSeries(ALICE, MOVIES, series(show))
            repository.put(ALICE, SHOWS, sepisode(1, show))
            repository.put(ALICE, MORE, sepisode(2, show))
            repository.tombstone(ALICE, listOf(ItemId(hexId(1))))

            select(setOf(SHOWS, MORE))

            assertEquals(MORE.value, ownerOfShow())
        }

    @Test
    fun liveEpisodesGoToTheSmallestStayingLibrary() =
        runBlocking {
            select(setOf(MOVIES, SHOWS, MORE))
            repository.putSeries(ALICE, MOVIES, series(show))
            repository.put(ALICE, SHOWS, sepisode(1, show))
            repository.put(ALICE, MORE, sepisode(2, show))

            select(setOf(SHOWS, MORE))

            assertEquals(SHOWS.value, ownerOfShow())
        }

    @Test
    fun seriesNamedByNoStayingRowIsDeleted() =
        runBlocking {
            select(setOf(MOVIES, SHOWS))
            repository.putSeries(ALICE, MOVIES, series(show))
            repository.put(ALICE, SHOWS, sitem(1, library = SHOWS))

            select(setOf(SHOWS))

            assertNull(ownerOfShow())
        }
}

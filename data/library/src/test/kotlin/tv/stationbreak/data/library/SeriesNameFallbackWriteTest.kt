// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.SeriesInfo
import kotlin.time.Instant

/**
 * #607: the server's own series name is display only. When a page holding an existing row is written (a first sync,
 * rewalk or backfill, or the server re-saving the item), the row gets it, and that write is no new
 * version and does not move the content generation: nothing a schedule or a rule reads has changed.
 */
class SeriesNameFallbackWriteTest {
    private val clock = FakeClock()
    private val repository = TestLibraries.inMemory(clock)

    @After
    fun close() = repository.close()

    @Test
    fun aLaterWriteFillsTheSeriesNameWithoutMakingAVersionOrMovingTheGeneration() =
        runBlocking {
            repository.applySelection(ALICE, setOf(MOVIES), nowMs = 0)
            repository.put(ALICE, MOVIES, sitem(1))
            val before = repository.currentRows(ALICE).single()
            assertEquals(null, before.seriesName)
            val generation = repository.contentGeneration(ALICE)
            clock.stepMs(10_000)

            repository.put(ALICE, MOVIES, sitem(1).copy(seriesName = "Invented Show"))

            val after = repository.currentRows(ALICE).single()
            assertEquals("Invented Show", after.seriesName)
            assertTrue("no version is made", repository.versions(ALICE).isEmpty())
            assertEquals("the schedule stamp stays", before.seenFromMs, after.seenFromMs)
            assertEquals("the generation stays", generation, repository.contentGeneration(ALICE))
        }

    @Test
    fun anEpisodeOfAHeldSeries_takesANewName_withTheSameRuleSnapshot_andTheSameNameAgainIsUnchanged() =
        runBlocking {
            repository.applySelection(ALICE, setOf(MOVIES), nowMs = 0)
            val show = ItemId(hexId(900))
            val episode = sitem(1).copy(kind = ItemKind.Episode, seriesId = show)
            repository.putSeries(
                ALICE,
                MOVIES,
                SeriesInfo(show, "Held Show", officialRating = null, genres = emptyList(), tags = emptyList()),
            )
            repository.put(ALICE, MOVIES, episode)
            val generation = repository.contentGeneration(ALICE)
            val rules = repository.ruleSnapshot(ALICE, setOf(MOVIES), Instant.fromEpochMilliseconds(0))

            repository.put(ALICE, MOVIES, episode.copy(seriesName = "Invented Show"))

            assertEquals(generation, repository.contentGeneration(ALICE))
            assertEquals(rules, repository.ruleSnapshot(ALICE, setOf(MOVIES), Instant.fromEpochMilliseconds(0)))

            val again = repository.put(ALICE, MOVIES, episode.copy(seriesName = "Invented Show"))

            assertEquals(1, again.unchanged)
        }

    @Test
    fun theSeriesNameIsNotAScheduleField() {
        val held = sitem(1).toTestEntity()

        assertTrue(held.sameScheduleFields(held.copy(seriesName = "Invented Show")))
    }

    private fun tv.stationbreak.core.model.MediaItem.toTestEntity() =
        ItemEntity(
            serverId = "server-1",
            userId = "alice",
            itemId = id.value,
            libraryId = MOVIES.value,
            kind = kind.name,
            name = name,
            parentId = null,
            seriesId = null,
            seasonNumber = null,
            episodeNumber = null,
            runtimeMs = null,
            createdAtMs = null,
            premiereDate = null,
            productionYear = null,
            officialRating = null,
            deletedAtMs = null,
            seenFromMs = 0,
            firstSeenMs = 0,
        )
}

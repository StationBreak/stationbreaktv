// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleSeries

/**
 * Spec 10 task 3.3: the series of a `RuleSnapshot` are those a returned episode points to, as this TV held them before
 * the cut-off, with the as-of cases of spec 09: (a) the current row if it was first seen before the cut-off, (b) the
 * version current just before it, (c) the oldest version. A tombstoned series is kept until `deletedAt < cutoff`.
 */
class RuleSnapshotSeriesTest {
    private val clock = FakeClock()
    private val repository = TestLibraries.inMemory(clock, signedIn = listOf(ALICE))
    private val start = clock.nowMs
    private val show = 900

    @After
    fun close() = repository.close()

    private suspend fun open() = repository.applySelection(ALICE, setOf(RULE_LIBRARY), nowMs = 0)

    private suspend fun episodes(vararg numbers: Pair<Int, Int?>) {
        numbers.forEach { (n, series) -> repository.put(ALICE, RULE_LIBRARY, episodeOf(n, series)) }
    }

    private suspend fun putShow(
        n: Int = show,
        rating: String? = null,
        genres: List<String> = emptyList(),
        tags: List<String> = emptyList(),
        studios: List<String> = emptyList(),
    ) = repository.putSeries(ALICE, RULE_LIBRARY, series(hexId(n), rating, genres, tags, studios = studios))

    private suspend fun seriesAt(cutoffMs: Long): Map<CanonicalId, RuleSeries> {
        val libraries = setOf(RULE_LIBRARY)
        return repository.ruleSnapshot(ALICE, libraries, at(cutoffMs)).series
    }

    private fun held(
        n: Int,
        rating: String? = null,
        genres: List<String> = emptyList(),
        tags: List<String> = emptyList(),
        studios: List<String> = emptyList(),
    ) = RuleSeries(canon(n), rating, genres, tags, studios, "Series ${hexId(n)}")

    @Test
    fun aSeriesEditedAfterTheCutoffIsReturnedAsItWasAndThenAsItIs() =
        runBlocking {
            open()
            episodes(1 to show)
            putShow(rating = "PG", genres = listOf("Drama"), tags = listOf("slow"))
            clock.stepMs(10_000)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            putShow(rating = "R", genres = listOf("Drama", "Crime"), tags = listOf("fast"))

            // Case (b): the version current just before the cut-off.
            assertEquals(mapOf(canon(show) to held(show, "PG", listOf("Drama"), listOf("slow"))), seriesAt(cutoff))
            // Case (a): the current row, first seen before this cut-off.
            val later = clock.nowMs + 1
            val edited = held(show, "R", listOf("Drama", "Crime"), listOf("fast"))
            assertEquals(mapOf(canon(show) to edited), seriesAt(later))
        }

    // ADR-0029: the bump list reads provider ids, so a day rebuilt for one cut-off sees the ids as they were then.
    @Test
    fun aChangeOfProviderIdIsANewVersionAndTheCutoffReadsTheOldIds() =
        runBlocking {
            open()
            episodes(1 to show)
            repository.putSeries(ALICE, RULE_LIBRARY, series(hexId(show), "TV-Y7", providerIds = mapOf("tvdb" to "1")))
            clock.stepMs(10_000)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            val listed = mapOf("tvdb" to "76088")
            repository.putSeries(ALICE, RULE_LIBRARY, series(hexId(show), "TV-Y7", providerIds = listed))

            assertEquals(1, repository.seriesVersions(ALICE).size)
            assertEquals(mapOf("tvdb" to "1"), seriesAt(cutoff).getValue(canon(show)).providerIds)
            assertEquals(mapOf("tvdb" to "76088"), seriesAt(clock.nowMs + 1).getValue(canon(show)).providerIds)
        }

    private suspend fun putIds(
        ids: Map<String, String>,
        library: ItemId = RULE_LIBRARY,
        stamp: Long? = null,
    ) {
        val info = series(hexId(show), "TV-Y7", providerIds = ids)
        repository.upsertSeries(ALICE, library, stamp, rewalk = false, listOf(info))
    }

    private suspend fun idsAt(cutoffMs: Long) = seriesAt(cutoffMs).getValue(canon(show)).providerIds

    // A tombstoned series that comes back with another id: the series is absent for a cut-off while it was deleted.
    @Test
    fun aReviveThatChangesAnIdKeepsEachEarlierCutoffsIdsAndTheIntervalsContiguous() =
        runBlocking {
            open()
            episodes(1 to show)
            putIds(mapOf("tvdb" to "1"))
            clock.stepMs(10_000)
            val beforeDelete = clock.nowMs
            clock.stepMs(10_000)
            repository.tombstoneSeries(ALICE, listOf(ItemId(hexId(show))))
            clock.stepMs(10_000)
            val whileDeleted = clock.nowMs
            clock.stepMs(10_000)
            putIds(mapOf("tvdb" to "76088"))

            assertEquals(mapOf("tvdb" to "1"), idsAt(beforeDelete))
            assertEquals(emptySet<Any>(), seriesAt(whileDeleted).keys)
            assertEquals(mapOf("tvdb" to "76088"), idsAt(clock.nowMs + 1))
            repository.assertSeriesIntervalsContiguous(ALICE)
        }

    // An id change after a revive: three cut-offs read three id sets, and a revive on its own adds none.
    @Test
    fun anIdChangeAfterARevivedSeriesIsReadPerCutoff() =
        runBlocking {
            open()
            episodes(1 to show)
            putIds(mapOf("tvdb" to "1"))
            clock.stepMs(10_000)
            repository.tombstoneSeries(ALICE, listOf(ItemId(hexId(show))))
            clock.stepMs(10_000)
            putIds(mapOf("tvdb" to "1"))
            clock.stepMs(10_000)
            val revived = clock.nowMs
            clock.stepMs(10_000)
            putIds(mapOf("tvdb" to "2"))
            clock.stepMs(10_000)
            val changed = clock.nowMs
            clock.stepMs(10_000)
            putIds(mapOf("tvdb" to "3"))

            assertEquals(mapOf("tvdb" to "1"), idsAt(revived))
            assertEquals(mapOf("tvdb" to "2"), idsAt(changed))
            assertEquals(mapOf("tvdb" to "3"), idsAt(clock.nowMs + 1))
            repository.assertSeriesIntervalsContiguous(ALICE)
        }

    // The add path (D8): a series an add writes is read by an episode of a library outside the add, so an id-only
    // change there moves the day and is versioned like any other.
    @Test
    fun anIdOnlyChangeThroughAnAddWhoseSeriesAnOutsideEpisodeNamesMovesTheDayAndIsVersioned() =
        runBlocking {
            val added = ItemId(hexId(0xA002))
            open()
            repository.applySelection(ALICE, setOf(RULE_LIBRARY, added), mapOf(added to 1L), emptyMap(), clock.nowMs)
            episodes(1 to show)
            putIds(mapOf("tvdb" to "1"), added, stamp = 1L)
            clock.stepMs(10_000)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            val before = repository.contentGeneration(ALICE)

            putIds(mapOf("tvdb" to "76088"), added, stamp = 1L)

            assertEquals(before + 1, repository.contentGeneration(ALICE))
            assertEquals(mapOf("tvdb" to "1"), idsAt(cutoff))
            assertEquals(mapOf("tvdb" to "76088"), idsAt(clock.nowMs + 1))
            repository.assertSeriesIntervalsContiguous(ALICE)
        }

    // A cut-off before firstSeenMs for a series with no version: nothing older exists to read, so heldFrom takes the
    // row's CURRENT fields (ids included), not empty ones. Only a version, written by an edit or the 12 to 13
    // migration, holds earlier values. Pinned as it is; ADR-0029 rule 4 says the same of a migrated version.
    @Test
    fun aCutoffBeforeFirstSeenWithNoVersionReadsTheRowsCurrentIds() =
        runBlocking {
            open()
            episodes(1 to show)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            putIds(mapOf("tvdb" to "76088"))

            assertEquals(0, repository.seriesVersions(ALICE).size)
            assertEquals(mapOf("tvdb" to "76088"), idsAt(cutoff))
        }

    @Test
    fun aSeriesEditSeenExactlyAtTheCutoffIsNotInThatDaysSnapshot() =
        runBlocking {
            open()
            episodes(1 to show)
            putShow(rating = "PG")
            clock.stepMs(10_000)
            val cutoff = clock.nowMs
            putShow(rating = "R")

            assertEquals(mapOf(canon(show) to held(show, "PG")), seriesAt(cutoff))
            assertEquals(mapOf(canon(show) to held(show, "R")), seriesAt(cutoff + 1))
        }

    @Test
    fun aSeriesFirstSeenAfterTheCutoffIsReturnedAsItFirstWasNotAsItIsNow() =
        runBlocking {
            open()
            episodes(1 to show)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            putShow(rating = "PG", genres = listOf("Drama"))
            clock.stepMs(10_000)
            putShow(rating = "R", genres = listOf("Crime"))

            // Case (c): the oldest version this TV holds, because nothing older exists.
            assertEquals(mapOf(canon(show) to held(show, "PG", listOf("Drama"))), seriesAt(cutoff))
        }

    @Test
    fun aTombstonedSeriesIsKeptUntilItsDeletionIsBeforeTheCutoff() =
        runBlocking {
            open()
            episodes(1 to show)
            putShow(rating = "PG")
            clock.stepMs(10_000)
            val deletedAt = clock.nowMs
            repository.tombstoneSeries(ALICE, listOf(ItemId(hexId(show))))

            assertEquals(setOf(canon(show)), seriesAt(deletedAt - 1).keys)
            assertEquals(setOf(canon(show)), seriesAt(deletedAt).keys)
            assertEquals(emptySet<Any>(), seriesAt(deletedAt + 1).keys)
        }

    @Test
    fun aSeriesDeletedAfterTheCutoffAndRevivedIsStillThereThatDay() =
        runBlocking {
            open()
            episodes(1 to show)
            putShow(rating = "PG")
            clock.stepMs(10_000)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            repository.tombstoneSeries(ALICE, listOf(ItemId(hexId(show))))

            assertEquals(mapOf(canon(show) to held(show, "PG")), seriesAt(cutoff))
        }

    @Test
    fun aSeriesWithNoReturnedEpisodeIsAbsent() =
        runBlocking {
            open()
            putShow(rating = "PG")
            putShow(n = 901, rating = "R")
            episodes(1 to 901)

            assertEquals(setOf(canon(901)), seriesAt(start + 1).keys)
        }

    @Test
    fun aSeriesWhoseOnlyEpisodesAreOutsideTheSelectedLibrariesIsAbsent() =
        runBlocking {
            val other = ItemId(hexId(0xA002))
            repository.applySelection(ALICE, setOf(RULE_LIBRARY, other), nowMs = 0)
            putShow()
            repository.put(ALICE, other, episodeOf(2, show, library = other))

            val snapshot = repository.ruleSnapshot(ALICE, setOf(RULE_LIBRARY), at(start + 1))

            assertEquals(emptyList<Any>(), snapshot.items)
            assertEquals(emptyMap<Any, Any>(), snapshot.series)
        }

    @Test
    fun anEpisodeWhoseSeriesIsUnknownIsKeptAndHasNoSeriesEntry() =
        runBlocking {
            open()
            episodes(1 to show, 2 to null)

            val snapshot = repository.ruleSnapshot(ALICE, setOf(RULE_LIBRARY), at(start + 1))

            assertEquals(listOf(canon(1), canon(2)), snapshot.items.map { it.item.id })
            assertEquals(emptyMap<Any, Any>(), snapshot.series)
        }

    // The 8-4-4-4-12 form of an ID, as the server may spell it.
    private fun dashed(hex: String) =
        listOf(0 to 8, 8 to 12, 12 to 16, 16 to 20, 20 to 32).joinToString("-") { hex.substring(it.first, it.second) }

    @Test
    fun anEpisodeWhoseSeriesIsSpelledDifferentlyFromTheStoredSeriesStillGetsIt() =
        runBlocking {
            open()
            val spellings = listOf(dashed(hexId(show)).uppercase(), dashed(hexId(show)), hexId(show).uppercase())
            spellings.forEachIndexed { n, spelling ->
                repository.put(ALICE, RULE_LIBRARY, episodeOf(n + 1, show).copy(seriesId = ItemId(spelling)))
            }
            putShow(rating = "PG")

            assertEquals(mapOf(canon(show) to held(show, "PG")), seriesAt(start + 1))
        }

    @Test
    fun aSeriesStoredUnderADashedSpellingIsFoundByACanonicalEpisode() =
        runBlocking {
            open()
            episodes(1 to show)
            repository.putSeries(ALICE, RULE_LIBRARY, series(dashed(hexId(show)), "PG", name = "Show A"))

            assertEquals(mapOf(canon(show) to held(show, "PG").copy(name = "Show A")), seriesAt(start + 1))
        }

    // #288: a dashed, upper-case series ID from the server is stored canonical, on the series and on its episodes.
    @Test
    fun aDashedUpperCaseSeriesIdIsStoredCanonicalAndLookedUpByTheCanonicalIdAlone() =
        runBlocking {
            open()
            val upper = dashedUpper(hexId(show))
            repository.put(ALICE, RULE_LIBRARY, episodeOf(1, null).copy(seriesId = ItemId(upper)))
            repository.putSeries(ALICE, RULE_LIBRARY, series(upper, "PG", name = "Show A"))

            assertEquals(listOf(hexId(show)), repository.currentSeries(ALICE).map { it.seriesId })
            assertEquals(mapOf(canon(show) to held(show, "PG").copy(name = "Show A")), seriesAt(start + 1))
        }

    @Test
    fun theSeriesAreInCanonicalIdOrderWithOneEntryEach() =
        runBlocking {
            open()
            episodes(1 to 903, 2 to 901, 3 to 903, 4 to 902)
            listOf(903, 901, 902).forEach { putShow(n = it) }

            assertEquals(listOf(canon(901), canon(902), canon(903)), seriesAt(start + 1).keys.toList())
        }

    // Spec 18 section 2: a series' studios follow the as-of cases, so two TVs reading an earlier cut-off agree.

    @Test
    fun aSeriesCarriesItsStudiosInOrderAndAnEarlierCutoffReadsNone() =
        runBlocking {
            open()
            episodes(1 to show)
            putShow(rating = "TV-Y", genres = listOf("Animation"))
            clock.stepMs(10_000)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            // The re-read after the upgrade: only studios differ.
            putShow(rating = "TV-Y", genres = listOf("Animation"), studios = listOf("Zed Toons", "Alpha Kids"))

            val before = held(show, "TV-Y", listOf("Animation"))
            val after = held(show, "TV-Y", listOf("Animation"), studios = listOf("Zed Toons", "Alpha Kids"))
            assertEquals(mapOf(canon(show) to before), seriesAt(cutoff))
            assertEquals(mapOf(canon(show) to after), seriesAt(clock.nowMs + 1))
        }

    @Test
    fun aSeriesFirstSeenAfterTheCutoffKeepsTheStudiosItFirstHad() =
        runBlocking {
            open()
            episodes(1 to show)
            val cutoff = clock.nowMs
            clock.stepMs(10_000)
            putShow(studios = listOf("First Studio"))
            clock.stepMs(10_000)
            putShow(studios = listOf("Second Studio"))

            // Case (c): the oldest version.
            assertEquals(mapOf(canon(show) to held(show, studios = listOf("First Studio"))), seriesAt(cutoff))
        }
}

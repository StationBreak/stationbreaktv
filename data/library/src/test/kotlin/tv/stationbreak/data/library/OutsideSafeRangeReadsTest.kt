// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.model.CanonicalId
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * #270: a read whose cut-off is older than `now - SAFE_LOOKBACK_MS` is counted on every production read path
 * (`scheduleInputs`, `ruleSnapshot(s)`, `scheduleItemsOf`), once per call, never throws, and changes no answer.
 */
class OutsideSafeRangeReadsTest {
    private val clock = FakeClock(EPOCH + 100.hours)
    private val reports = mutableListOf<String>()
    private val repository = TestLibraries.inMemory(clock, report = { reports += it })
    private val safe = HistoryRetention.SAFE_LOOKBACK_MS.milliseconds
    private val old: Instant = EPOCH + 1.hours

    @After
    fun close() = repository.close()

    @Test
    fun aCutoffInsideTheSafeRangeIsNotCounted() =
        runBlocking {
            val id = CanonicalId.parseOrNull(sitem(10).id.value)!!
            val edge = clock.now() - safe
            repository.scheduleInputs(ALICE, setOf(MOVIES), edge)
            repository.ruleSnapshot(ALICE, setOf(MOVIES), edge)
            repository.ruleSnapshots(ALICE, listOf(setOf(MOVIES), emptySet()), clock.now())
            repository.scheduleItemsOf(ALICE, setOf(id), edge.toEpochMilliseconds())
            assertEquals(0, repository.outsideSafeRangeReadCount)
            assertEquals(emptyList<String>(), reports)
        }

    @Test
    fun anOldCutoffIsCountedOncePerCallOnEveryPathAndTheAnswerIsUnchanged() =
        runBlocking {
            repository.applySelection(ALICE, setOf(MOVIES), nowMs = 0)
            repository.put(ALICE, MOVIES, sitem(10))
            val id = CanonicalId.parseOrNull(sitem(10).id.value)!!
            val oldMs = old.toEpochMilliseconds()

            assertEquals(1, repository.scheduleInputs(ALICE, setOf(MOVIES), old).items.size)
            assertEquals(1, repository.outsideSafeRangeReadCount)
            // One snapshot, and one count for the call (not one per chunk or per selection).
            assertEquals(1, repository.ruleSnapshot(ALICE, setOf(MOVIES), old).items.size)
            assertEquals(2, repository.outsideSafeRangeReadCount)
            repository.ruleSnapshots(ALICE, listOf(setOf(MOVIES), emptySet()), old, 1)
            assertEquals(3, repository.outsideSafeRangeReadCount)
            assertEquals(1, repository.scheduleItemsOf(ALICE, setOf(id), oldMs).size)
            assertEquals(4, repository.outsideSafeRangeReadCount)
            // Epoch zero (a clock gone wrong) is counted too and does not throw.
            repository.scheduleItems(ALICE, setOf(MOVIES), Instant.fromEpochMilliseconds(0))
            assertEquals(5, repository.outsideSafeRangeReadCount)
        }

    @Test
    fun theLogLineIsANumberOnlyAndComesFirstThenEveryHundredth() =
        runBlocking {
            repeat(201) { repository.scheduleInputs(ALICE, setOf(MOVIES), old) }
            assertEquals(201, repository.outsideSafeRangeReadCount)
            assertEquals(
                listOf(
                    "ScheduleReadOutsideSafeRange total=1",
                    "ScheduleReadOutsideSafeRange total=101",
                    "ScheduleReadOutsideSafeRange total=201",
                ),
                reports,
            )
        }
}

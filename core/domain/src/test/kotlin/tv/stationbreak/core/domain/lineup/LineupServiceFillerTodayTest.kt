// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.filler.FillerChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** The filler choices start at the day on air only for a rebuild of the rest of today that is done (#1852). */
class LineupServiceFillerTodayTest {
    private val library = CountingLibrary().apply { seed(fillingLibrary()) }
    private val store = InMemoryLineupStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)

    private fun held() = checkNotNull(service.lineup(ACCOUNT).value)

    private suspend fun chosen(): Long {
        service.refresh(ACCOUNT, LIBRARIES)
        service.setFillerDefault(ACCOUNT, FillerChoice.AfterEvery(2))
        return held().fillers.fromMs
    }

    @Test
    fun aDoneRebuild_runsWithTheChoicesStartingTodayAndTheyStay() =
        runBlocking<Unit> {
            val next = chosen()
            var seen = 0L

            val outcome =
                service.fromToday(ACCOUNT) {
                    seen = held().fillers.fromMs
                    RebuildOutcome.Done
                }

            assertEquals(RebuildOutcome.Done, outcome)
            assertTrue(next > NOON.toEpochMilliseconds())
            assertTrue(seen <= NOON.toEpochMilliseconds(), "the choices start at the day on air during the rebuild")
            assertEquals(seen, held().fillers.fromMs)
            assertEquals(held().fillers, store.fillerChoices(ACCOUNT))
        }

    @Test
    fun aRebuildThatFails_putsTheStartBack() =
        runBlocking<Unit> {
            val next = chosen()

            val outcome = service.fromToday(ACCOUNT) { RebuildOutcome.Failed }

            assertEquals(RebuildOutcome.Failed, outcome)
            assertEquals(next, held().fillers.fromMs)
            assertEquals(next, store.fillerChoices(ACCOUNT).fromMs)
        }

    @Test
    fun aRebuildThatThrows_putsTheStartBack() =
        runBlocking<Unit> {
            val next = chosen()

            val failure = runCatching { service.fromToday(ACCOUNT) { error("gone") } }.exceptionOrNull()

            assertEquals("gone", failure?.message)
            assertEquals(next, held().fillers.fromMs)
            assertEquals(next, store.fillerChoices(ACCOUNT).fromMs)
        }

    @Test
    fun aChoiceMadeDuringTheRebuild_isNotUndone() =
        runBlocking<Unit> {
            chosen()

            service.fromToday(ACCOUNT) {
                service.setFillerDefault(ACCOUNT, FillerChoice.AfterEvery(3))
                RebuildOutcome.Failed
            }

            assertEquals(FillerChoice.AfterEvery(3), held().fillers.default)
            assertTrue(held().fillers.fromMs > NOON.toEpochMilliseconds())
        }

    @Test
    fun withNoChoices_theRebuildRunsAsItIs() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val revision = held().revision

            assertEquals(RebuildOutcome.Done, service.fromToday(ACCOUNT) { RebuildOutcome.Done })

            assertEquals(revision, held().revision)
        }

    @Test
    fun aStoredChoice_isSaidOnChanges() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val first = async { service.changes.first() }
            yield()

            service.setFillerDefault(ACCOUNT, FillerChoice.AfterEvery(1))

            assertEquals(ACCOUNT, first.await())
        }
}

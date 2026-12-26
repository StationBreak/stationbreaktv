// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** The viewer's filler choices on the lineup service (#1821): stored, published, and what the day build is keyed on. */
class LineupServiceFillerTest {
    private val library = CountingLibrary().apply { seed(fillingLibrary()) }
    private val store = InMemoryLineupStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)

    private fun held() = checkNotNull(service.lineup(ACCOUNT).value)

    @Test
    fun aChoiceIsStoredAndPublishedFromTheNextDayStart() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val before = held()

            assertTrue(service.setFillerDefault(ACCOUNT, FillerChoice.AfterEvery(2)))

            val after = held()
            assertEquals(FillerChoice.AfterEvery(2), after.fillers.default)
            assertTrue(after.revision > before.revision)
            assertTrue(after.fillers.fromMs > NOON.toEpochMilliseconds(), "the day on air is left as it is")
            assertEquals(after.fillers, store.fillerChoices(ACCOUNT))
            assertEquals(after.fillers, service.fillerChoices(ACCOUNT).first())
        }

    @Test
    fun theLibraryTheVideosComeFromIsStoredAndTakenAway() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val movies = CanonicalId.parse("c".repeat(32))

            assertTrue(service.setFillerLibrary(ACCOUNT, movies))
            assertEquals(movies, held().fillers.library)
            assertEquals(movies, service.fillerChoices(ACCOUNT).first().library)
            assertTrue(service.setFillerLibrary(ACCOUNT, null))

            assertEquals(null, held().fillers.library)
        }

    @Test
    fun aChannelsChoiceCanBeSetAndTakenAway() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val channel = ChannelId("starter:one")

            assertTrue(service.setChannelFiller(ACCOUNT, channel, FillerChoice.Off))
            assertEquals(FillerChoice.Off, held().fillers.channels[channel])
            assertTrue(service.setChannelFiller(ACCOUNT, channel, null))

            assertEquals(emptyMap(), held().fillers.channels)
        }

    @Test
    fun theSameChoiceAgainChangesNothing() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            service.setFillerDefault(ACCOUNT, FillerChoice.AfterEvery(1))
            val revision = held().revision

            assertTrue(service.setFillerDefault(ACCOUNT, FillerChoice.AfterEvery(1)))

            assertEquals(revision, held().revision)
        }

    @Test
    fun aChoiceThatCouldNotBeStoredIsNotKept() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            store.failWrites = true

            assertFalse(service.setFillerDefault(ACCOUNT, FillerChoice.AfterEvery(1)))

            assertEquals(FillerChoices.NONE, held().fillers)
        }

    @Test
    fun theDayBuildIsKeyedOnTheChoicesAndOnlyWhenThereAreSome() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val lineup = held().lineup
            val days = LineupDays(TestCatalog, fillersOn = { true })
            val none = days.inputsOf(lineup, null, null)
            val chosen = FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(2), 1L)

            assertEquals(none, days.inputsOf(lineup, null, null, FillerChoices.NONE))
            assertNotEquals(none, days.inputsOf(lineup, null, null, chosen))
            assertNotEquals(
                days.inputsOf(lineup, null, null, chosen),
                days.inputsOf(lineup, null, null, chosen.with(ChannelId("starter:one"), FillerChoice.Off, 1L)),
            )
        }

    @Test
    fun whileProIsOffTheDayIsBuiltWithoutTheChoices_andTheyApplyAgainWithPro() =
        runBlocking<Unit> {
            service.refresh(ACCOUNT, LIBRARIES)
            val lineup = held().lineup
            var pro = false
            val days = LineupDays(TestCatalog, fillersOn = { pro })
            val chosen = FillerChoices.NONE.withDefault(FillerChoice.AfterEvery(2), 1L)

            assertEquals(days.inputsOf(lineup, null, null), days.inputsOf(lineup, null, null, chosen))
            assertEquals(FillerChoices.NONE, days.scheduled(lineup, 0L, null, null, chosen).first().fillers)

            pro = true

            assertNotEquals(days.inputsOf(lineup, null, null), days.inputsOf(lineup, null, null, chosen))
            assertEquals(chosen, days.scheduled(lineup, 0L, null, null, chosen).first().fillers)
        }
}

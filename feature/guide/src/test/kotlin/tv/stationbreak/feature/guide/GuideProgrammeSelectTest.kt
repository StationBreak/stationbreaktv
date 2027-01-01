// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7

/** What OK and Hold OK do on a guide cell (SPEC Q21): tune on air, ask on a later program, ask when held. */
@OptIn(ExperimentalCoroutinesApi::class)
class GuideProgrammeSelectTest : GuideRig() {
    @Test
    fun selectFutureCellAsksWhatToDoWithItAndPlaysNothing() =
        guideTest { vm ->
            val events = mutableListOf<GuideEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
            vm.open(CH7)
            runCurrent()
            vm.move(GuideDirection.Right, repeat = false, atMs = 0)
            assertEquals(min(90), vm.focused().cellStartMs)

            vm.select()
            runCurrent()

            // SPEC Q21: OK on a later program opens its dialog. Nothing tunes until a row is chosen.
            val asked = events.single() as GuideEvent.OpenProgramme
            assertEquals(CH7, asked.request.channel)
            assertEquals(min(90), asked.request.cell.startMs)
            assertFalse("a press is not a hold", asked.request.held)
            assertEquals("no details are asked for by Select", 0, server.itemDetailsCalls.size)
        }

    @Test
    fun holdingSelectOnTheProgramOnAirOpensItsDialogAndTunesNothing() =
        guideTest { vm ->
            val events = mutableListOf<GuideEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
            vm.open(CH7)
            runCurrent()

            vm.pressSelect()
            assertTrue("a press on the cell on air waits to see if it is held", events.isEmpty())
            vm.holdSelect()
            vm.releaseSelect()
            runCurrent()

            val asked = events.single() as GuideEvent.OpenProgramme
            assertTrue(asked.request.held)
            assertEquals(CH7, asked.request.channel)
        }

    @Test
    fun aPressOnTheProgramOnAirTunesWhenItIsLetGo() =
        guideTest { vm ->
            val events = mutableListOf<GuideEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
            vm.open(CH7)
            runCurrent()

            vm.pressSelect()
            vm.releaseSelect()
            vm.releaseSelect()

            assertEquals(listOf<GuideEvent>(GuideEvent.Tune(CH7)), events)
        }

    @Test
    fun aPressOnALaterProgramActsAtOnceAndHoldingItChangesNothing() =
        guideTest { vm ->
            val events = mutableListOf<GuideEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
            vm.open(CH7)
            runCurrent()
            vm.move(GuideDirection.Right, repeat = false, atMs = 0)

            vm.pressSelect()
            vm.holdSelect()
            vm.releaseSelect()

            assertEquals(1, events.size)
            assertTrue(events.single() is GuideEvent.OpenProgramme)
        }
}

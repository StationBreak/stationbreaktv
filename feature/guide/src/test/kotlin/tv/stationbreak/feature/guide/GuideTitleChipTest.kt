// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7

/** The menu sheet's Title entry (#991): there for a program of the grid, one Select from the chip. */
class GuideTitleChipTest : GuideRig() {
    private fun GuideViewModel.press(direction: GuideDirection) = move(direction, repeat = false, atMs = 0)

    private fun GuideViewModel.menu() = snapshot.value.menu

    private fun TestScope.eventsOf(vm: GuideViewModel): MutableList<GuideEvent> =
        mutableListOf<GuideEvent>().also { got -> backgroundScope.launch { vm.events.collect { got += it } } }

    @Test
    fun theEntryIsOneUpFromChannelsWhileTheFocusIsOnAProgram() =
        guideTest { vm ->
            vm.open(CH7)
            runCurrent()
            vm.toggleMenu()
            assertNotNull(vm.snapshot.value.titleCell())
            vm.press(GuideDirection.Up)
            assertEquals(GuideMenuEntry.Title, vm.menu())
        }

    @Test
    fun theEntryIsAbsentOnTheChannelColumnAndSteppedOver() =
        guideTest { vm ->
            vm.open(CH7)
            runCurrent()
            vm.press(GuideDirection.Left)
            vm.toggleMenu()
            assertNull(vm.snapshot.value.titleCell())
            vm.press(GuideDirection.Up)
            assertEquals(GuideMenuEntry.About, vm.menu())
            vm.press(GuideDirection.Down)
            assertEquals(GuideMenuEntry.Channels, vm.menu())
        }

    @Test
    fun selectAsksForTheChipOfTheFocusedProgramAndKeepsTheSheet() =
        guideTest { vm ->
            val got = eventsOf(vm)
            vm.open(CH7)
            runCurrent()
            val cell =
                checkNotNull(
                    vm
                        .ready()
                        .model.rows
                        .first { it.channel == CH7 }
                        .cells
                        .first { it.info != null },
                )
            vm.toggleMenu()
            vm.press(GuideDirection.Up)
            vm.select()
            runCurrent()
            val asked = got.single() as GuideEvent.OpenTitleChip
            assertEquals(cell.info?.id?.value, asked.subject.itemId)
            assertEquals(cell.info?.title, asked.subject.title)
            assertEquals(GuideMenuEntry.Title, vm.menu())
        }

    @Test
    fun theFactsAreUnknownUntilTheDetailsHaveArrived() =
        guideTest { vm ->
            val got = eventsOf(vm)
            vm.open(CH7)
            runCurrent()
            vm.toggleMenu()
            vm.press(GuideDirection.Up)
            vm.select()
            runCurrent()
            val subject = (got.single() as GuideEvent.OpenTitleChip).subject
            assertEquals(false, subject.factsKnown)
            assertTrue(subject.genres.isEmpty())
        }

    @Test
    fun selectDoesNothingWhileFamilyModeIsOn() =
        guideTest { vm ->
            val got = eventsOf(vm)
            vm.open(CH7)
            runCurrent()
            vm.toggleMenu()
            kidsLock.lock()
            runCurrent()
            vm.press(GuideDirection.Up)
            assertEquals(GuideMenuEntry.Title, vm.menu())
            vm.select()
            runCurrent()
            assertTrue(got.isEmpty())
        }
}

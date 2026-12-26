// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import tv.stationbreak.core.domain.lineup.RestOfToday
import tv.stationbreak.core.domain.lineup.RestOfTodayStatus

/** The Settings row Filler between shows (#1821): shows what is stored and a step at once, and undoes a refusal. */
class GuideFillerTest : GuideRig() {
    private val stored = MutableStateFlow<FillerChoice>(FillerChoice.AfterEvery(2))
    private val saved = mutableListOf<FillerChoice>()
    private var accepts = true

    private fun theFillerIsStored() {
        filler =
            GuideFiller(stored) {
                saved += it
                accepts
            }
    }

    @Test
    fun showsTheStoredChoice_andFollowsItWhenItChanges() {
        theFillerIsStored()
        guideTest { vm ->
            runCurrent()
            assertEquals(FillerChoice.AfterEvery(2), vm.fillerState.value)
            stored.value = FillerChoice.Off
            runCurrent()
            assertEquals(FillerChoice.Off, vm.fillerState.value)
        }
    }

    @Test
    fun aStepIsShownAtOnce_andStored() {
        theFillerIsStored()
        guideTest { vm ->
            runCurrent()
            vm.chooseFiller(FillerChoice.AfterEvery(3))
            assertEquals(FillerChoice.AfterEvery(3), vm.fillerState.value)
            runCurrent()
            assertEquals(listOf<FillerChoice>(FillerChoice.AfterEvery(3)), saved)
        }
    }

    @Test
    fun aStepThatCannotBeStoredPutsTheRowBack() {
        accepts = false
        theFillerIsStored()
        guideTest { vm ->
            runCurrent()
            vm.chooseFiller(FillerChoice.Off)
            runCurrent()
            assertEquals(FillerChoice.AfterEvery(2), vm.fillerState.value)
        }
    }

    @Test
    fun twoQuickStepsAreStoredInOrder_andAFailedFirstDoesNotUndoTheSecond() {
        val gate = CompletableDeferred<Unit>()
        filler =
            GuideFiller(stored) {
                saved += it
                if (it == FillerChoice.AfterEvery(1)) {
                    gate.await()
                    false
                } else {
                    true
                }
            }
        guideTest { vm ->
            runCurrent()
            vm.chooseFiller(FillerChoice.AfterEvery(1))
            vm.chooseFiller(FillerChoice.AfterEvery(3))
            runCurrent()
            // The second waits for the first: only the first has been asked to store.
            assertEquals(listOf<FillerChoice>(FillerChoice.AfterEvery(1)), saved)
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf<FillerChoice>(FillerChoice.AfterEvery(1), FillerChoice.AfterEvery(3)), saved)
            assertEquals(FillerChoice.AfterEvery(3), vm.fillerState.value)
        }
    }

    // #1852: Refresh now rebuilds the rest of today once the choices taken in Settings are stored, not before.
    @Test
    fun refreshNow_rebuildsOnlyAfterTheChoiceIsStored() {
        val gate = CompletableDeferred<Unit>()
        filler =
            GuideFiller(stored) {
                saved += it
                gate.await()
                true
            }
        val rebuilt = mutableListOf<List<FillerChoice>>()
        restOfToday = rest { rebuilt += saved.toList() }
        guideTest { vm ->
            runCurrent()
            vm.chooseFiller(FillerChoice.AfterEvery(1))
            vm.refreshToday()
            runCurrent()
            assertEquals(emptyList<List<FillerChoice>>(), rebuilt)
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf<List<FillerChoice>>(listOf(FillerChoice.AfterEvery(1))), rebuilt)
        }
    }

    @Test
    fun refreshNow_withNoRebuildBehindTheGuide_doesNothing() {
        guideTest { vm ->
            runCurrent()
            vm.refreshToday()
            runCurrent()
        }
    }

    // #1853: a rebuild that could not be saved says so for a few seconds; one that was saved says nothing.
    @Test
    fun refreshNow_thatFails_saysSoForAWhile() {
        restOfToday = rest(RebuildOutcome.Failed) {}
        guideTest { vm ->
            runCurrent()
            vm.refreshToday()
            runCurrent()
            assertEquals(true, vm.refreshFailed.value)
            after(7_000)
            runCurrent()
            assertEquals(true, vm.refreshFailed.value)
            after(2_000)
            runCurrent()
            assertEquals(false, vm.refreshFailed.value)
        }
    }

    @Test
    fun aSecondFailureInsideTheSeconds_startsTheLineAgain() {
        restOfToday = rest(RebuildOutcome.NoLineup) {}
        guideTest { vm ->
            runCurrent()
            vm.refreshToday()
            runCurrent()
            after(6_000)
            runCurrent()
            vm.refreshToday()
            runCurrent()
            after(3_000)
            runCurrent()
            assertEquals(true, vm.refreshFailed.value)
            after(6_000)
            runCurrent()
            assertEquals(false, vm.refreshFailed.value)
        }
    }

    @Test
    fun refreshNow_thatWorks_saysNothing() {
        restOfToday = rest {}
        guideTest { vm ->
            runCurrent()
            vm.refreshToday()
            runCurrent()
            assertEquals(false, vm.refreshFailed.value)
        }
    }

    // #1853: leaving channel management with changes that were not waiting before (a channel's filler) asks to refresh.
    @Test
    fun channelsLeftWithNewChangesWaiting_askForARefresh() {
        val status = MutableStateFlow<RestOfTodayStatus>(RestOfTodayStatus.Idle(false))
        restOfToday = rest(status = status) {}
        guideTest { vm ->
            runCurrent()
            vm.channelsOpened()
            assertEquals(false, vm.refreshNowWanted())
            status.value = RestOfTodayStatus.Idle(true)
            assertEquals(true, vm.refreshNowWanted())
        }
    }

    @Test
    fun channelsLeftWithChangesAlreadyWaiting_doNotAsk() {
        restOfToday = rest {}
        guideTest { vm ->
            runCurrent()
            vm.channelsOpened()
            assertEquals(false, vm.refreshNowWanted())
        }
    }

    private fun rest(
        outcome: RebuildOutcome = RebuildOutcome.Done,
        status: MutableStateFlow<RestOfTodayStatus> = MutableStateFlow(RestOfTodayStatus.Idle(true)),
        onRebuild: () -> Unit,
    ): RestOfToday =
        object : RestOfToday {
            override val status = status

            override suspend fun rebuild(): RebuildOutcome {
                onRebuild()
                return outcome
            }
        }
}

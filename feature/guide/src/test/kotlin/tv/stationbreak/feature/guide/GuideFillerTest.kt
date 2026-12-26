// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.filler.FillerChoice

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
}

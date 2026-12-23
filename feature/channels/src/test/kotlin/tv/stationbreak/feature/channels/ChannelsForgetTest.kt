// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:OptIn(ExperimentalCoroutinesApi::class)

package tv.stationbreak.feature.channels

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.LineupAccess

/** "Forget this account's channels" (#554): asked first, starting on the safe choice, and never claimed unfinished. */
class ChannelsForgetTest {
    private val trio = listOf(summary(A, 5), summary(B, 7), summary(C, 9))

    private fun ChannelsRig.focusForget() {
        repeat(trio.size + AFTER_THE_ROWS) { vm.move(false) }
        assertEquals(ChannelsFocus.Forget, ui.focus)
    }

    @Test
    fun forgetIsTheLastStopAndSelectAsksFirst() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.focusForget()
            rig.vm.select()
            assertEquals(ChannelsPanel.ConfirmForget, rig.ui.panel)
            assertTrue(rig.ui.dialogOpen)
            assertTrue("nothing is forgotten by asking", rig.editor.forgets.isEmpty())
        }

    @Test
    fun theQuestionOpensOnCancelAndAStraySelectOnlyCancels() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.focusForget()
            rig.vm.select()
            assertEquals(listOf(Choice.Confirm, Choice.Cancel), choicesOf(rig.ui))
            assertEquals(Choice.Cancel, choicesOf(rig.ui)[rig.ui.choice])
            assertEquals(1, startChoice(ChannelsPanel.ConfirmForget, confirmingReset = false))
            assertNull(rig.vm.panelSelect())
            assertNull(rig.ui.panel)
            assertTrue(rig.editor.forgets.isEmpty())
        }

    @Test
    fun backCancelsTheQuestion() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.focusForget()
            rig.vm.select()
            rig.vm.dismiss()
            runCurrent()
            assertNull(rig.ui.panel)
            assertNull(rig.ui.message)
            assertTrue(rig.editor.forgets.isEmpty())
        }

    @Test
    fun confirmingForgetsTheSignedInAccountExactlyOnce() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.focusForget()
            rig.vm.select()
            rig.vm.panelMove(PanelMove.Up)
            assertEquals(Choice.Confirm, choicesOf(rig.ui)[rig.ui.choice])
            rig.vm.panelSelect()
            // A second press before the answer does nothing more.
            rig.vm.forget()
            rig.vm.panelSelect()
            runCurrent()
            assertEquals(listOf(rig.account), rig.editor.forgets)
            assertNull(rig.ui.panel)
            assertEquals(ChannelsMessage.Forgotten, rig.ui.message)
        }

    @Test
    fun forgetWithNoQuestionOpenDoesNothing() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.vm.forget()
            runCurrent()
            assertTrue(rig.editor.forgets.isEmpty())
        }

    @Test
    fun aFailedForgetSaysSoAndDoesNotClaimSuccess() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.editor.forgetResult = false
            rig.focusForget()
            rig.vm.select()
            rig.vm.panelMove(PanelMove.Up)
            rig.vm.panelSelect()
            runCurrent()
            assertEquals(1, rig.editor.forgets.size)
            assertEquals(ChannelsMessage.ForgetFailed, rig.ui.message)
            assertNull("nothing is said to have been chosen again", rig.vm.closing())
        }

    @Test
    fun aFailedForgetCanBeTriedAgain() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.editor.forgetResult = false
            rig.focusForget()
            rig.vm.select()
            rig.vm.panelMove(PanelMove.Up)
            rig.vm.panelSelect()
            runCurrent()
            rig.editor.forgetResult = true
            rig.vm.select()
            rig.vm.panelMove(PanelMove.Up)
            rig.vm.panelSelect()
            runCurrent()
            assertEquals(2, rig.editor.forgets.size)
            assertEquals(ChannelsMessage.Forgotten, rig.ui.message)
        }

    @Test
    fun aForgetLandsAsAResetThatChoseNothingYetDoes() =
        channelsTest(trio) { rig ->
            rig.open(this, current = C)
            rig.focusForget()
            rig.vm.select()
            rig.vm.panelMove(PanelMove.Up)
            rig.vm.panelSelect()
            runCurrent()
            assertEquals(ChannelsMessage.Forgotten, rig.ui.message)
            assertNull("nothing to tune until the next library update plans channels", rig.vm.closing())
        }

    @Test
    fun forgetIsShutWhereAResetIsShut() =
        channelsTest(trio) { rig ->
            for (access in listOf(LineupAccess.ReadOnly, LineupAccess.Loading)) {
                rig.editor.setAccess(access)
                rig.open(this)
                rig.focusForget()
                rig.vm.select()
                assertNull(rig.ui.panel)
                assertEquals(ChannelsMessage.NotEditable, rig.ui.message)
                rig.vm.forget()
                runCurrent()
                assertTrue(rig.editor.forgets.isEmpty())
            }
        }

    @Test
    fun forgetIsFreeOfPro() =
        channelsTest(trio) { rig ->
            rig.pro.set(false)
            rig.open(this)
            rig.focusForget()
            rig.vm.select()
            assertEquals(ChannelsPanel.ConfirmForget, rig.ui.panel)
            rig.vm.panelMove(PanelMove.Up)
            rig.vm.panelSelect()
            runCurrent()
            assertEquals(1, rig.editor.forgets.size)
        }

    @Test
    fun aSlowForgetBlocksAnotherChangeUntilItAnswers() =
        channelsTest(trio) { rig ->
            rig.open(this)
            val gate = CompletableDeferred<Unit>()
            rig.gated.forgetGate = gate
            rig.focusForget()
            rig.vm.select()
            rig.vm.panelMove(PanelMove.Up)
            rig.vm.panelSelect()
            runCurrent()
            rig.vm.switchOff(A)
            runCurrent()
            assertTrue("a change waits for the forget", rig.editor.changes.isEmpty())
            assertFalse(rig.ui.dialogOpen)
            gate.complete(Unit)
            runCurrent()
            assertEquals(ChannelsMessage.Forgotten, rig.ui.message)
        }

    @Test
    fun selectOnForgetWhileAForgetIsOutDoesNotOpenTheQuestion() =
        channelsTest(trio) { rig ->
            rig.open(this)
            val gate = CompletableDeferred<Unit>()
            rig.gated.forgetGate = gate
            rig.focusForget()
            rig.vm.select()
            rig.vm.panelMove(PanelMove.Up)
            rig.vm.panelSelect()
            runCurrent()
            rig.vm.select()
            assertNull(rig.ui.panel)
            assertFalse(rig.ui.dialogOpen)
            gate.complete(Unit)
            runCurrent()
            assertEquals(ChannelsMessage.Forgotten, rig.ui.message)
            assertEquals(1, rig.editor.forgets.size)
        }

    @Test
    fun theFocusStaysOnForgetWhenTheListEmpties() =
        channelsTest(trio) { rig ->
            rig.open(this)
            rig.focusForget()
            rig.repo.list.value = emptyList()
            runCurrent()
            assertEquals(ChannelsFocus.Forget, rig.ui.focus)
        }
}

// From New: the rows, then Reset and Forget.
private const val AFTER_THE_ROWS = 2

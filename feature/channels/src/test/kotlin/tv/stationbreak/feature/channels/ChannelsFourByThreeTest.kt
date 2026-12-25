// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:OptIn(ExperimentalCoroutinesApi::class)

package tv.stationbreak.feature.channels

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.model.ChannelId

/** Showing one channel in a 4:3 window (#92): a Pro choice on the actions panel, kept per channel on this TV. */
class ChannelsFourByThreeTest {
    private val lineup = listOf(summary(A, 5), summary(B, 7))

    private fun ChannelsRig.pick(choice: Choice) {
        repeat(choicesOf(ui).size) {
            if (choicesOf(ui)[ui.choice] == choice) {
                vm.panelSelect()
                return
            }
            vm.panelMove(PanelMove.Down)
        }
        error("$choice is not offered: ${choicesOf(ui)}")
    }

    private suspend fun TestScope.openRow(
        rig: ChannelsRig,
        id: ChannelId,
    ) {
        rig.open(this, current = id)
        rig.vm.select()
    }

    @Test
    fun aProViewerMarksAChannelAndTheNextOpeningOffersToTakeItOut() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)
            assertTrue(Choice.FourByThreeOn in choicesOf(rig.ui))
            rig.pick(Choice.FourByThreeOn)
            runCurrent()
            assertEquals(setOf(A.value), rig.frames.marked.value)
            assertTrue(
                rig.ui.rows
                    .first { it.id == A }
                    .fourByThree,
            )
            assertFalse(
                rig.ui.rows
                    .first { it.id == B }
                    .fourByThree,
            )

            assertNull(rig.ui.panel)
            openRow(rig, A)
            assertTrue(Choice.FourByThreeOff in choicesOf(rig.ui))
            assertFalse(Choice.FourByThreeOn in choicesOf(rig.ui))
            rig.pick(Choice.FourByThreeOff)
            runCurrent()
            assertEquals(emptySet<String>(), rig.frames.marked.value)
        }

    @Test
    fun aFreeViewerGetsTheProNoteAndNothingIsMarked() =
        channelsTest(lineup) { rig ->
            rig.pro.set(false)
            openRow(rig, A)
            rig.pick(Choice.FourByThreeOn)
            runCurrent()
            assertEquals(ChannelsPanel.NeedsPro(ProNeed.FourByThree, A), rig.ui.panel)
            assertEquals(emptySet<String>(), rig.frames.marked.value)
        }

    @Test
    fun aMarkMadeElsewhereShowsOnTheRow() =
        channelsTest(lineup) { rig ->
            rig.frames.toggle(B)
            rig.open(this, current = A)
            assertTrue(
                rig.ui.rows
                    .first { it.id == B }
                    .fourByThree,
            )
            rig.frames.toggle(B)
            runCurrent()
            assertFalse(
                rig.ui.rows
                    .first { it.id == B }
                    .fourByThree,
            )
        }
}

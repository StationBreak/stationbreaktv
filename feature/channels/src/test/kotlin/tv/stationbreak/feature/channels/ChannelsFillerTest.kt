// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:OptIn(ExperimentalCoroutinesApi::class)

package tv.stationbreak.feature.channels

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.ChannelStatus
import tv.stationbreak.core.model.ChannelId

/** A channel's own filler (#1821): a Pro row on the actions panel that goes round the settings, Select by Select. */
class ChannelsFillerTest {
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
    fun selectGoesRoundTheSettingsAndTheRowSaysWhichItIsOn() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)
            val steps =
                listOf(
                    Choice.FillerFollows to FillerChoice.Off,
                    Choice.FillerOff to FillerChoice.AfterEvery(1, FillerContent.StationIds),
                    Choice.FillerStationIds to FillerChoice.AfterEvery(1, FillerContent.Videos),
                    Choice.FillerVideos to FillerChoice.AfterEvery(1, FillerContent.Both),
                    Choice.FillerBoth to null,
                )
            for ((shown, next) in steps) {
                assertNotNull("$shown is offered", choicesOf(rig.ui).firstOrNull { it == shown })
                rig.pick(shown)
                runCurrent()
                assertEquals(next, rig.fillers.chosen.value[A])
                assertEquals("the panel stays open", ChannelsPanel.Actions(A), rig.ui.panel)
            }
            assertEquals(emptyMap<ChannelId, FillerChoice>(), rig.fillers.chosen.value)
        }

    @Test
    fun aChannelsOwnCadenceIsKeptWhileTheContentChanges() {
        assertEquals(
            FillerChoice.AfterEvery(3, FillerContent.Videos),
            FillerChoice.AfterEvery(3, FillerContent.StationIds).nextFiller(),
        )
    }

    @Test
    fun theRowShowsAChoiceMadeElsewhere() =
        channelsTest(lineup) { rig ->
            rig.fillers.chosen.value = mapOf(B to FillerChoice.AfterEvery(2))
            rig.open(this)
            runCurrent()

            assertEquals(
                FillerChoice.AfterEvery(2),
                rig.ui.rows
                    .first { it.id == B }
                    .filler,
            )
            assertNull(
                rig.ui.rows
                    .first { it.id == A }
                    .filler,
            )
        }

    @Test
    fun aFreeViewerGetsTheProNoteAndNothingIsChosen() =
        channelsTest(lineup) { rig ->
            rig.pro.set(false)
            openRow(rig, A)
            rig.pick(Choice.FillerFollows)
            runCurrent()

            assertEquals(ChannelsPanel.NeedsPro(ProNeed.Filler, A), rig.ui.panel)
            assertEquals(emptyMap<ChannelId, FillerChoice>(), rig.fillers.chosen.value)
        }

    @Test
    fun aChoiceThatCouldNotBeStoredSaysSo() =
        channelsTest(lineup) { rig ->
            rig.fillers.failing = true
            openRow(rig, A)
            rig.pick(Choice.FillerFollows)
            runCurrent()

            assertEquals(ChannelsMessage.SaveFailed, rig.ui.message)
            assertEquals(emptyMap<ChannelId, FillerChoice>(), rig.fillers.chosen.value)
        }

    @Test
    fun aChannelThatIsOffHasNoFillerRow() =
        channelsTest(listOf(summary(A, 5, state = ChannelStatus.UserHidden))) { rig ->
            openRow(rig, A)

            assertEquals(emptyList<Choice>(), choicesOf(rig.ui).filter { it in FILLER_CHOICES })
        }
}

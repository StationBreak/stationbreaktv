// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:OptIn(ExperimentalCoroutinesApi::class)

package tv.stationbreak.feature.channels

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.model.ChannelId

/** The channel's watched row (#95): says the setting the channel is on, opens a list of three, and is free. */
class ChannelsWatchedTest {
    private val lineup = listOf(summary(A, 5), summary(B, 7))

    private fun ChannelsRig.pick(choice: Choice) {
        val target = choicesOf(ui).indexOf(choice)
        check(target >= 0) { "$choice is not offered: ${choicesOf(ui)}" }
        while (ui.choice != target) vm.panelMove(if (ui.choice < target) PanelMove.Down else PanelMove.Up)
        vm.panelSelect()
    }

    private suspend fun TestScope.openRow(
        rig: ChannelsRig,
        id: ChannelId,
    ) {
        rig.open(this, current = id)
        rig.vm.select()
    }

    @Test
    fun theRowSaysWhichSettingTheChannelIsOn() {
        assertEquals(Choice.WatchedInclude, watchedChoiceOf(WatchedPolicy.Include))
        assertEquals(Choice.WatchedSkip, watchedChoiceOf(WatchedPolicy.Skip))
        assertEquals(Choice.WatchedPrefer, watchedChoiceOf(WatchedPolicy.PreferUnwatched))
    }

    @Test
    fun rowsCarryTheChosenPolicyAndNeverNeedPro() {
        val chosen = WatchedChoices.NONE.with(A, WatchedPolicy.Skip, 0L)

        assertEquals(WatchedPolicy.Skip, chosen.chosen(A))
        assertEquals(WatchedPolicy.Include, chosen.chosen(ChannelId("starter:b")))
        WATCHED_CHOICES.forEach { assertNull(proNeedOf(it, null, isPro = false, canAddCustom = true)) }
        assertFalse(Choice.WatchedSkip in FILLER_CHOICES)
    }

    @Test
    fun theActionsPanelHasOneWatchedRowThatOpensTheList() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)

            assertEquals(1, choicesOf(rig.ui).count { it == Choice.Watched })
            assertEquals(emptyList<Choice>(), choicesOf(rig.ui).filter { it in WATCHED_OPTIONS })
            rig.pick(Choice.Watched)
            runCurrent()

            assertEquals(ChannelsPanel.WatchedPick(A), rig.ui.panel)
            assertEquals(WATCHED_OPTIONS, choicesOf(rig.ui))
            assertEquals(0, rig.ui.choice)
        }

    @Test
    fun theListStartsOnWhatTheChannelIsOnNow() =
        channelsTest(lineup) { rig ->
            rig.watched.chosen.value = WatchedChoices.NONE.with(A, WatchedPolicy.PreferUnwatched, 0L)
            rig.open(this, current = A)
            runCurrent()
            rig.vm.select()
            rig.pick(Choice.Watched)
            runCurrent()

            assertEquals(WATCHED_OPTIONS.indexOf(Choice.WatchedPrefer), rig.ui.choice)
        }

    @Test
    fun choosingARowStoresItClosesTheListAndLandsOnTheWatchedRow() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)
            rig.pick(Choice.Watched)
            runCurrent()
            rig.pick(Choice.WatchedSkip)
            runCurrent()

            assertEquals(listOf(A to WatchedPolicy.Skip), rig.watched.writes)
            assertEquals(ChannelsPanel.Actions(A), rig.ui.panel)
            assertEquals(Choice.Watched, choicesOf(rig.ui)[rig.ui.choice])
            assertEquals(
                WatchedPolicy.Skip,
                rig.ui.rows
                    .first { it.id == A }
                    .watched,
            )
        }

    @Test
    fun aFailedSaveSaysSoAndChangesNothing() =
        channelsTest(lineup) { rig ->
            rig.watched.failing = true
            openRow(rig, A)
            rig.pick(Choice.Watched)
            runCurrent()
            rig.pick(Choice.WatchedPrefer)
            runCurrent()

            assertEquals(ChannelsMessage.SaveFailed, rig.ui.message)
            assertEquals(
                WatchedPolicy.Include,
                rig.ui.rows
                    .first { it.id == A }
                    .watched,
            )
        }

    @Test
    fun backFromTheListChangesNothingAndLandsOnTheWatchedRow() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)
            rig.pick(Choice.Watched)
            runCurrent()
            rig.vm.dismiss()
            runCurrent()

            assertEquals(ChannelsPanel.Actions(A), rig.ui.panel)
            assertEquals(Choice.Watched, choicesOf(rig.ui)[rig.ui.choice])
            assertEquals(emptyList<Pair<ChannelId, WatchedPolicy>>(), rig.watched.writes)
        }
}

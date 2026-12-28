// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:OptIn(ExperimentalCoroutinesApi::class)

package tv.stationbreak.feature.channels

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.domain.lineup.ChannelStatus
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId

/** A channel's own filler (#1821, #1884): a Pro row on the actions panel that opens a list of five radio rows. */
class ChannelsFillerTest {
    private val lineup = listOf(summary(A, 5), summary(B, 7))
    private val ids = FillerChoice.AfterEvery(1, FillerContent.StationIds)

    private fun ChannelsRig.focus(choice: Choice) {
        val target = choicesOf(ui).indexOf(choice)
        check(target >= 0) { "$choice is not offered: ${choicesOf(ui)}" }
        while (ui.choice != target) vm.panelMove(if (ui.choice < target) PanelMove.Down else PanelMove.Up)
    }

    private fun ChannelsRig.pick(choice: Choice) {
        focus(choice)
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
    fun theActionsPanelHasOneFillerRowThatOpensTheList() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)

            assertEquals(1, choicesOf(rig.ui).count { it == Choice.Filler })
            assertEquals(emptyList<Choice>(), choicesOf(rig.ui).filter { it in FILLER_OPTIONS })
            rig.pick(Choice.Filler)
            runCurrent()

            assertEquals(ChannelsPanel.FillerPick(A), rig.ui.panel)
            assertEquals(FILLER_OPTIONS, choicesOf(rig.ui))
            assertEquals(0, rig.ui.choice)
        }

    @Test
    fun theListStartsOnWhatTheChannelIsOnNow() =
        channelsTest(lineup) { rig ->
            rig.fillers.chosen.value = mapOf(A to ids)
            openRow(rig, A)
            rig.pick(Choice.Filler)
            runCurrent()

            assertEquals(FILLER_OPTIONS.indexOf(Choice.FillerStationIds), rig.ui.choice)
        }

    @Test
    fun choosingARowStoresItAndGoesBackToTheFillerRow() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)
            rig.pick(Choice.Filler)
            runCurrent()
            rig.pick(Choice.FillerStationIds)
            runCurrent()

            assertEquals(ids, rig.fillers.chosen.value[A])
            assertEquals(ChannelsPanel.Actions(A), rig.ui.panel)
            assertEquals(Choice.Filler, choicesOf(rig.ui)[rig.ui.choice])
        }

    @Test
    fun theFirstRowGivesTheChannelsOwnChoiceBackToTheDefault() =
        channelsTest(lineup) { rig ->
            rig.fillers.chosen.value = mapOf(A to ids)
            openRow(rig, A)
            rig.pick(Choice.Filler)
            runCurrent()
            rig.pick(Choice.FillerFollows)
            runCurrent()

            assertEquals(emptyMap<ChannelId, FillerChoice>(), rig.fillers.chosen.value)
        }

    @Test
    fun aChannelsOwnCadenceIsKeptWhileTheContentChanges() {
        val three = FillerChoice.AfterEvery(3, FillerContent.StationIds)

        assertEquals(FillerChoice.AfterEvery(3, FillerContent.Videos), Choice.FillerVideos.fillerOption(three))
        assertEquals(FillerChoice.AfterEvery(1, FillerContent.Both), Choice.FillerBoth.fillerOption(null))
        assertEquals(FillerChoice.Off, Choice.FillerOff.fillerOption(three))
        assertNull(Choice.FillerFollows.fillerOption(three))
    }

    @Test
    fun backFromTheListChangesNothingAndLandsOnTheFillerRow() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)
            rig.pick(Choice.Filler)
            runCurrent()
            rig.vm.dismiss()
            runCurrent()

            assertEquals(ChannelsPanel.Actions(A), rig.ui.panel)
            assertEquals(Choice.Filler, choicesOf(rig.ui)[rig.ui.choice])
            assertEquals(emptyMap<ChannelId, FillerChoice>(), rig.fillers.chosen.value)
        }

    @Test
    fun theScreenReadsTheDefaultAndWhetherALibraryIsChosen() =
        channelsTest(lineup) { rig ->
            rig.fillers.default.value = ids
            rig.fillers.library.value = CanonicalId.parse("a".repeat(32))
            rig.open(this)
            runCurrent()

            assertEquals(ids, rig.ui.fillerDefault)
            assertEquals(true, rig.ui.fillerLibraryChosen)
        }

    @Test
    fun theScreenReadsTheChosenLibrarysName() =
        channelsTest(lineup) { rig ->
            val library = CanonicalId.parse("a".repeat(32))
            rig.fillers.names[library] = "Old Cartoons"
            rig.fillers.library.value = library
            rig.open(this)
            runCurrent()

            assertEquals("Old Cartoons", rig.ui.fillerLibraryName)
        }

    @Test
    fun aChannelWhoseRulesAirFillerSaysSoOnceItsPanelOpens() =
        channelsTest(lineup) { rig ->
            rig.fillers.ownRules += A
            openRow(rig, A)
            runCurrent()

            assertEquals(setOf(A), rig.ui.rulesFiller)
        }

    @Test
    fun aChannelWithNoFillerInItsRulesIsNotMarked() =
        channelsTest(lineup) { rig ->
            openRow(rig, A)
            runCurrent()

            assertEquals(emptySet<ChannelId>(), rig.ui.rulesFiller)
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
            rig.pick(Choice.Filler)
            runCurrent()

            assertEquals(ChannelsPanel.NeedsPro(ProNeed.Filler, A), rig.ui.panel)
            assertEquals(emptyMap<ChannelId, FillerChoice>(), rig.fillers.chosen.value)
        }

    @Test
    fun aChoiceThatCouldNotBeStoredSaysSo() =
        channelsTest(lineup) { rig ->
            rig.fillers.failing = true
            openRow(rig, A)
            rig.pick(Choice.Filler)
            runCurrent()
            rig.pick(Choice.FillerOff)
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

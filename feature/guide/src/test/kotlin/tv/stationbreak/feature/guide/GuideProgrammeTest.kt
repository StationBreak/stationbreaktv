// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import org.junit.Assert.assertEquals
import org.junit.Test

class GuideProgrammeTest {
    private fun cell(
        start: Long,
        end: Long,
    ) = GuideCell(start, end, CellKind.Program, "Show", null, null)

    @Test
    fun aCellIsLaterOnAirOrAiredAgainstNow() {
        assertEquals(ProgrammeTiming.Later, timingOf(cell(100, 200), 50))
        assertEquals(ProgrammeTiming.OnAir, timingOf(cell(100, 200), 100))
        assertEquals(ProgrammeTiming.Aired, timingOf(cell(100, 200), 200))
    }

    @Test
    fun aLaterProgrammeOffersPlayNowWatchChannelAndCancel() {
        assertEquals(
            listOf(ProgrammeAction.PlayNow, ProgrammeAction.WatchChannel, ProgrammeAction.Cancel),
            programmeActions(ProgrammeTiming.Later, held = false, playNow = true, startOver = false),
        )
    }

    @Test
    fun anAiredProgrammeHasNoWatchChannel() {
        assertEquals(
            listOf(ProgrammeAction.PlayNow, ProgrammeAction.Cancel),
            programmeActions(ProgrammeTiming.Aired, held = false, playNow = true, startOver = true),
        )
    }

    @Test
    fun theHeldDialogOnTheProgrammeOnAirLeadsWithWatchAndOffersStartOver() {
        assertEquals(
            listOf(
                ProgrammeAction.Watch,
                ProgrammeAction.StartOver,
                ProgrammeAction.PlayNow,
                ProgrammeAction.Cancel,
            ),
            programmeActions(ProgrammeTiming.OnAir, held = true, playNow = true, startOver = true),
        )
    }

    @Test
    fun withoutPlayNowOrStartOverTheRowsAreWatchAndCancel() {
        assertEquals(
            listOf(ProgrammeAction.WatchChannel, ProgrammeAction.Cancel),
            programmeActions(ProgrammeTiming.Later, held = false, playNow = false, startOver = false),
        )
        assertEquals(
            listOf(ProgrammeAction.Watch, ProgrammeAction.Cancel),
            programmeActions(ProgrammeTiming.OnAir, held = true, playNow = false, startOver = false),
        )
    }

    @Test
    fun focusStartsOnPlayNowForProWatchChannelOtherwiseAndCancelForAnAiredProgramme() {
        val later = programmeActions(ProgrammeTiming.Later, held = false, playNow = true, startOver = false)
        assertEquals(0, programmeStartFocus(later, pro = true))
        assertEquals(1, programmeStartFocus(later, pro = false))
        val aired = programmeActions(ProgrammeTiming.Aired, held = false, playNow = true, startOver = false)
        assertEquals(0, programmeStartFocus(aired, pro = true))
        assertEquals(aired.lastIndex, programmeStartFocus(aired, pro = false))
    }

    @Test
    fun theHeldDialogStartsOnWatchWhoeverIsViewing() {
        val held = programmeActions(ProgrammeTiming.OnAir, held = true, playNow = true, startOver = true)
        assertEquals(0, programmeStartFocus(held, pro = true))
        assertEquals(0, programmeStartFocus(held, pro = false))
    }
}

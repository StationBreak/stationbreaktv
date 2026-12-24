// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.RemoteKey

/** The Lineup changes screen's steps and keys (#991): the list, undo, the PIN, and what each answer does. */
class ChangesSheetTest {
    private fun row(
        id: String,
        what: ChangeWhat = ChangeWhat.Hidden,
        title: ChangeTitleKind = ChangeTitleKind.Movie,
    ) = ChangeRow(id, title, what, null, id, null)

    private val a = row("a")
    private val b = row("b", title = ChangeTitleKind.Series)
    private val c = row("c", ChangeWhat.Explicit)
    private val list = ChangeList(listOf(a, b, c), fromPro = false)

    private fun open() = ChangesSheet().loaded(list)

    private fun ChangesSheet.keys(vararg keys: RemoteKey): ChangesTurn {
        var turn = ChangesTurn(this)
        for (key in keys) turn = turn.sheet.press(key)
        return turn
    }

    private fun ChangesSheet.typed(pin: String): ChangesTurn {
        var turn = ChangesTurn(this)
        for (ch in pin) turn = turn.sheet.digit(ch.digitToInt())
        return turn
    }

    @Test
    fun noListMeansNothingToShowAndBackLeaves() {
        val sheet = ChangesSheet().loaded(null)
        assertEquals(ChangesStep.Nothing, sheet.step)
        assertEquals(ChangesEffect.Close, sheet.press(RemoteKey.Back).effect)
        assertNull(sheet.press(RemoteKey.Select).effect)
    }

    @Test
    fun anEmptyListSaysSo() {
        val sheet = ChangesSheet().loaded(ChangeList(emptyList(), false))
        assertEquals(ChangesStep.Empty, sheet.step)
        assertNull(sheet.press(RemoteKey.Select).effect)
    }

    @Test
    fun theRowsOpenOnTheFirstAndTheFocusStopsAtTheEnds() {
        assertEquals(ChangesStep.Rows(0), open().step)
        // Above the first row is the rebuild action, and Up stops there.
        assertEquals(ChangesStep.Rows(REBUILD), open().keys(RemoteKey.Up).sheet.step)
        assertEquals(ChangesStep.Rows(REBUILD), open().keys(RemoteKey.Up, RemoteKey.Up).sheet.step)
        assertEquals(ChangesStep.Rows(0), open().keys(RemoteKey.Up, RemoteKey.Down).sheet.step)
        assertEquals(ChangesStep.Rows(2), open().keys(RemoteKey.Down, RemoteKey.Down, RemoteKey.Down).sheet.step)
    }

    @Test
    fun aLongListIsWalkedToTheEndAndBack() {
        val many = ChangeList((0 until 500).map { row("r$it") }, fromPro = false)
        var sheet = ChangesSheet().loaded(many)
        repeat(600) { sheet = sheet.press(RemoteKey.Down).sheet }
        assertEquals(ChangesStep.Rows(499), sheet.step)
        repeat(600) { sheet = sheet.press(RemoteKey.Up).sheet }
        assertEquals(ChangesStep.Rows(REBUILD), sheet.step)
    }

    @Test
    fun selectAsksToUndoTheFocusedRowAndWaits() {
        val turn = open().keys(RemoteKey.Down, RemoteKey.Select)
        assertEquals(ChangesEffect.Undo(b, null), turn.effect)
        assertEquals(true, turn.sheet.busy)
        // While it is awaited only Back does anything.
        assertNull(turn.sheet.press(RemoteKey.Select).effect)
        assertEquals(ChangesEffect.Close, turn.sheet.press(RemoteKey.Back).effect)
    }

    @Test
    fun backOnTheRowsCloses() {
        assertEquals(ChangesEffect.Close, open().press(RemoteKey.Back).effect)
    }

    @Test
    fun aSavedUndoSaysSoAndAsksForTheListAgain() {
        val asked = open().keys(RemoteKey.Down, RemoteKey.Select).sheet
        val turn = asked.answered(b, ChipReply.Saved)
        assertEquals(ChangesEffect.Reload, turn.effect)
        assertEquals(ChangesNotice.Undone, turn.sheet.notice)
        assertFalse(turn.sheet.busy)
        // The list comes back one shorter and the focus stays on the row now under it.
        val after = turn.sheet.loaded(ChangeList(listOf(a, c), false))
        assertEquals(ChangesStep.Rows(1), after.step)
    }

    @Test
    fun theFocusIsKeptInRangeWhenTheLastRowGoes() {
        val last = open().keys(RemoteKey.Down, RemoteKey.Down).sheet
        val after = last.loaded(ChangeList(listOf(a, b), false))
        assertEquals(ChangesStep.Rows(1), after.step)
    }

    @Test
    fun undoingTheOnlyRowLeavesTheEmptyState() {
        val after = open().loaded(ChangeList(emptyList(), false))
        assertEquals(ChangesStep.Empty, after.step)
    }

    @Test
    fun aPinSetAsksForItThenTakesFourDigitsAndUndoesWithThem() {
        val asked =
            open()
                .keys(RemoteKey.Select)
                .sheet
                .answered(a, ChipReply.NeedsPin)
                .sheet
        assertEquals(ChangesStep.Pin(a), asked.step)
        val typed = asked.typed("1234")
        assertEquals(ChangesEffect.Undo(a, "1234"), typed.effect)
        assertEquals(true, typed.sheet.busy)
    }

    @Test
    fun noDigitIsTakenWhileAnAnswerIsAwaitedOrOutsideThePinStep() {
        val asked = open().answered(a, ChipReply.NeedsPin).sheet
        val busy = asked.typed("1234").sheet
        assertNull(busy.digit(5).effect)
        assertNull(open().digit(1).effect)
    }

    @Test
    fun aWrongPinStartsOverWithHowManyTriesAreLeft() {
        val asked = open().answered(a, ChipReply.NeedsPin).sheet
        val wrong =
            asked
                .typed("0000")
                .sheet
                .answered(a, ChipReply.Wrong(1))
                .sheet
        assertEquals(ChangesStep.Pin(a, ""), wrong.step)
        assertEquals(ChangesNotice.Said(ChipNotice.PinWrong(1)), wrong.notice)
        assertFalse(wrong.busy)
    }

    @Test
    fun aLockoutTakesNoDigitsUntilItRunsOut() {
        val asked = open().answered(a, ChipReply.NeedsPin).sheet
        val locked =
            asked
                .typed("0000")
                .sheet
                .answered(a, ChipReply.LockedOut(30_000))
                .sheet
        assertNull(locked.digit(1).effect)
        assertEquals(ChangesStep.Pin(a, ""), locked.digit(1).sheet.step)
        val open = locked.unlocked()
        assertNull(open.notice)
        assertEquals(ChangesStep.Pin(a, "1"), open.digit(1).sheet.step)
    }

    @Test
    fun deleteRemovesTheLastDigitAndBackLeavesThePinStepOnTheSameRow() {
        val asked =
            open()
                .keys(RemoteKey.Down)
                .sheet
                .answered(b, ChipReply.NeedsPin)
                .sheet
        val typed = asked.typed("12").sheet
        assertEquals(ChangesStep.Pin(b, "1"), typed.deleted().sheet.step)
        assertEquals(ChangesStep.Rows(1), typed.press(RemoteKey.Back).sheet.step)
    }

    @Test
    fun thePadFocusMovesAndOkTypesTheDigitUnderIt() {
        val asked = open().answered(a, ChipReply.NeedsPin).sheet
        val moved = asked.keys(RemoteKey.Left).sheet
        assertEquals(PadKey.D4, (moved.step as ChangesStep.Pin).key)
        assertEquals(ChangesStep.Pin(a, "4", PadKey.D4), moved.press(RemoteKey.Select).sheet.step)
    }

    @Test
    fun theOtherAnswersReturnToTheRowsWithWhatHappened() {
        val cases =
            mapOf(
                ChipReply.Unavailable to ChipNotice.Unavailable,
                ChipReply.Refused to ChipNotice.Refused,
                ChipReply.ProRequired to ChipNotice.ProRequired,
            )
        for ((reply, notice) in cases) {
            val turn = open().keys(RemoteKey.Down).sheet.answered(b, reply)
            assertEquals(ChangesStep.Rows(1), turn.sheet.step)
            assertEquals(ChangesNotice.Said(notice), turn.sheet.notice)
            assertNull(turn.effect)
        }
    }

    private fun ChangesSheet.at(state: RebuildState) = copy(rebuild = state)

    private fun ChangesSheet.onRebuild() = keys(RemoteKey.Up).sheet

    @Test
    fun selectOnTheRebuildActionAsksForItAndWaits() {
        val turn = open().at(RebuildState.Pending).onRebuild().press(RemoteKey.Select)
        assertEquals(ChangesEffect.Rebuild(null), turn.effect)
        assertEquals(true, turn.sheet.busy)
        // While it is awaited only Back does anything: a second press never asks again.
        assertNull(turn.sheet.press(RemoteKey.Select).effect)
        assertEquals(ChangesEffect.Close, turn.sheet.press(RemoteKey.Back).effect)
    }

    @Test
    fun theRebuildActionDoesNothingWhileRunningOrUpToDate() {
        for (state in listOf(RebuildState.Running, RebuildState.UpToDate)) {
            val turn = open().at(state).onRebuild().press(RemoteKey.Select)
            assertNull(turn.effect)
            assertFalse(turn.sheet.busy)
            assertEquals(ChangesStep.Rows(REBUILD), turn.sheet.step)
        }
    }

    @Test
    fun selectOnARowStillUndoesIt() {
        assertEquals(ChangesEffect.Undo(a, null), open().at(RebuildState.Pending).press(RemoteKey.Select).effect)
    }

    @Test
    fun withNoRowsTheRebuildActionIsTheOnlyThingToPress() {
        val empty = ChangesSheet().loaded(ChangeList(emptyList(), false))
        assertEquals(ChangesEffect.Rebuild(null), empty.at(RebuildState.Pending).press(RemoteKey.Select).effect)
        assertNull(empty.at(RebuildState.UpToDate).press(RemoteKey.Select).effect)
        assertEquals(ChangesEffect.Close, empty.press(RemoteKey.Back).effect)
    }

    @Test
    fun aRebuiltDaySaysSoAndAFailureSaysThat() {
        val asked =
            open()
                .at(RebuildState.Pending)
                .onRebuild()
                .press(RemoteKey.Select)
                .sheet
        val done = asked.rebuilt(RebuildReply.Done)
        assertEquals(ChangesNotice.Rebuilt, done.sheet.notice)
        assertEquals(ChangesStep.Rows(REBUILD), done.sheet.step)
        assertFalse(done.sheet.busy)
        assertNull(done.effect)
        val failed = asked.rebuilt(RebuildReply.Failed)
        assertEquals(ChangesNotice.RebuildFailed, failed.sheet.notice)
        assertFalse(failed.sheet.busy)
    }

    @Test
    fun aRebuildThatWasRunningOrNotNeededSaysNothingNew() {
        val asked =
            open()
                .at(RebuildState.Pending)
                .onRebuild()
                .press(RemoteKey.Select)
                .sheet
        for (reply in listOf(RebuildReply.Running, RebuildReply.UpToDate)) {
            val turn = asked.rebuilt(reply)
            assertNull(turn.sheet.notice)
            assertFalse(turn.sheet.busy)
            assertEquals(ChangesStep.Rows(REBUILD), turn.sheet.step)
        }
    }

    @Test
    fun aPinSetAsksForItBeforeARebuildAndRebuildsWithIt() {
        val asked =
            open()
                .at(RebuildState.Pending)
                .onRebuild()
                .press(RemoteKey.Select)
                .sheet
        val pin = asked.rebuilt(RebuildReply.NeedsPin).sheet
        assertEquals(ChangesStep.Pin(null), pin.step)
        val typed = pin.typed("1234")
        assertEquals(ChangesEffect.Rebuild("1234"), typed.effect)
        assertEquals(true, typed.sheet.busy)
        val wrong = typed.sheet.rebuilt(RebuildReply.Wrong(1)).sheet
        assertEquals(ChangesStep.Pin(null, ""), wrong.step)
        assertEquals(ChangesNotice.Said(ChipNotice.PinWrong(1)), wrong.notice)
        val locked = wrong.rebuilt(RebuildReply.LockedOut(30_000)).sheet
        assertEquals(ChangesNotice.Said(ChipNotice.PinLocked(30_000)), locked.notice)
        assertNull(locked.digit(1).effect)
    }

    @Test
    fun backOnTheRebuildPinStepReturnsToTheRebuildAction() {
        val pin = open().onRebuild().rebuilt(RebuildReply.NeedsPin).sheet
        assertEquals(ChangesStep.Rows(REBUILD), pin.press(RemoteKey.Back).sheet.step)
        val empty = ChangesSheet().loaded(ChangeList(emptyList(), false)).rebuilt(RebuildReply.NeedsPin).sheet
        assertEquals(ChangesStep.Empty, empty.press(RemoteKey.Back).sheet.step)
    }

    @Test
    fun theFocusOnTheRebuildActionSurvivesTheListBeingReadAgain() {
        val after = open().onRebuild().loaded(ChangeList(listOf(a, b), false))
        assertEquals(ChangesStep.Rows(REBUILD), after.step)
    }
}

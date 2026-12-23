// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.RemoteKey

/** The chip sheet's steps and keys (#991): what each key does, what each answer does, and the undo. */
class ChipSheetTest {
    private val free =
        ChipMenu(
            ChipState.Normal,
            null,
            listOf(ChipRow.Hide, ChipRow.MoveToBandPro, ChipRow.MarkExplicitPro),
            emptyList(),
        )
    private val pro =
        ChipMenu(
            ChipState.Normal,
            null,
            listOf(ChipRow.Hide, ChipRow.MoveToBand, ChipRow.MarkExplicit),
            listOf(ChipBand.Kids, ChipBand.Adults),
        )
    private val hidden = ChipMenu(ChipState.Hidden, null, listOf(ChipRow.Unhide), emptyList())
    private val withSeriesHidden = ChipMenu(ChipState.HiddenWithSeries, null, emptyList(), emptyList())

    private fun movie(menu: ChipMenu) = ChipOffer(listOf(ChipScope.Item), mapOf(ChipScope.Item to menu), ChipScope.Item)

    private fun episode(
        item: ChipMenu,
        series: ChipMenu,
        start: ChipScope = ChipScope.Item,
    ) = ChipOffer(
        listOf(ChipScope.Item, ChipScope.Series),
        mapOf(ChipScope.Item to item, ChipScope.Series to series),
        start,
    )

    private fun ChipSheet.keys(vararg keys: RemoteKey): ChipTurn {
        var turn = ChipTurn(this)
        for (key in keys) turn = turn.sheet.press(key)
        return turn
    }

    // Opening.

    @Test
    fun withNothingToActOnTheSheetSaysSoAndBackLeaves() {
        val sheet = ChipSheet().opened(null)
        assertEquals(ChipStep.Nothing, sheet.step)
        assertEquals(ChipEffect.Close, sheet.press(RemoteKey.Back).effect)
        assertNull(sheet.press(RemoteKey.Select).effect)
    }

    @Test
    fun aMovieOpensOnItsMenu() {
        assertEquals(ChipStep.Menu(), ChipSheet().opened(movie(free)).step)
    }

    @Test
    fun anEpisodeAsksWhichFirstAndASeriesAlreadyHiddenGoesStraightToTheSeries() {
        val asked = ChipSheet().opened(episode(free, free))
        assertEquals(ChipStep.Scopes(), asked.step)
        val series = ChipSheet().opened(episode(withSeriesHidden, hidden, start = ChipScope.Series))
        assertEquals(ChipStep.Menu(), series.step)
        assertEquals(ChipScope.Series, series.scope)
    }

    @Test
    fun theScopeChoiceIsTheScopesMenu() {
        val asked = ChipSheet().opened(episode(free, pro))
        val series = asked.keys(RemoteKey.Down, RemoteKey.Select).sheet
        assertEquals(ChipScope.Series, series.scope)
        assertEquals(pro, series.menu)
        // Back from the menu returns to the scope, on the one that was chosen.
        assertEquals(ChipStep.Scopes(1), series.press(RemoteKey.Back).sheet.step)
    }

    // The menu.

    @Test
    fun theFocusStopsAtEitherEnd() {
        val sheet = ChipSheet().opened(movie(pro))
        assertEquals(ChipStep.Menu(0), sheet.press(RemoteKey.Up).sheet.step)
        val pastTheEnd = sheet.keys(RemoteKey.Down, RemoteKey.Down, RemoteKey.Down, RemoteKey.Down)
        assertEquals(ChipStep.Menu(2), pastTheEnd.sheet.step)
    }

    @Test
    fun aMenuWithNoRowsHasNoFocusToLose() {
        val sheet = ChipSheet().opened(movie(withSeriesHidden))
        assertEquals(ChipStep.Menu(0), sheet.press(RemoteKey.Down).sheet.step)
        assertNull(sheet.press(RemoteKey.Select).effect)
    }

    @Test
    fun hideAsksForTheActionAndWaits() {
        val turn = ChipSheet().opened(movie(free)).press(RemoteKey.Select)
        assertEquals(ChipEffect.Apply(ChipScope.Item, ChipDo.Hide, null), turn.effect)
        assertTrue(turn.sheet.busy)
    }

    @Test
    fun unhideIsTheOnlyRowOfAHiddenTitle() {
        val turn = ChipSheet().opened(movie(hidden)).press(RemoteKey.Select)
        assertEquals(ChipEffect.Apply(ChipScope.Item, ChipDo.Unhide, null), turn.effect)
    }

    @Test
    fun aFreeViewersProRowsOpenThePurchaseNotAnAction() {
        val sheet = ChipSheet().opened(movie(free))
        assertEquals(ChipEffect.SeePro, sheet.keys(RemoteKey.Down, RemoteKey.Select).effect)
        assertEquals(ChipEffect.SeePro, sheet.keys(RemoteKey.Down, RemoteKey.Down, RemoteKey.Select).effect)
    }

    @Test
    fun moveToBandListsOnlyTheBandsItIsGivenAndChoosesOne() {
        val bands = ChipSheet().opened(movie(pro)).keys(RemoteKey.Down, RemoteKey.Select).sheet
        assertEquals(ChipStep.Bands(0), bands.step)
        val turn = bands.keys(RemoteKey.Down, RemoteKey.Select)
        assertEquals(ChipEffect.Apply(ChipScope.Item, ChipDo.MoveTo(ChipBand.Adults), null), turn.effect)
    }

    @Test
    fun backFromTheBandsReturnsToTheMenu() {
        val bands = ChipSheet().opened(movie(pro)).keys(RemoteKey.Down, RemoteKey.Select).sheet
        assertEquals(ChipStep.Menu(), bands.press(RemoteKey.Back).sheet.step)
    }

    @Test
    fun markExplicitAsksForItsAction() {
        val turn = ChipSheet().opened(movie(pro)).keys(RemoteKey.Down, RemoteKey.Down, RemoteKey.Select)
        assertEquals(ChipEffect.Apply(ChipScope.Item, ChipDo.MarkExplicit, null), turn.effect)
    }

    @Test
    fun backFromAMovieMenuClosesTheSheet() {
        assertEquals(ChipEffect.Close, ChipSheet().opened(movie(free)).press(RemoteKey.Back).effect)
    }

    // The answers.

    private fun asked(menu: ChipMenu = free): ChipSheet = ChipSheet().opened(movie(menu)).press(RemoteKey.Select).sheet

    @Test
    fun savedShowsWhatWasDoneWithAnUndo() {
        val done = asked().answered(ChipDo.Hide, ChipReply.Saved)
        assertEquals(ChipStep.Done(ChipDo.Hide, undoable = true), done.step)
        assertFalse(done.busy)
    }

    @Test
    fun undoAsksForTheOppositeActionAndIsNotUndoneAgain() {
        val done = asked().answered(ChipDo.Hide, ChipReply.Saved)
        val turn = done.press(RemoteKey.Select)
        assertEquals(ChipEffect.Apply(ChipScope.Item, ChipDo.Unhide, null), turn.effect)
        val undone = turn.sheet.answered(ChipDo.Unhide, ChipReply.Saved)
        assertEquals(ChipStep.Done(ChipDo.Unhide, undoable = false), undone.step)
        // With no undo, the one row closes.
        assertEquals(ChipEffect.Close, undone.press(RemoteKey.Select).effect)
    }

    @Test
    fun doneClosesFromItsSecondRowAndFromBack() {
        val done = asked().answered(ChipDo.Hide, ChipReply.Saved)
        assertEquals(ChipEffect.Close, done.keys(RemoteKey.Down, RemoteKey.Select).effect)
        assertEquals(ChipEffect.Close, done.press(RemoteKey.Back).effect)
    }

    @Test
    fun undoOfEachAction() {
        assertEquals(ChipDo.Unhide, undoOf(ChipDo.Hide))
        assertEquals(ChipDo.Hide, undoOf(ChipDo.Unhide))
        assertEquals(ChipDo.Restore, undoOf(ChipDo.MarkExplicit))
        assertEquals(ChipDo.Restore, undoOf(ChipDo.MoveTo(ChipBand.Teens)))
        assertNull(undoOf(ChipDo.Restore))
    }

    @Test
    fun aRefusalReturnsToTheMenuWithItsNoticeAndChangesNothing() {
        val sheet = asked(pro).answered(ChipDo.Hide, ChipReply.Refused)
        assertEquals(ChipStep.Menu(), sheet.step)
        assertEquals(ChipNotice.Refused, sheet.notice)
        assertEquals(ChipNotice.Unavailable, asked().answered(ChipDo.Hide, ChipReply.Unavailable).notice)
        assertEquals(ChipNotice.ProRequired, asked().answered(ChipDo.Hide, ChipReply.ProRequired).notice)
    }

    @Test
    fun theNextKeyClearsTheNotice() {
        val sheet = asked().answered(ChipDo.Hide, ChipReply.Refused)
        assertNull(sheet.press(RemoteKey.Select).sheet.notice)
    }

    @Test
    fun whileAnAnswerIsAwaitedOnlyBackActs() {
        val busy = ChipSheet().opened(movie(pro)).press(RemoteKey.Select).sheet
        assertTrue(busy.busy)
        assertEquals(busy, busy.press(RemoteKey.Down).sheet)
        assertNull(busy.press(RemoteKey.Select).effect)
        assertEquals(ChipEffect.Close, busy.press(RemoteKey.Back).effect)
    }

    // The PIN.

    private fun pinAsked(): ChipSheet = asked().answered(ChipDo.Hide, ChipReply.NeedsPin)

    @Test
    fun aPinAnswerOpensThePadForTheSameAction() {
        assertEquals(ChipStep.Pin(ChipDo.Hide), pinAsked().step)
    }

    @Test
    fun thePadTakesFourDigitsAndThenAsksForTheActionWithThem() {
        var turn = ChipTurn(pinAsked())
        for (digit in listOf(1, 2, 3)) turn = turn.sheet.digit(digit)
        assertNull(turn.effect)
        assertEquals("123", (turn.sheet.step as ChipStep.Pin).digits)
        turn = turn.sheet.digit(4)
        assertEquals(ChipEffect.Apply(ChipScope.Item, ChipDo.Hide, "1234"), turn.effect)
        assertTrue(turn.sheet.busy)
        // Nothing more is typed while the answer is awaited.
        assertEquals(turn.sheet, turn.sheet.digit(5).sheet)
    }

    @Test
    fun deleteTakesOneDigitBack() {
        val typed =
            pinAsked()
                .digit(1)
                .sheet
                .digit(2)
                .sheet
        assertEquals("1", (typed.deleted().sheet.step as ChipStep.Pin).digits)
        assertEquals("", (pinAsked().deleted().sheet.step as ChipStep.Pin).digits)
    }

    @Test
    fun theDirectionsMoveTheFocusAndOkTypesTheKeyUnderIt() {
        val pad = pinAsked()
        assertEquals(PadKey.D5, (pad.step as ChipStep.Pin).key)
        val moved = pad.press(RemoteKey.Left).sheet
        assertEquals(PadKey.D4, (moved.step as ChipStep.Pin).key)
        assertEquals("4", (moved.press(RemoteKey.Select).sheet.step as ChipStep.Pin).digits)
        // Down twice reaches Delete (there is no Forgot PIN? row on the chip's pad), and OK on it deletes.
        val foot =
            moved
                .press(RemoteKey.Select)
                .sheet
                .keys(RemoteKey.Down, RemoteKey.Down)
                .sheet
        assertEquals(PadKey.Delete, (foot.step as ChipStep.Pin).key)
        assertEquals("", (foot.press(RemoteKey.Select).sheet.step as ChipStep.Pin).digits)
        assertEquals(PadKey.Delete, (foot.press(RemoteKey.Down).sheet.step as ChipStep.Pin).key)
    }

    @Test
    fun aWrongPinClearsTheDigitsAndSaysHowManyTriesAreLeft() {
        val typed =
            pinAsked()
                .digit(1)
                .sheet
                .digit(2)
                .sheet
                .digit(3)
                .sheet
                .digit(4)
                .sheet
        val wrong = typed.answered(ChipDo.Hide, ChipReply.Wrong(triesLeft = 2))
        assertEquals(ChipStep.Pin(ChipDo.Hide), wrong.step)
        assertEquals(ChipNotice.PinWrong(2), wrong.notice)
        assertFalse(wrong.busy)
    }

    @Test
    fun aLockoutTakesNoDigitsUntilItEnds() {
        val typed =
            pinAsked()
                .digit(1)
                .sheet
                .digit(2)
                .sheet
                .digit(3)
                .sheet
                .digit(4)
                .sheet
        val locked = typed.answered(ChipDo.Hide, ChipReply.LockedOut(30_000))
        assertEquals(ChipNotice.PinLocked(30_000), locked.notice)
        assertEquals(locked, locked.digit(1).sheet)
        assertEquals(locked, locked.deleted().sheet)
        assertNull(locked.unlocked().notice)
        assertEquals(
            "1",
            (
                locked
                    .unlocked()
                    .digit(1)
                    .sheet.step as ChipStep.Pin
            ).digits,
        )
    }

    @Test
    fun backFromThePadCancelsTheActionAndKeepsTheMenu() {
        val back = pinAsked().digit(1).sheet.press(RemoteKey.Back)
        assertEquals(ChipStep.Menu(), back.sheet.step)
        assertNull(back.effect)
    }

    @Test
    fun aRightPinThenAnswersSavedAsAnyOther() {
        val typed =
            pinAsked()
                .digit(1)
                .sheet
                .digit(2)
                .sheet
                .digit(3)
                .sheet
                .digit(4)
                .sheet
        assertEquals(ChipStep.Done(ChipDo.Hide, true), typed.answered(ChipDo.Hide, ChipReply.Saved).step)
    }

    @Test
    fun digitsOutsideThePinStepDoNothing() {
        val sheet = ChipSheet().opened(movie(free))
        assertEquals(sheet, sheet.digit(3).sheet)
        assertEquals(sheet, sheet.deleted().sheet)
    }

    // Taking a title off a channel changes today's guide (#1611); putting one back waits for the next day.
    @Test
    fun theDoneNote_saysToday_onlyWhenTheTitleIsTakenOut() {
        val moves = listOf(ChipDo.MarkExplicit, ChipDo.MoveTo(ChipBand.Kids))

        assertEquals(R.string.chip_done_note_hide, doneNote(ChipDo.Hide))
        assertEquals(setOf(R.string.chip_done_note), moves.map(::doneNote).toSet())
        assertEquals(R.string.chip_done_note_back, doneNote(ChipDo.Unhide))
        assertEquals(R.string.chip_done_note_back, doneNote(ChipDo.Restore))
    }
}

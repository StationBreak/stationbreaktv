// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.moved

// What each step of the Lineup changes screen does with a remote key: [ChangesSheet.press] hands the key to the step.

internal fun ChangesSheet.onRows(
    here: ChangesStep.Rows,
    key: RemoteKey,
): ChangesTurn =
    when (key) {
        RemoteKey.Up -> ChangesTurn(copy(step = here.copy(focus = nudgedRows(here.focus, -1, rows.size))))
        RemoteKey.Down -> ChangesTurn(copy(step = here.copy(focus = nudgedRows(here.focus, 1, rows.size))))
        RemoteKey.Back -> ChangesTurn(this, ChangesEffect.Close)
        RemoteKey.Select -> if (here.focus == REBUILD) rebuildAsked() else undoFocused(here)
        else -> ChangesTurn(this)
    }

private fun ChangesSheet.undoFocused(here: ChangesStep.Rows): ChangesTurn =
    rows.getOrNull(here.focus)?.let { undo(it) } ?: ChangesTurn(this)

// With no row the rebuild action is all there is to press.
internal fun ChangesSheet.onEmpty(key: RemoteKey): ChangesTurn =
    when (key) {
        RemoteKey.Select -> rebuildAsked()
        RemoteKey.Back -> ChangesTurn(this, ChangesEffect.Close)
        else -> ChangesTurn(this)
    }

// [focus] moved by [by] over the rebuild action and then the [count] rows, stopping at either end.
private fun nudgedRows(
    focus: Int,
    by: Int,
    count: Int,
): Int = (focus + by).coerceIn(REBUILD, maxOf(count - 1, 0))

internal fun ChangesSheet.onPin(
    here: ChangesStep.Pin,
    key: RemoteKey,
): ChangesTurn =
    when (key) {
        RemoteKey.Back -> ChangesTurn(copy(step = here.row?.let { rowsAt(it) } ?: atRebuild(), notice = null))
        RemoteKey.Select -> padPressed(here.key)
        else -> ChangesTurn(copy(step = here.copy(key = here.key.moved(key, withForgot = false))))
    }

private fun ChangesSheet.padPressed(key: PadKey): ChangesTurn {
    val typed = key.digit
    return when {
        typed != null -> digit(typed)
        key == PadKey.Delete -> deleted()
        else -> ChangesTurn(this)
    }
}

// The rebuild action is asked for on the rows or, with no row, on its own; a rebuild that is already running or has
// nothing waiting is not asked again.
internal fun ChangesSheet.rebuildAsked(): ChangesTurn =
    if (rebuild == RebuildState.Pending) {
        ChangesTurn(copy(busy = true, notice = null), ChangesEffect.Rebuild(null))
    } else {
        ChangesTurn(this)
    }

// Where the viewer is after the rebuild's answer: on its action.
internal fun ChangesSheet.atRebuild(): ChangesStep {
    if (rows.isEmpty()) return ChangesStep.Empty
    return ChangesStep.Rows(REBUILD)
}

/** What [reply] to the rebuild does: a PIN is asked for, a rebuilt day says so, and a failure says it too. */
internal fun ChangesSheet.rebuilt(reply: RebuildReply): ChangesTurn {
    val idle = copy(busy = false)
    val here = atRebuild()
    val again = (step as? ChangesStep.Pin)?.copy(digits = "") ?: ChangesStep.Pin(null)
    return when (reply) {
        RebuildReply.Done -> ChangesTurn(idle.copy(step = here, notice = ChangesNotice.Rebuilt))
        RebuildReply.Failed -> ChangesTurn(idle.copy(step = here, notice = ChangesNotice.RebuildFailed))
        RebuildReply.UpToDate, RebuildReply.Running -> ChangesTurn(idle.copy(step = here, notice = null))
        RebuildReply.NeedsPin -> ChangesTurn(idle.copy(step = ChangesStep.Pin(null), notice = null))
        is RebuildReply.Wrong -> ChangesTurn(idle.said(again, ChipNotice.PinWrong(reply.triesLeft)))
        is RebuildReply.LockedOut -> ChangesTurn(idle.said(again, ChipNotice.PinLocked(reply.remainingMillis)))
    }
}

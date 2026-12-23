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
        RemoteKey.Up -> ChangesTurn(copy(step = here.copy(focus = nudged(here.focus, -1, rows.size))))
        RemoteKey.Down -> ChangesTurn(copy(step = here.copy(focus = nudged(here.focus, 1, rows.size))))
        RemoteKey.Back -> ChangesTurn(this, ChangesEffect.Close)
        RemoteKey.Select -> rows.getOrNull(here.focus)?.let { undo(it) } ?: ChangesTurn(this)
        else -> ChangesTurn(this)
    }

internal fun ChangesSheet.onPin(
    here: ChangesStep.Pin,
    key: RemoteKey,
): ChangesTurn =
    when (key) {
        RemoteKey.Back -> ChangesTurn(copy(step = rowsAt(here.row), notice = null))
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

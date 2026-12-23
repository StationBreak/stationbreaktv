// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.moved

// What each step of the chip sheet does with a remote key: [ChipSheet.press] hands the key to the step it is on.

internal fun ChipSheet.onScopes(
    here: ChipStep.Scopes,
    key: RemoteKey,
): ChipTurn {
    val scopes = offer?.scopes.orEmpty()
    return when (key) {
        RemoteKey.Up -> ChipTurn(copy(step = here.copy(focus = nudged(here.focus, -1, scopes.size))))
        RemoteKey.Down -> ChipTurn(copy(step = here.copy(focus = nudged(here.focus, 1, scopes.size))))
        RemoteKey.Select -> ChipTurn(copy(scope = scopes[here.focus], step = ChipStep.Menu(), notice = null))
        RemoteKey.Back -> ChipTurn(this, ChipEffect.Close)
        else -> ChipTurn(this)
    }
}

internal fun ChipSheet.onMenu(
    here: ChipStep.Menu,
    key: RemoteKey,
): ChipTurn {
    val rows = menu?.rows.orEmpty()
    return when (key) {
        RemoteKey.Up -> ChipTurn(copy(step = here.copy(focus = nudged(here.focus, -1, rows.size))))
        RemoteKey.Down -> ChipTurn(copy(step = here.copy(focus = nudged(here.focus, 1, rows.size))))
        RemoteKey.Select -> rows.getOrNull(here.focus)?.let { chosen(it) } ?: ChipTurn(this)
        RemoteKey.Back -> leaveMenu()
        else -> ChipTurn(this)
    }
}

private fun ChipSheet.leaveMenu(): ChipTurn {
    val scopes = offer?.scopes.orEmpty()
    return if (scopes.size > 1) {
        ChipTurn(copy(step = ChipStep.Scopes(scopes.indexOf(scope).coerceAtLeast(0)), notice = null))
    } else {
        ChipTurn(this, ChipEffect.Close)
    }
}

private fun ChipSheet.chosen(row: ChipRow): ChipTurn =
    when (row) {
        ChipRow.Hide -> apply(ChipDo.Hide)
        ChipRow.Unhide -> apply(ChipDo.Unhide)
        ChipRow.Restore -> apply(ChipDo.Restore)
        ChipRow.MarkExplicit -> apply(ChipDo.MarkExplicit)
        ChipRow.MoveToBand -> ChipTurn(copy(step = ChipStep.Bands(), notice = null))
        ChipRow.MoveToBandPro, ChipRow.MarkExplicitPro -> ChipTurn(this, ChipEffect.SeePro)
    }

internal fun ChipSheet.onBands(
    here: ChipStep.Bands,
    key: RemoteKey,
): ChipTurn {
    val bands = menu?.bands.orEmpty()
    return when (key) {
        RemoteKey.Up -> ChipTurn(copy(step = here.copy(focus = nudged(here.focus, -1, bands.size))))
        RemoteKey.Down -> ChipTurn(copy(step = here.copy(focus = nudged(here.focus, 1, bands.size))))
        RemoteKey.Select -> bands.getOrNull(here.focus)?.let { apply(ChipDo.MoveTo(it)) } ?: ChipTurn(this)
        RemoteKey.Back -> ChipTurn(copy(step = ChipStep.Menu(), notice = null))
        else -> ChipTurn(this)
    }
}

internal fun ChipSheet.onPin(
    here: ChipStep.Pin,
    key: RemoteKey,
): ChipTurn =
    when (key) {
        RemoteKey.Back -> {
            ChipTurn(copy(step = ChipStep.Menu(), notice = null))
        }

        RemoteKey.Select -> {
            when (val pad = here.key) {
                PadKey.Delete -> deleted()
                else -> pad.digit?.let { digit(it) } ?: ChipTurn(this)
            }
        }

        RemoteKey.Up, RemoteKey.Down, RemoteKey.Left, RemoteKey.Right -> {
            ChipTurn(copy(step = here.copy(key = here.key.moved(key, withForgot = false))))
        }
    }

internal fun ChipSheet.onDone(
    here: ChipStep.Done,
    key: RemoteKey,
): ChipTurn {
    val last = if (here.undoable) 1 else 0
    return when (key) {
        RemoteKey.Up -> {
            ChipTurn(copy(step = here.copy(focus = nudged(here.focus, -1, last + 1))))
        }

        RemoteKey.Down -> {
            ChipTurn(copy(step = here.copy(focus = nudged(here.focus, 1, last + 1))))
        }

        RemoteKey.Back -> {
            ChipTurn(this, ChipEffect.Close)
        }

        RemoteKey.Select -> {
            val undo = undoOf(here.action)
            if (here.undoable && here.focus == 0 && undo != null) {
                ChipTurn(copy(busy = true), ChipEffect.Apply(scope, undo, null))
            } else {
                ChipTurn(this, ChipEffect.Close)
            }
        }

        else -> {
            ChipTurn(this)
        }
    }
}

// [focus] moved by [by] in a list of [count] rows, stopping at either end.
internal fun nudged(
    focus: Int,
    by: Int,
    count: Int,
): Int = (focus + by).coerceIn(0, maxOf(count - 1, 0))

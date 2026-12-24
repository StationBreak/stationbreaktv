// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import tv.stationbreak.core.ui.PIN_LENGTH
import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.RemoteKey

// The Lineup changes screen's state and keys (#991), a value with no Compose in it, as the chip sheet is: the focus is
// part of the state, and a key gives the next state and, at most, one thing for the host to do.

/** Where the screen is. */
internal sealed interface ChangesStep {
    data object Loading : ChangesStep

    /** No signed-in account, or the list could not be read. */
    data object Nothing : ChangesStep

    /** The household has changed nothing. */
    data object Empty : ChangesStep

    /** The rows, with the one under the D-pad: [REBUILD] is the "Rebuild rest of today" action above them. */
    data class Rows(
        val focus: Int = 0,
    ) : ChangesStep

    /** The Family Mode PIN, asked for the undo of [row], or for the rebuild of the rest of today when [row] is null. */
    data class Pin(
        val row: ChangeRow?,
        val digits: String = "",
        val key: PadKey = PadKey.D5,
    ) : ChangesStep
}

/** What the last answer said. */
internal sealed interface ChangesNotice {
    data object Undone : ChangesNotice

    /** The rest of today was rebuilt (#1634). */
    data object Rebuilt : ChangesNotice

    data object RebuildFailed : ChangesNotice

    data class Said(
        val notice: ChipNotice,
    ) : ChangesNotice
}

/** The one thing a key asks of the host. */
internal sealed interface ChangesEffect {
    data class Undo(
        val row: ChangeRow,
        val pin: String?,
    ) : ChangesEffect

    /** Rebuild the rest of today, with the PIN when one was typed. */
    data class Rebuild(
        val pin: String?,
    ) : ChangesEffect

    /** Read the list again: an undo was saved. */
    data object Reload : ChangesEffect

    data object Close : ChangesEffect
}

internal data class ChangesTurn(
    val sheet: ChangesSheet,
    val effect: ChangesEffect? = null,
)

/** The focus on the rebuild action, above the first row. */
internal const val REBUILD = -1

/**
 * The screen: the [list] read, the [step], the last [notice], whether an answer is awaited ([busy]) and where the
 * rebuild of the rest of today [rebuild] stands.
 */
internal data class ChangesSheet(
    val list: ChangeList? = null,
    val step: ChangesStep = ChangesStep.Loading,
    val notice: ChangesNotice? = null,
    val busy: Boolean = false,
    val rebuild: RebuildState = RebuildState.UpToDate,
) {
    internal val rows: List<ChangeRow> get() = list?.rows.orEmpty()

    /** The sheet once [read] has come (again): on its rows, the focus kept where it can be. */
    fun loaded(read: ChangeList?): ChangesSheet {
        val focus = (step as? ChangesStep.Rows)?.focus ?: 0
        return when {
            read == null -> {
                copy(list = null, step = ChangesStep.Nothing, busy = false)
            }

            read.rows.isEmpty() -> {
                copy(list = read, step = ChangesStep.Empty, busy = false)
            }

            else -> {
                val kept = ChangesStep.Rows(focus.coerceIn(REBUILD, read.rows.lastIndex))
                copy(list = read, step = kept, busy = false)
            }
        }
    }

    /** The remote key [key] (already judged by `remoteKeyToAct`). */
    fun press(key: RemoteKey): ChangesTurn {
        // Back leaves even while an answer is awaited, so a stuck write never traps the viewer.
        if (busy) return ChangesTurn(this, ChangesEffect.Close.takeIf { key == RemoteKey.Back })
        return when (val here = step) {
            is ChangesStep.Rows -> onRows(here, key)
            is ChangesStep.Pin -> onPin(here, key)
            ChangesStep.Empty -> onEmpty(key)
            else -> ChangesTurn(this, ChangesEffect.Close.takeIf { key == RemoteKey.Back })
        }
    }

    internal fun undo(row: ChangeRow): ChangesTurn {
        val asking = copy(busy = true, notice = null)
        return ChangesTurn(asking, ChangesEffect.Undo(row, null))
    }

    internal fun rowsAt(row: ChangeRow): ChangesStep.Rows = ChangesStep.Rows(rows.indexOf(row).coerceAtLeast(0))

    /** A digit typed on the PIN step, by the number keys or the pad. */
    fun digit(digit: Int): ChangesTurn {
        val here = step as? ChangesStep.Pin
        if (here == null || !takesDigits() || here.digits.length >= PIN_LENGTH) return ChangesTurn(this)
        val typed = here.copy(digits = here.digits + digit)
        val next = copy(step = typed, notice = null)
        return if (typed.digits.length < PIN_LENGTH) {
            ChangesTurn(next)
        } else {
            val effect = here.row?.let { ChangesEffect.Undo(it, typed.digits) } ?: ChangesEffect.Rebuild(typed.digits)
            ChangesTurn(next.copy(busy = true), effect)
        }
    }

    // The pad takes a key unless an answer is awaited or a lockout runs.
    private fun takesDigits(): Boolean = !busy && (notice as? ChangesNotice.Said)?.notice !is ChipNotice.PinLocked

    /** Delete, on the PIN step. */
    fun deleted(): ChangesTurn {
        val here = step as? ChangesStep.Pin
        return if (here == null || !takesDigits()) {
            ChangesTurn(this)
        } else {
            ChangesTurn(copy(step = here.copy(digits = here.digits.dropLast(1))))
        }
    }

    /** The lockout on the PIN step has run out: PINs are taken again. */
    fun unlocked(): ChangesSheet {
        val locked = (notice as? ChangesNotice.Said)?.notice is ChipNotice.PinLocked
        return if (locked) copy(notice = null) else this
    }

    /** What [reply] to the undo of [row] does: a saved one asks for the list again, the rest say what happened. */
    fun answered(
        row: ChangeRow,
        reply: ChipReply,
    ): ChangesTurn {
        val idle = copy(busy = false)
        val pin = step as? ChangesStep.Pin
        val again = pin?.copy(digits = "") ?: ChangesStep.Pin(row)
        return when (reply) {
            ChipReply.Saved -> ChangesTurn(idle.undone(row), ChangesEffect.Reload)
            ChipReply.NeedsPin -> ChangesTurn(idle.copy(step = ChangesStep.Pin(row), notice = null))
            is ChipReply.Wrong -> ChangesTurn(idle.said(again, ChipNotice.PinWrong(reply.triesLeft)))
            is ChipReply.LockedOut -> ChangesTurn(idle.said(again, ChipNotice.PinLocked(reply.remainingMillis)))
            ChipReply.Refused -> ChangesTurn(idle.said(rowsAt(row), ChipNotice.Refused))
            ChipReply.Unavailable -> ChangesTurn(idle.said(rowsAt(row), ChipNotice.Unavailable))
            ChipReply.ProRequired -> ChangesTurn(idle.said(rowsAt(row), ChipNotice.ProRequired))
        }
    }

    private fun undone(row: ChangeRow): ChangesSheet = copy(step = rowsAt(row), notice = ChangesNotice.Undone)

    internal fun said(
        next: ChangesStep,
        notice: ChipNotice,
    ): ChangesSheet = copy(step = next, notice = ChangesNotice.Said(notice))
}

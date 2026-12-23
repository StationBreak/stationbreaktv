// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import tv.stationbreak.core.ui.PIN_LENGTH
import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.moved

// The chip sheet's state and its keys (#991), as a value with no Compose in it, as the guide's PIN pad is: the focus is
// part of the state, and a key gives the next state and, at most, one thing for the host to do.

/** Where the sheet is. */
internal sealed interface ChipStep {
    /** The offer is on its way. */
    data object Loading : ChipStep

    /** There is nothing to act on (no signed-in account). */
    data object Nothing : ChipStep

    /** An episode: this episode, or its series. */
    data class Scopes(
        val focus: Int = 0,
    ) : ChipStep

    data class Menu(
        val focus: Int = 0,
    ) : ChipStep

    /** The band picker of Move to band. */
    data class Bands(
        val focus: Int = 0,
    ) : ChipStep

    /** The Family Mode PIN, asked for [action]. The PIN pad is the Settings one's. */
    data class Pin(
        val action: ChipDo,
        val digits: String = "",
        val key: PadKey = PadKey.D5,
    ) : ChipStep

    /** [action] is done. [undoable] says whether the sheet can take it back with one more press. */
    data class Done(
        val action: ChipDo,
        val undoable: Boolean,
        val focus: Int = 0,
    ) : ChipStep
}

/** What the last answer said, which the sheet words. */
internal sealed interface ChipNotice {
    data object Refused : ChipNotice

    data object Unavailable : ChipNotice

    data object ProRequired : ChipNotice

    data class PinWrong(
        val triesLeft: Int,
    ) : ChipNotice

    data class PinLocked(
        val remainingMillis: Long,
    ) : ChipNotice
}

/** The one thing a key asks of the host. */
internal sealed interface ChipEffect {
    data class Apply(
        val scope: ChipScope,
        val action: ChipDo,
        val pin: String?,
    ) : ChipEffect

    /** A Pro row of a free viewer: the purchase screen. */
    data object SeePro : ChipEffect

    data object Close : ChipEffect
}

/** The next state after a key, and what the host does about it. */
internal data class ChipTurn(
    val sheet: ChipSheet,
    val effect: ChipEffect? = null,
)

/**
 * The chip sheet: the [offer], the [scope] being edited, the [step] and the last [notice]. [busy] is true while an
 * answer is awaited, when no key is taken but Back.
 */
internal data class ChipSheet(
    val offer: ChipOffer? = null,
    val scope: ChipScope = ChipScope.Item,
    val step: ChipStep = ChipStep.Loading,
    val notice: ChipNotice? = null,
    val busy: Boolean = false,
) {
    /** The menu of the scope being edited. */
    val menu: ChipMenu? get() = offer?.menus?.get(scope)

    /** The sheet once its [offer] has come: on the scope to choose from, or on the menu when there is one choice. */
    fun opened(offer: ChipOffer?): ChipSheet =
        when {
            offer == null -> {
                copy(offer = null, step = ChipStep.Nothing)
            }

            offer.scopes.size > 1 && offer.start == offer.scopes.first() -> {
                copy(offer = offer, scope = offer.start, step = ChipStep.Scopes())
            }

            else -> {
                copy(offer = offer, scope = offer.start, step = ChipStep.Menu())
            }
        }

    /** The remote key [key] (already judged by `remoteKeyToAct`). */
    fun press(key: RemoteKey): ChipTurn {
        // Back leaves even while an answer is awaited, so a stuck write never traps the viewer.
        if (busy) return ChipTurn(this, ChipEffect.Close.takeIf { key == RemoteKey.Back })
        val here = step
        return when (here) {
            ChipStep.Loading, ChipStep.Nothing -> ChipTurn(this, ChipEffect.Close.takeIf { key == RemoteKey.Back })
            is ChipStep.Scopes -> scopes(here, key)
            is ChipStep.Menu -> menu(here, key)
            is ChipStep.Bands -> bands(here, key)
            is ChipStep.Pin -> pin(here, key)
            is ChipStep.Done -> done(here, key)
        }
    }

    /** A digit typed on the PIN step, by the number keys or the pad. */
    fun digit(digit: Int): ChipTurn {
        val here = step as? ChipStep.Pin ?: return ChipTurn(this)
        if (busy || notice is ChipNotice.PinLocked || here.digits.length >= PIN_LENGTH) return ChipTurn(this)
        val typed = here.copy(digits = here.digits + digit)
        val next = copy(step = typed, notice = null)
        return if (typed.digits.length < PIN_LENGTH) {
            ChipTurn(next)
        } else {
            ChipTurn(next.copy(busy = true), ChipEffect.Apply(scope, here.action, typed.digits))
        }
    }

    /** Delete, on the PIN step. */
    fun deleted(): ChipTurn {
        val here = step as? ChipStep.Pin ?: return ChipTurn(this)
        if (busy || notice is ChipNotice.PinLocked) return ChipTurn(this)
        return ChipTurn(copy(step = here.copy(digits = here.digits.dropLast(1))))
    }

    /** The lockout on the PIN step has run out: PINs are taken again. */
    fun unlocked(): ChipSheet = if (notice is ChipNotice.PinLocked) copy(notice = null) else this

    /** What [reply] to [action] does to the sheet. */
    fun answered(
        action: ChipDo,
        reply: ChipReply,
    ): ChipSheet {
        val idle = copy(busy = false)
        val pin = step as? ChipStep.Pin
        // An answer to an undo asked from the done step is not undone again: one press back, not a ping-pong.
        val undoable = step !is ChipStep.Done && undoOf(action) != null
        val again = pin?.copy(digits = "") ?: ChipStep.Pin(action)
        return when (reply) {
            ChipReply.Saved -> idle.copy(step = ChipStep.Done(action, undoable), notice = null)
            ChipReply.NeedsPin -> idle.copy(step = ChipStep.Pin(action), notice = null)
            is ChipReply.Wrong -> idle.copy(step = again, notice = ChipNotice.PinWrong(reply.triesLeft))
            is ChipReply.LockedOut -> idle.copy(step = again, notice = ChipNotice.PinLocked(reply.remainingMillis))
            ChipReply.Refused -> idle.menuWith(ChipNotice.Refused)
            ChipReply.Unavailable -> idle.menuWith(ChipNotice.Unavailable)
            ChipReply.ProRequired -> idle.menuWith(ChipNotice.ProRequired)
        }
    }

    // An answer that changed nothing returns to the menu with its notice.
    private fun menuWith(notice: ChipNotice): ChipSheet = copy(step = ChipStep.Menu(), notice = notice)

    private fun scopes(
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

    private fun menu(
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

    private fun leaveMenu(): ChipTurn {
        val scopes = offer?.scopes.orEmpty()
        return if (scopes.size > 1) {
            ChipTurn(copy(step = ChipStep.Scopes(scopes.indexOf(scope).coerceAtLeast(0)), notice = null))
        } else {
            ChipTurn(this, ChipEffect.Close)
        }
    }

    private fun chosen(row: ChipRow): ChipTurn =
        when (row) {
            ChipRow.Hide -> apply(ChipDo.Hide)
            ChipRow.Unhide -> apply(ChipDo.Unhide)
            ChipRow.Restore -> apply(ChipDo.Restore)
            ChipRow.MarkExplicit -> apply(ChipDo.MarkExplicit)
            ChipRow.MoveToBand -> ChipTurn(copy(step = ChipStep.Bands(), notice = null))
            ChipRow.MoveToBandPro, ChipRow.MarkExplicitPro -> ChipTurn(this, ChipEffect.SeePro)
        }

    private fun apply(action: ChipDo): ChipTurn {
        val ask = ChipEffect.Apply(scope, action, null)
        return ChipTurn(copy(busy = true, notice = null), ask)
    }

    private fun bands(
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

    private fun pin(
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

    private fun done(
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
}

// [focus] moved by [by] in a list of [count] rows, stopping at either end.
private fun nudged(
    focus: Int,
    by: Int,
    count: Int,
): Int = (focus + by).coerceIn(0, maxOf(count - 1, 0))

/** The action that takes [action] back, or null when none does (a title put back has no earlier state to return to). */
internal fun undoOf(action: ChipDo): ChipDo? =
    when (action) {
        ChipDo.Hide -> ChipDo.Unhide
        ChipDo.Unhide -> ChipDo.Hide
        ChipDo.MarkExplicit, is ChipDo.MoveTo -> ChipDo.Restore
        ChipDo.Restore -> null
    }

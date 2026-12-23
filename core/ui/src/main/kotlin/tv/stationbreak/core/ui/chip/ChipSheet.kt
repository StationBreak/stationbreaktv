// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import tv.stationbreak.core.ui.PIN_LENGTH
import tv.stationbreak.core.ui.PadKey
import tv.stationbreak.core.ui.RemoteKey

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
            is ChipStep.Scopes -> onScopes(here, key)
            is ChipStep.Menu -> onMenu(here, key)
            is ChipStep.Bands -> onBands(here, key)
            is ChipStep.Pin -> onPin(here, key)
            is ChipStep.Done -> onDone(here, key)
        }
    }

    /** A digit typed on the PIN step, by the number keys or the pad. */
    fun digit(digit: Int): ChipTurn {
        val here = step as? ChipStep.Pin
        if (here == null || !takesDigits() || here.digits.length >= PIN_LENGTH) return ChipTurn(this)
        val typed = here.copy(digits = here.digits + digit)
        val next = copy(step = typed, notice = null)
        return if (typed.digits.length < PIN_LENGTH) {
            ChipTurn(next)
        } else {
            ChipTurn(next.copy(busy = true), ChipEffect.Apply(scope, here.action, typed.digits))
        }
    }

    // The pad takes a key unless an answer is awaited or a lockout runs.
    private fun takesDigits(): Boolean = !busy && notice !is ChipNotice.PinLocked

    /** Delete, on the PIN step. */
    fun deleted(): ChipTurn {
        val here = step as? ChipStep.Pin
        return if (here == null || !takesDigits()) {
            ChipTurn(this)
        } else {
            ChipTurn(copy(step = here.copy(digits = here.digits.dropLast(1))))
        }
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
    internal fun menuWith(notice: ChipNotice): ChipSheet = copy(step = ChipStep.Menu(), notice = notice)

    /** Asks for [action] on the scope being edited. */
    internal fun apply(action: ChipDo): ChipTurn {
        val ask = ChipEffect.Apply(scope, action, null)
        return ChipTurn(copy(busy = true, notice = null), ask)
    }
}

/** The action that takes [action] back, or null when none does (a title put back has no earlier state to return to). */
internal fun undoOf(action: ChipDo): ChipDo? =
    when (action) {
        ChipDo.Hide -> ChipDo.Unhide
        ChipDo.Unhide -> ChipDo.Hide
        ChipDo.MarkExplicit, is ChipDo.MoveTo -> ChipDo.Restore
        ChipDo.Restore -> null
    }

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.flow.Flow
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.ChannelId

/** One change the viewer makes to a channel of the lineup (spec 21), in terms features can build. */
sealed interface ChannelChange {
    /** Switches the channel on. [confirmedOptIn] must be true for an opt-in (After Hours) channel. */
    data class SwitchOn(
        val id: ChannelId,
        val confirmedOptIn: Boolean = false,
    ) : ChannelChange

    /** Hides the channel. */
    data class SwitchOff(
        val id: ChannelId,
    ) : ChannelChange

    /** Moves the channel to [number]; with [swapWith], that channel, which holds [number], takes its old number. */
    data class SetNumber(
        val id: ChannelId,
        val number: Int,
        val swapWith: ChannelId? = null,
    ) : ChannelChange

    /** Back to the channel's default number; with [swapWith], that channel, which holds it, takes the current one. */
    data class ClearNumber(
        val id: ChannelId,
        val swapWith: ChannelId? = null,
    ) : ChannelChange

    /**
     * "Use my collections" on or off (spec 23): with it off, built-in channels stop using the collections the household
     * made. It starts at the next day boundary. Not a channel's change: no channel counts as chosen by it.
     */
    data class UseMyCollections(
        val on: Boolean,
    ) : ChannelChange
}

/** Why a change was not made. */
sealed interface ChangeRefusal {
    data object UnknownChannel : ChangeRefusal

    data object NotSwitchable : ChangeRefusal

    data object OptInNotConfirmed : ChangeRefusal

    data object LastOn : ChangeRefusal

    data object NoFreeNumber : ChangeRefusal

    data object OutOfRange : ChangeRefusal

    data object KidsBandOnly : ChangeRefusal

    /** The number is below what the channel airs allows (#1097): [needs] is the lowest band it may use. */
    data class BelowBand(
        val needs: BandNeeded,
    ) : ChangeRefusal

    /** The change reshapes the planner's lineup, which is a Pro feature (#793). */
    data object NeedsPro : ChangeRefusal

    /** Another channel, [holder], has the number (its name is in the channel list). */
    data class NumberTaken(
        val holder: ChannelId,
    ) : ChangeRefusal

    /** The change would break the lineup's rules, which the other refusals should have caught. */
    data object Invalid : ChangeRefusal
}

/** What a [ChannelChange] did. */
sealed interface ChangeResult {
    data object Done : ChangeResult

    /** The lineup may not be written on this TV, or there is none. */
    data object NotEditable : ChangeResult

    /**
     * The change could not be saved, and was not made. A lineup this TV held but could not save from (planned while
     * the stored file could not be read) may already have been replaced by the stored one, so that memory matches disk.
     */
    data object SaveFailed : ChangeResult

    /** Something went wrong; nothing changed. */
    data object Failed : ChangeResult

    /** The change was not made, for [reason]; nothing changed. */
    data class Refused(
        val reason: ChangeRefusal,
    ) : ChangeResult
}

/** What a reset left: [NotChosenYet] is a new lineup with no On channel yet, which the planner finishes later. */
sealed interface ResetResult {
    data object Chosen : ResetResult

    /**
     * [Chosen], and the lineup it left equals the one the account already had: no new list follows, because
     * `LineupService.channels` maps the lineup to summaries and drops a repeat (`distinctUntilChanged`), so the
     * list the screen holds is the new one. A different lineup with the same summaries is still [Chosen]: a list
     * is awaited.
     */
    data object ChosenUnchanged : ResetResult

    data object NotChosenYet : ResetResult

    data object NotEditable : ResetResult

    /** The change could not be saved; nothing changed. */
    data object SaveFailed : ResetResult

    /** No library is chosen, or the choice could not be read just now; nothing changed. */
    data object LibrariesUnavailable : ResetResult

    /** Something other than the library failed; nothing changed. */
    data object Failed : ResetResult

    /** A reset is a Pro feature (#793); nothing changed. */
    data object NeedsPro : ResetResult
}

/** Whether a lineup can be changed on this TV. */
enum class LineupAccess {
    /** No lineup is published yet. */
    Loading,

    /** There is a lineup and it may be written. */
    Editable,

    /** There is a lineup but it may not be written here (a newer app's, or a file that could not be read). */
    ReadOnly,
}

/**
 * A channel the band-floor migration moved (#1097), for the line that tells the viewer: the channel's own name as the
 * lineup holds it (never a title) and its old and new numbers.
 */
data class MovedChannel(
    val name: String,
    val from: Int,
    val to: Int,
)

/** How features change an account's channel lineup (spec 21). None of it throws, but for cancellation. */
interface ChannelEditor {
    /** [account]'s lineup access, following the lineup. */
    fun access(account: LibraryAccount): Flow<LineupAccess>

    suspend fun change(
        account: LibraryAccount,
        change: ChannelChange,
    ): ChangeResult

    /**
     * Replaces the lineup with a fresh choice from the library already on this TV, in one step: there is never a
     * moment with no lineup. NotChosenYet: the new lineup has no On channel yet (the planner finalises it later).
     * LibrariesUnavailable: no library is chosen or the choice or library could not be read, and nothing changed.
     * Failed: something else failed (the plan, say), and nothing changed. It never throws, but for cancellation.
     */
    suspend fun reset(account: LibraryAccount): ResetResult

    /**
     * Forgets [account]'s channels on this TV, for the viewer's explicit choice only: the stored lineup (custom
     * channels included), its set-aside copies and the days built from it are deleted, and the next library refresh
     * plans from scratch. Free: it is a privacy action, not Pro. The library and the server are not touched. True
     * when no stored lineup remains; false when it could not be removed (some of it may be gone). It never throws,
     * but for cancellation.
     */
    suspend fun forget(account: LibraryAccount): Boolean

    /**
     * The channels moved to keep to their band's floor (#1097) that the viewer has not been told of, by new number: a
     * read only, so asking twice gives the same list until [acknowledgeMoved] is saved. Empty while none is pending,
     * while the lineup may not be written (an acknowledgement could not be kept) and when none is held. Notices for
     * channels no longer in the lineup are left out. Never throws, but for cancellation.
     */
    suspend fun peekMovedNotices(account: LibraryAccount): List<MovedChannel>

    /**
     * The viewer has been told: clears the pending notices in one atomic save. True when none is pending afterwards
     * (cleared now, or none to clear); false when the save failed or the lineup may not be written, and they stay
     * pending for the next showing. Never throws, but for cancellation.
     */
    suspend fun acknowledgeMoved(account: LibraryAccount): Boolean
}

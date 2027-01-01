// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import androidx.compose.runtime.Immutable
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId

/** Where a programme sits against now, which decides what the "Watch this now?" dialog offers (SPEC Q21). */
internal enum class ProgrammeTiming { OnAir, Later, Aired }

/** One row of the programme dialog, in the order the dialog lists them. */
internal enum class ProgrammeAction {
    /** From the beginning, in On Demand: a Pro action. */
    PlayNow,

    /** Join the channel where it is now: the row of the on-air programme. */
    Watch,

    /** Join the channel live: the row of a later programme. */
    WatchChannel,

    /** On this channel, from the programme's start: only the on-air programme, and only on a seekable source. */
    StartOver,
    Cancel,
}

/**
 * The programme a dialog is about: the [cell] of [channel] (number [number], [channelName], logo [markKey]) and why
 * it opened. [held] is Hold OK on the cell on air, whose dialog is titled with the programme's name and leads with
 * Watch, else it is OK on a later or aired cell and asks "Watch this now?".
 */
@Immutable
internal data class ProgrammeRequest(
    val channel: ChannelId,
    val number: Int,
    val channelName: String,
    val markKey: String?,
    val cell: GuideCell,
    val held: Boolean,
) {
    /** The cell's item: the one Play now plays. */
    val item: CanonicalId? get() = cell.itemId

    companion object {
        fun of(
            row: GuideRow,
            cell: GuideCell,
            held: Boolean,
        ) = ProgrammeRequest(row.channel, row.number, row.name, row.markKey, cell, held)
    }
}

/** Where [cell] sits at [nowMs]. */
internal fun timingOf(
    cell: GuideCell,
    nowMs: Long,
): ProgrammeTiming =
    when {
        cell.startMs > nowMs -> ProgrammeTiming.Later
        cell.endMs <= nowMs -> ProgrammeTiming.Aired
        else -> ProgrammeTiming.OnAir
    }

/**
 * The rows of the dialog for a request on a cell that is [timing]: Play now when [playNow] (the host plays On Demand
 * and the store is offered or the viewer has Pro), Start over when [startOver] (only on the cell on air), and always
 * Cancel. A later cell offers Watch channel, a cell on air Watch; an aired cell has neither, for its channel is not
 * showing it.
 */
internal fun programmeActions(
    timing: ProgrammeTiming,
    held: Boolean,
    playNow: Boolean,
    startOver: Boolean,
): List<ProgrammeAction> =
    buildList {
        if (held && timing == ProgrammeTiming.OnAir) {
            add(ProgrammeAction.Watch)
            if (startOver) add(ProgrammeAction.StartOver)
            if (playNow) add(ProgrammeAction.PlayNow)
        } else {
            if (playNow) add(ProgrammeAction.PlayNow)
            if (timing != ProgrammeTiming.Aired) add(ProgrammeAction.WatchChannel)
        }
        add(ProgrammeAction.Cancel)
    }

/**
 * The row the focus starts on: Watch on the held dialog; else Play now for a Pro viewer, else Watch channel, else
 * (an aired cell, for a viewer without Pro) Cancel, so OK cannot start a Pro action by accident.
 */
internal fun programmeStartFocus(
    actions: List<ProgrammeAction>,
    pro: Boolean,
): Int {
    val first =
        when {
            ProgrammeAction.Watch in actions -> ProgrammeAction.Watch
            pro && ProgrammeAction.PlayNow in actions -> ProgrammeAction.PlayNow
            ProgrammeAction.WatchChannel in actions -> ProgrammeAction.WatchChannel
            else -> ProgrammeAction.Cancel
        }
    return actions.indexOf(first)
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import tv.stationbreak.core.domain.lineup.RestOfToday
import tv.stationbreak.core.domain.lineup.RestOfTodayStatus
import tv.stationbreak.core.domain.lineup.WhereChannel
import tv.stationbreak.core.domain.lineup.Whereabouts
import tv.stationbreak.core.domain.lineup.chip.ChangeAction
import tv.stationbreak.core.domain.lineup.chip.ChangeTitle
import tv.stationbreak.core.domain.lineup.chip.ChipAnswer
import tv.stationbreak.core.domain.lineup.chip.ChipPin
import tv.stationbreak.core.domain.lineup.chip.LineupChange
import tv.stationbreak.core.domain.lineup.chip.LineupChangeList
import tv.stationbreak.core.domain.lineup.chip.LineupChanges
import tv.stationbreak.core.domain.lineup.placement
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.ui.chip.ChangeChannel
import tv.stationbreak.core.ui.chip.ChangeList
import tv.stationbreak.core.ui.chip.ChangeNext
import tv.stationbreak.core.ui.chip.ChangeRow
import tv.stationbreak.core.ui.chip.ChangeTitleKind
import tv.stationbreak.core.ui.chip.ChangeWhat
import tv.stationbreak.core.ui.chip.ChangeWhere
import tv.stationbreak.core.ui.chip.ChipBand
import tv.stationbreak.core.ui.chip.ChipReply
import tv.stationbreak.core.ui.chip.LineupChangesPort
import tv.stationbreak.core.ui.chip.RebuildReply
import tv.stationbreak.core.ui.chip.RebuildState

/**
 * [LineupChanges] as the Lineup changes screen sees it ([LineupChangesPort]). core:ui may not know the domain, so its
 * row types mirror the domain's and this is the one place that maps them, in both directions: a row the screen hands
 * back for an undo is turned back into the exact entry it was listed from, so an undo only removes a row that is still
 * as it was. An ID that is no canonical ID is refused, never guessed at.
 *
 * The "Rebuild rest of today" action (#1634) is [rest], behind the same PIN check as an undo ([gate]): a correct PIN
 * opens the grace window and a rebuild that is done renews it.
 */
internal class LineupChangesAdapter(
    private val changes: LineupChanges,
    private val rest: RestOfToday,
    private val gate: ChipPin,
) : LineupChangesPort {
    override val rebuild: Flow<RebuildState> = rest.status.map(::screen)

    override suspend fun list(): ChangeList? = changes.list()?.let(::screen)

    override suspend fun undo(
        row: ChangeRow,
        pin: String?,
    ): ChipReply {
        val entry = entryOf(row) ?: return ChipReply.Refused
        return screen(changes.undo(entry, pin))
    }

    override suspend fun rebuild(pin: String?): RebuildReply {
        gate.check(pin)?.let { return stopped(it) }
        val outcome = rest.rebuild()
        if (outcome == RebuildOutcome.Done) gate.renew()
        return screen(outcome)
    }
}

internal fun screen(status: RestOfTodayStatus): RebuildState =
    when (status) {
        RestOfTodayStatus.Running -> RebuildState.Running
        is RestOfTodayStatus.Idle -> if (status.pending) RebuildState.Pending else RebuildState.UpToDate
    }

// A running one is not an error. There is no lineup to rebuild, or no account, or it could not be saved: it failed.
internal fun screen(outcome: RebuildOutcome): RebuildReply =
    when (outcome) {
        RebuildOutcome.Done -> RebuildReply.Done
        RebuildOutcome.NothingToDo -> RebuildReply.UpToDate
        RebuildOutcome.AlreadyRunning -> RebuildReply.Running
        RebuildOutcome.NoLineup, RebuildOutcome.Failed, RebuildOutcome.Unavailable -> RebuildReply.Failed
    }

// The PIN check's answer that stopped the rebuild: the PIN is wanted, wrong or locked out; anything else is a failure.
private fun stopped(answer: ChipAnswer): RebuildReply =
    when (answer) {
        ChipAnswer.NeedsPin -> RebuildReply.NeedsPin
        is ChipAnswer.Wrong -> RebuildReply.Wrong(answer.triesLeft)
        is ChipAnswer.LockedOut -> RebuildReply.LockedOut(answer.remainingMillis)
        else -> RebuildReply.Failed
    }

internal fun screen(list: LineupChangeList): ChangeList = ChangeList(list.changes.map(::screen), list.fromPro)

private fun screen(change: LineupChange): ChangeRow {
    val action = change.action
    val what =
        when (action) {
            ChangeAction.Hidden -> ChangeWhat.Hidden
            ChangeAction.HiddenMarkedExplicit -> ChangeWhat.HiddenMarkedExplicit
            ChangeAction.Explicit -> ChangeWhat.Explicit
            is ChangeAction.Moved -> ChangeWhat.Moved
        }
    val band = (action as? ChangeAction.Moved)?.let { ChipBand.valueOf(it.band.name) }
    val title =
        when (change.title) {
            ChangeTitle.Movie -> ChangeTitleKind.Movie
            ChangeTitle.Series -> ChangeTitleKind.Series
            ChangeTitle.Episode -> ChangeTitleKind.Episode
            ChangeTitle.Gone -> ChangeTitleKind.Gone
        }
    val where = change.where?.let(::whereOf)
    return ChangeRow(change.entry.id.value, title, what, band, change.name, change.seriesName, where)
}

private fun whereOf(where: Whereabouts): ChangeWhere =
    ChangeWhere(
        where.carriedBy.map(::channelOf),
        where.next?.let { ChangeNext(channelOf(it.channel), it.startMs, it.onAirNow) },
    )

private fun channelOf(channel: WhereChannel): ChangeChannel = ChangeChannel(channel.number, channel.name)

/** The entry [row] was listed from, or null for an ID that is no canonical ID or a move with no band. */
internal fun entryOf(row: ChangeRow): OverrideEntry? {
    val id = CanonicalId.parseOrNull(row.id) ?: return null
    val override =
        when (row.what) {
            ChangeWhat.Hidden -> TitleOverride.Hide
            ChangeWhat.HiddenMarkedExplicit -> TitleOverride.HideMarkedExplicit
            ChangeWhat.Explicit -> TitleOverride.Place(HouseholdPlacement.Explicit)
            ChangeWhat.Moved -> row.band?.let { TitleOverride.Place(NumberBand.valueOf(it.name).placement()) }
        }
    return override?.let { OverrideEntry(id, it) }
}

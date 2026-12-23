// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.domain.lineup.chip.ChangeAction
import tv.stationbreak.core.domain.lineup.chip.ChangeTitle
import tv.stationbreak.core.domain.lineup.chip.LineupChange
import tv.stationbreak.core.domain.lineup.chip.LineupChangeList
import tv.stationbreak.core.domain.lineup.chip.LineupChanges
import tv.stationbreak.core.domain.lineup.placement
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.ui.chip.ChangeList
import tv.stationbreak.core.ui.chip.ChangeRow
import tv.stationbreak.core.ui.chip.ChangeTitleKind
import tv.stationbreak.core.ui.chip.ChangeWhat
import tv.stationbreak.core.ui.chip.ChipBand
import tv.stationbreak.core.ui.chip.ChipReply
import tv.stationbreak.core.ui.chip.LineupChangesPort

/**
 * [LineupChanges] as the Lineup changes screen sees it ([LineupChangesPort]). core:ui may not know the domain, so its
 * row types mirror the domain's and this is the one place that maps them, in both directions: a row the screen hands
 * back for an undo is turned back into the exact entry it was listed from, so an undo only removes a row that is still
 * as it was. An ID that is no canonical ID is refused, never guessed at.
 */
internal class LineupChangesAdapter(
    private val changes: LineupChanges,
) : LineupChangesPort {
    override suspend fun list(): ChangeList? = changes.list()?.let(::screen)

    override suspend fun undo(
        row: ChangeRow,
        pin: String?,
    ): ChipReply {
        val entry = entryOf(row) ?: return ChipReply.Refused
        return screen(changes.undo(entry, pin))
    }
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
    return ChangeRow(change.entry.id.value, title, what, band, change.name, change.seriesName)
}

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

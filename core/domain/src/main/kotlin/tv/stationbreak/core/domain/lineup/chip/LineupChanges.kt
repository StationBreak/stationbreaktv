// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.domain.lineup.TitleWhereabouts
import tv.stationbreak.core.domain.lineup.Whereabouts
import tv.stationbreak.core.domain.lineup.band
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import java.util.Locale

/** What a household did to a title, as the Lineup changes screen words it. */
sealed interface ChangeAction {
    /** Never scheduled. */
    data object Hidden : ChangeAction

    /** Hidden over a title that was marked explicit: undoing the hide gives the mark back. */
    data object HiddenMarkedExplicit : ChangeAction

    data class Moved(
        val band: NumberBand,
    ) : ChangeAction

    /** Marked explicit: After Hours. */
    data object Explicit : ChangeAction
}

/** What a row's title is, so a hidden series and a hidden episode do not read alike. */
enum class ChangeTitle {
    Movie,
    Series,
    Episode,

    /** The library has no live title by this ID any more (deleted, or another library). It can still be undone. */
    Gone,
}

/**
 * One row of the Lineup changes screen (#991): the [entry] of the household's list, what it is ([title]), what is done
 * to it ([action]) and the names the library gave. [name] is a movie's, a series' or an episode's own name, [seriesName]
 * an episode's series; both are null for a [ChangeTitle.Gone] title, and the screen then says so in neutral words.
 */
data class LineupChange(
    val entry: OverrideEntry,
    val title: ChangeTitle,
    val action: ChangeAction,
    val name: String?,
    val seriesName: String? = null,
    /** Where the title is in today's lineup (#1627): null for a hidden or gone title, and when it could not be read. */
    val where: Whereabouts? = null,
) {
    // Names are text a person typed: they never reach a log.
    override fun toString(): String = "LineupChange(title=$title, action=$action)"
}

/**
 * The rows of the household's changes, in a stable order, and whether a free viewer is looking at changes only Pro
 * makes ([fromPro]): a lapsed Pro keeps its moves and marks, and the screen says they can be taken back here.
 */
data class LineupChangeList(
    val changes: List<LineupChange>,
    val fromPro: Boolean,
)

/**
 * The Lineup changes screen's logic (#991): every hide, move and explicit mark of the household ([list], named by the
 * library) and [undo] for one of them. An undo goes through the same PIN check as the chip: with a Family Mode PIN set
 * it needs the PIN unless the grace window runs, a correct PIN opens the window and each saved undo renews it, and with
 * no PIN set an undo is a plain selection.
 *
 * Free and Pro see the same rows. Overrides apply whatever Pro says now (the lineup does not read Pro), so a viewer
 * whose Pro has lapsed must still be able to see, and take back, a move or a mark they made; a viewer who was never Pro
 * has only hides. Undo is never a Pro action, as the chip's put it back is not. The screen has no upsell, so the store
 * being offered changes nothing here.
 *
 * Nothing here logs, and no name leaves the screen.
 */
class LineupChanges(
    private val store: HouseholdOverrideStore,
    private val library: LibraryRepository,
    private val accounts: Flow<LibraryAccount?>,
    private val gate: ChipPin,
    private val pro: ProEntitlement,
    private val whereabouts: TitleWhereabouts = TitleWhereabouts { null },
) {
    /** The household's changes now, or null with no signed-in account. */
    suspend fun list(): LineupChangeList? {
        val account = accounts.first() ?: return null
        val entries = store.load(account).entries
        val ids = entries.mapTo(HashSet()) { it.id }
        val names = if (ids.isEmpty()) emptyMap() else library.titleNames(account, ids)
        val info = if (ids.isEmpty()) emptyMap() else library.programInfo(account, ids)
        // A hidden title is off the air and a gone one is nowhere: only the rest are looked for in the lineup.
        val shown = entries.filter { actionOf(it.override).isOnAir && (it.id in names || it.id in info) }
        val where = if (shown.isEmpty()) null else whereabouts.of(shown.mapTo(HashSet()) { it.id })
        val rows = entries.map { row(it, names, info, where?.get(it.id)) }.sortedWith(ORDER)
        return LineupChangeList(rows, fromPro = !pro.pro.value && rows.any { it.action.fromPro })
    }

    /**
     * Takes [change] back, asking for the PIN first when one is set and no grace window runs: with [pin] null that
     * answers [ChipAnswer.NeedsPin]. A hide over an explicit mark gives the mark back.
     */
    suspend fun undo(
        change: OverrideEntry,
        pin: String? = null,
    ): ChipAnswer {
        val account = accounts.first() ?: return ChipAnswer.Unavailable
        return gate.check(pin) ?: undone(account, change)
    }

    private suspend fun undone(
        account: LibraryAccount,
        change: OverrideEntry,
    ): ChipAnswer {
        val result = store.undo(account, change)
        // A saved undo inside the window starts it over; one that could not be written does not.
        if (result == OverrideResult.Saved) gate.renew()
        return ChipAnswer.Done(result)
    }

    private fun row(
        entry: OverrideEntry,
        names: Map<CanonicalId, String>,
        info: Map<CanonicalId, ProgramInfo>,
        where: Whereabouts?,
    ): LineupChange {
        val program = info[entry.id]
        val action = actionOf(entry.override)
        return when {
            program?.kind == ScheduleItemKind.Episode -> {
                LineupChange(entry, ChangeTitle.Episode, action, program.title, program.seriesName, where)
            }

            program != null -> {
                LineupChange(entry, ChangeTitle.Movie, action, names[entry.id] ?: program.title, where = where)
            }

            // Not a movie or an episode, but named: a series.
            names[entry.id] != null -> {
                LineupChange(entry, ChangeTitle.Series, action, names[entry.id], where = where)
            }

            else -> {
                LineupChange(entry, ChangeTitle.Gone, action, null)
            }
        }
    }

    private fun actionOf(override: TitleOverride): ChangeAction =
        when (override) {
            TitleOverride.Hide -> ChangeAction.Hidden
            TitleOverride.HideMarkedExplicit -> ChangeAction.HiddenMarkedExplicit
            is TitleOverride.Place -> placed(override.placement)
        }

    private fun placed(placement: HouseholdPlacement): ChangeAction =
        placement.band()?.let { ChangeAction.Moved(it) } ?: ChangeAction.Explicit

    private companion object {
        // Named titles by name (folded, then as written), a series' episodes under its name, titles the library no
        // longer has last; the ID breaks every tie, so two reads of one list give one order.
        val ORDER: Comparator<LineupChange> =
            compareBy<LineupChange>(
                { it.title == ChangeTitle.Gone },
                { (it.seriesName ?: it.name).orEmpty().lowercase(Locale.ROOT) },
                { (it.seriesName ?: it.name).orEmpty() },
                { it.title },
                { it.name.orEmpty().lowercase(Locale.ROOT) },
                { it.entry.id.value },
            )
    }
}

// Whether the title still airs: a hide takes it off the air, a move or a mark does not.
private val ChangeAction.isOnAir: Boolean
    get() = this != ChangeAction.Hidden && this != ChangeAction.HiddenMarkedExplicit

// Whether the row records something only Pro can make (a move or a mark), for the free viewer's note.
private val ChangeAction.fromPro: Boolean
    get() = this is ChangeAction.Moved || this == ChangeAction.Explicit

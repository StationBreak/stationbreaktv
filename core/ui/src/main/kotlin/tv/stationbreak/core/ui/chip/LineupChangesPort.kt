// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

// The Lineup changes screen's screen side (#991): plain types that mirror the domain's by name, as the chip's do, and
// the port the app fills from the household's list. core:ui knows no domain type.

/** What a row's title is: a hidden series and a hidden episode do not read alike. */
enum class ChangeTitleKind { Movie, Series, Episode, Gone }

/** What the household did to it. */
enum class ChangeWhat { Hidden, HiddenMarkedExplicit, Moved, Explicit }

/** A channel as a row names it: its [number] and [name]. */
data class ChangeChannel(
    val number: Int,
    val name: String,
)

/** A title's next airing in the built days: from [startMs] on [channel]; [onAirNow]: it is on that channel now. */
data class ChangeNext(
    val channel: ChangeChannel,
    val startMs: Long,
    val onAirNow: Boolean,
)

/**
 * Where a title is in today's lineup (#1627): the [carriedBy] channels in number order and, separately, its [next]
 * airing in the days built so far (null: none there). A title can be carried and still have no next airing.
 */
data class ChangeWhere(
    val carriedBy: List<ChangeChannel>,
    val next: ChangeNext?,
)

/**
 * One row: the title's ID, what it is, what was done and, for a move, the [band]. [name] and [seriesName] are the
 * library's words, null for a title it no longer has; they never reach a log. [where] is null for a hidden or gone
 * title and when it could not be read.
 */
data class ChangeRow(
    val id: String,
    val title: ChangeTitleKind,
    val what: ChangeWhat,
    val band: ChipBand?,
    val name: String?,
    val seriesName: String?,
    val where: ChangeWhere? = null,
) {
    override fun toString(): String = "ChangeRow(id=$id, title=$title, what=$what)"
}

/** The rows, in the order they show, and whether a free viewer is looking at moves or marks Pro made. */
data class ChangeList(
    val rows: List<ChangeRow>,
    val fromPro: Boolean,
)

/** Where the "Rebuild rest of today" action stands (#1634): what the sheet says of it and whether it can be asked. */
enum class RebuildState {
    /** The household's changes are not all in today's guide yet: the action can be asked. */
    Pending,

    /** Today's guide has the household's changes: nothing to rebuild. */
    UpToDate,

    /** A rebuild is running: it is not asked again until it ends. */
    Running,
}

/** How a rebuild ended, or what stopped it before it began. */
sealed interface RebuildReply {
    data object Done : RebuildReply

    /** Nothing was waiting, so nothing ran. */
    data object UpToDate : RebuildReply

    /** Another rebuild was running; this one did nothing. Not an error. */
    data object Running : RebuildReply

    /** No lineup, no account or the rebuild could not be saved: nothing changed, and asking again may work. */
    data object Failed : RebuildReply

    /** A Family Mode PIN is set and no grace window runs: ask for it, and act again with it. */
    data object NeedsPin : RebuildReply

    data class Wrong(
        val triesLeft: Int,
    ) : RebuildReply

    data class LockedOut(
        val remainingMillis: Long,
    ) : RebuildReply
}

/** The screen's calls, filled by the app; a feature never sees what is behind it. */
interface LineupChangesPort {
    /** Whether a rebuild is running and, else, whether the household's changes wait for one, now and at each change. */
    val rebuild: Flow<RebuildState>

    /** The household's changes now, or null with no signed-in account. */
    suspend fun list(): ChangeList?

    /** Takes [row] back; with a PIN set and no grace window the answer asks for [pin]. */
    suspend fun undo(
        row: ChangeRow,
        pin: String?,
    ): ChipReply

    /** Lays out the rest of today again over the household's list; a PIN is asked for as an undo's is. */
    suspend fun rebuild(pin: String?): RebuildReply

    companion object {
        /** A port with nothing behind it: no list, so the screen says it cannot be shown. For a test's host. */
        val None: LineupChangesPort =
            object : LineupChangesPort {
                override val rebuild: Flow<RebuildState> = flowOf(RebuildState.UpToDate)

                override suspend fun rebuild(pin: String?): RebuildReply = RebuildReply.Failed

                override suspend fun list(): ChangeList? = null

                override suspend fun undo(
                    row: ChangeRow,
                    pin: String?,
                ): ChipReply = ChipReply.Unavailable
            }
    }
}

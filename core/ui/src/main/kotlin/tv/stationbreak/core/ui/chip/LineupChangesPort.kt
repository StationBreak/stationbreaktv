// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

// The Lineup changes screen's screen side (#991): plain types that mirror the domain's by name, as the chip's do, and
// the port the app fills from the household's list. core:ui knows no domain type.

/** What a row's title is: a hidden series and a hidden episode do not read alike. */
enum class ChangeTitleKind { Movie, Series, Episode, Gone }

/** What the household did to it. */
enum class ChangeWhat { Hidden, HiddenMarkedExplicit, Moved, Explicit }

/**
 * One row: the title's ID, what it is, what was done and, for a move, the [band]. [name] and [seriesName] are the
 * library's words, null for a title it no longer has; they never reach a log.
 */
data class ChangeRow(
    val id: String,
    val title: ChangeTitleKind,
    val what: ChangeWhat,
    val band: ChipBand?,
    val name: String?,
    val seriesName: String?,
) {
    override fun toString(): String = "ChangeRow(id=$id, title=$title, what=$what)"
}

/** The rows, in the order they show, and whether a free viewer is looking at moves or marks Pro made. */
data class ChangeList(
    val rows: List<ChangeRow>,
    val fromPro: Boolean,
)

/** The screen's calls, filled by the app; a feature never sees what is behind it. */
interface LineupChangesPort {
    /** The household's changes now, or null with no signed-in account. */
    suspend fun list(): ChangeList?

    /** Takes [row] back; with a PIN set and no grace window the answer asks for [pin]. */
    suspend fun undo(
        row: ChangeRow,
        pin: String?,
    ): ChipReply

    companion object {
        /** A port with nothing behind it: no list, so the screen says it cannot be shown. For a test's host. */
        val None: LineupChangesPort =
            object : LineupChangesPort {
                override suspend fun list(): ChangeList? = null

                override suspend fun undo(
                    row: ChangeRow,
                    pin: String?,
                ): ChipReply = ChipReply.Unavailable
            }
    }
}

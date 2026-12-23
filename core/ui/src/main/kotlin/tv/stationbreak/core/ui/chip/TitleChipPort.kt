// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// The household title chip's screen side (#991). core:ui knows no domain type, so the chip speaks here in plain types
// that mirror the domain's by name (the app's adapter maps them), and every feature that shows the chip takes the one
// [TitleChipPort] and draws the one [TitleChipSheet]. Nothing here names a title but [ChipSubject.title], which only
// the screen draws.

/** The four bands a parent picks from, as the product names them. */
enum class ChipBand { Tots, Kids, Teens, Adults }

/** What a chip action applies to: the movie or episode, or the series of an episode. */
enum class ChipScope { Item, Series }

/** What the household has done to the title or series: the state the chip shows. */
enum class ChipState { Normal, Hidden, HiddenWithSeries, Moved, Explicit }

/** The rows of the sheet. The `...Pro` rows are the upsell a free viewer sees while the store is offered. */
enum class ChipRow { Hide, Unhide, MoveToBand, MarkExplicit, Restore, MoveToBandPro, MarkExplicitPro }

/** One scope's sheet: its [state], the band it is [placedOn], the [rows] to show and the [bands] a move may go to. */
data class ChipMenu(
    val state: ChipState,
    val placedOn: ChipBand?,
    val rows: List<ChipRow>,
    val bands: List<ChipBand>,
)

/** What the chip offers on a subject: the [scopes] it can act on, the [menus] of each and the one it [start]s on. */
data class ChipOffer(
    val scopes: List<ChipScope>,
    val menus: Map<ChipScope, ChipMenu>,
    val start: ChipScope,
)

/** What the household did to a title, for a tag or a button to say. */
data class ChipMark(
    val state: ChipState,
    val placedOn: ChipBand?,
)

/** An action the viewer chose. */
sealed interface ChipDo {
    data object Hide : ChipDo

    data object Unhide : ChipDo

    data object Restore : ChipDo

    data object MarkExplicit : ChipDo

    data class MoveTo(
        val band: ChipBand,
    ) : ChipDo
}

/** What an action came to. */
sealed interface ChipReply {
    data object Saved : ChipReply

    /** The household's list does not allow it (the hard limit), or it is not on offer any more. Nothing changed. */
    data object Refused : ChipReply

    /** It could not be written, or the PIN could not be checked, or there is no account. Nothing changed. */
    data object Unavailable : ChipReply

    /** A PIN is set and no grace window runs: ask for it, and act again with it. */
    data object NeedsPin : ChipReply

    data class Wrong(
        val triesLeft: Int,
    ) : ChipReply

    data class LockedOut(
        val remainingMillis: Long,
    ) : ChipReply

    data object ProRequired : ChipReply
}

/**
 * What the chip is on: a movie or an episode by [itemId] and, for an episode, [seriesId]. [title] and [seriesName] are
 * the names the library gave it, for the sheet's heading. [rating], [genres] and [factsKnown] are what the server said
 * of it, which the hard limit reads ([factsKnown] is false while they have not arrived); [seriesRating] is its series'
 * own rating, when known.
 */
data class ChipSubject(
    val itemId: String,
    val seriesId: String?,
    val title: String,
    val seriesName: String?,
    val rating: String? = null,
    val genres: List<String> = emptyList(),
    val factsKnown: Boolean = false,
    val seriesRating: String? = null,
) {
    // The names are text a person typed: they never reach a log.
    override fun toString(): String = "ChipSubject(itemId=$itemId, seriesId=$seriesId, factsKnown=$factsKnown)"
}

/** The chip's calls, filled by the app from the household's list; a feature never sees what is behind it. */
interface TitleChipPort {
    /** What the chip offers on [subject], or null when there is nothing to act on (no signed-in account). */
    suspend fun offer(subject: ChipSubject): ChipOffer?

    /** Does [action] on [scope] of [subject]; with a PIN set and no grace window the answer asks for [pin]. */
    suspend fun apply(
        subject: ChipSubject,
        scope: ChipScope,
        action: ChipDo,
        pin: String?,
    ): ChipReply

    /** The household's marks, by item or series ID, now and at each change. */
    val marks: Flow<Map<String, ChipMark>>

    /** The Lineup changes screen's calls: the household's own list of what it hid, moved or marked, and its undo. */
    val changes: LineupChangesPort get() = LineupChangesPort.None

    companion object {
        /** A port with nothing behind it: no offer, so the chip says there is nothing to change. For a test's host. */
        val None: TitleChipPort =
            object : TitleChipPort {
                override suspend fun offer(subject: ChipSubject): ChipOffer? = null

                override suspend fun apply(
                    subject: ChipSubject,
                    scope: ChipScope,
                    action: ChipDo,
                    pin: String?,
                ): ChipReply = ChipReply.Unavailable

                override val marks: Flow<Map<String, ChipMark>> = emptyFlow()
            }
    }
}

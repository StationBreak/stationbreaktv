// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.domain.lineup.band
import tv.stationbreak.core.domain.lineup.placement
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride

/**
 * What the household title chip is on (#991): a movie or an episode, by its [id], and, for an episode, its [seriesId].
 * [rating] and [genres] are what the server says of it, which the hard limit reads; [factsKnown] is false while those
 * have not arrived, and the chip then offers nothing that the hard limit could forbid. [seriesRating] is the series'
 * own rating when it is known: an unrated episode of a TV-MA series is held by it.
 */
data class ChipSubject(
    val id: CanonicalId,
    val seriesId: CanonicalId? = null,
    val rating: String? = null,
    val genres: List<String> = emptyList(),
    val factsKnown: Boolean = false,
    val seriesRating: String? = null,
) {
    // The ID of what [scope] names, or null when the subject has no series.
    internal fun idOf(scope: ChipScope): CanonicalId? = if (scope == ChipScope.Series) seriesId else id
}

/** What a chip action applies to: the movie or episode itself, or the whole series of an episode. */
enum class ChipScope { Item, Series }

/** What the household has done to the title or series the chip is on. */
enum class ChipState {
    Normal,
    Hidden,

    /** Hidden because its series is hidden; undone on the series. */
    HiddenWithSeries,
    Moved,
    Explicit,
}

/** The rows of the chip's sheet, in the order they show. The `...Pro` rows are the upsell a free viewer sees. */
enum class ChipRow { Hide, Unhide, MoveToBand, MarkExplicit, Restore, MoveToBandPro, MarkExplicitPro }

/** One action of the chip. [needsPro] actions are refused without Pro. */
sealed interface ChipAction {
    val needsPro: Boolean get() = false

    data object Hide : ChipAction

    data object Unhide : ChipAction

    /** Takes a move or an explicit mark back: the title returns to its natural place. */
    data object Restore : ChipAction

    data class MoveTo(
        val band: NumberBand,
    ) : ChipAction {
        override val needsPro: Boolean get() = true
    }

    data object MarkExplicit : ChipAction {
        override val needsPro: Boolean get() = true
    }
}

/**
 * The chip's sheet for one scope: the [state], the band it is [placedOn] when moved, the [rows] to show and, for the
 * Move to band row, the [bands] the hard limit allows. A band the chip does not list is one it will not apply.
 */
data class ChipMenu(
    val state: ChipState,
    val placedOn: NumberBand?,
    val rows: List<ChipRow>,
    val bands: List<NumberBand>,
) {
    internal fun allows(action: ChipAction): Boolean =
        when (action) {
            ChipAction.Hide -> ChipRow.Hide in rows
            ChipAction.Unhide -> ChipRow.Unhide in rows
            ChipAction.Restore -> ChipRow.Restore in rows
            ChipAction.MarkExplicit -> ChipRow.MarkExplicit in rows
            is ChipAction.MoveTo -> ChipRow.MoveToBand in rows && action.band in bands
        }

    companion object {
        /**
         * The menu for a title that [override] (the household's own row for it) has been given. [limited] is the hard
         * limit: the title is rated R, NC-17 or TV-MA, flagged explicit, or marked explicit, so no young band is
         * offered. [pro] and [offered] (the store can be bought from) decide the Pro rows: Pro has them, a free viewer
         * sees an upsell only when the store is offered, and otherwise nothing.
         */
        fun of(
            override: TitleOverride?,
            limited: Boolean,
            pro: Boolean,
            offered: Boolean,
        ): ChipMenu {
            val place = (override as? TitleOverride.Place)?.placement
            val placedOn = place?.band()
            val state =
                when {
                    override?.hides == true -> ChipState.Hidden
                    place == HouseholdPlacement.Explicit -> ChipState.Explicit
                    place != null -> ChipState.Moved
                    else -> ChipState.Normal
                }
            // A hidden title has one way out. Moving it would drop the hide without saying so.
            if (state == ChipState.Hidden) return ChipMenu(state, null, listOf(ChipRow.Unhide), emptyList())
            val bands =
                NumberBand.entries.filter { band -> band != placedOn && (!band.placement().young || !limited) }
            val rows =
                buildList {
                    add(ChipRow.Hide)
                    when {
                        pro -> {
                            if (bands.isNotEmpty()) add(ChipRow.MoveToBand)
                            if (state != ChipState.Explicit) add(ChipRow.MarkExplicit)
                        }

                        offered -> {
                            add(ChipRow.MoveToBandPro)
                            add(ChipRow.MarkExplicitPro)
                        }
                    }
                    if (place != null) add(ChipRow.Restore)
                }
            return ChipMenu(state, placedOn, rows, if (pro) bands else emptyList())
        }
    }
}

/** The chip for one subject: the [scopes] it can act on, the [menus] of each and the scope it [start]s on. */
data class ChipOffer(
    val scopes: List<ChipScope>,
    val menus: Map<ChipScope, ChipMenu>,
    val start: ChipScope,
)

/** What a household did to a title, as the guide's panel shows it. */
data class ChipMark(
    val state: ChipState,
    val placedOn: NumberBand?,
)

/** What a chip action came to. */
sealed interface ChipAnswer {
    /** It reached the household's list, or the list refused it ([OverrideResult.Refused]) or could not be written. */
    data class Done(
        val result: OverrideResult,
    ) : ChipAnswer

    /** A PIN is set and no grace window runs: ask for it, and act again with it. */
    data object NeedsPin : ChipAnswer

    /** The PIN was wrong; [triesLeft] more wrong ones start a lockout. */
    data class Wrong(
        val triesLeft: Int,
    ) : ChipAnswer

    /** Too many wrong PINs: no PIN is taken for [remainingMillis] more. */
    data class LockedOut(
        val remainingMillis: Long,
    ) : ChipAnswer

    /** The action is a Pro one and Pro is not unlocked. */
    data object ProRequired : ChipAnswer

    /** There is no signed-in account, or the PIN could not be checked. Nothing changed. */
    data object Unavailable : ChipAnswer
}

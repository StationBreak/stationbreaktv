// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model

/**
 * Where a household put a title (#991): one of the four bands a parent picks from, named as the product names them
 * (`NumberBand` in core:domain: [Tots] 1 to 33, [Kids] 34 to 66, [Teens] 67 to 99, [Adults] 100 and up), or
 * [Explicit], which is After Hours alone. It is a household's choice and never a rating: nothing writes it to the
 * server.
 */
enum class HouseholdPlacement {
    Tots,
    Kids,
    Teens,
    Adults,
    Explicit,
    ;

    /** Whether this is one of the three young bands ([Tots], [Kids], [Teens]), where the hard limit applies. */
    val young: Boolean get() = this <= Teens
}

/**
 * What a household did to one title, movie, series or episode (#991): [Hide] it from the scheduler, or [Place] it on
 * a band ("Move to band", a [HouseholdPlacement] that is a band) or in After Hours ("Mark explicit",
 * [HouseholdPlacement.Explicit]).
 */
sealed interface TitleOverride {
    /** Whether the title is never scheduled: [Hide] and [HideMarkedExplicit]. */
    val hides: Boolean get() = this === Hide || this === HideMarkedExplicit

    /** The title is never scheduled. A hidden series hides its episodes. */
    data object Hide : TitleOverride

    /**
     * [Hide] over a title the household had marked explicit: still hidden, and still under the hard limit (it cannot be
     * moved onto a young band while hidden), and an unhide or undo gives back the mark.
     */
    data object HideMarkedExplicit : TitleOverride

    /** The title is scheduled where [placement] says, so far as the hard limit allows. */
    data class Place(
        val placement: HouseholdPlacement,
    ) : TitleOverride
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.builder

/** How a channel fills the time between programs (ADR-0037): not at all, after every Nth program, or up to the grid. */
enum class DraftFillerMode { Off, BetweenShows, PadToGrid }

/**
 * The filler setting of a draft. [every] is the programs between two fillers (BetweenShows) and [gridMinutes] the
 * grid a PadToGrid channel is padded to (15 or 30); each is read only by its own mode. [source] is where custom clips
 * come from, a library, a collection or a tag; null means the channel's own station-ID bumper fills.
 */
data class DraftFiller(
    val mode: DraftFillerMode = DraftFillerMode.Off,
    val every: Int = DEFAULT_EVERY,
    val gridMinutes: Int = DEFAULT_GRID_MINUTES,
    val source: DraftSource? = null,
) {
    /** True when the setting puts filler on the air. */
    val on: Boolean get() = mode != DraftFillerMode.Off

    /** [DraftProblem.FillerInvalid] when the setting is on and not one the builder offers, else null. */
    internal fun problem(): DraftProblem? {
        val everyOk = mode != DraftFillerMode.BetweenShows || every in 1..MAX_EVERY
        val gridOk = mode != DraftFillerMode.PadToGrid || gridMinutes in GRID_CHOICES
        val sourceOk =
            source == null || source is DraftSource.Library || source is DraftSource.Collection ||
                source is DraftSource.Tag
        return DraftProblem.FillerInvalid.takeIf { on && !(everyOk && gridOk && sourceOk) }
    }

    companion object {
        /** The most programs between two fillers the rules format holds. */
        const val MAX_EVERY = 1000
        const val DEFAULT_EVERY = 1
        const val DEFAULT_GRID_MINUTES = 30

        /** The grids the builder offers; the rules also allow 60, which a viewer's copy keeps. */
        val GRID_CHOICES = listOf(15, DEFAULT_GRID_MINUTES)
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder

import tv.stationbreak.core.domain.lineup.builder.ChannelDraft
import tv.stationbreak.core.domain.lineup.builder.DraftFiller
import tv.stationbreak.core.domain.lineup.builder.DraftFillerMode

/**
 * The filler settings a Select goes through after "off", in order: after every show, every second, every third, padded
 * to the half hour, padded to the quarter hour. A source the draft has chosen goes with whichever is turned to.
 */
internal val FILLER_CHOICES: List<DraftFiller> =
    listOf(
        DraftFiller(DraftFillerMode.BetweenShows, every = 1),
        DraftFiller(DraftFillerMode.BetweenShows, every = 2),
        DraftFiller(DraftFillerMode.BetweenShows, every = 3),
        DraftFiller(DraftFillerMode.PadToGrid, gridMinutes = 30),
        DraftFiller(DraftFillerMode.PadToGrid, gridMinutes = 15),
    )

/** The position of [this] in [FILLER_CHOICES], or -1 for none (off, or a setting the list does not hold). */
internal fun DraftFiller?.choiceIndex(): Int {
    val held = this ?: return -1
    return FILLER_CHOICES.indexOfFirst {
        it.mode == held.mode && it.every == held.every && it.gridMinutes == held.gridMinutes
    }
}

/** [this] with the next (or previous) filler setting; "off" comes before the first. Off is only written when chosen. */
internal fun ChannelDraft.withFiller(
    by: Int,
    wrap: Boolean,
): ChannelDraft {
    val at = filler.choiceIndex()
    val to = steppedIndex(at, by, FILLER_CHOICES.size, wrap)
    val source = filler?.source
    return when {
        to == at -> this
        to < 0 -> copy(filler = DraftFiller())
        else -> copy(filler = FILLER_CHOICES[to].copy(source = source))
    }
}

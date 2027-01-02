// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId

/** One title card of the browse (#1920): the show's or film's own [id] and its [title]. */
internal data class OnDemandCard(
    val id: CanonicalId,
    val title: String,
)

/** What a rail row lists: the titles added lately, or one channel's. */
internal sealed interface OnDemandRow {
    val cards: List<OnDemandCard>

    data class RecentlyAdded(
        override val cards: List<OnDemandCard>,
    ) : OnDemandRow

    /** [number] and [name] head the section; [recipeKey] finds the logo for the rail. */
    data class OfChannel(
        val id: ChannelId,
        val number: Int,
        val name: String,
        val recipeKey: String?,
        override val cards: List<OnDemandCard>,
    ) : OnDemandRow
}

/** The browse: loading, nothing to offer, or the rail's [rows] with the [selected] one's cards on the right. */
internal sealed interface OnDemandState {
    data object Loading : OnDemandState

    data object Empty : OnDemandState

    data class Ready(
        val rows: List<OnDemandRow>,
        val selected: Int,
    ) : OnDemandState
}

/**
 * The channel a [card] is opened from: the selected row's, else, from Recently added, the first channel in dial order
 * that carries it; null when none does (the banner then leaves the channel out).
 */
internal fun OnDemandState.Ready.channelOf(card: OnDemandCard): OnDemandRow.OfChannel? =
    (rows[selected] as? OnDemandRow.OfChannel)
        ?: rows.filterIsInstance<OnDemandRow.OfChannel>().firstOrNull { row -> row.cards.any { it.id == card.id } }

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.ondemand

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import kotlin.time.Duration

/** A title the viewer chose in On Demand, to play from [from] over the live screen (#1920). */
data class OnDemandPlay(
    val item: ItemId,
    val title: String,
    /** The channel it came from, where the end card and the banner point back to; null on no channel. */
    val channel: ChannelId?,
    val from: Duration,
)

/**
 * How the On Demand browse, a screen of its own, tells the live screen what to play: a feature never depends on
 * another, so both hold this one. The ask waits until live TV is up, and a newer ask replaces an older one.
 */
class OnDemandHandoff {
    private val asks = Channel<OnDemandPlay>(Channel.CONFLATED)

    /** What the browse asked for, each once. */
    val requests: Flow<OnDemandPlay> = asks.receiveAsFlow()

    /** Asks live TV to play [request] as soon as it runs. */
    fun play(request: OnDemandPlay) {
        asks.trySend(request)
    }
}

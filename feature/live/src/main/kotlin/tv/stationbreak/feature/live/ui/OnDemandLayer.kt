// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.demand.OnDemandState

/** Whether [state] is On Demand over the screen: the live channel's layers give way to [OnDemandLayer]. */
internal fun OnDemandState.isOn(): Boolean = this !is OnDemandState.Off

/** On Demand as the screen sees it: where it is, and what leaving does ([leave] to the browse, [toGuide] the guide). */
internal class DemandScreen(
    val state: OnDemandState = OnDemandState.Off,
    val leave: () -> Unit = {},
    val toGuide: () -> Unit = {},
) {
    val on: Boolean get() = state.isOn()

    /**
     * On Demand's say on a key (#1920): Back leaves to the browse, and the end card's buttons take every other key.
     * Null when the key is live TV's.
     */
    fun judge(event: KeyEvent): Boolean? =
        when {
            !on -> null
            remoteKeyOf(event.key) == RemoteKey.Back -> true.also { if (backActs(event.key, event.type)) leave() }
            state is OnDemandState.Ended -> false
            else -> null
        }

    /** The layer over the player while it is on, or null. [onCommand] tunes a channel from the end card. */
    fun layer(
        changeStyle: ChannelChangeStyle,
        nowMs: () -> Long,
        onCommand: (LiveCommand) -> Unit,
    ): (@Composable () -> Unit)? =
        if (on) {
            { OnDemandLayer(this, changeStyle, nowMs) { onCommand(LiveCommand.Tune(it)) } }
        } else {
            null
        }
}

/**
 * What the screen draws over the player while On Demand is on (#1920): Stan's stand-by while the item tunes, nothing
 * over its picture while it plays (its banner is the next part), the end card when it ends (#1921), and on a failure
 * a return to the browse. [onBackToChannel] tunes [ChannelId] again, [onBackToGuide] is the end card's button for an
 * item from no channel, and [onMore] leaves to the On Demand browse.
 */
@Composable
private fun OnDemandLayer(
    demand: DemandScreen,
    changeStyle: ChannelChangeStyle,
    nowMs: () -> Long,
    onBackToChannel: (ChannelId) -> Unit,
) {
    val onMore = demand.leave
    when (val state = demand.state) {
        OnDemandState.Off, is OnDemandState.Playing -> {
            Unit
        }

        is OnDemandState.Starting -> {
            StationGround(LiveState.Starting, changeStyle, nowMs)
        }

        is OnDemandState.Ended -> {
            OnDemandEndCard(
                endCardOf(state.next, nowMs()),
                onBackToChannel = { state.next?.let { onBackToChannel(it.channel) } ?: demand.toGuide() },
                onMore = onMore,
                nowMs = nowMs,
            )
        }

        // No copy for a failure is designed yet: the viewer is put back in the browse to choose again.
        is OnDemandState.Failed -> {
            val leave by rememberUpdatedState(onMore)
            LaunchedEffect(state) { leave() }
        }
    }
}

// Leaving saves the resume point (the period's teardown does it as the screen stops) and shows the browse (#1920).
@Composable
internal fun demandOf(
    viewModel: LiveViewModel,
    onLeave: () -> Unit,
) = DemandScreen(
    viewModel.onDemand.collectAsStateWithLifecycle().value,
    leave = {
        viewModel.leaveOnDemand()
        onLeave()
    },
    toGuide = {
        viewModel.leaveOnDemand()
        viewModel.openGuide(System.nanoTime())
    },
)

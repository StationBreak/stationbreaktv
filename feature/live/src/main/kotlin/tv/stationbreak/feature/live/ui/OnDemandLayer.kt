// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.DemandLine
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.PictureLead
import tv.stationbreak.feature.live.R
import tv.stationbreak.feature.live.demand.OnDemandState
import kotlin.time.Duration.Companion.seconds

/** Whether [state] is On Demand over the screen: the live channel's layers give way to [OnDemandLayer]. */
internal fun OnDemandState.isOn(): Boolean = this !is OnDemandState.Off

/** On Demand as the screen sees it: where it is, and what leaving does ([leave] to the browse, [toGuide] the guide). */
internal class DemandScreen(
    val state: OnDemandState = OnDemandState.Off,
    val leave: () -> Unit = {},
    val toGuide: () -> Unit = {},
    val about: DemandAbout? = null,
    /** Counts the keys that ask for the banner; the layer shows it again at each. */
    val pokes: MutableIntState = mutableIntStateOf(0),
) {
    val on: Boolean get() = state.isOn()

    /**
     * On Demand's say on a key (#1920): Back leaves to the browse, and the end card's buttons take every other key.
     * Null when the key is live TV's.
     */
    fun judge(
        event: KeyEvent,
        guideOpen: Boolean,
    ): Boolean? =
        when {
            !on || guideOpen -> null
            remoteKeyOf(event.key) == RemoteKey.Back -> true.also { if (backActs(event.key, event.type)) leave() }
            state is OnDemandState.Ended -> false
            else -> null.also { if (event.type == KeyEventType.KeyDown && asksForBanner(event.key)) pokes.intValue++ }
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
        OnDemandState.Off -> {
            Unit
        }

        is OnDemandState.Playing -> {
            DemandBanner(state, demand, nowMs)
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
    about = viewModel.demandAbout.collectAsStateWithLifecycle().value,
    pokes = remember { mutableIntStateOf(0) },
    leave = {
        viewModel.leaveOnDemand()
        onLeave()
    },
    toGuide = {
        viewModel.leaveOnDemand()
        viewModel.openGuide(System.nanoTime())
    },
)

/** What the banner says of the item besides its state: its name, year and the channel it came from (#1920). */
internal data class DemandAbout(
    val title: String,
    val year: Int?,
    val channel: ChannelTag?,
)

private fun asksForBanner(key: Key) = remoteKeyOf(key) == RemoteKey.Select || key == Key.Info

private val BANNER_SHOWN = 5.seconds
private val BANNER_TICK = 1.seconds

/** The banner over an item that plays: up as it starts and at each Select or Info, for a few seconds. */
@Composable
private fun DemandBanner(
    state: OnDemandState.Playing,
    demand: DemandScreen,
    nowMs: () -> Long,
) {
    var visible by remember { mutableStateOf(true) }
    val pokes = demand.pokes.intValue
    LaunchedEffect(state.item, pokes) {
        visible = true
        delay(BANNER_SHOWN)
        visible = false
    }
    if (!visible) return
    var now by remember { mutableLongStateOf(nowMs()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(BANNER_TICK)
            now = nowMs()
        }
    }
    val from = demand.about?.channel?.let { stringResource(R.string.live_demand_from, it.number, it.name) }
    CableBanner(demandBanner(state, demand.about, now, from), clock = { now })
}

/** The banner of [state] at [nowMs]: the schedule's slot is the item's own run, so its progress line is the item's. */
internal fun demandBanner(
    state: OnDemandState.Playing,
    about: DemandAbout?,
    nowMs: Long,
    from: String?,
): Banner {
    val at = state.positionAt(nowMs)
    val start = nowMs - at
    val tag = about?.channel
    return Banner(
        number = tag?.number ?: 0,
        channelName = tag?.name.orEmpty(),
        label = BannerLabel.OnDemand,
        title = about?.title,
        info = null,
        slotStartMs = start,
        slotEndMs = start + (state.durationMs ?: 0L),
        joinedMs = null,
        recipeKey = tag?.recipeKey,
        demand = DemandLine(at, about?.year, from),
    )
}

/** The caption under the guide's tube while an item plays (#1920): ON DEMAND, its name and the minutes left. */
internal fun DemandScreen.pictureLabel(nowMs: Long): PictureLabel? {
    val playing = state as? OnDemandState.Playing ?: return null
    val tag = about?.channel
    val end = playing.durationMs?.let { nowMs - playing.positionAt(nowMs) + it }
    val title = about?.title.orEmpty()
    return PictureLabel(tag?.number ?: 0, tag?.name.orEmpty(), tag?.recipeKey, PictureLead.OnDemand, title, end)
}

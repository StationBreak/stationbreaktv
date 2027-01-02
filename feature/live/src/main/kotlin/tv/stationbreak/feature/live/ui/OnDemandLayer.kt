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
import tv.stationbreak.feature.live.PickerKind
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.PictureLead
import tv.stationbreak.feature.live.R
import tv.stationbreak.feature.live.demand.OnDemandState
import kotlin.time.Duration.Companion.seconds

/** Whether [state] is On Demand over the screen: the live channel's layers give way to [OnDemandLayer]. */
internal fun OnDemandState.isOn(): Boolean = this !is OnDemandState.Off

/** The banner's chips (asked for with Select or Info): whether the banner is up with them, and the open picker. */
internal class DemandChips {
    var up by mutableStateOf(false)
    var picker by mutableStateOf<PickerKind?>(null)
}

/** On Demand as the screen sees it: where it is, and what leaving does ([leave] to the browse, [toGuide] the guide). */
internal class DemandScreen(
    val state: OnDemandState = OnDemandState.Off,
    val leave: () -> Unit = {},
    val toGuide: () -> Unit = {},
    val about: DemandAbout? = null,
    /** Counts the keys that ask for the banner; the layer shows it again at each. */
    val pokes: MutableIntState = mutableIntStateOf(0),
    val chips: DemandChips = DemandChips(),
) {
    val on: Boolean get() = state.isOn()

    /** What is up over the picture, for the keys: the chips' banner and its picker are theirs, not the picture's. */
    fun overlayUp(): OverlayUp? = if (on) OverlayUp(actions = chips.up, picker = chips.picker != null) else null

    // Back closes the picker, then the banner, and only then leaves to the browse.
    private fun back() {
        when {
            chips.picker != null -> chips.picker = null
            chips.up -> chips.up = false
            else -> leave()
        }
    }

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
            remoteKeyOf(event.key) == RemoteKey.Back -> true.also { if (backActs(event.key, event.type)) back() }
            state is OnDemandState.Ended -> false
            else -> null.also { if (event.type == KeyEventType.KeyDown && asksForBanner(event.key)) asksForBanner() }
        }

    // Select or Info: the banner comes up (again), and with the chips once an item plays.
    private fun asksForBanner() {
        pokes.intValue++
        if (state is OnDemandState.Playing) chips.up = true
    }

    /** The layer over the player while it is on, or null. [onCommand] tunes a channel from the end card. */
    fun layer(
        changeStyle: ChannelChangeStyle,
        nowMs: () -> Long,
        onCommand: (LiveCommand) -> Unit,
    ): (@Composable () -> Unit)? =
        if (on) {
            { OnDemandLayer(this, changeStyle, nowMs, onCommand) }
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
    onCommand: (LiveCommand) -> Unit,
) {
    val onMore = demand.leave
    val onBackToChannel = { channel: ChannelId -> onCommand(LiveCommand.Tune(channel)) }
    when (val state = demand.state) {
        OnDemandState.Off -> {
            Unit
        }

        is OnDemandState.Playing -> {
            DemandBanner(state, demand, nowMs, onCommand)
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
    chips = remember { DemandChips() },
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
    onCommand: (LiveCommand) -> Unit,
) {
    var visible by remember { mutableStateOf(true) }
    val pokes = demand.pokes.intValue
    val picker = demand.chips.picker
    // Up as it starts and at each Select or Info; with a picker open it stays, and it goes a few seconds after.
    LaunchedEffect(state.item, pokes, picker) {
        visible = true
        if (picker != null) return@LaunchedEffect
        delay(BANNER_SHOWN)
        visible = false
        demand.chips.up = false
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
    val banner = demandBanner(state, demand.about, now, from)
    // Asked for, it is the Now Playing banner: the chips for the audio, subtitles and version, and their picker.
    val chips = demand.chips
    val shown = if (chips.up) banner.copy(actions = true, stream = state.facts, picker = picker) else banner
    CableBanner(
        shown,
        clock = { now },
        onPicker = { demand.chips.picker = it },
        onChoose = {
            demand.chips.picker = null
            onCommand(LiveCommand.Choose(it))
        },
        buttons = false,
    )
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

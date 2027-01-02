// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.view.SurfaceView
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.DpRect
import androidx.core.app.OnUserLeaveHintProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.lineup.GuideOpening
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.chip.TitleChipPort
import tv.stationbreak.core.ui.rememberChannelChangeStore
import tv.stationbreak.core.ui.rememberCornerLogoStore
import tv.stationbreak.core.ui.stepOverview
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveInfo
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.LiveTimings
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.TransportView
import tv.stationbreak.feature.live.demand.PlayNow

/**
 * The program guide as live TV draws it: the opening (the channel playing, the item it is playing so the guide's now
 * cell agrees with the picture after an edit, and when it opened), the hole live laid its picture in (screen
 * dp: the guide's top-right corner, `ScreenLayout.pictureRect`) and what to call to tune a channel, which live tunes
 * and closes the guide for (`onWatch` for Watch on the channels screen, `onTune` for the rest). A new opening time is
 * a new opening, even when the guide never left the screen between the two (closed and opened again before a frame).
 */
typealias GuideSlot = @Composable (
    opening: GuideOpening,
    pictureHole: DpRect,
    onTune: (ChannelId) -> Unit,
    onWatch: (ChannelId) -> Unit,
    actions: GuideActions,
) -> Unit

/**
 * What the guide's "Watch this now?" dialog (#1919) asks of live TV besides tuning: [playNow] plays a title from On
 * Demand, from its start, and [startOver] starts the show on air over. Each closes the guide.
 */
class GuideActions(
    val playNow: (CanonicalId, ChannelId) -> Unit,
    val startOver: (ChannelId) -> Unit,
)

/**
 * StationBreak Pro as live TV draws it over the picture, when a Pro row of the chip (#991) is chosen: the purchase
 * screen, or Support StationBreak in a build that does not sell it. [onDone] is called once, when the viewer leaves
 * it. A slot, as [GuideSlot] is, because a feature never depends on another.
 */
typealias ProSlot = @Composable (onDone: () -> Unit) -> Unit

/**
 * The live channel screen (spec 14, F1.3). It owns the player for each STARTED period of its lifecycle, not the
 * ViewModel: when the screen stops (Home, standby), or is paused on its way out of the app (Back), the player is
 * released and the Stopped report sent within that callback, and the rest is closed as the sitting unwinds; when it
 * starts again a new player and a new sitting begin, anchored to the clock. [onSignedOut] is called when the session
 * ended.
 *
 * Live TV owns the surface and the keys; the program guide (spec 17) is a slot, [guide], drawn over the picture while
 * it is open. It gets the channel playing when it opened, when that was (`System.nanoTime`), and what to call when the
 * viewer picks a channel. The guide is a module of its own, which a feature module may not depend on, so `app` passes
 * it in.
 *
 * [onStandByOver] is called each time the screen stops standing by ([isStandingBy]): the picture is up, or a card says
 * why there is none. Whatever covers the screen while it starts (setup's cheer, held by the app) can lift then. It is
 * also called on the first composition when the first state is already no stand-by, and again after every later tune,
 * so a caller must be idempotent: calling it when nothing is covered must do nothing.
 */
@Composable
fun LiveDestination(
    onSignedOut: () -> Unit,
    guide: GuideSlot,
    onStandByOver: () -> Unit,
    pro: ProSlot,
    onLeave: () -> Unit,
) {
    val viewModel: LiveViewModel = hiltViewModel()
    LiveRoot(viewModel, onSignedOut, guide = guide, onStandByOver = onStandByOver, pro = pro, onLeaveOnDemand = onLeave)
}

/** [LiveDestination] without Hilt, so a test can bring its own ViewModel and tuner. */
@Suppress("LongParameterList", "LongMethod") // The destination's own, a test's seams, and one collector per overlay.
@Composable
internal fun LiveRoot(
    viewModel: LiveViewModel,
    onSignedOut: () -> Unit,
    onCommand: (LiveCommand) -> Unit = viewModel::send,
    guide: GuideSlot = { _, _, _, _, _ -> },
    onStandByOver: () -> Unit = {},
    tuners: TunerFactory? = null,
    pro: ProSlot = { onDone -> LaunchedEffect(Unit) { onDone() } },
    onLeaveOnDemand: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val info by viewModel.info.collectAsStateWithLifecycle()
    // Read as on until it has been: the chip is shut while Family Mode is on, or not yet known.
    val lineupLocked by viewModel.lineupLocked.collectAsStateWithLifecycle(true)
    val guideOpen by viewModel.guideOpen.collectAsStateWithLifecycle()
    val transport by viewModel.transport.collectAsStateWithLifecycle()
    val guideOpenedAt by viewModel.guideOpenedAt.collectAsStateWithLifecycle()
    val aspect by viewModel.videoAspect.collectAsStateWithLifecycle()
    val demand = demandOf(viewModel, onLeaveOnDemand)
    val pictureLabel by viewModel.pictureLabel.collectAsStateWithLifecycle()
    // What shows while the channel changes is the viewer's choice, made in the guide's Settings.
    val changeStyle by rememberChannelChangeStore().style.collectAsStateWithLifecycle()
    val frame = rememberPictureFrame(viewModel.pro, viewModel.playing)
    val crt = rememberCrt(viewModel.pro)
    val cornerLogo by rememberCornerLogoStore().enabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    // One surface view for the screen's life; each period's player attaches to it and detaches on the way out.
    val surface = remember(context) { SurfaceView(context) }
    // While STARTED, each new value starts a sitting afresh; null means the screen has left (a user-leave hint, a
    // finish or a stop), and no sitting starts, not even one queued behind the last one's teardown. A start or a resume
    // after a leave sets a new value: a screen resumed without being stopped (back from Home before Fire OS stopped
    // it) has no sitting left running.
    val sittings = remember(viewModel) { MutableStateFlow<Long?>(0L) }
    LaunchedEffect(viewModel, owner, surface) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            sittings.collectLatest {
                if (it == null) return@collectLatest
                if (tuners == null) viewModel.sit(context, surface) else viewModel.sit(context, surface, tuners)
            }
        }
    }
    val leaveNow = {
        sittings.value = null
        viewModel.leave()
    }
    LeaveAtOnce(owner, leaveNow) { if (sittings.value == null) sittings.value = System.nanoTime() }
    KeepScreenOn(owner, keepsScreenOn(transport))
    CloseGuideOnPause(owner, viewModel::closeGuide)
    LaunchedEffect(state is LiveState.SignedOut) { if (state is LiveState.SignedOut) onSignedOut() }
    val standingBy = isStandingBy(state)
    val standByOver by rememberUpdatedState(onStandByOver)
    LaunchedEffect(standingBy) { if (!standingBy) standByOver() }
    LiveKeysRoot(
        state = state,
        info = info,
        onCommand = onCommand,
        guideOpen = guideOpen,
        transport = transport,
        upNow = viewModel::overlayUpNow,
        onGuide = { open -> if (open) viewModel.openGuide(System.nanoTime()) else viewModel.closeGuide() },
        guide = { pictureHole, onTune, onWatch ->
            val opening = viewModel.guideOpening(guideOpenedAt)
            val actions =
                GuideActions(
                    playNow = { item, channel ->
                        viewModel.closeGuide()
                        viewModel.playOnDemand(PlayNow(ItemId(item.value), channel))
                    },
                    // The show on air on the channel playing starts over; another channel's is tuned, as Watch does.
                    startOver = { channel ->
                        viewModel.closeGuide()
                        onCommand(if (channel == opening.current) LiveCommand.StartOver else LiveCommand.Tune(channel))
                    },
                )
            guide(opening, pictureHole, onTune, onWatch, actions)
        },
        // The machine's own clock, which the transport view's times are in.
        nowMs = viewModel::nowMs,
        heldStaleAfterMs = viewModel.heldStaleAfterMs,
        pictureLabel = demand.pictureLabel(viewModel.nowMs()) ?: pictureLabel,
        changeStyle = changeStyle,
        chip = viewModel.chip,
        lineupLocked = lineupLocked,
        pro = pro,
        cornerLogo = cornerLogo,
        frame = frame,
        demand = demand,
    ) {
        VideoFrame(surface, aspect, viewModel.cues, captionsHidden = guideOpen, frame = frame, crt = crt)
    }
}

/**
 * The screen with the remote's keys: [LiveScreen] under the root that takes the keys first. Split from [LiveRoot] so a
 * test can drive the same key path with a state of its own.
 *
 * Each key is judged by [upNow], read as the key arrives, when there is one: the composition's view of the overlays can
 * be a frame behind, and a Back in that frame must not open the guide twice or miss that it is open. [onGuide] opens
 * (true) or closes (false) the guide; while [guideOpen], [guide] is drawn over the picture, which is in the rectangle
 * it is given, and takes the D-pad and Select, and live's own keys are off. The channel the guide picks (Select on a
 * program on now, or `onWatch` for Watch on the channels screen) is tuned as a flip's commit is ([LiveCommand.Tune]),
 * and the guide closes.
 */
@Suppress("LongParameterList", "LongMethod") // The screen's state, its key outlets and slots, and the keys' one root.
@Composable
internal fun LiveKeysRoot(
    state: LiveState,
    info: LiveInfo?,
    onCommand: (LiveCommand) -> Unit,
    guideOpen: Boolean = false,
    transport: TransportView? = null,
    upNow: (() -> OverlayUp)? = null,
    onGuide: (open: Boolean) -> Unit = {},
    guide: @Composable (
        pictureHole: DpRect,
        onTune: (ChannelId) -> Unit,
        onWatch: (ChannelId) -> Unit,
    ) -> Unit = { _, _, _ -> },
    nowMs: () -> Long = System::currentTimeMillis,
    heldStaleAfterMs: Long = LiveTimings().flipReleaseFallback.inWholeMilliseconds,
    pictureLabel: PictureLabel? = null,
    changeStyle: ChannelChangeStyle,
    chip: TitleChipPort = TitleChipPort.None,
    lineupLocked: Boolean = true,
    pro: ProSlot = { onDone -> LaunchedEffect(Unit) { onDone() } },
    cornerLogo: Boolean = false,
    frame: PictureFrame = PictureFrame.Full,
    demand: DemandScreen = DemandScreen(),
    video: @Composable () -> Unit,
) {
    val command by rememberUpdatedState(onCommand)
    val guiding by rememberUpdatedState(onGuide)
    val tune = rememberTune(guiding, command, fromChannels = false)
    val watch = rememberTune(guiding, command, fromChannels = true)
    val owner = LocalLifecycleOwner.current
    // The root holds focus so the remote's keys reach it; its preview handler sees them before anything below does.
    val focus = remember { FocusRequester() }
    // Asked again at every start: coming back from Home must not leave the keys without a target.
    LaunchedEffect(focus, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { focus.requestFocus() }
    }
    val held = remember(heldStaleAfterMs) { HeldKeys(heldStaleAfterMs) }
    ClearHeldOnStop(owner, held)
    NoteWindowRegained(held.window)
    // A fresh panel starts at the top of its overview.
    val overview = remember(info == null) { ScrollState(0) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val composed = demand.overlayUp() ?: overlayUpOf(state, info, guideOpen, transport)
    val chipHost = remember { ChipHost() }
    // The actions banner's buttons or the guide held the focus; when they go the root takes it back, or no key would
    // arrive.
    LaunchedEffect(focus, composed.actions, guideOpen, chipHost.shown) {
        if (!composed.actions && !guideOpen && !chipHost.shown) focus.requestFocus()
    }
    Box(
        Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                // The chip's sheet, or the Pro screen under it, has every key while it shows.
                if (chipHost.shown) return@onPreviewKeyEvent false
                demand.judge(event, guideOpen)?.let { return@onPreviewKeyEvent it }
                val up = demand.overlayUp() ?: upNow?.invoke() ?: composed
                if (chipHost.takes(event, up, info, lineupLocked)) return@onPreviewKeyEvent true
                val step = { forward: Boolean ->
                    scope.launch { overview.stepOverview(forward, density) }
                    Unit
                }
                if (handleOverviewKey(
                        event.type,
                        event.key,
                        event.nativeKeyEvent.repeatCount,
                        up,
                        held,
                        overview.maxValue > 0,
                        step,
                    )
                ) {
                    true
                } else {
                    handleLiveKey(event, up, held, onGuide, onCommand).also { logLiveKey(event, it, state, up) }
                }
            }.focusable(),
    ) {
        val shown: (@Composable (DpRect) -> Unit)? = if (guideOpen) ({ hole -> guide(hole, tune, watch) }) else null
        val chipOn = chip.takeUnless { lineupLocked }
        val demandLayer = demand.layer(changeStyle, nowMs, onCommand)
        LiveScreen(
            state,
            info,
            onCommand,
            shown,
            transport,
            nowMs,
            pictureLabel,
            overview,
            changeStyle,
            chipOn,
            cornerLogo,
            frame,
            demandLayer,
            video,
        )
        chipHost.Layer(chip, lineupLocked, pro)
    }
}

private const val LOG_TAG = "SBLIVE"

/**
 * Writes the key line for a mapped key's down (repeats included); numbers and labels only (#392). [state] is what the
 * composition last saw, so it may be one frame behind the machine.
 */
private fun logLiveKey(
    event: KeyEvent,
    handled: Boolean,
    state: LiveState,
    up: OverlayUp,
) {
    val native = event.nativeKeyEvent
    val line = keyLogLine(event.type, event.key, native.keyCode, native.repeatCount, handled, state, up)
    line?.let { Log.i(LOG_TAG, it) }
}

/** False while the viewer is paused: an untended pause lets the device sleep (ADR-0021). */
internal fun keepsScreenOn(transport: TransportView?): Boolean = transport?.paused != true

/**
 * True while [state] is a stand-by: live is starting, the lineup is still being built, or a channel is tuning with no
 * picture yet. Everything else is the picture or a card that says why there is none, which the viewer must see.
 */
internal fun isStandingBy(state: LiveState): Boolean =
    state == LiveState.Starting || state == LiveState.BuildingChannels || isChangingChannel(state)

/** A key whose release never comes (the window left) is not still down when the screen is back (#447). */
@Composable
private fun ClearHeldOnStop(
    owner: LifecycleOwner,
    held: HeldKeys,
) {
    DisposableEffect(owner, held) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) held.clear() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

/**
 * A TV channel never lets the device sleep while it is on screen (snow and Stan's screens, the empty ones included):
 * the view keeps the screen on from STARTED until the screen leaves or stops. A view flag, so the feature does not
 * touch the activity's window.
 *
 * Not while [keep] is false (the viewer is paused, ADR-0021): an untended pause lets the device sleep, so the
 * screensaver can come on. The app takes no wake lock and never wakes the device; Play and a return to live turn the
 * flag on again.
 */
@Composable
internal fun KeepScreenOn(
    owner: LifecycleOwner,
    keep: Boolean,
) {
    val view = LocalView.current
    val keepNow by rememberUpdatedState(keep)
    val logging = remember(view) { keepOnLogging(view.context) }

    val slot = remember(view) { KeepOnSlot.of(view) }
    val token = remember(view) { Any() }

    // Every write of the view's flag, with a line that says why (debug builds, or the log.tag switch). Only the newest
    // composition on the view owns the flag: an older one's late write or dispose changes nothing (#744).
    fun write(
        reason: String,
        value: Boolean,
    ) {
        val wrote = slot.write(token, value)
        if (logging) Log.i(KEEP_ON_TAG, keepOnLine(reason, value, owner.lifecycle.currentState, view, ignored = !wrote))
    }
    DisposableEffect(view, owner) {
        slot.claim(token)
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START) write("ON_START", keepNow)
                if (event == Lifecycle.Event.ON_STOP) write("ON_STOP", false)
            }
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) write("initial", keepNow)
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            val restored = slot.release(token)
            if (logging) {
                val state = owner.lifecycle.currentState
                Log.i(KEEP_ON_TAG, keepOnLine("dispose", view.keepScreenOn, state, view, ignored = !restored))
            }
        }
    }
    // A pause or a play while the screen is up; a stopped screen stays off.
    DisposableEffect(view, owner, keep) {
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) write("keep=$keep", keep)
        onDispose {}
    }
}

/**
 * Live TV stops the moment the screen leaves (#431), inside the callback that says so, not when the cancelled sitting's
 * teardown gets to it: [leave] stops and releases the player and sends the Stopped report then. The screen leaves:
 * - at ON_STOP;
 * - at the activity's user-leave hint (Home, recents), which comes before its pause;
 * - at ON_PAUSE when the activity is finishing (Back out of the app).
 *
 * Android stops a screen that was left only once the next one is idle, up to 10 s later, and a backgrounded process
 * can be killed before that, so the picture and sound ran on over the launcher and the Stopped was late or never sent.
 * A pause with neither a hint nor a finish (a system overlay such as the voice search) keeps playing. [resumed] is
 * called at ON_START and ON_RESUME: a screen resumed without a start may be back from Home before it was ever stopped,
 * with no sitting running.
 */
@Composable
private fun LeaveAtOnce(
    owner: LifecycleOwner,
    leave: () -> Unit,
    resumed: (Lifecycle.Event) -> Unit,
) {
    val leaving by rememberUpdatedState(leave)
    val resuming by rememberUpdatedState(resumed)
    val activity = LocalContext.current.findActivity()
    DisposableEffect(owner, activity) {
        val observer =
            LifecycleEventObserver { _, event ->
                val finishing = event == Lifecycle.Event.ON_PAUSE && activity?.isFinishing == true
                if (event == Lifecycle.Event.ON_STOP || finishing) leaving()
                if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) resuming(event)
            }
        val hint = Runnable { leaving() }
        val hints = activity as? OnUserLeaveHintProvider
        owner.lifecycle.addObserver(observer)
        hints?.addOnUserLeaveHintListener(hint)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            hints?.removeOnUserLeaveHintListener(hint)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

/**
 * The guide closes as soon as live TV leaves the foreground (Home, another app), not only when it stops: Fire OS can
 * stop the screen seconds after it was left, and a viewer back within them would find the guide as they left it, focus
 * and all, rather than the picture. A guide wanted after that is opened again, afresh.
 */
@Composable
private fun CloseGuideOnPause(
    owner: LifecycleOwner,
    close: () -> Unit,
) {
    val closing by rememberUpdatedState(close)
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) closing() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import tv.stationbreak.core.domain.logName
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveInfo
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.LiveTimings
import tv.stationbreak.feature.live.TransportView

/** Which overlay is up: the keys mean something else over it (Select, Back), and nothing at all over the guide. */
internal data class OverlayUp(
    /** The actions banner (Info, Last) shows: Select belongs to its buttons. */
    val actions: Boolean = false,
    /** The program info overlay shows. */
    val info: Boolean = false,
    /** The guide is open: it has the D-pad and Select, and Back leaves live TV. */
    val guide: Boolean = false,
    /** The picture is paused: Select plays it, and Left and Right scrub it (with no overlay up). */
    val paused: Boolean = false,
    /** A picker is open over the banner's chips: Up, Down, Left, Right and Select are its focus's (design doc B2.4). */
    val picker: Boolean = false,
) {
    companion object {
        val None = OverlayUp()
    }
}

/**
 * What is up over the picture for [state] and [info], with the guide [guideOpen] or not, and whether the [transport]
 * says it is paused. A tune banner is nothing.
 */
internal fun overlayUpOf(
    state: LiveState,
    info: LiveInfo?,
    guideOpen: Boolean,
    transport: TransportView? = null,
) = OverlayUp(
    actions = (state as? LiveState.Watching)?.banner?.actions == true,
    info = info != null,
    guide = guideOpen,
    paused = transport?.paused == true,
    picker = (state as? LiveState.Watching)?.banner?.picker != null,
)

/** What a key asks for: a command for the machine, or the guide opened or closed, which the screen does itself. */
internal sealed interface KeyAction {
    data class Send(
        val command: LiveCommand,
    ) : KeyAction

    data class Guide(
        val open: Boolean,
    ) : KeyAction

    /** A press that scrolled the program info's overview ([handleOverviewKey]). */
    data class Scroll(
        val forward: Boolean,
    ) : KeyAction

    /**
     * A Back that came as the window got its focus back, which another window's Back (the quick-settings panel's)
     * closed it with (#451): consumed, so the guide does not open under it, and it does nothing else.
     */
    data object Ignored : KeyAction
}

/**
 * What [key] does over [up]. Back from the full picture opens the guide, whatever tune banner shows; with the guide
 * open it is not ours, so the activity leaves live TV (spec 17, owner decision 3). The Guide key opens and closes it.
 */
internal fun keyAction(
    key: Key,
    up: OverlayUp,
): KeyAction? {
    val command = mappedCommand(key, up)
    return when {
        command != null -> KeyAction.Send(command)
        key == Key.Guide -> KeyAction.Guide(open = !up.guide)
        remoteKeyOf(key) == RemoteKey.Back && !up.guide -> KeyAction.Guide(open = true)
        else -> null
    }
}

/**
 * The keys whose press [handleLiveKey] consumed and whose release has not come yet. A press changes the screen before
 * its release arrives (Back closes the overlay or opens the guide, Select brings the actions banner and moves the
 * focus to Info), so the release cannot be judged by the state then: it is remembered per press. A release that
 * reached a button instead would click it, since tv-material buttons click on the release, and a Back release that
 * reached the activity would leave live TV. The same goes for the auto-repeat downs of a key held down: they are part
 * of the press, not new ones. It also keeps the presses whose first down passed through untaken, so their repeats keep
 * going where that down went, unless that was the guide and it has closed since (#427); a repeat of a press whose
 * first down never came here at all is no press of live TV's.
 */
internal class HeldKeys(
    private val staleAfterMs: Long = LiveTimings().flipReleaseFallback.inWholeMilliseconds,
) {
    /** When the window last got its focus back (#451). */
    val window = WindowRegain()

    private val consumed = mutableMapOf<Key, KeyAction>()

    // The presses that passed through, each with whether the guide was open to take it.
    private val passed = mutableMapOf<Key, Boolean>()

    // The key event time (uptime ms) of each consumed press's last down or repeat; absent when the event had none.
    private val lastDownMs = mutableMapOf<Key, Long>()

    /** What the consumed press of [key], now being held, did; null when [key] is not held after a consumed press. */
    fun consumedPress(key: Key): KeyAction? = consumed[key]

    /**
     * True while any consumed press that flipped (Up, Down, CH+, CH-) is still down. A press whose last down or repeat
     * is older than the release fallback at [nowMs] (the key event's time) is not: its release was lost, and a live
     * repeat comes far more often than that. With no [nowMs], or no time recorded, a press never goes stale.
     */
    fun flipHeld(nowMs: Long? = null): Boolean =
        consumed.any { (key, action) ->
            (action as? KeyAction.Send)?.command is LiveCommand.Flip && !stale(key, nowMs)
        }

    /** True when [key]'s consumed press has had no down or repeat for longer than the release fallback at [nowMs]. */
    fun stale(
        key: Key,
        nowMs: Long?,
    ): Boolean {
        val last = lastDownMs[key] ?: return false
        return nowMs != null && nowMs - last > staleAfterMs
    }

    /** Notes a repeat of [key]'s consumed press at [atMs]: the press is still down. */
    fun repeated(
        key: Key,
        atMs: Long?,
    ) {
        if (atMs != null && key in consumed) lastDownMs[key] = atMs
    }

    /** Forgets every press: the screen left, and no release will come for them. */
    fun clear() {
        consumed.clear()
        passed.clear()
        lastDownMs.clear()
    }

    /** True while any consumed press that sought (a media step key, or Left or Right while paused) is still down. */
    fun seekHeld(): Boolean = consumed.values.any { (it as? KeyAction.Send)?.command is LiveCommand.Seek }

    /** True when [key]'s press, now being held, began with a first down that came here and passed through. */
    fun passedThrough(key: Key): Boolean = key in passed

    /** True when [key]'s press, now being held, passed through to the guide. */
    fun passedToGuide(key: Key): Boolean = passed[key] == true

    /**
     * True for the release of a press that was consumed. Any other event of [key] that is not a repeat ends the hold,
     * so a release lost earlier cannot outlive the next press and swallow its release.
     */
    fun releases(
        key: Key,
        type: KeyEventType,
    ): Boolean {
        val held = type == KeyEventType.KeyUp && key in consumed
        consumed -= key
        passed -= key
        lastDownMs -= key
        return held
    }

    /** Marks the first down of [key] as seen and left to whatever has the focus: the guide, when [toGuide]. */
    fun pass(
        key: Key,
        toGuide: Boolean,
    ) {
        passed[key] = toGuide
    }

    /** Marks the press of [key], which did [action], as consumed, so its repeats and release are consumed too. */
    fun hold(
        key: Key,
        action: KeyAction,
        atMs: Long? = null,
    ) {
        consumed[key] = action
        if (atMs != null) lastDownMs[key] = atMs else lastDownMs -= key
    }
}

/**
 * Acts on a mapped key and says whether the screen consumed [event]: a mapped key's down (which acts, except Back's,
 * which acts on its up, see [handleBack]) and its up (which does nothing, but nothing else should see a stray release).
 * Everything else passes. Back is mapped while an overlay is up (it closes it) and from the full picture (it opens
 * the guide through [guide]), never while the guide is open; Select only while no overlay is. The auto-repeats and
 * the release of a press that was consumed are consumed too, whatever [up] says by then. A repeat sends again only
 * when the press flipped or sought, so holding Up keeps flipping; a held Select, Info, Back, Guide or Menu acts once,
 * so a held Back never runs on from the info to the banner to the guide and out of live TV. A repeat never starts
 * anything: one of a press that passed through passes too, and one of a press whose first down never came here (a
 * long OK the guide took and closed on) is consumed, doing nothing.
 */
internal fun handleLiveKey(
    event: KeyEvent,
    up: OverlayUp = OverlayUp.None,
    held: HeldKeys = HeldKeys(),
    guide: (open: Boolean) -> Unit = {},
    send: (LiveCommand) -> Unit,
): Boolean {
    val native = event.nativeKeyEvent
    return handleLiveKey(event.type, event.key, up, held, native.repeatCount, guide, native.eventTime, send)
}

/**
 * [handleLiveKey] on the key event's parts. [atMs] is the event's time (`KeyEvent.getEventTime`, uptime), which a flip
 * carries so the machine paces a held key by it. The release of a press that flipped sends [LiveCommand.FlipReleased]:
 * the settle counts from it (#430).
 */
@Suppress("LongParameterList") // The key event's parts, kept apart so a test needs no Android KeyEvent.
internal fun handleLiveKey(
    type: KeyEventType,
    key: Key,
    up: OverlayUp,
    held: HeldKeys,
    repeat: Int = 0,
    guide: (open: Boolean) -> Unit = {},
    atMs: Long? = null,
    send: (LiveCommand) -> Unit,
): Boolean =
    when {
        type == KeyEventType.KeyDown && repeat > 0 -> handleRepeat(key, up, held, atMs, send)
        remoteKeyOf(key) == RemoteKey.Back -> handleBack(type, key, up, held, guide, atMs, send)
        else -> handlePress(type, key, up, held, guide, atMs, send)
    }

/** A press or release of any key but Back, which [handleBack] has: the down acts, the up is only consumed. */
@Suppress("LongParameterList") // The key event's parts, kept apart so a test needs no Android KeyEvent.
private fun handlePress(
    type: KeyEventType,
    key: Key,
    up: OverlayUp,
    held: HeldKeys,
    guide: (open: Boolean) -> Unit,
    atMs: Long?,
    send: (LiveCommand) -> Unit,
): Boolean {
    val release = release(key, type, held, atMs, send)
    if (type == KeyEventType.KeyDown && movesBetweenButtons(key, up)) send(LiveCommand.ShowBanner)
    val action = keyAction(key, up)
    if (action != null && type == KeyEventType.KeyDown) {
        perform(action, guide, atMs, send)
        held.hold(key, action, atMs)
    } else if (type == KeyEventType.KeyDown) {
        held.pass(key, up.guide)
    }
    return release || (action != null && (type == KeyEventType.KeyDown || type == KeyEventType.KeyUp))
}

/**
 * An auto-repeat down of [key]: part of a press already judged, never a new one. The repeats of a consumed press are
 * consumed and send again only when it flipped or sought, marked as repeats so the machine steps at the held-key
 * rate (#430);
 * those of a press that passed through pass too; and those of a press whose first down never came here are consumed
 * and do nothing. A press that passed to the guide is consumed from the repeat that finds the guide closed, so it
 * cannot click what was under the guide (#427).
 */
private fun handleRepeat(
    key: Key,
    up: OverlayUp,
    held: HeldKeys,
    atMs: Long?,
    send: (LiveCommand) -> Unit,
): Boolean {
    if (!up.guide && held.passedToGuide(key)) {
        held.releases(key, KeyEventType.KeyDown)
        held.hold(key, KeyAction.Ignored, atMs)
    }
    val press = held.consumedPress(key)
    held.repeated(key, atMs)
    val command = (press as? KeyAction.Send)?.command
    if (command is LiveCommand.Flip || command is LiveCommand.Seek) send(command.timed(repeat = true, atMs = atMs))
    return press != null || !held.passedThrough(key)
}

/**
 * True when this event of [key] is the release of a press that was consumed ([HeldKeys.releases]); the release of one
 * that flipped also tells the machine, which settles from it (#430), once no other flip key is still down; so does that
 * of one that sought, once no other seek key is.
 */
private fun release(
    key: Key,
    type: KeyEventType,
    held: HeldKeys,
    atMs: Long?,
    send: (LiveCommand) -> Unit,
): Boolean {
    val pressed = held.consumedPress(key)
    val release = held.releases(key, type)
    // With rollover (Up held, Down pressed, Up let go) the flip is still held: only the last flip key's release counts.
    val flipped = (pressed as? KeyAction.Send)?.command is LiveCommand.Flip
    if (release && flipped && !held.flipHeld(atMs)) send(LiveCommand.FlipReleased)
    // The same for seeking: the last seek key's release ends it.
    val sought = (pressed as? KeyAction.Send)?.command is LiveCommand.Seek
    if (release && sought && !held.seekHeld()) send(LiveCommand.SeekReleased)
    return release
}

/** Left and Right over the actions banner move the focus between its buttons: the viewer is still at work there. */
private fun movesBetweenButtons(
    key: Key,
    up: OverlayUp,
): Boolean = up.actions && !up.guide && !up.picker && (key == Key.DirectionLeft || key == Key.DirectionRight)

/**
 * The key line of [key] when it is the down of a key that acts (sends a command, or opens or closes the guide), else
 * null: ups and keys that do nothing here are not logged. The guide's keys are logged so a device run shows whether a
 * Guide key reached the app at all (Fire OS takes it on some remotes).
 */
@Suppress("LongParameterList") // The key event's parts, kept apart so a test needs no Android KeyEvent.
internal fun keyLogLine(
    type: KeyEventType,
    key: Key,
    code: Int,
    repeat: Int,
    handled: Boolean,
    state: LiveState,
    up: OverlayUp = OverlayUp.None,
): String? =
    if (type == KeyEventType.KeyDown && keyAction(key, up) != null) {
        liveKeyLine(code, "down", repeat, handled, state)
    } else {
        null
    }

/** The key line: `key code=<keycode> action=<down|up> repeat=<n> handled=<true|false> state=<LiveState class>`. */
internal fun liveKeyLine(
    code: Int,
    action: String,
    repeat: Int,
    handled: Boolean,
    state: LiveState,
): String = "key code=$code action=$action repeat=$repeat handled=$handled state=${state.javaClass.logName()}"

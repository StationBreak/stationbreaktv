// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.remoteKeyToAct
import tv.stationbreak.feature.live.LiveCommand

/**
 * Back, by the shared policy (#1080): [remoteKeyToAct] says Back acts on its release. Its down is only judged: when
 * Back is ours ([keyAction]) the down is consumed and remembered in [held], doing nothing yet, so the activity never
 * sees it and the auto-repeats are consumed too; the release then acts with what the down judged (the overlay may
 * have timed out by then) and is consumed. A down that passed through (the guide is open: Back is its, then the
 * activity's) passes its release too. A release with no down seen here acts as the policy says, on the state it
 * finds: a fast double Back can reach live as a release alone. A Back within [WINDOW_REGAIN_GRACE_MS] of the window
 * getting its focus back, down or release alone, is the one that closed the quick-settings panel and does nothing.
 */
@Suppress("LongParameterList") // The key event's parts, kept apart so a test needs no Android KeyEvent.
internal fun handleBack(
    type: KeyEventType,
    key: Key,
    up: OverlayUp,
    held: HeldKeys,
    guide: (open: Boolean) -> Unit,
    atMs: Long?,
    send: (LiveCommand) -> Unit,
): Boolean =
    if (type == KeyEventType.KeyDown) {
        backDown(key, up, held, atMs)
    } else {
        val pressed = held.consumedPress(key)
        val passed = held.passedThrough(key)
        held.releases(key, type)
        // A release alone, just after the window got its focus back, is the Back that closed the panel above (#451).
        val natural = keyAction(key, up)
        val regained = pressed == null && !passed && opensGuideAfterRegain(natural, held, atMs)
        val judged = if (regained) KeyAction.Ignored else pressed ?: natural.takeUnless { passed }
        val action = judged?.takeIf { backActs(key, type) }
        action?.let { perform(it, guide, atMs, send) }
        action != null
    }

/** The shared policy's say on whether [key]'s [type] is the Back that acts: its release. */
internal fun backActs(
    key: Key,
    type: KeyEventType,
): Boolean = remoteKeyToAct(key, type, 0) == RemoteKey.Back

/** Judges the down of Back: consumed and remembered when Back is ours, passed when it is not. Nothing acts yet. */
private fun backDown(
    key: Key,
    up: OverlayUp,
    held: HeldKeys,
    atMs: Long?,
): Boolean {
    // A Back whose release will open the guide is already the guide's opening (#451): a second down before that release
    // is a guide Back, not another open. It passes and leaves the first press's hold, which still opens the guide.
    // A hold gone stale (its release was lost) is not that press: it is cleared below and this down judged afresh.
    if (held.consumedPress(key) == KeyAction.Guide(open = true) && !held.stale(key, atMs)) {
        held.pass(key, up.guide)
        return false
    }
    held.releases(key, KeyEventType.KeyDown) // A release lost earlier must not outlive this press.
    // A Back right after the window got its focus back closed the window that had it (#451): consumed, nothing done.
    val natural = keyAction(key, up)
    val action = if (opensGuideAfterRegain(natural, held, atMs)) KeyAction.Ignored else natural
    if (action != null) held.hold(key, action, atMs) else held.pass(key, up.guide)
    return action != null
}

/**
 * True for a Back that would open the guide and came just after the window got its focus back (#451). A Back that
 * closes an overlay or is the guide's own is the viewer's, whenever it comes.
 */
private fun opensGuideAfterRegain(
    action: KeyAction?,
    held: HeldKeys,
    atMs: Long?,
): Boolean = action == KeyAction.Guide(open = true) && held.window.justRegained(atMs)

/** Does what [action] asks: sends its command, or opens or closes the guide. */
internal fun perform(
    action: KeyAction,
    guide: (open: Boolean) -> Unit,
    atMs: Long?,
    send: (LiveCommand) -> Unit,
) {
    when (action) {
        is KeyAction.Send -> send(action.command.timed(repeat = false, atMs = atMs))
        is KeyAction.Guide -> guide(action.open)
        is KeyAction.Scroll, KeyAction.Ignored -> Unit
    }
}

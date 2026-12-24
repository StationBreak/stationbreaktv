// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.feature.live.FlipDirection
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.PickerKind

/**
 * The command [key] asks for over [up], or null when it asks for none here. The guide has the D-pad and Select, so
 * nothing is sent while it is open (flipping, Menu and Info would act on a picture the viewer cannot see); an open
 * picker has them too ([pickerCommand]); otherwise the overlays and the transport take their keys ([overlayCommand]).
 */
internal fun mappedCommand(
    key: Key,
    up: OverlayUp = OverlayUp.None,
): LiveCommand? =
    when {
        up.guide -> null
        up.picker -> pickerCommand(key, open = true)
        else -> pickerCommand(key, open = false) ?: overlayCommand(key, up)
    }

/**
 * The remote's own picker keys, straight from the picture (design doc B2.1): Captions opens the Subtitles picker and
 * Audio track the Audio picker. With a picker [open] Back closes it to its chip, and every other key is the focus's
 * (Up and Down move in it and never flip the channel, Select chooses), so none is sent.
 */
private fun pickerCommand(
    key: Key,
    open: Boolean,
): LiveCommand? =
    when {
        key == Key.Captions -> LiveCommand.OpenPicker(PickerKind.Subtitles)
        key == Key.MediaAudioTrack -> LiveCommand.OpenPicker(PickerKind.Audio)
        open && remoteKeyOf(key) == RemoteKey.Back -> LiveCommand.DismissOverlay
        else -> null
    }

private fun overlayCommand(
    key: Key,
    up: OverlayUp,
): LiveCommand? {
    // Left, Right and Select belong to the overlays when one is up. With none, Left and Right step back and ahead,
    // playing or paused (#530), and Select plays only while paused.
    val noOverlay = !up.actions && !up.info
    val scrubbing = up.paused && noOverlay
    // Over the actions banner Select clicks its focused button; over the info overlay it does nothing; paused it plays
    // (ADR-0021, 2).
    val select = if (scrubbing) LiveCommand.Play else LiveCommand.ShowBanner.takeUnless { up.actions || up.info }
    // Select and Back are the shared policy's (core/ui): all three Select keys, and Back, which acts on its release.
    return when (remoteKeyOf(key)) {
        RemoteKey.Select -> select

        // Back closes an overlay; with none up it opens the guide (keyAction).
        RemoteKey.Back -> LiveCommand.DismissOverlay.takeIf { up.actions || up.info }

        else -> liveOnlyCommand(key, noOverlay)
    }
}

/** The keys live TV alone maps (CH+/CH-, Menu, Last Channel, Info, the media keys); the D-pad flips. */
private fun liveOnlyCommand(
    key: Key,
    dpadSeeks: Boolean,
): LiveCommand? =
    when (key) {
        Key.DirectionUp, Key.ChannelUp -> LiveCommand.Flip(FlipDirection.Up)

        Key.DirectionDown, Key.ChannelDown -> LiveCommand.Flip(FlipDirection.Down)

        // Menu, and the remote's own Last Channel key, return to the channel before this one.
        Key.Menu, Key.LastChannel -> LiveCommand.Previous

        Key.Info -> LiveCommand.ShowInfo

        else -> transportCommand(key, dpadSeeks)
    }

/**
 * Which way [key] scrolls the program info's overview over [up]: true for Down, false for Up, null when it scrolls
 * nothing. Only the D-pad, only over the info overlay with nothing above it, and only while the overview [overflows];
 * a short one leaves Up and Down to the flip as before (#703).
 */
internal fun overviewScrollForward(
    key: Key,
    up: OverlayUp,
    overflows: Boolean,
): Boolean? =
    when {
        !overflows || !up.info || up.guide || up.picker -> null
        key == Key.DirectionDown -> true
        key == Key.DirectionUp -> false
        else -> null
    }

/**
 * The overview's share of a key event: true when it is consumed. A first down that [overviewScrollForward] takes is
 * recorded in [held] and calls [step]; its auto-repeats step again and its release is consumed, even if the overlay is
 * gone by then, so the flip never sees any of the press. Everything else is false and goes on to [handleLiveKey].
 */
@Suppress("LongParameterList") // The key event's parts, kept apart so a test needs no Android KeyEvent.
internal fun handleOverviewKey(
    type: KeyEventType,
    key: Key,
    repeat: Int,
    up: OverlayUp,
    held: HeldKeys,
    overflows: Boolean,
    step: (forward: Boolean) -> Unit,
): Boolean {
    val press = held.consumedPress(key) as? KeyAction.Scroll
    val down = type == KeyEventType.KeyDown
    val forward =
        when {
            down && repeat > 0 -> press?.forward
            down -> overviewScrollForward(key, up, overflows)
            else -> null
        }
    if (forward != null) {
        if (repeat == 0) held.hold(key, KeyAction.Scroll(forward))
        step(forward)
    }
    val released = type == KeyEventType.KeyUp && press != null && held.releases(key, type)
    return forward != null || released
}

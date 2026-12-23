// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.digitOf
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.core.ui.remoteKeyToAct

/**
 * The keys of a sheet with a PIN step (the chip's and the Lineup changes screen's): consumes every key the sheet owns,
 * in both its down and its up, so nothing under it acts on a stray half of a press. A number key is a digit, Delete
 * and Backspace delete, and the rest of a remote's keys go through `remoteKeyToAct` to [onPress].
 */
internal fun sheetKey(
    event: KeyEvent,
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
    onPress: (RemoteKey) -> Unit,
): Boolean {
    val key = event.key
    val type = event.type
    val repeat = event.nativeKeyEvent.repeatCount
    val once = type == KeyEventType.KeyDown && repeat == 0
    val typed = digitOf(key)
    return when {
        typed != null -> {
            if (once) onDigit(typed)
            true
        }

        key == Key.Delete || key == Key.Backspace -> {
            if (once) onDelete()
            true
        }

        else -> {
            remoteSheetKey(event, onPress)
        }
    }
}

/**
 * The keys of a sheet with no PIN step (the Tune timings screen): consumes every key a remote has, in both its down
 * and its up, so nothing under it acts on a stray half of a press, and sends the ones that act to [onPress] through
 * `remoteKeyToAct`. A key a remote does not have is left alone.
 */
internal fun remoteSheetKey(
    event: KeyEvent,
    onPress: (RemoteKey) -> Unit,
): Boolean {
    if (remoteKeyOf(event.key) == null) return false
    remoteKeyToAct(event.key, event.type, event.nativeKeyEvent.repeatCount)?.let(onPress)
    return true
}

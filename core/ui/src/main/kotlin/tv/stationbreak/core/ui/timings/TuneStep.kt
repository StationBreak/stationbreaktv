// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.chip.nudged

/** What a remote key did to the Tune timings list: the row under the D-pad, and whether the viewer is finished. */
internal data class TuneStep(
    val focus: Int,
    val close: Boolean = false,
)

/**
 * A key on the list of [count] rows with the D-pad on [focus]: Up and Down move it and stop at the ends, Back closes,
 * and the rest do nothing (the screen is read-only, so OK has nothing to act on).
 */
internal fun tuneStep(
    focus: Int,
    count: Int,
    key: RemoteKey,
): TuneStep =
    when (key) {
        RemoteKey.Up -> TuneStep(nudged(focus, -1, count))
        RemoteKey.Down -> TuneStep(nudged(focus, 1, count))
        RemoteKey.Back -> TuneStep(focus, close = true)
        else -> TuneStep(focus)
    }

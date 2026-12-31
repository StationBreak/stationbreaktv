// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.dp

/** Where the parts of a slate sit, in dp (SPEC 3.9: design px at 1920 x 1080, half again). */
object SlateLayout {
    val TubeX = 40.dp
    val TubeY = 23.dp
    val SignOffTop = 485.dp
    val SignOffHeight = 31.dp
    val WordmarkHeight = 30.dp

    const val TUBE_TAG = "slate-tube"
    const val SIGN_OFF_TAG = "slate-sign-off"
    const val CLOCK_TAG = "slate-clock"
}

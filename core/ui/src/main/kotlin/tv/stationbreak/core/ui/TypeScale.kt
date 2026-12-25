// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.sp

/**
 * The 10-foot type scale (#567). Faces: Archivo Black for headlines ([guideHeadline]), Roboto for body text
 * ([guideText]), Space Mono for times and codes ([guideFigures], [teletype]). Nothing is set under [Min].
 */
object TypeScale {
    /** Labels, metadata, times, flags and grid cells. */
    val Min = 16.sp
    val Body = 18.sp
    val Large = 20.sp
    val Title = 24.sp

    /** A full screen's title. */
    val Screen = 40.sp
}

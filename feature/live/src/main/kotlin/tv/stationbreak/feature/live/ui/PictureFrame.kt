// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

/**
 * The window the picture sits in on the screen (#92). [Full] is the whole box it is given, as the live screen has
 * always drawn it. [FourByThree] is a 4:3 window centred in that box, as on a tube set, with the picture fitted
 * inside it: a wider picture is letterboxed within the window, and a 4:3 one fills it. [shape] is the window's
 * width over its height, or null for the whole box.
 */
enum class PictureFrame(
    val shape: Float?,
) {
    Full(null),
    FourByThree(FOUR_BY_THREE),
}

private const val FOUR_BY_THREE = 4f / 3f

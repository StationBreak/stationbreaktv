// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.graphics.Color

/**
 * A sheet drawn over the guide: its [surface], the 1 dp [line] on its edge toward the screen, and the [ratingBadge]
 * (the content-rating / kids badge) drawn on it. Dark: #262320, #3D3832, #FFD166. Light: a step above the page, ink at
 * 20%, and a dark amber (a pale yellow vanishes on it). No defaults: a palette states all three.
 */
class SheetColors(
    val surface: Color,
    val line: Color,
    val ratingBadge: Color,
)

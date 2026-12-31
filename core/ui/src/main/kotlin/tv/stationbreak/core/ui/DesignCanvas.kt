// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** The design canvas, in dp: the size every screen is laid out for (SPEC §1), the 1080p canvas at 2 px to the dp. */
const val DESIGN_WIDTH_DP = 960f
const val DESIGN_HEIGHT_DP = 540f

/**
 * The density that fits the design canvas into a [widthPx] by [heightPx] screen: the larger canvas side that still fits
 * both ways, so a 16:9 screen is filled exactly and any other is letterboxed. A screen whose density already gives the
 * canvas (a 1080p one at 320 dpi, the Fire TV default) gets that density back.
 */
fun designDensity(
    widthPx: Int,
    heightPx: Int,
): Float = minOf(widthPx / DESIGN_WIDTH_DP, heightPx / DESIGN_HEIGHT_DP)

/**
 * Lays [content] out on the 960 x 540 dp design canvas whatever density and font scale the TV reports (SPEC §1): the
 * density becomes the screen's width over 960 and the font scale 1, so a TV that says 1280 x 720 dp (or one whose
 * viewer set a font size) still shows the same layout, and the safe area, the tube and the guide's deck land where the
 * mocks put them. A screen that is not 16:9 shows the canvas centred with bars. Everything below, screens and dialogs,
 * reads the density from here.
 */
@Composable
fun DesignCanvas(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val density = designDensity(constraints.maxWidth, constraints.maxHeight)
        CompositionLocalProvider(LocalDensity provides Density(density = density, fontScale = 1f)) {
            Box(Modifier.size(DESIGN_WIDTH_DP.dp, DESIGN_HEIGHT_DP.dp)) { content() }
        }
    }
}

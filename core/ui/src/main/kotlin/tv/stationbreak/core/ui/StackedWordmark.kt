// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The stacked wordmark's height on the launch check and the first sync (SPEC 3.9). */
val StackedWordmarkHeight: Dp = 80.dp

/** The wordmark's drawable is 560 x 330 units; its two lines are drawn between y 25.5 and 287 of those. */
object StackedWordmarkBox {
    const val WIDTH_OVER_HEIGHT = 560f / 330f

    /** The whole drawable's top edge to the top of "Station", and to the bottom of "Break", as shares of its height. */
    const val INK_TOP = 25.5f / 330f
    const val INK_BOTTOM = 287f / 330f

    /** The inked lines' horizontal middle, as a share of the drawable's width. */
    const val INK_CENTRE_X = 244.4f / 560f

    /** Where "Station" (y 25.5..151.65) ends and "Break" (158.85..286.65) begins, as a share of the height. */
    internal const val LINES_SPLIT = 155f / 330f
}

/**
 * The outlined stacked wordmark (SPEC 2.2, 3.9), in the ink or cream version that matches the set's night or day
 * colours in force ([LocalSetColors]). It is an outlined vector, so it never depends on a font loading.
 *
 * With [stationAlpha] or [breakAlpha] each line has its own opacity, read as it is drawn (no recomposition), for the
 * opening, where the name comes in a word at a time; with neither it is one image.
 */
@Composable
fun StackedWordmark(
    modifier: Modifier = Modifier,
    height: Dp = StackedWordmarkHeight,
    stationAlpha: (() -> Float)? = null,
    breakAlpha: (() -> Float)? = null,
) {
    val day = LocalSetColors.current === SetColors.Day
    val painter = painterResource(if (day) R.drawable.wordmark_stacked_on_cream else R.drawable.wordmark_stacked_on_ink)
    if (stationAlpha == null && breakAlpha == null) {
        Image(painter, contentDescription = null, modifier = modifier.height(height))
        return
    }
    Box(modifier.height(height)) {
        Line(painter, height, station = true, alpha = stationAlpha ?: { 1f })
        Line(painter, height, station = false, alpha = breakAlpha ?: { 1f })
    }
}

/** One of the two lines: the whole drawable, with the other line clipped away. */
@Composable
private fun Line(
    painter: Painter,
    height: Dp,
    station: Boolean,
    alpha: () -> Float,
) {
    Image(
        painter = painter,
        contentDescription = null,
        modifier =
            Modifier
                .height(height)
                .graphicsLayer { this.alpha = alpha() }
                .drawWithContent {
                    val split = size.height * StackedWordmarkBox.LINES_SPLIT
                    val top = if (station) 0f else split
                    val bottom = if (station) split else size.height
                    clipRect(top = top, bottom = bottom) { this@drawWithContent.drawContent() }
                },
    )
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * Fades the top and bottom [fade] of a box out where [scroll] has more behind it: the cue to press on. Nothing is
 * drawn at an end it has reached, and a box that does not scroll is drawn as it was.
 */
fun Modifier.scrollEdgeFade(
    scroll: ScrollState,
    fade: Dp,
): Modifier =
    graphicsLayer {
        // Only a scrolling box pays for the offscreen layer.
        compositingStrategy = if (scroll.maxValue > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }.drawWithContent {
        drawContent()
        val top = if (scroll.canScrollBackward) 0f else 1f
        val bottom = if (scroll.canScrollForward) 0f else 1f
        if (top == 1f && bottom == 1f) return@drawWithContent
        val edge = (fade.toPx() / size.height).coerceIn(0f, 0.5f)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = top),
                edge to Color.Black,
                1f - edge to Color.Black,
                1f to Color.Black.copy(alpha = bottom),
            ),
            blendMode = BlendMode.DstIn,
        )
    }

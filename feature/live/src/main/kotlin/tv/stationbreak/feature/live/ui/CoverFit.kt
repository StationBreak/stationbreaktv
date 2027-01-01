// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import kotlin.math.roundToInt

/**
 * The scale that covers a [boxWidth] by [boxHeight] opening with content laid out [contentWidth] by [contentHeight]:
 * uniform, the larger of the two ratios, so the content fills the opening and the overflow is cropped.
 */
internal fun coverScale(
    boxWidth: Float,
    boxHeight: Float,
    contentWidth: Float,
    contentHeight: Float,
): Float = maxOf(boxWidth / contentWidth, boxHeight / contentHeight)

/**
 * A card in the guide's tube (SPEC Q19): [content] is laid out at the full [design] size (the screen's 960 by 540 dp),
 * as it is full screen, then scaled uniformly by [coverScale] and centred in the opening it is given, the overflow
 * cropped by the caller's clip. It is treated as video is: never native size, offset or padded inside the opening.
 */
@Composable
internal fun CoverFit(
    design: DpSize,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val width = design.width.roundToPx()
        val height = design.height.roundToPx()
        val placeable = measurables.single().measure(Constraints.fixed(width, height))
        val boxWidth = constraints.maxWidth
        val boxHeight = constraints.maxHeight
        val scale = coverScale(boxWidth.toFloat(), boxHeight.toFloat(), width.toFloat(), height.toFloat())
        val x = ((boxWidth - width * scale) / 2f).roundToInt()
        val y = ((boxHeight - height * scale) / 2f).roundToInt()
        layout(boxWidth, boxHeight) {
            placeable.placeWithLayer(x, y) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

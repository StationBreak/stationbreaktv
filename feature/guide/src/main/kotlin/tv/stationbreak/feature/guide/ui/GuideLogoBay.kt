// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.mark.ChannelMark
import tv.stationbreak.core.ui.mark.LocalMarkCache
import tv.stationbreak.core.ui.mark.markInitialsOf
import tv.stationbreak.core.ui.mark.variantForTint

private val LogoBayRadius = 5.dp

// A channel mark is drawn at 50 x 28 dp; the bay scales it to its own size.
private val MarkWidth = 50.dp
private val MarkHeight = 28.dp

/**
 * A channel's mark in its own colours in a logo bay of [width] x [height] (SPEC Q24), its initials when it has no
 * logo. [markTag] is the mark's test tag.
 */
@Composable
internal fun LogoBay(
    markKey: String?,
    name: String,
    width: Dp,
    height: Dp,
    markTag: String,
) {
    val marks = LocalMarkCache.current
    val variant = variantForTint(null)
    LaunchedEffect(markKey, marks) { markKey?.let { marks?.request(listOf(it), variant) } }
    val colors = LocalSetColors.current
    Box(
        Modifier
            .size(width, height)
            .background(colors.logoBay, RoundedCornerShape(LogoBayRadius))
            .border(1.dp, colors.seam, RoundedCornerShape(LogoBayRadius)),
        contentAlignment = Alignment.Center,
    ) {
        ChannelMark(
            markKey,
            markInitialsOf(name),
            Modifier
                .requiredSize(MarkWidth, MarkHeight)
                .graphicsLayer {
                    scaleX = width.toPx() / MarkWidth.toPx()
                    scaleY = height.toPx() / MarkHeight.toPx()
                }.testTag(markTag),
        )
    }
}

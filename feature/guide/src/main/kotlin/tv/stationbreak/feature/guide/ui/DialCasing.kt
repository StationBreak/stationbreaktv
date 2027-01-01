// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // The dial's own art, in the SPEC Q20 units.

package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

private val LipOuter = Color(0xFF4A2E0B)
private val LipInner = Color(0xFF7A5018)
private val LipEdge = Color(0xFF2A1A06)
private val SeamDark = Color(0xFF3A2208)
private val SeamLight = Color(0x66FFE2A8)
private val LipDepth = 7.dp
private val SpecularSigma = 6.5.dp
private val SpecularLift = 7.dp

/** The drum's sides fall into shadow: up to 22% black at the edges. */
internal fun DrawScope.drawSides(inset: Float) {
    val shade = Color.Black.copy(alpha = 0.22f)
    val reach = (size.width - 2 * inset) * 0.3f
    drawRect(Brush.horizontalGradient(listOf(shade, Color.Transparent), inset, inset + reach))
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, shade), size.width - inset - reach, size.width - inset))
}

/** The light catching the barrel: a soft 34% white band a little above the middle, with a fine line in it. */
internal fun DrawScope.drawSpecular(middle: Float) {
    val centre = middle - SpecularLift.toPx()
    val reach = SpecularSigma.toPx() * 2
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent),
            startY = centre - reach,
            endY = centre + reach,
        ),
        topLeft = Offset(0f, centre - reach),
        size = Size(size.width, 2 * reach),
    )
    drawRect(Color.White.copy(alpha = 0.22f), Offset(0f, centre), Size(size.width, 1.dp.toPx()))
}

/** The casing's lips at the top and bottom, 7 dp deep, shadowing the outer numbers. */
internal fun DrawScope.drawLips(inset: Float) {
    val depth = LipDepth.toPx()
    val shadow = Color.Black.copy(alpha = 0.35f)
    lip(inset, depth, outward = -1f, shadow)
    lip(size.height - inset, depth, outward = 1f, shadow)
}

/** One lip with its dark inner edge and its shadow on the numbers; [outward] is -1 at the top and 1 at the bottom. */
private fun DrawScope.lip(
    edge: Float,
    depth: Float,
    outward: Float,
    shadow: Color,
) {
    // Measured from the casing's edge inward: the lip, then its shadow.
    val inward = -outward

    fun band(
        from: Float,
        length: Float,
        colors: List<Color>,
    ) {
        val start = edge + inward * from
        val end = start + inward * length
        drawRect(
            Brush.verticalGradient(colors, startY = start, endY = end),
            Offset(0f, minOf(start, end)),
            Size(size.width, length),
        )
    }
    band(0f, depth, listOf(LipOuter, LipInner))
    band(depth - 1.dp.toPx(), 1.dp.toPx(), listOf(LipEdge, LipEdge))
    band(depth, depth, listOf(shadow, Color.Transparent))
}

/** The seam between the last channel and the first, at [y]: a dark line, its highlight and a notch in the middle. */
internal fun DrawScope.drawSeam(y: Float) {
    val line = 1.dp.toPx()
    drawRect(SeamDark, Offset(0f, y), Size(size.width, line))
    drawRect(SeamLight, Offset(0f, y + line), Size(size.width, line))
    val notch = 6.dp.toPx()
    drawRect(SeamDark, Offset((size.width - notch) / 2, y - line), Size(notch, 3 * line))
}

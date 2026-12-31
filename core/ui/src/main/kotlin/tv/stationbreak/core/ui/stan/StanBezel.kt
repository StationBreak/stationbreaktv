// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber", "LongParameterList") // The bezel's geometry, in Stan's units, from the S4a/S4b SVGs.

package tv.stationbreak.core.ui.stan

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density

/**
 * The jade bezel round Stan's face screen, drawn between the cream cabinet and the screen so every animation keeps
 * working (SPEC 3.10). [Thin] (S4a) when Stan is drawn 360 px (180 dp) tall or more, [Bold] (S4b) when he is shorter.
 */
internal enum class StanBezel(
    private val left: Float,
    private val top: Float,
    private val right: Float,
    private val bottom: Float,
    private val radius: Float,
    /** How far the light and shade rim is inside the outer edge, and how wide it is. */
    private val rimInset: Float,
    private val rimWidth: Float,
) {
    Thin(-107f, -77f, 51f, 75f, 37f, 1.8f, 2.0f),
    Bold(-111f, -81f, 55f, 80f, 41f, 2.3f, 3.1f),
    ;

    private val outer by lazy { Path().apply { addRoundRect(shape(0f)) } }
    private val rim by lazy { Path().apply { addRoundRect(shape(rimInset)) } }
    private val groove by lazy { Path().apply { addRoundRect(GROOVE) } }
    private val topLeft by lazy { Path().apply { polygon(-112f, -82f, 56f, -82f, -112f, 80f) } }
    private val bottomRight by lazy { Path().apply { polygon(56f, -82f, 56f, 80f, -112f, 80f) } }
    private val fill by lazy {
        Brush.linearGradient(
            0f to Color(0xFF8DF3D8),
            .42f to Color(0xFF2BB592),
            1f to Color(0xFF17876B),
            start = Offset(left, top),
            end = Offset(left + (right - left) * .8f, bottom),
        )
    }

    private fun shape(i: Float) = RoundRect(left + i, top + i, right - i, bottom - i, CornerRadius(radius - i))

    fun draw(scope: DrawScope) =
        with(scope) {
            drawPath(outer, fill)
            clipPath(topLeft) { drawPath(rim, RIM_LIGHT, style = Stroke(rimWidth)) }
            clipPath(bottomRight) { drawPath(rim, RIM_SHADE, style = Stroke(rimWidth)) }
            drawPath(groove, GROOVE_COLOUR, style = Stroke(1.8f))
            drawPath(outer, EDGE, style = Stroke(2.2f))
        }

    companion object {
        /** The rendered height, in dp, from which the thin bezel is used. */
        const val THIN_FROM_DP = 180f

        /** Stan's drawn height in his own units: ear tips to feet, the figure the size rule is about. */
        const val FIGURE_HEIGHT = 360f

        /** The bezel for a Stan drawn [heightDp] tall. */
        fun forHeight(heightDp: Float): StanBezel = if (heightDp >= THIN_FROM_DP) Thin else Bold

        /** The bezel for Stan in [frame] on [tf]'s stage, on a screen of [density]. */
        fun of(
            frame: StanFrame,
            tf: StanStageTransform,
            density: Density,
        ): StanBezel = forHeight(FIGURE_HEIGHT * frame.sc.toFloat() * tf.scale / density.density)
    }
}

private val GROOVE = RoundRect(-100.9f, -70.9f, 44.9f, 66.9f, CornerRadius(30.9f))
private val RIM_LIGHT = Color(0xFFC9FBEA).copy(alpha = .75f)
private val RIM_SHADE = Color(0xFF0C5040).copy(alpha = .55f)
private val GROOVE_COLOUR = Color(0xFF073128).copy(alpha = .7f)
private val EDGE = Color(0xFF0C5040).copy(alpha = .85f)

private fun Path.polygon(vararg xy: Float) {
    moveTo(xy[0], xy[1])
    for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
    close()
}

/** The cream cabinet, the shape the bezel goes straight over (and under the screen). */
internal fun StanShape.isCabinet() = this is StanRoundRect && c == StanColor.Cream && w == 240.0 && h == 180.0

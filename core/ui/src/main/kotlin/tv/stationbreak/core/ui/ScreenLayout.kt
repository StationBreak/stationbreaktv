// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * The screen geometry shared by live TV and the guide, kept apart from the composables so it can be tested on the JVM.
 * The banner, the info overlay, the guide and the guide's Now Playing tube all lay out inside [safeArea], so the
 * picture and the guide's hole for it come from the one rectangle and cannot drift apart.
 */
object ScreenLayout {
    /** How far panels and tubes bleed in from the screen's sides and its top (SPEC §3.10: 80 and 46 px). */
    val BLEED_X: Dp = 40.dp
    val BLEED_Y: Dp = 23.dp

    /**
     * The part of a [screen] that text and pictures keep to: [ScreenFit.overscan] of the width in from the sides and of
     * the height in from the top and bottom (5%, which every TV shows, unless the viewer chose [ScreenFit.Edge]).
     */
    fun safeArea(
        screen: DpSize,
        fit: ScreenFit = ScreenFit.Safe,
    ): DpRect {
        val side = screen.width * fit.overscan
        val edge = screen.height * fit.overscan
        return DpRect(left = side, top = edge, right = screen.width - side, bottom = screen.height - edge)
    }

    /**
     * The guide's Now Playing tube (SPEC §4.1): [TubeKind.Guide]'s box in the top-right corner of a [screen], at its
     * native size (343 x 208 dp, 2/5 of the 1080p row) and [BLEED_X] by [BLEED_Y] in from the screen's edges. A tube is
     * a surround, so it keeps to the visual bleed margin, not the text's safe area, whichever screen fit is chosen.
     */
    fun pictureTube(screen: DpSize): DpRect {
        val width = TubeKind.Guide.outerWidth.px()
        val right = screen.width - BLEED_X
        return DpRect(
            left = right - width,
            top = BLEED_Y,
            right = right,
            bottom = BLEED_Y + TubeKind.Guide.outerHeight.px(),
        )
    }

    /**
     * Where the live picture sits: the opening of [pictureTube] (its bounding box, which the bezel's opaque corners
     * mask), so a video placed here shows through the tube. The guide is told this rectangle and leaves it clear.
     */
    fun pictureRect(screen: DpSize): DpRect {
        val tube = pictureTube(screen)
        val kind = TubeKind.Guide
        val left = tube.left + kind.boundsX.px()
        val top = tube.top + kind.boundsY.px()
        return DpRect(left, top, left + kind.boundsWidth.px(), top + kind.boundsHeight.px())
    }

    /** The tube a picture at [picture] ([pictureRect]) sits in: the inverse of [pictureRect]. */
    fun tubeOf(picture: DpRect): DpRect {
        val kind = TubeKind.Guide
        val left = picture.left - kind.boundsX.px()
        val top = picture.top - kind.boundsY.px()
        return DpRect(left, top, left + kind.outerWidth.px(), top + kind.outerHeight.px())
    }

    private fun Float.px(): Dp = (this / TubeKind.PX_PER_DP).dp
}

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
     * The guide's Now Playing tube (SPEC §4.1): [TubeKind.Guide]'s box at the top-right of [safeArea], at its native
     * size (343 x 208 dp, 2/5 of the 1080p row), as the frame images are never scaled.
     */
    fun pictureTube(safeArea: DpRect): DpRect {
        val width = TubeKind.Guide.outerWidth.px()
        return DpRect(
            left = safeArea.right - width,
            top = safeArea.top,
            right = safeArea.right,
            bottom = safeArea.top + TubeKind.Guide.outerHeight.px(),
        )
    }

    /**
     * Where the live picture sits: the opening of [pictureTube] (its bounding box, which the bezel's opaque corners
     * mask), so a video placed here shows through the tube. The guide is told this rectangle and leaves it clear.
     */
    fun pictureRect(safeArea: DpRect): DpRect {
        val tube = pictureTube(safeArea)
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

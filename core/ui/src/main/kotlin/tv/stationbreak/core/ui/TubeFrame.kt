// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // Arc angles of the pillow's corners.

package tv.stationbreak.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private fun Float.px(): Dp = (this / TubeKind.PX_PER_DP).dp

/**
 * The moulded jadeite picture tube (SPEC §3.1), for Compose content: [content] is laid out in the tube's picture
 * opening and clipped to its pillow outline over a [SetColors.tubeGlass] ground, and the moulding is drawn over it.
 * The frame's shadow is not clipped: it spills outside this composable's own [TubeKind.outerWidth] box. A video
 * (`SurfaceView`) goes in [TubeVideoFrame] instead.
 */
@Composable
fun TubeFrame(
    kind: TubeKind,
    day: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.size(kind.outerWidth.px(), kind.outerHeight.px())) {
        Box(
            Modifier
                .offset(kind.boundsX.px(), kind.boundsY.px())
                .size(kind.boundsWidth.px(), kind.boundsHeight.px())
                .clip(PillowShape(kind))
                .background(LocalSetColors.current.tubeGlass),
            content = content,
        )
        FrameImage(kind, kind.frame(day))
    }
}

/**
 * The tube for a video on a `SurfaceView`, which ignores Compose clips: [video] is sized to the opening's bounding
 * box ([TubeKind.boundsWidth] by [TubeKind.boundsHeight]) and the bezel image's opaque moulded corners mask it. The
 * glass layer (inset shadow and sheen) goes over the picture last.
 */
@Composable
fun TubeVideoFrame(
    kind: TubeKind,
    day: Boolean,
    modifier: Modifier = Modifier,
    video: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.size(kind.outerWidth.px(), kind.outerHeight.px())) {
        Box(
            Modifier
                .offset(kind.boundsX.px(), kind.boundsY.px())
                .size(kind.boundsWidth.px(), kind.boundsHeight.px()),
            content = video,
        )
        FrameImage(kind, kind.bezel(day))
        FrameImage(kind, kind.glass(day))
    }
}

/**
 * A frame image sized to its dp box, placed so the outer box sits where layout put it: shadow padding spills out. A
 * `requiredSize` larger than the outer box is centred on it already, which is the shadow padding out on every side, so
 * it takes no offset of its own (one moved every bezel up and left by twice the padding). It fills that box, not its
 * own pixels: the images ship at xhdpi only, so at any other density (the design canvas's, on a 4K window) their pixels
 * are not the box's.
 */
@Composable
private fun FrameImage(
    kind: TubeKind,
    @DrawableRes id: Int,
) {
    Image(
        painter = painterResource(id),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.requiredSize(kind.imageWidth.px(), kind.imageHeight.px()),
    )
}

/**
 * The pillow outline of [kind]'s picture opening, in a box of [TubeKind.boundsWidth] by [TubeKind.boundsHeight]: a
 * rounded rectangle whose four edges bow out through quadratic curves with control points [TubeKind.bulgeX] and
 * [TubeKind.bulgeY] away. It matches the bezel image's punched opening to within a pixel (IoU 0.997 and 0.999).
 */
class PillowShape(
    private val kind: TubeKind,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        // The shape is laid out at the bounds' size, so this is device pixels per design pixel.
        return Outline.Generic(pillowPath(kind, size.width / kind.boundsWidth))
    }
}

/** The pillow path in a box of [kind]'s bounds size scaled by [scale] (1 = design pixels). */
internal fun pillowPath(
    kind: TubeKind,
    scale: Float,
): Path {
    val c = kind.corner * scale
    val x = kind.reachX * scale
    val y = kind.reachY * scale
    val w = kind.openingWidth * scale
    val h = kind.openingHeight * scale
    val bx = kind.bulgeX * scale
    val by = kind.bulgeY * scale
    val d = 2 * c
    return Path().apply {
        moveTo(x + c, y)
        quadraticTo(x + w / 2, y - by, x + w - c, y)
        arcTo(Rect(x + w - d, y, x + w, y + d), -90f, 90f, false)
        quadraticTo(x + w + bx, y + h / 2, x + w, y + h - c)
        arcTo(Rect(x + w - d, y + h - d, x + w, y + h), 0f, 90f, false)
        quadraticTo(x + w / 2, y + h + by, x + c, y + h)
        arcTo(Rect(x, y + h - d, x + d, y + h), 90f, 90f, false)
        quadraticTo(x - bx, y + h / 2, x, y + c)
        arcTo(Rect(x, y, x + d, y + d), 180f, 90f, false)
        close()
    }
}

@DrawableRes
private fun TubeKind.frame(day: Boolean): Int =
    when (this) {
        TubeKind.Guide -> if (day) R.drawable.tube_guide_day else R.drawable.tube_guide_night
        TubeKind.Slate -> if (day) R.drawable.tube_slate_day else R.drawable.tube_slate_night
    }

@DrawableRes
private fun TubeKind.bezel(day: Boolean): Int =
    when (this) {
        TubeKind.Guide -> if (day) R.drawable.tube_guide_day_bezel else R.drawable.tube_guide_night_bezel
        TubeKind.Slate -> if (day) R.drawable.tube_slate_day_bezel else R.drawable.tube_slate_night_bezel
    }

@DrawableRes
private fun TubeKind.glass(day: Boolean): Int =
    when (this) {
        TubeKind.Guide -> if (day) R.drawable.tube_guide_day_glass else R.drawable.tube_guide_night_glass
        TubeKind.Slate -> if (day) R.drawable.tube_slate_day_glass else R.drawable.tube_slate_night_glass
    }

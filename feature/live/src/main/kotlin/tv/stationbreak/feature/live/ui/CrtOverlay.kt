// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag

/** The tag of the CRT overlay (#92). */
const val CRT_OVERLAY_TAG = "live:crtOverlay"

/**
 * The look of an old tube set (#92): dark scanlines, and a vignette that darkens toward the corners, in the
 * [modifier]'s box (the picture's). Drawn over the picture with Compose's own drawing, once per size and kept as a
 * recording, so the cost per frame is the GPU's one pass over a static layer. It needs no shader, so it is the same on
 * every API level from 25 up (R-PLAT-2); there is no `RenderEffect` or AGSL (API 33) path to fall back from.
 */
@Composable
fun CrtOverlay(modifier: Modifier) {
    Box(
        modifier
            .testTag(CRT_OVERLAY_TAG)
            .drawWithCache {
                val look = CrtDrawing(size)
                onDrawBehind { look.draw(this) }
            },
    )
}

/** What [CrtOverlay] draws in a box of [size], worked out once so that each draw only replays it. */
internal class CrtDrawing(
    private val size: Size,
) {
    private val pitch = CrtLook.scanlinePitch(size.height)
    private val lines = CrtLook.scanlineYs(size.height, pitch)
    private val dark = Color.Black.copy(alpha = CrtLook.SCANLINE_ALPHA)
    private val vignette =
        Brush.radialGradient(
            0f to Color.Transparent,
            CrtLook.VIGNETTE_START to Color.Transparent,
            1f to Color.Black.copy(alpha = CrtLook.VIGNETTE_ALPHA),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = CrtLook.vignetteRadius(size.width, size.height),
        )

    fun draw(scope: DrawScope) {
        for (y in lines) {
            scope.drawLine(dark, Offset(0f, y), Offset(size.width, y), strokeWidth = pitch / 2f)
        }
        scope.drawRect(vignette)
    }
}

/** The numbers behind [CrtOverlay], apart from the drawing so that a test can check them. */
internal object CrtLook {
    /** Rows a picture is cut into, as on a 240-line tube; the pitch follows the height, so 720p and 1080p match. */
    const val LINES = 240

    /** The smallest pitch in pixels, so a very small box still shows lines rather than a flat tint. */
    const val MIN_PITCH = 2f

    const val SCANLINE_ALPHA = 0.22f
    const val VIGNETTE_ALPHA = 0.6f

    /** Where on the way from the centre to the corner the darkening starts. */
    const val VIGNETTE_START = 0.55f

    /** Pixels from one scanline to the next for a box [height] pixels tall. */
    fun scanlinePitch(height: Float): Float = maxOf(MIN_PITCH, height / LINES)

    /** The y of the middle of each dark line: the lower half of each pitch, so the picture's first row is bright. */
    fun scanlineYs(
        height: Float,
        pitch: Float,
    ): List<Float> {
        if (height <= 0f || pitch <= 0f) return emptyList()
        val count = (height / pitch).toInt()
        return List(count) { row -> row * pitch + pitch * THREE_QUARTERS }
    }

    /** The distance from the centre to a corner: the vignette reaches full strength there. */
    fun vignetteRadius(
        width: Float,
        height: Float,
    ): Float = kotlin.math.hypot(width / 2f, height / 2f)

    private const val THREE_QUARTERS = 0.75f
}

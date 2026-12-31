// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber", "LongParameterList") // The manifest's own numbers, one row per tube.

package tv.stationbreak.core.ui

/**
 * The geometry of the two moulded jadeite picture tubes of "The set" (SPEC §3.1), read off
 * `docs/design/the-set-r8/assets/tube/tube-manifest.json` (a test checks every number against it). Lengths are design
 * pixels at 1920 × 1080; one dp is [PX_PER_DP] of them. The frame images ship at xhdpi only, so one image pixel is one
 * design pixel: never scale them (and they are not nine-patches).
 */
enum class TubeKind(
    /** The tube's own box, which layout sees. The moulding's shadow spills outside it by [shadowPad]. */
    val outerWidth: Float,
    val outerHeight: Float,
    val shadowPad: Float,
    /** The picture opening, in the outer box. */
    val openingX: Float,
    val openingY: Float,
    val openingWidth: Float,
    val openingHeight: Float,
    /** The pillow path: the opening is a rounded rectangle of this corner radius whose edges bow out. */
    val corner: Float,
    val bulgeX: Float,
    val bulgeY: Float,
) {
    /** The guide's Now Playing tube, 686 × 416 px. */
    Guide(686f, 416f, 56f, 29f, 24f, 628f, 363f, 51f, 9.5f, 7.5f),

    /** The full-screen slate tube, 1760 × 910 px. */
    Slate(1760f, 910f, 100f, 52.2f, 43.2f, 1655.6f, 814.6f, 91.8f, 17.1f, 13.5f),
    ;

    /** The size of a frame image: the outer box plus the shadow on every side. */
    val imageWidth: Float get() = outerWidth + 2 * shadowPad
    val imageHeight: Float get() = outerHeight + 2 * shadowPad

    /**
     * How far the bowed edges stand out of the opening rectangle: the path's control points are [bulgeX] and
     * [bulgeY] away, so the curve itself reaches half that.
     */
    val reachX: Float get() = kotlin.math.ceil(bulgeX / 2f)
    val reachY: Float get() = kotlin.math.ceil(bulgeY / 2f)

    /**
     * The opening's bounding box in the outer box: the opening rectangle grown by the reach of its bowed edges. A
     * `SurfaceView` ignores a Compose clip, so video is sized to this box and the bezel image's opaque corners mask it.
     */
    val boundsX: Float get() = openingX - reachX
    val boundsY: Float get() = openingY - reachY
    val boundsWidth: Float get() = openingWidth + 2 * reachX
    val boundsHeight: Float get() = openingHeight + 2 * reachY

    companion object {
        const val PX_PER_DP = 2f
    }
}

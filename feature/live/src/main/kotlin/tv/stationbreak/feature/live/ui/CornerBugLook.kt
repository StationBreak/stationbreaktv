// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.mark.MarkCaches
import tv.stationbreak.core.ui.mark.MarkVariant
import tv.stationbreak.feature.live.LiveInfo
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.TransportView
import kotlin.math.roundToInt

/**
 * The corner bug (SPEC §9.4 and its addendum): the channel's logo, white and one colour, in the picture's top-right
 * corner while the viewer watches, over a soft black ellipse so it reads on a bright frame. All sizes are 1080p pixels
 * halved to dp.
 */
internal object CornerBugLook {
    /** The logo's box: 120 x 68 px. */
    val BoxSize = DpSize(60.dp, 34.dp)

    /** The scrim reaches 26 px to each side and 22 px above and below the box. */
    val ScrimPadX = 13.dp
    val ScrimPadY = 11.dp

    /** In the 4:3 frame the box keeps 24 px from the picture's right edge. */
    val FrameInset = 12.dp

    const val LOGO_ALPHA = 0.9f
    const val SCRIM_ALPHA = 150f / 255f

    /** The picture has to be steady this long after a tune, or after a slate, before the bug fades in. */
    const val STABLE_MS = 3_000L
    const val FADE_IN_MS = 500
    const val FADE_OUT_MS = 300
}

/**
 * The logo's box on a screen of size [screen]: its right edge on the right of the Safe area and its top on the top of
 * it, whatever the viewer's screen fit (so the bug does not jump when that changes). In the 4:3 [frame] it sits inside
 * the picture instead, [CornerBugLook.FrameInset] in from the window's right edge: the window is centred, so the bug
 * does not float in the black bar beside it.
 */
internal fun cornerBugBox(
    screen: DpSize,
    frame: PictureFrame,
): DpRect {
    val safe = ScreenLayout.safeArea(screen)
    val right =
        when (val shape = frame.shape) {
            null -> safe.right
            else -> (screen.width + screen.height * shape) / 2 - CornerBugLook.FrameInset
        }
    val size = CornerBugLook.BoxSize
    return DpRect(right - size.width, safe.top, right, safe.top + size.height)
}

/**
 * Whether nothing else owns the picture's corner: the picture plays with no banner (tune, select or flip, which also
 * carries a track picker), no program info, no transport strip and no guide over it. The slates, the error screens and
 * the tune itself are other [LiveState]s, so they never qualify.
 */
internal fun cornerBugClear(
    state: LiveState,
    info: LiveInfo?,
    transport: TransportView?,
    guideOpen: Boolean,
): Boolean = state is LiveState.Watching && state.banner == null && info == null && transport == null && !guideOpen

/**
 * The bug for [label]'s channel when [wanted] (the viewer allows it and nothing else is over the corner) and the
 * picture has [CornerBugLook.STABLE_MS] of [playing] behind it. It fades in over half a second and out over 0.3 s; a
 * banner that closes does not start the wait again, since [playing] has not changed. A channel with no logo shows no
 * bug (initials are not a logo).
 */
@Composable
internal fun CornerBug(
    label: PictureLabel?,
    playing: Boolean,
    wanted: Boolean,
    screen: DpSize,
    frame: PictureFrame,
) {
    var steady by remember { mutableStateOf(false) }
    LaunchedEffect(playing, label?.recipeKey) {
        steady = false
        if (playing) {
            delay(CornerBugLook.STABLE_MS)
            steady = true
        }
    }
    val shown = wanted && steady && label?.recipeKey != null
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(if (shown) CornerBugLook.FADE_IN_MS else CornerBugLook.FADE_OUT_MS),
        label = "cornerBug",
    )
    val key = label?.recipeKey
    if (key != null && alpha > 0f) {
        val box = cornerBugBox(screen, frame)
        val look = CornerBugLook
        val size = DpSize(look.BoxSize.width + look.ScrimPadX * 2, look.BoxSize.height + look.ScrimPadY * 2)
        Box(
            Modifier
                .offset(box.left - look.ScrimPadX, box.top - look.ScrimPadY)
                .size(size)
                .graphicsLayer { this.alpha = alpha }
                .testTag(LiveTags.CORNER_BUG),
        ) {
            BugCanvas(key, Modifier.size(size))
        }
    }
}

@Composable
private fun BugCanvas(
    recipeKey: String,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val cache = remember(context, density) { MarkCaches.get(context, density) }
    LaunchedEffect(cache, recipeKey) { cache.request(listOf(recipeKey), MarkVariant.Mono) }
    val arrivals by cache.arrivals.collectAsState()
    val white = remember { ColorFilter.tint(Color.White) }
    Canvas(modifier) {
        arrivals // Read here, so a logo that arrives redraws this and recomposes nothing.
        val image = cache.peek(recipeKey, MarkVariant.Mono) ?: return@Canvas
        val rx = size.width / 2
        val ry = size.height / 2
        // An ellipse is a circle drawn squashed: the scrim is full black in the middle and feathers out to nothing.
        scale(1f, ry / rx, pivot = Offset(rx, ry)) {
            drawCircle(
                brush =
                    Brush.radialGradient(
                        0f to Color.Black.copy(alpha = CornerBugLook.SCRIM_ALPHA),
                        SCRIM_SOLID to Color.Black.copy(alpha = CornerBugLook.SCRIM_ALPHA),
                        1f to Color.Transparent,
                        center = Offset(rx, ry),
                        radius = rx,
                    ),
                radius = rx,
                center = Offset(rx, ry),
            )
        }
        val box = CornerBugLook.BoxSize
        val boxW = box.width.toPx()
        val boxH = box.height.toPx()
        val fit = minOf(boxW / image.width, boxH / image.height)
        val w = (image.width * fit).roundToInt()
        val h = (image.height * fit).roundToInt()
        drawImage(
            image,
            dstOffset = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()),
            dstSize = IntSize(w, h),
            alpha = CornerBugLook.LOGO_ALPHA,
            colorFilter = white,
            filterQuality = FilterQuality.Medium,
        )
    }
}

// The scrim holds full strength out to here, then falls off to the ellipse's edge (a stand-in for the 16 px blur).
private const val SCRIM_SOLID = 0.55f

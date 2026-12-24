// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.text.Cue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tv.stationbreak.core.ui.rememberFourByThreeStore
import kotlin.math.roundToInt

/**
 * The video surface, fitted to the picture's shape inside the box it is given: [aspect] (width over height, from the
 * player) pillarboxes or letterboxes it in black, centred, and null (no size known yet) fills the box. A bare surface
 * view stretches the picture to its bounds (#599), so the view itself is sized to the picture.
 *
 * The same [surface] instance stays in the same place in the composition; only its modifier changes, so it is never
 * made again and the picture plays on. The aspect is rounded ([fitAspect]) so a hair's difference lays nothing out.
 * [frame] is the window the picture is fitted in (#92): the whole box ([PictureFrame.Full], the default), or a
 * centred 4:3 one.
 * The player's caption [cues] are collected by the caption layer alone, so a cue change recomposes that layer and
 * not the screen above it. They are drawn over the picture, in its rectangle, unless [captionsHidden] (guide open).
 * Public for the benchmark build's playback driver (#601), so its recordings show the picture as the live screen does.
 */
@Composable
fun VideoFrame(
    surface: SurfaceView,
    aspect: Float?,
    cues: StateFlow<List<Cue>> = NO_CUES,
    captionsHidden: Boolean = false,
    frame: PictureFrame = PictureFrame.Full,
) {
    val fitted = fitAspect(aspect)
    val fit = if (fitted != null) Modifier.aspectRatio(fitted) else Modifier.fillMaxSize()
    val window = frame.shape?.let { Modifier.aspectRatio(it) } ?: Modifier.fillMaxSize()
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        // Always the same two boxes, so changing the frame changes a modifier and never makes the surface again.
        Box(window, contentAlignment = Alignment.Center) {
            AndroidView(factory = { surface }, modifier = fit)
            // After the picture, in the same rectangle: the captions are laid over it, inside its edges.
            CaptionLayer(cues, captionsHidden, fit)
        }
    }
}

/** [aspect] to the nearest thousandth; null stays null, and so does a value that is not a usable shape. */
internal fun fitAspect(aspect: Float?): Float? {
    if (aspect == null || !aspect.isFinite() || aspect <= 0f) return null
    return (aspect * ASPECT_STEPS).roundToInt().takeIf { it > 0 }?.let { it / ASPECT_STEPS }
}

private const val ASPECT_STEPS = 1000f

private val NO_CUES: StateFlow<List<Cue>> = MutableStateFlow(emptyList())

// The viewer's 4:3 choice (#92), made in the guide's Settings.
@Composable
fun rememberPictureFrame(): PictureFrame {
    val fourByThree by rememberFourByThreeStore().enabled.collectAsStateWithLifecycle()
    return if (fourByThree) PictureFrame.FourByThree else PictureFrame.Full
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.ChannelChangeStyle.Stan
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.live.LiveState
import java.util.concurrent.atomic.AtomicInteger

/**
 * The video surface keeps the picture's shape (#599): a 4:3 picture is pillarboxed and a 2.39:1 one letterboxed in the
 * full screen and in the guide's corner, centred in whichever box it is in; the one surface view is never made again.
 */
@RunWith(AndroidJUnit4::class)
class VideoFrameTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val aspect = mutableStateOf<Float?>(null)
    private val frame = mutableStateOf(PictureFrame.Full)
    private val crt = mutableStateOf(false)
    private var host = Rect.Zero
    private var density = 1f
    private lateinit var surface: SurfaceView

    private fun hostBox(): Modifier =
        Modifier
            .requiredSize(WIDTH_DP.dp, HEIGHT_DP.dp)
            .onGloballyPositioned { host = it.boundsInWindow() }

    private fun showFull() {
        compose.setContent {
            StationBreakTheme {
                density = LocalDensity.current.density
                surface = remember { SurfaceView(compose.activity) }
                Box(hostBox()) {
                    LiveScreen(LiveState.Watching(null), changeStyle = Stan) {
                        VideoFrame(surface, aspect.value, frame = frame.value)
                    }
                }
            }
        }
    }

    private fun showGuide() {
        compose.setContent {
            StationBreakTheme {
                density = LocalDensity.current.density
                surface = remember { SurfaceView(compose.activity) }
                Box(hostBox()) {
                    LiveScreen(LiveState.Watching(null), guide = { Box(Modifier.fillMaxSize()) }, changeStyle = Stan) {
                        VideoFrame(surface, aspect.value)
                    }
                }
            }
        }
    }

    /** The surface's bounds in the host's own pixels. */
    private fun bounds(): Rect {
        compose.waitForIdle()
        val at = IntArray(2)
        surface.getLocationInWindow(at)
        val left = at[0] - host.left
        val top = at[1] - host.top
        return Rect(left, top, left + surface.width, top + surface.height)
    }

    private fun assertFitted(
        box: DpRect,
        shape: Float,
    ) {
        val bx = box.left.value * density
        val by = box.top.value * density
        val bw = (box.right - box.left).value * density
        val bh = (box.bottom - box.top).value * density
        val seen = bounds()
        assertEquals("ratio", shape, seen.width / seen.height, TOLERANCE)
        assertEquals("centred across", bx + bw / 2, (seen.left + seen.right) / 2, 1.5f)
        assertEquals("centred down", by + bh / 2, (seen.top + seen.bottom) / 2, 1.5f)
        // Fitted: it touches the box on one axis and is within it on the other.
        val fills = seen.width >= bw - 1.5f || seen.height >= bh - 1.5f
        assertEquals("the larger fit", true, fills)
        assertEquals("inside across", true, seen.left >= bx - 1.5f && seen.right <= bx + bw + 1.5f)
        assertEquals("inside down", true, seen.top >= by - 1.5f && seen.bottom <= by + bh + 1.5f)
    }

    private val full = DpRect(0.dp, 0.dp, WIDTH_DP.dp, HEIGHT_DP.dp)
    private val corner = ScreenLayout.pictureRect(ScreenLayout.safeArea(DpSize(WIDTH_DP.dp, HEIGHT_DP.dp)))

    @Test
    fun noSizeYetFillsTheScreen() {
        showFull()
        val seen = bounds()
        assertEquals(WIDTH_DP * density, seen.width, 1.5f)
        assertEquals(HEIGHT_DP * density, seen.height, 1.5f)
    }

    @Test
    fun fourByThreeIsPillarboxedInTheScreen() {
        aspect.value = FOUR_THREE
        showFull()
        assertFitted(full, FOUR_THREE)
        assertEquals(HEIGHT_DP * density, bounds().height, 1.5f)
    }

    @Test
    fun wideScopeIsLetterboxedInTheScreen() {
        aspect.value = SCOPE
        showFull()
        assertFitted(full, SCOPE)
        assertEquals(WIDTH_DP * density, bounds().width, 1.5f)
    }

    @Test
    fun aFourByThreeFrameLetterboxesAWidePictureInsideAFourByThreeWindow() {
        aspect.value = WIDE
        frame.value = PictureFrame.FourByThree
        showFull()
        // The window is 4:3 at the full height, centred; the 16:9 picture fills its width.
        val window = HEIGHT_DP * FOUR_THREE
        val left = ((WIDTH_DP - window) / 2).dp
        assertFitted(DpRect(left, 0.dp, left + window.dp, HEIGHT_DP.dp), WIDE)
        assertEquals(window * density, bounds().width, 1.5f)
    }

    @Test
    fun aFourByThreeFrameLeavesAFourByThreePictureAsItWas() {
        aspect.value = FOUR_THREE
        frame.value = PictureFrame.FourByThree
        showFull()
        assertFitted(full, FOUR_THREE)
        assertEquals(HEIGHT_DP * density, bounds().height, 1.5f)
    }

    @Test
    fun theGuidesCornerFitsThePictureWithinIt() {
        aspect.value = FOUR_THREE
        showGuide()
        assertFitted(corner, FOUR_THREE)
        aspect.value = SCOPE
        assertFitted(corner, SCOPE)
    }

    @Test
    fun theSurfaceIsNeverMadeAgainWhenTheShapeOrTheBoxChanges() {
        val guideOpen = mutableStateOf(false)
        val created = AtomicInteger()
        val destroyed = AtomicInteger()
        val changed = AtomicInteger()
        // Made and watched before the composition has it, so its first creation is counted too.
        // A SurfaceView needs a looper to be made, so both happen on the main thread.
        val view = compose.runOnUiThread { SurfaceView(compose.activity) }
        compose.runOnUiThread {
            view.holder.addCallback(
                object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        created.incrementAndGet()
                    }

                    override fun surfaceChanged(
                        holder: SurfaceHolder,
                        format: Int,
                        width: Int,
                        height: Int,
                    ) {
                        changed.incrementAndGet()
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        destroyed.incrementAndGet()
                    }
                },
            )
        }
        surface = view
        compose.setContent {
            StationBreakTheme {
                density = LocalDensity.current.density
                Box(hostBox()) {
                    LiveScreen(
                        LiveState.Watching(null),
                        guide = if (guideOpen.value) ({ Box(Modifier.fillMaxSize()) }) else null,
                        changeStyle = Stan,
                    ) { VideoFrame(view, aspect.value, frame = frame.value, crt = crt.value) }
                }
            }
        }
        compose.waitUntil(TIMEOUT_MS) { created.get() == 1 && changed.get() >= 1 }

        // Each step resizes the view, so each is waited for on its own: one surfaceChanged after it, not just any since
        // the start (a stray one from focus or insets would satisfy that).
        fun resizing(step: () -> Unit) {
            val before = changed.get()
            step()
            compose.waitForIdle()
            compose.waitUntil(TIMEOUT_MS) { changed.get() > before }
        }

        resizing { aspect.value = FOUR_THREE }
        resizing { aspect.value = SCOPE }
        resizing { guideOpen.value = true }
        resizing { aspect.value = FOUR_THREE }
        resizing { guideOpen.value = false }
        resizing { aspect.value = null }
        resizing { frame.value = PictureFrame.FourByThree }
        resizing { aspect.value = SCOPE }
        resizing { frame.value = PictureFrame.Full }
        // The CRT look is drawn over the picture and does not resize it.
        crt.value = true
        compose.waitForIdle()
        crt.value = false
        compose.waitForIdle()

        // None of that takes the surface down or makes it again.
        assertEquals("surfaceCreated", 1, created.get())
        assertEquals("surfaceDestroyed", 0, destroyed.get())
        assertEquals(true, view.isAttachedToWindow)
    }

    private companion object {
        const val WIDTH_DP = 960
        const val HEIGHT_DP = 540
        const val FOUR_THREE = 4f / 3f
        const val WIDE = 16f / 9f
        const val SCOPE = 2.39f
        const val TOLERANCE = 0.02f
        const val TIMEOUT_MS = 5_000L
    }
}

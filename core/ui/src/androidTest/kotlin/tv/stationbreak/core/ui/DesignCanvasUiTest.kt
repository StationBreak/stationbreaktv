// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The slate lands in the same place, as a share of the screen, whatever dp size the TV says its screen is. */
@RunWith(AndroidJUnit4::class)
class DesignCanvasUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // A screen of [widthPx] x [heightPx] pixels on a TV that reports [dpi] pixels to the dp.
    private fun show(
        widthPx: Int,
        heightPx: Int,
        dpi: Float,
    ) = compose.setContent {
        CompositionLocalProvider(LocalDensity provides Density(dpi, fontScale = 1.3f)) {
            Box(Modifier.requiredSize((widthPx / dpi).dp, (heightPx / dpi).dp).testTag(HOST)) {
                DesignCanvas { SlateScaffold(signOff = true) {} }
            }
        }
    }

    private fun share(
        tag: String,
        widthPx: Int,
        heightPx: Int,
    ): List<Float> {
        // Against the host's own bounds: a host larger than the test window is centred on it, so the root is no guide.
        val host = compose.onNodeWithTag(HOST).fetchSemanticsNode().boundsInRoot
        val box = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        return listOf(
            (box.top - host.top) / heightPx,
            (box.bottom - host.top) / heightPx,
            (box.left - host.left) / widthPx,
        )
    }

    private fun assertSlateFits(
        widthPx: Int,
        heightPx: Int,
        dpi: Float,
    ) {
        show(widthPx, heightPx, dpi)
        compose.waitForIdle()
        // The tube spans y 23 to 478 dp of 540 and the sign-off row sits at 485 dp, on any density.
        val tube = share(SlateLayout.TUBE_TAG, widthPx, heightPx)
        assertEquals(23f / 540f, tube[0], EPSILON)
        assertEquals(478f / 540f, tube[1], EPSILON)
        assertEquals(40f / 960f, tube[2], EPSILON)
        assertEquals(485f / 540f, share(SlateLayout.SIGN_OFF_TAG, widthPx, heightPx)[0], EPSILON)
    }

    @Test
    fun a540DpTvKeepsTheLayout() = assertSlateFits(1920, 1080, 2f)

    @Test
    fun a720DpTvGetsTheSameLayout() = assertSlateFits(1920, 1080, 1.5f)

    @Test
    fun a720pScreenGetsTheSameLayout() = assertSlateFits(1280, 720, 1f)

    // A display mode switched under the app at density 320 (Fire TV): a 3840 x 2160 window is 1920 x 1080 dp, a
    // 1280 x 720 one 640 x 360 dp. The canvas goes by the window's pixels, so both lay out the same.
    @Test
    fun a4kWindowAtDensity320GetsTheSameLayout() = assertSlateFits(3840, 2160, 2f)

    @Test
    fun a720pWindowAtDensity320GetsTheSameLayout() = assertSlateFits(1280, 720, 2f)

    private companion object {
        const val EPSILON = 0.002f
        const val HOST = "design-canvas-host"
    }
}

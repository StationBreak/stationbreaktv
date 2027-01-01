// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Region
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

/** The tube sits at its spec size (guide 686 × 416 px, slate 1760 × 910 px) with the picture in its opening. */
@RunWith(AndroidJUnit4::class)
class TubeFrameTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theGuideTubeIsItsOuterBoxAndTheContentFillsTheOpeningsBounds() {
        compose.setContent {
            TubeFrame(TubeKind.Guide, day = false, modifier = Modifier.testTag("tube")) {
                Box(Modifier.fillMaxSize().testTag("picture"))
            }
        }
        compose.onNodeWithTag("tube").assertWidthIsEqualTo(343.dp).assertHeightIsEqualTo(208.dp)
        // Opening x 29, y 24 grown by the bowed edges' reach (5 and 4 px), then px to dp.
        compose
            .onNodeWithTag("picture")
            .assertLeftPositionInRootIsEqualTo(12.dp)
            .assertTopPositionInRootIsEqualTo(10.dp)
            .assertWidthIsEqualTo(319.dp)
            .assertHeightIsEqualTo(185.5.dp)
    }

    @Test
    fun theSlateTubeIsItsOuterBoxInDarkAndLight() {
        var day by mutableStateOf(false)
        compose.setContent {
            TubeFrame(TubeKind.Slate, day = day, modifier = Modifier.testTag("tube")) {}
        }
        compose.onNodeWithTag("tube").assertWidthIsEqualTo(880.dp).assertHeightIsEqualTo(455.dp)
        day = true
        compose.waitForIdle()
        compose.onNodeWithTag("tube").assertWidthIsEqualTo(880.dp).assertHeightIsEqualTo(455.dp)
    }

    @Test
    fun theVideoTubeSizesTheVideoToTheOpeningsBoundingBox() {
        compose.setContent {
            TubeVideoFrame(TubeKind.Guide, day = true, modifier = Modifier.testTag("tube")) {
                Box(Modifier.fillMaxSize().testTag("video"))
            }
        }
        compose.onNodeWithTag("tube").assertWidthIsEqualTo(343.dp).assertHeightIsEqualTo(208.dp)
        compose.onNodeWithTag("video").assertWidthIsEqualTo(319.dp).assertHeightIsEqualTo(185.5.dp)
    }

    @Test
    fun thePillowOutlineHoldsTheOpeningAndBowsOutOfItsRectangle() {
        for (kind in TubeKind.entries) {
            val region = pillowPath(kind, 1f).filled(kind)
            val box = region.bounds
            // The edge midpoints reach out of the plain rectangle (by half the control offset), and stay in the bounds.
            assertTrue(kind.name, box.left in 0 until kind.reachX.toInt())
            assertTrue(kind.name, box.top in 0 until kind.reachY.toInt())
            assertTrue(kind.name, box.right <= kind.boundsWidth.toInt() + 1)
            assertTrue(kind.name, box.bottom <= kind.boundsHeight.toInt() + 1)
            val centre = region.contains(box.centerX(), box.centerY())
            assertTrue(kind.name, centre)
            // The rounded corner leaves the rectangle's own corner outside.
            assertFalse(kind.name, region.contains(kind.reachX.toInt() + 1, kind.reachY.toInt() + 1))
        }
    }

    /** The pixels [this] fills, within a region the size of [kind]'s bounds. */
    private fun Path.filled(kind: TubeKind): Region {
        val region = Region()
        region.setPath(asAndroidPath(), Region(0, 0, kind.boundsWidth.toInt() + 1, kind.boundsHeight.toInt() + 1))
        return region
    }

    // The tube's box in a [pad] dp margin, drawn at [dpi] pixels to the dp, as an image; the box starts at [pad] dp.
    private fun tubeInMargin(
        kind: TubeKind,
        dpi: Float,
    ): Bitmap {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(dpi)) {
                Box(Modifier.background(ComposeColor.Magenta).testTag("host")) {
                    Box(Modifier.padding(MARGIN.dp)) { TubeVideoFrame(kind, day = false) {} }
                }
            }
        }
        compose.waitForIdle()
        // Read from the window's own view tree (Compose's captureToImage needs API 26), then cut out the host's box.
        val decor = compose.activity.window.decorView
        val frame = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { decor.draw(Canvas(frame)) }
        val bounds = compose.onNodeWithTag("host").fetchSemanticsNode().boundsInWindow
        return Bitmap.createBitmap(
            frame,
            bounds.left.roundToInt(),
            bounds.top.roundToInt(),
            bounds.width.roundToInt(),
            bounds.height.roundToInt(),
        )
    }

    // Whether the pixel is still the magenta the host was painted, a little darkened by the tube's shadow.
    private fun Bitmap.isGround(
        xDp: Float,
        yDp: Float,
        dpi: Float,
    ): Boolean {
        val pixel = getPixel((xDp * dpi).roundToInt(), (yDp * dpi).roundToInt())
        return Color.red(pixel) > GROUND_MIN && Color.blue(pixel) > GROUND_MIN && Color.green(pixel) < GROUND_MIN / 2
    }

    // SPEC 3.1: the bezel's moulding fills the tube's outer box and the shadow is all that spills out of it. Sampled a
    // little inside the middle of each edge (moulding, not the host's magenta) and [MARGIN] dp outside it (still
    // magenta), at three densities: the images ship at xhdpi only, and one drawn a shadow's padding too far up and left
    // put the moulding outside.
    private fun assertBezelInBox(
        kind: TubeKind,
        dpi: Float,
    ) {
        val bitmap = tubeInMargin(kind, dpi)
        val w = kind.outerWidth / TubeKind.PX_PER_DP
        val h = kind.outerHeight / TubeKind.PX_PER_DP
        val near = MARGIN + INSIDE
        val far = MARGIN + w - INSIDE
        val low = MARGIN + h - INSIDE
        val midX = MARGIN + w / 2
        val midY = MARGIN + h / 2
        assertFalse("top edge", bitmap.isGround(midX, near, dpi))
        assertFalse("bottom edge", bitmap.isGround(midX, low, dpi))
        assertFalse("left edge", bitmap.isGround(near, midY, dpi))
        assertFalse("right edge", bitmap.isGround(far, midY, dpi))
        assertTrue("above", bitmap.isGround(midX, 0f, dpi))
        assertTrue("left of", bitmap.isGround(0f, midY, dpi))
    }

    @Test
    fun theGuideBezelSitsInItsBoxAtOnePixelToTheDp() = assertBezelInBox(TubeKind.Guide, 1f)

    @Test
    fun theGuideBezelSitsInItsBoxAtOneAndAHalfPixelsToTheDp() = assertBezelInBox(TubeKind.Guide, 1.5f)

    @Test
    fun theGuideBezelSitsInItsBoxAtTwoPixelsToTheDp() = assertBezelInBox(TubeKind.Guide, 2f)

    @Test
    fun theSlateBezelSitsInItsBox() = assertBezelInBox(TubeKind.Slate, 1f)

    private companion object {
        const val GROUND_MIN = 100
        const val MARGIN = 20f
        const val INSIDE = 3f
    }
}

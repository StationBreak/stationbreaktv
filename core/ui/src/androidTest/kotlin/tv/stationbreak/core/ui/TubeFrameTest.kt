// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.graphics.Region
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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
        for (day in listOf(false, true)) {
            compose.setContent {
                TubeFrame(TubeKind.Slate, day = day, modifier = Modifier.testTag("tube")) {}
            }
            compose.onNodeWithTag("tube").assertWidthIsEqualTo(880.dp).assertHeightIsEqualTo(455.dp)
        }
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
            val path = pillowPath(kind, 1f)
            val box = path.getBounds()
            val x = kind.reachX
            // The edge midpoints reach out of the plain rectangle by half the control offset, never the full offset.
            assertTrue(kind.name, box.left < x && box.left > x - kind.bulgeX)
            assertTrue(kind.name, box.top < kind.reachY && box.top > kind.reachY - kind.bulgeY)
            assertTrue(kind.name, box.width <= kind.boundsWidth && box.height <= kind.boundsHeight)
            val inside = path.covers(box.center.x, box.center.y, kind)
            // The rounded corner leaves the rectangle's own corner outside.
            assertTrue(kind.name, inside)
            assertFalse(kind.name, path.covers(x + 1f, kind.reachY + 1f, kind))
        }
    }

    /** Whether the pixel at ([x], [y]) is inside [this], by filling it into a region the size of [kind]'s bounds. */
    private fun Path.covers(
        x: Float,
        y: Float,
        kind: TubeKind,
    ): Boolean {
        val region = Region()
        region.setPath(
            asAndroidPath(),
            Region(0, 0, kind.boundsWidth.toInt() + 1, kind.boundsHeight.toInt() + 1),
        )
        return region.contains(x.toInt(), y.toInt())
    }
}

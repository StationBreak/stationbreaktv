// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import android.graphics.Region
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
}

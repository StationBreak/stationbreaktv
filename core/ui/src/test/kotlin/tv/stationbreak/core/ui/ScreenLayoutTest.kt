// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenLayoutTest {
    @Test
    fun theTubeIsTopRightAtItsNativeSizeAndThePictureIsItsOpening() {
        val screen = DpSize(960.dp, 540.dp)
        val tube = ScreenLayout.pictureTube(screen)
        // The guide tube is 686 x 416 px (SPEC 3.1): 343 x 208 dp, at the bleed margin: 40 dp in, 23 dp down.
        assertEquals(920f - 343f, tube.left.value, EPS)
        assertEquals(23f, tube.top.value, EPS)
        assertEquals(343f, tube.width.value, EPS)
        assertEquals(208f, tube.height.value, EPS)
        assertEquals(920f, tube.right.value, EPS)
        // The opening's bounding box: 638 x 371 px at (24, 20) in the tube.
        val picture = ScreenLayout.pictureRect(screen)
        assertEquals(tube.left.value + 12f, picture.left.value, EPS)
        assertEquals(tube.top.value + 10f, picture.top.value, EPS)
        assertEquals(319f, picture.width.value, EPS)
        assertEquals(185.5f, picture.height.value, EPS)
        assertEquals(tube, ScreenLayout.tubeOf(picture))
    }

    @Test
    fun safeAreaIsFivePercentInFromEveryEdge() {
        val safe = ScreenLayout.safeArea(DpSize(960.dp, 540.dp))
        assertEquals(48f, safe.left.value, EPS)
        assertEquals(27f, safe.top.value, EPS)
        assertEquals(912f, safe.right.value, EPS)
        assertEquals(513f, safe.bottom.value, EPS)
    }

    @Test
    fun edgeFitKeepsOnePointFivePercent() {
        val safe = ScreenLayout.safeArea(DpSize(960.dp, 540.dp), ScreenFit.Edge)
        assertEquals(14.4f, safe.left.value, EPS)
        assertEquals(8.1f, safe.top.value, EPS)
        assertEquals(945.6f, safe.right.value, EPS)
        assertEquals(531.9f, safe.bottom.value, EPS)
    }

    @Test
    fun safeIsTheDefaultFit() {
        val screen = DpSize(960.dp, 540.dp)
        assertEquals(ScreenLayout.safeArea(screen, ScreenFit.Safe), ScreenLayout.safeArea(screen))
    }

    @Test
    fun theSavedFitIsSafeUnlessItIsEdge() {
        assertEquals(ScreenFit.Safe, ScreenFit.decode(null))
        assertEquals(ScreenFit.Safe, ScreenFit.decode(""))
        assertEquals(ScreenFit.Safe, ScreenFit.decode("edge"))
        assertEquals(ScreenFit.Safe, ScreenFit.decode("Safe"))
        assertEquals(ScreenFit.Edge, ScreenFit.decode(ScreenFit.encode(ScreenFit.Edge)))
        assertEquals(0.05f, ScreenFit.Safe.overscan, 0f)
        assertEquals(0.015f, ScreenFit.Edge.overscan, 0f)
    }

    @Test
    fun theHoleAndThePictureComeFromTheSameScreenRect() {
        // The guide's hole and the corner picture are both pictureRect of the screen: one source, so they cannot drift.
        val picture = ScreenLayout.pictureRect(DpSize(960.dp, 540.dp))
        assertEquals(920f - 343f + 12f, picture.left.value, EPS)
        assertEquals(23f + 10f, picture.top.value, EPS)
        assertEquals(23f + 10f + 185.5f, picture.bottom.value, EPS)
    }

    private companion object {
        const val EPS = 0.01f
    }
}

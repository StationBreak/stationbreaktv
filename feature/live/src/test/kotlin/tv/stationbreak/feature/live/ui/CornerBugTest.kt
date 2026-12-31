// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.LiveInfo
import tv.stationbreak.feature.live.LiveState

/** Where the corner bug sits and when nothing else owns the corner (SPEC §9.4 addendum). 1080p is 960 x 540 dp. */
class CornerBugTest {
    private val screen = DpSize(960.dp, 540.dp)
    private val banner = Banner(7, "Test", BannerLabel.Now, "Show", null, 0L, 1L, null)

    @Test
    fun theBoxSitsOnTheSafeAreasTopRight() {
        // Right edge x = 1824 px, top y = 54 px: the box spans x 1704 to 1824 and y 54 to 122.
        val box = cornerBugBox(screen, PictureFrame.Full)
        assertEquals(852f, box.left.value, EPS)
        assertEquals(912f, box.right.value, EPS)
        assertEquals(27f, box.top.value, EPS)
        assertEquals(61f, box.bottom.value, EPS)
    }

    @Test
    fun theFourByThreeFrameKeepsItInsideThePicture() {
        // The picture's right edge is x = 1680 px; the box is 24 px in: x 1536 to 1656.
        val box = cornerBugBox(screen, PictureFrame.FourByThree)
        assertEquals(768f, box.left.value, EPS)
        assertEquals(828f, box.right.value, EPS)
        assertEquals(27f, box.top.value, EPS)
    }

    @Test
    fun onlyAPlayingPictureWithNothingOverItIsClear() {
        assertEquals(true, cornerBugClear(LiveState.Watching(null), null, null, guideOpen = false))
        assertEquals(false, cornerBugClear(LiveState.Watching(banner), null, null, guideOpen = false))
        assertEquals(false, cornerBugClear(LiveState.Watching(null), LiveInfo(banner, null, false), null, false))
        assertEquals(false, cornerBugClear(LiveState.Watching(null), null, null, guideOpen = true))
        assertEquals(false, cornerBugClear(LiveState.Tuning(banner), null, null, guideOpen = false))
        assertEquals(false, cornerBugClear(LiveState.TechnicalDifficulties(null), null, null, guideOpen = false))
        assertEquals(false, cornerBugClear(LiveState.Starting, null, null, guideOpen = false))
    }

    private companion object {
        const val EPS = 0.01f
    }
}

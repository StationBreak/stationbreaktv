// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** The 4:3 frame and the CRT look are Pro looks (#92): a choice without Pro shows nothing, and Pro alone adds nothing. */
class PictureLooksTest {
    @Test
    fun theFrameNeedsTheChoiceAndPro() {
        assertEquals(PictureFrame.FourByThree, pictureFrameOf(chosen = true, pro = true))
        assertEquals(PictureFrame.Full, pictureFrameOf(chosen = true, pro = false))
        assertEquals(PictureFrame.Full, pictureFrameOf(chosen = false, pro = true))
        assertEquals(PictureFrame.Full, pictureFrameOf(chosen = false, pro = false))
    }

    @Test
    fun theCrtNeedsTheChoiceAndPro() {
        assertEquals(true, crtShown(chosen = true, pro = true))
        assertEquals(false, crtShown(chosen = true, pro = false))
        assertEquals(false, crtShown(chosen = false, pro = true))
        assertEquals(false, crtShown(chosen = false, pro = false))
    }
}

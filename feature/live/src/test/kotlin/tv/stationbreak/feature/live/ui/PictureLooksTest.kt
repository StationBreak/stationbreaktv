// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** The 4:3 frame and the CRT look are Pro looks (#92): a choice without Pro shows nothing; Pro alone adds nothing. */
class PictureLooksTest {
    @Test
    fun theFrameNeedsAChoiceAndPro() {
        for (tv in listOf(true, false)) {
            for (channel in listOf(true, false)) {
                val chosen = tv || channel
                assertEquals(
                    if (chosen) PictureFrame.FourByThree else PictureFrame.Full,
                    pictureFrameOf(chosen = tv, channelChosen = channel, pro = true),
                )
                assertEquals(PictureFrame.Full, pictureFrameOf(chosen = tv, channelChosen = channel, pro = false))
            }
        }
    }

    @Test
    fun theCrtNeedsTheChoiceAndPro() {
        assertEquals(true, crtShown(chosen = true, pro = true))
        assertEquals(false, crtShown(chosen = true, pro = false))
        assertEquals(false, crtShown(chosen = false, pro = true))
        assertEquals(false, crtShown(chosen = false, pro = false))
    }
}

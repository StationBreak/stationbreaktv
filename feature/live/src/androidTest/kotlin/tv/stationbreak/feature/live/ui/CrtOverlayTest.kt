// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The overlay over a white picture darkens the scanline rows and the corners and leaves the middle bright (#92). */
@RunWith(AndroidJUnit4::class)
class CrtOverlayTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun scanlinesAndAVignetteDarkenAWhitePicture() {
        compose.setContent {
            Box(Modifier.requiredSize(WIDTH_DP.dp, HEIGHT_DP.dp).background(Color.White)) {
                CrtOverlay(Modifier.fillMaxSize())
            }
        }
        compose.waitForIdle()
        val image = compose.onNodeWithTag(CRT_OVERLAY_TAG).captureToImage().asAndroidBitmap()
        val pitch = CrtLook.scanlinePitch(image.height.toFloat())
        val lineRow = CrtLook.scanlineYs(image.height.toFloat(), pitch)[LINE_AT].toInt()
        val brightRow = (LINE_AT * pitch).toInt()
        val middle = image.width / 2
        val bright = brightness(image.getPixel(middle, brightRow))
        assertTrue("a scanline row is darker", brightness(image.getPixel(middle, lineRow)) < bright)
        val corner = brightness(image.getPixel(0, brightRow))
        assertTrue("the corner is darker than the middle", corner < bright)
    }

    private fun brightness(argb: Int): Int = (argb shr GREEN_SHIFT) and CHANNEL

    private companion object {
        const val WIDTH_DP = 480
        const val HEIGHT_DP = 270
        const val LINE_AT = 40
        const val GREEN_SHIFT = 8
        const val CHANNEL = 0xFF
    }
}

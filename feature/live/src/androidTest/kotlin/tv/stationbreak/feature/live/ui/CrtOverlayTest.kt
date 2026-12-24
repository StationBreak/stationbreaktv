// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What the overlay draws over a white picture darkens the scanline rows and the corners and leaves the middle bright
 * (#92). It is drawn into a bitmap with the software canvas, which every API level from 25 has, so the same drawing is
 * checked here as the screen shows.
 */
@RunWith(AndroidJUnit4::class)
class CrtOverlayTest {
    @Test
    fun scanlinesAndAVignetteDarkenAWhitePicture() {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val size = Size(WIDTH.toFloat(), HEIGHT.toFloat())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap.asImageBitmap()), size) {
            drawRect(Color.White)
            CrtDrawing(size).draw(this)
        }
        val pitch = CrtLook.scanlinePitch(HEIGHT.toFloat())
        val lineRow = CrtLook.scanlineYs(HEIGHT.toFloat(), pitch)[LINE_AT].toInt()
        val brightRow = (LINE_AT * pitch).toInt()
        val middle = WIDTH / 2
        val bright = brightness(bitmap.getPixel(middle, brightRow))
        assertTrue("a scanline row is darker", brightness(bitmap.getPixel(middle, lineRow)) < bright)
        assertTrue("the corner is darker than the middle", brightness(bitmap.getPixel(0, brightRow)) < bright)
    }

    private fun brightness(argb: Int): Int = (argb shr GREEN_SHIFT) and CHANNEL

    private companion object {
        const val WIDTH = 480
        const val HEIGHT = 270
        const val LINE_AT = 40
        const val GREEN_SHIFT = 8
        const val CHANNEL = 0xFF
    }
}

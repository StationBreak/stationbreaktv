// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrtLookTest {
    @Test
    fun theLinesFollowTheHeightSoTheLookIsTheSameAtEverySize() {
        assertEquals(4.5f, CrtLook.scanlinePitch(1080f), EPS)
        assertEquals(3f, CrtLook.scanlinePitch(720f), EPS)
        assertEquals(CrtLook.LINES, CrtLook.scanlineYs(1080f, CrtLook.scanlinePitch(1080f)).size)
        assertEquals(CrtLook.LINES, CrtLook.scanlineYs(720f, CrtLook.scanlinePitch(720f)).size)
    }

    @Test
    fun aSmallBoxKeepsAWholePixelPitch() {
        assertEquals(CrtLook.MIN_PITCH, CrtLook.scanlinePitch(100f), EPS)
        assertEquals(50, CrtLook.scanlineYs(100f, CrtLook.MIN_PITCH).size)
    }

    @Test
    fun everyLineIsInsideTheBoxAndInOrder() {
        val pitch = CrtLook.scanlinePitch(540f)
        val ys = CrtLook.scanlineYs(540f, pitch)
        assertTrue(ys.all { it > 0f && it < 540f })
        assertEquals(ys.sorted(), ys)
        assertEquals(pitch * 0.75f, ys.first(), EPS)
    }

    @Test
    fun anEmptyBoxHasNoLines() {
        assertEquals(emptyList<Float>(), CrtLook.scanlineYs(0f, 2f))
        assertEquals(emptyList<Float>(), CrtLook.scanlineYs(10f, 0f))
    }

    @Test
    fun theVignetteReachesTheCorner() {
        assertEquals(5f, CrtLook.vignetteRadius(6f, 8f), EPS)
    }

    private companion object {
        const val EPS = 1e-4f
    }
}

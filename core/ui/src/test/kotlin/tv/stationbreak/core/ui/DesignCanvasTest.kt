// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DesignCanvasTest {
    @Test
    fun a1080pScreenGetsTwoPixelsToTheDp() {
        assertEquals(2f, designDensity(1920, 1080), 0f)
    }

    @Test
    fun a720pScreenGetsOneAndAThirdWhateverItsOwnDensitySays() {
        assertEquals(4f / 3f, designDensity(1280, 720), 0.0001f)
    }

    @Test
    fun a4kScreenGetsFour() {
        assertEquals(4f, designDensity(3840, 2160), 0f)
    }

    @Test
    fun aWiderScreenIsFittedByItsHeightAndLetterboxed() {
        assertEquals(2f, designDensity(2560, 1080), 0f)
    }

    @Test
    fun aTallerScreenIsFittedByItsWidth() {
        assertEquals(2f, designDensity(1920, 1200), 0f)
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // Sample sizes and the window counts they give.

package tv.stationbreak.app.bench

import org.junit.Assert.assertEquals
import org.junit.Test

class BenchPickWindowsTest {
    @Test
    fun aLargerSampleLooksAtMoreWindowsWithinABound() {
        assertEquals(2, windowCount(1))
        assertEquals(2, windowCount(150))
        assertEquals(5, windowCount(500))
        assertEquals(10, windowCount(Int.MAX_VALUE / 2))
    }
}

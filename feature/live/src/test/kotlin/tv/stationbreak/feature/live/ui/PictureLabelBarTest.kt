// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The minutes the Now Playing tube's caption counts down. */
class PictureLabelBarTest {
    private val minute = 60_000L

    @Test
    fun partOfAMinuteCountsAsTheWholeMinute() {
        assertEquals(53, minutesLeft(53 * minute, 0L))
        assertEquals(54, minutesLeft(53 * minute + 1, 0L))
        assertEquals(1, minutesLeft(1L, 0L))
    }

    @Test
    fun nothingIsCountedOnceTheProgrammeHasEndedOrIfItsEndIsUnknown() {
        assertNull(minutesLeft(0L, 0L))
        assertNull(minutesLeft(-minute, 0L))
        assertNull(minutesLeft(null, 0L))
    }
}

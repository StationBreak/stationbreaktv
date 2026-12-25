// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationIdModelTest {
    private val minute = 60_000L

    @Test
    fun aGapOfFiveMinutesOrMoreGetsTheComingUpSlate() {
        assertFalse(StationIdModel.comingUp(5 * minute - 1))
        assertTrue(StationIdModel.comingUp(5 * minute))
        assertTrue(StationIdModel.comingUp(25 * minute))
    }

    @Test
    fun theCountdownRoundsUpToTheSecondAndStopsAtZero() {
        assertEquals("4:59", StationIdModel.countdown(1_000L, 5 * minute))
        assertEquals("0:01", StationIdModel.countdown(0L, 1L))
        assertEquals("1:00", StationIdModel.countdown(0L, minute))
        assertEquals("0:00", StationIdModel.countdown(minute, minute))
        assertEquals("0:00", StationIdModel.countdown(2 * minute, minute))
        assertEquals("12:05", StationIdModel.countdown(0L, 12 * minute + 5_000L))
    }

    @Test
    fun theBarFillsFromZeroToOne() {
        assertEquals(0f, StationIdModel.progress(0L, 10 * minute, -5L), 0f)
        assertEquals(0.5f, StationIdModel.progress(0L, 10 * minute, 5 * minute), 0f)
        assertEquals(1f, StationIdModel.progress(0L, 10 * minute, 11 * minute), 0f)
        assertEquals(1f, StationIdModel.progress(5L, 5L, 5L), 0f)
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** #269: the purge skips when the server's clock and the device's differ by more than 24 h, in either direction. */
class ServerClockSkipTest {
    @Test
    fun noReadingIsNoSkip() = assertNull(serverClockSkip(null))

    @Test
    fun exactlyADayIsNoSkipAndAnySecondMoreIsInBothDirections() {
        assertNull(serverClockSkip(24.hours))
        assertNull(serverClockSkip((-24).hours))
        assertEquals(PurgeSkip.ClockDisagreesWithServer, serverClockSkip(24.hours + 1.seconds))
        assertEquals(PurgeSkip.ClockDisagreesWithServer, serverClockSkip(-(24.hours + 1.seconds)))
    }

    @Test
    fun aNormalClockIsNoSkip() = assertNull(serverClockSkip(3.seconds))
}

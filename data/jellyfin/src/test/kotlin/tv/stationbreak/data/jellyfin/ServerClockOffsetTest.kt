// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import okhttp3.Headers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/** #269: the server's `Date` header read as an offset from the device clock; bad input is no reading. */
class ServerClockOffsetTest {
    // Sun, 06 Nov 1994 08:49:37 GMT, the RFC 9110 example.
    private val date = "Sun, 06 Nov 1994 08:49:37 GMT"
    private val dateMs = 784111777000L

    private fun offset(
        header: String?,
        nowMs: Long,
    ) = serverClockOffset(if (header == null) Headers.headersOf() else Headers.headersOf("Date", header), nowMs)

    @Test
    fun readsAnRfc1123Date() {
        assertEquals(0.seconds, offset(date, dateMs))
        assertEquals(5.seconds, offset(date, dateMs - 5_000))
    }

    @Test
    fun aDeviceAheadOfTheServerIsNegativeAndOneBehindIsPositive() {
        assertEquals((-400).days, offset(date, dateMs + 400.days.inWholeMilliseconds))
        assertEquals(400.days, offset(date, dateMs - 400.days.inWholeMilliseconds))
    }

    @Test
    fun aMissingHeaderIsNoReading() = assertNull(offset(null, dateMs))

    @Test
    fun garbageIsNoReading() {
        assertNull(offset("not a date", dateMs))
        assertNull(offset("", dateMs))
        assertNull(offset("Sun, 99 Foo 99999 99:99:99 GMT", dateMs))
    }
}

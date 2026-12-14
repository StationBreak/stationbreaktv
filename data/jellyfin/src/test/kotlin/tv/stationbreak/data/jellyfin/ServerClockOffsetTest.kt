// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okhttp3.Headers
import okhttp3.OkHttpClient
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.ProbeTimeouts
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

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

/** #269: the transport keeps the offset of the latest answer, whatever its status. */
class TransportServerClockTest {
    private val jellyfin = FakeJellyfin()
    private val nowMs = 784111777000L + 10_000
    private val transport =
        Transport(
            ClientFactory(
                OkHttpClient(),
                AuthHeaderInterceptor(AuthHeaderBuilder(ClientIdentity("StationBreak", "T", "0"))),
                ProbeTimeouts(),
            ),
            DeviceIdProvider { "device" },
            clock =
                object : Clock {
                    override fun now() = Instant.fromEpochMilliseconds(nowMs)
                },
        )

    @AfterTest
    fun tearDown() = jellyfin.close()

    private fun respond(builder: MockResponse.Builder.() -> Unit) {
        jellyfin.on("GET", "/x") { MockResponse.Builder().apply(builder).build() }
        runBlocking { transport.send(jellyfin.address, Endpoint.get("x")) }
    }

    @Test
    fun storesTheOffsetAndALaterAnswerWithoutADateResetsIt() {
        respond { addHeader("Date", "Sun, 06 Nov 1994 08:49:37 GMT") }
        assertEquals((-10).seconds, transport.serverClockOffset)

        respond { removeHeader("Date") }
        assertNull(transport.serverClockOffset)
    }

    @Test
    fun anErrorAnswerAndARedirectUpdateItToo() {
        respond { code(500).addHeader("Date", "Sun, 06 Nov 1994 08:49:37 GMT") }
        assertEquals((-10).seconds, transport.serverClockOffset)

        respond { code(302).addHeader("Location", "http://127.0.0.1/y").addHeader("Date", "garbage") }
        assertNull(transport.serverClockOffset)
    }
}

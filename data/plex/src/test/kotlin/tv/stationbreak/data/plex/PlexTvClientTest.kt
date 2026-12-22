// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ClientIdentity
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.data.net.ClientFactory
import tv.stationbreak.data.net.ProbeTimeouts
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** Doc-derived fixtures; a local MockWebServer stands in for plex.tv, so no call leaves the machine. */
class PlexTvClientTest {
    private val tv = FakePlexTv()
    private val client = PlexTvClient(tv.transport())
    private val token = AccessToken(fake("token"))

    @AfterTest
    fun tearDown() = tv.close()

    private val requiredHeaders =
        mapOf(
            "X-Plex-Client-Identifier" to TEST_CLIENT_ID,
            "X-Plex-Product" to "StationBreak",
            "X-Plex-Version" to "0.0.1",
            "X-Plex-Platform" to "Android",
            "X-Plex-Device" to "Living room TV",
            "Accept" to "application/json",
        )

    @Test
    fun createPinPostsToThePinsPathWithNoQueryAndNoToken() =
        runBlocking {
            val pin = assertIs<ServerResult.Success<PlexPin>>(client.createPin()).value
            assertEquals(DOC_PIN_ID, pin.id)
            val request = tv.log.single()
            assertEquals("POST", request.method)
            assertEquals("/api/v2/pins", request.url.encodedPath)
            assertNull(request.url.query) // no `strong` parameter
            assertNull(request.headers["X-Plex-Token"])
        }

    @Test
    fun pollPinGetsThePinByIdAndReadsAClaimedToken() =
        runBlocking {
            tv.reply = { json("""{"id": 564964751, "code": "abcd", "authToken": "fake-claimed"}""") }
            val pin = assertIs<ServerResult.Success<PlexPin>>(client.pollPin(DOC_PIN_ID)).value
            assertEquals(AccessToken("fake-claimed"), pin.token)
            assertEquals("GET", tv.log.single().method)
            assertEquals(
                "/api/v2/pins/564964751",
                tv.log
                    .single()
                    .url.encodedPath,
            )
        }

    @Test
    fun everyRequestCarriesTheClientHeaders() =
        runBlocking {
            client.createPin()
            client.pollPin(1)
            client.checkUserToken(token)
            assertEquals(3, tv.log.size)
            for (request in tv.log) {
                for ((name, value) in requiredHeaders) assertEquals(value, request.headers[name], name)
            }
        }

    @Test
    fun theTokenIsInTheHeaderOnlyAndNeverInTheUrl() =
        runBlocking {
            client.checkUserToken(token)
            val request = tv.log.single()
            assertEquals("/api/v2/user", request.url.encodedPath)
            val raw = request.headers["X-Plex-Token"]!!
            assertTrue(raw.startsWith("fake-token-"))
            assertTrue(raw !in request.url.toString())
            assertNull(request.url.query)
        }

    @Test
    fun userCheckMapsTheStatuses() =
        runBlocking {
            for ((code, expected) in listOf(
                200 to PlexTokenCheck.Valid,
                401 to PlexTokenCheck.Invalid,
                403 to PlexTokenCheck.Unknown,
                404 to PlexTokenCheck.Unknown,
                429 to PlexTokenCheck.Unknown,
                500 to PlexTokenCheck.Unknown,
                503 to PlexTokenCheck.Unknown,
                302 to PlexTokenCheck.Unknown,
            )) {
                tv.reply = { status(code) }
                assertEquals(expected, client.checkUserToken(token), "status $code")
            }
        }

    @Test
    fun userCheckIsNotInvalidWhenPlexTvCannotBeReached() =
        runBlocking {
            tv.close() // connection refused
            assertEquals(PlexTokenCheck.Unknown, client.checkUserToken(token))
        }

    @Test
    fun anIoExceptionIsNotInvalidEither() =
        runBlocking {
            val boom = Interceptor { throw IOException("boom") }
            assertEquals(PlexTokenCheck.Unknown, PlexTvClient(tv.transport(boom)).checkUserToken(token))
        }

    @Test
    fun pinCallsFailOnAServerErrorWithoutAPin() =
        runBlocking {
            tv.reply = { status(500) }
            assertIs<ServerResult.Failure>(client.createPin())
            tv.reply = { json("not json") }
            assertIs<ServerResult.Failure>(client.pollPin(1))
            Unit
        }

    @Test
    fun defaultAddressIsHttpsPlexTv() {
        assertEquals(Scheme.Https, PLEX_TV.scheme)
        assertEquals("plex.tv", PLEX_TV.host)
    }

    @Test
    fun theProductionEntryRefusesPlainHttpAndDefaultsToPlexTv() {
        val timeouts = ProbeTimeouts(2.seconds, 2.seconds, 5.seconds)
        val clients = ClientFactory(OkHttpClient(), PlexAuthInterceptor(TEST_IDENTITY), timeouts, emptyList())
        val ids = DeviceIdProvider { TEST_CLIENT_ID }
        assertFailsWith<IllegalArgumentException> {
            PlexTransport.https(clients, ids, ServerAddress(Scheme.Http, "127.0.0.1", 80))
        }
        PlexTransport.https(clients, ids)
    }

    @Test
    fun aControlCharacterInADeviceNameFailsTheCallAndSendsNothing() {
        val identity = ClientIdentity("StationBreak", "x\r\nX-Evil: 1", "0.0.1")
        val http = OkHttpClient.Builder().addInterceptor(PlexAuthInterceptor(identity)).build()
        val request =
            Request
                .Builder()
                .url(tv.address.let { "http://${it.host}:${it.port}/" })
                .tag(PlexAuthTag::class.java, PlexAuthTag(TEST_CLIENT_ID, token))
                .build()
        val e = assertFailsWith<IOException> { http.newCall(request).execute() }
        assertTrue("X-Evil" !in e.message.orEmpty())
        assertTrue(tv.log.isEmpty())
    }
}

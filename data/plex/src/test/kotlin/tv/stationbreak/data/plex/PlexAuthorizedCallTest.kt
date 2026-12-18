// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okio.Buffer
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.AddressProbe
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlexAuthorizedCallTest {
    private val plex = FakePlexTv { json("{}") }
    private val machine = ServerId("machine-1")
    private val oldToken = fake("server-old")
    private val newToken = fake("server-new")
    private var servedBy = machine
    private val probes = mutableListOf<ServerAddress>()
    private val refreshed = mutableListOf<Session>()
    private var fresh: (Session) -> Session? = { null }

    private val probe =
        AddressProbe { address ->
            probes += address
            ServerResult.Success(ResolvedServer(address, info(servedBy)))
        }
    private val calls =
        PlexAuthorizedCall(
            { plex.transport() },
            probe,
            AdapterLog.NONE,
            { session -> fresh(session).also { if (it != null) refreshed += it } },
        )

    @AfterTest
    fun close() = plex.close()

    private fun info(id: ServerId) = ServerInfo("Plex", id, ServerVersion(0, 0, 0), ServerKind.Plex)

    private fun session(
        token: String,
        address: ServerAddress = plex.address,
        id: ServerId = machine,
    ) = Session(UserId("u"), AccessToken(token), info(id), address, null, false)

    private fun <T> run(call: suspend () -> ServerResult<T>) = runBlocking { call() }

    private val endpoint = PlexEndpoint.sections()

    private fun image(bytes: ByteArray) =
        MockResponse
            .Builder()
            .code(200)
            .addHeader("Content-Type", "image/png")
            .body(Buffer().write(bytes))
            .build()

    @Test
    fun theServerTokenGoesInTheHeaderOnlyToTheSessionsOwnAddressAfterTheIdentityCheck() {
        val result = run { calls.send(session(oldToken), endpoint) }

        assertTrue(result is ServerResult.Success)
        val request = plex.log.single()
        assertEquals(oldToken, request.headers["X-Plex-Token"])
        assertTrue(oldToken !in request.url.toString())
        assertEquals(listOf(plex.address), probes)
    }

    @Test
    fun aServerThatIsNotTheOneThatIssuedTheTokenGetsNoRequestAtAll() {
        servedBy = ServerId("someone-else")

        val result = run { calls.send(session(oldToken), endpoint) }

        assertTrue((result as ServerResult.Failure).error is MediaServerError.ServerMismatch)
        assertTrue(plex.log.isEmpty())
    }

    @Test
    fun aCleartextAddressThatWasNotAcknowledgedGetsNoRequest() {
        val open = ServerAddress(Scheme.Http, "203.0.113.9", 32400)

        val result = run { calls.send(session(oldToken, open), endpoint) }

        assertTrue((result as ServerResult.Failure).error is MediaServerError.CleartextNotConfirmed)
        assertTrue(plex.log.isEmpty() && probes.isEmpty())
    }

    @Test
    fun a401RefreshesTheSessionOnceAndTriesAgainWithTheNewToken() {
        plex.reply = { if (plex.log.last().headers["X-Plex-Token"] == oldToken) status(401) else json("{}") }
        fresh = { session(newToken) }

        val result = run { calls.send(session(oldToken), endpoint) }

        assertTrue(result is ServerResult.Success)
        assertEquals(listOf(oldToken, newToken), plex.log.map { it.headers["X-Plex-Token"] })
        assertEquals(1, refreshed.size)
    }

    @Test
    fun theSessionTheCallerStillHoldsIsServedWithTheRefreshedTokenWithoutAskingAgain() {
        plex.reply = { if (plex.log.last().headers["X-Plex-Token"] == oldToken) status(401) else json("{}") }
        fresh = { session(newToken) }
        val held = session(oldToken)

        run { calls.send(held, endpoint) }
        val second = run { calls.send(held, endpoint) }

        assertTrue(second is ServerResult.Success)
        assertEquals(1, refreshed.size)
        assertEquals(newToken, plex.log.last().headers["X-Plex-Token"])
    }

    @Test
    fun noFreshSessionMeansSessionExpiredAfterOneRequest() {
        plex.reply = { status(401) }

        val result = run { calls.send(session(oldToken), endpoint) }

        assertTrue((result as ServerResult.Failure).error is MediaServerError.SessionExpired)
        assertEquals(1, plex.log.size)
    }

    @Test
    fun aSecondRefusalIsSessionExpiredAfterExactlyOneRefresh() {
        plex.reply = { status(401) }
        fresh = { session(newToken) }

        val result = run { calls.send(session(oldToken), endpoint) }

        assertTrue((result as ServerResult.Failure).error is MediaServerError.SessionExpired)
        assertEquals(2, plex.log.size)
        assertEquals(1, refreshed.size)
    }

    @Test
    fun aRefreshThatNamesAnotherServerIsNeverUsed() {
        plex.reply = { status(401) }
        fresh = { session(newToken, id = ServerId("another")) }

        val result = run { calls.send(session(oldToken), endpoint) }

        assertTrue((result as ServerResult.Failure).error is MediaServerError.SessionExpired)
        assertEquals(1, plex.log.size)
    }

    @Test
    fun aRefreshAtAnotherAddressOfTheSameServerIsNeverUsed() {
        plex.reply = { status(401) }
        fresh = { session(newToken, ServerAddress(Scheme.Http, "127.0.0.1", 1)) }

        val result = run { calls.send(session(oldToken), endpoint) }

        assertTrue((result as ServerResult.Failure).error is MediaServerError.SessionExpired)
        assertEquals(1, plex.log.size)
    }

    @Test
    fun theHeldOldSessionIsClearedOnceItsRefreshWorked() {
        plex.reply = { if (plex.log.last().headers["X-Plex-Token"] == oldToken) status(401) else json("{}") }
        fresh = { session(newToken) }
        val held = session(oldToken)
        run { calls.send(held, endpoint) }

        assertTrue(calls.isCleared(held))
        // The refreshed token was bound by its own identity check, not carried over from the refused one.
        assertEquals(2, probes.size)
    }

    @Test
    fun aRefusedRefreshIsNotKeptForTheNextCall() {
        plex.reply = { status(401) }
        fresh = { session(newToken) }
        val held = session(oldToken)

        run { calls.send(held, endpoint) }
        run { calls.send(held, endpoint) }

        assertEquals(listOf(oldToken, newToken, oldToken, newToken), plex.log.map { it.headers["X-Plex-Token"] })
    }

    @Test
    fun anImageIsReturnedOnlyWhenTheServerSaysItIsOne() {
        val png = byteArrayOf(1, 2, 3)
        plex.reply = {
            MockResponse
                .Builder()
                .code(200)
                .addHeader("Content-Type", "image/png")
                .body(Buffer().write(png))
                .build()
        }
        val image = run { calls.sendImage(session(oldToken), PlexEndpoint.metadata(ItemId("9"))) }
        assertContentEquals(png, (image as ServerResult.Success).value)

        plex.reply = { json("{}") }
        val notImage = run { calls.sendImage(session(oldToken), PlexEndpoint.metadata(ItemId("9"))) }
        assertTrue((notImage as ServerResult.Failure).error is MediaServerError.ServerError)
    }

    @Test
    fun anImageOverTheSizeCapIsAServerErrorAndNothingIsKept() {
        val tooBig = ByteArray(MediaServer.MAX_LOGO_BYTES + 1)
        plex.reply = {
            MockResponse
                .Builder()
                .code(200)
                .addHeader("Content-Type", "image/png")
                .body(Buffer().write(tooBig))
                .build()
        }

        val image = run { calls.sendImage(session(oldToken), PlexEndpoint.metadata(ItemId("9"))) }

        assertTrue((image as ServerResult.Failure).error is MediaServerError.ServerError)
    }
}

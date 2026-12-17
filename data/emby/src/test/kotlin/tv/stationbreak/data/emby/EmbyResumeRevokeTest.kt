// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.SecretAccess
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/**
 * `resume` (a token-validating `GET /emby/Users/{id}`, no `Users/Me` in the docs; verified by the contract suite)
 * and `revoke` (`POST /emby/Sessions/Logout`), with the cleartext and server-binding gates copied from data:jellyfin.
 */
@OptIn(SecretAccess::class)
class EmbyResumeRevokeTest {
    private val emby = FakeEmby()
    private val adapter = testAdapter()
    private val token = fake("token")

    @AfterTest
    fun tearDown() = emby.close()

    private fun stored(
        serverId: String = SERVER_ID,
        address: tv.stationbreak.core.model.ServerAddress = emby.address,
        ack: CleartextAcknowledgement? = null,
    ) = StoredSession(UserId("user1"), AccessToken(token), ServerId(serverId), address, ack, ServerKind.Emby)

    private fun resume(stored: StoredSession) = runBlocking { adapter.resume(stored) }

    @Test
    fun aValidTokenResumesWithTheTokenInXEmbyTokenOnlyAndTheAdminFlag() {
        emby.on("GET", "/emby/Users/user1") { emby.json("{\"Id\":\"user1\",\"Policy\":{\"IsAdministrator\":true}}") }
        val session = resume(stored()).getOrNull()!!
        assertTrue(session.isAdministrator)
        assertEquals(ServerKind.Emby, session.server.kind)
        val sent = emby.requests("/emby/Users/user1").single()
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertEquals(1, sent.headers.values("X-Emby-Token").size)
        assertFalse(token in sent.headers["X-Emby-Authorization"]!!)
        assertNull(sent.headers["Authorization"])
        assertNull(sent.url.query)
    }

    @Test
    fun anExpiredTokenIsSessionExpired() {
        emby.on("GET", "/emby/Users/user1") { emby.status(401) }
        assertIs<MediaServerError.SessionExpired>(resume(stored()).errorOrNull())
    }

    @Test
    fun aDifferentServerIdIsAMismatchAndNoTokenIsSent() {
        assertIs<MediaServerError.ServerMismatch>(resume(stored(serverId = "someone-else")).errorOrNull())
        assertTrue(emby.requests("/emby/Users/user1").isEmpty())
    }

    @Test
    fun aUserIdWithASlashCannotAddAPathSegment() {
        emby.on("GET", "/emby/Users/a%2Fb") { emby.json("{\"Id\":\"a/b\"}") }
        val odd = stored().copy(userId = UserId("a/b"))
        assertIs<ServerResult.Success<*>>(resume(odd))
    }

    @Test
    fun cleartextNeedsItsAcknowledgementBeforeAnythingIsSent() {
        val address = emby.fallbackAddress
        assertIs<MediaServerError.CleartextNotConfirmed>(resume(stored(address = address)).errorOrNull())
        val other = CleartextAcknowledgement(address.copy(port = address.port + 1))
        assertIs<MediaServerError.CleartextNotConfirmed>(resume(stored(address = address, ack = other)).errorOrNull())
        assertIs<MediaServerError.CleartextNotConfirmed>(
            runBlocking { adapter.revoke(testSession(address, token)) }.errorOrNull(),
        )
        assertEquals(0, emby.log.size)
    }

    @Test
    fun theRightAcknowledgementResumes() {
        emby.on("GET", "/emby/Users/user1") { emby.json("{\"Id\":\"user1\"}") }
        val address = emby.fallbackAddress
        val ack = CleartextAcknowledgement(address)
        assertEquals(ack, resume(stored(address = address, ack = ack)).getOrNull()!!.acknowledgement)
    }

    @Test
    fun aSessionNotIssuedHereIsVerifiedAgainstTheServerBeforeTheTokenGoes() {
        emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo(id = "another-server")) }
        val error = runBlocking { adapter.revoke(testSession(emby.address, token)) }.errorOrNull()
        assertIs<MediaServerError.ServerMismatch>(error)
        assertTrue(emby.requests("/emby/Sessions/Logout").isEmpty())
    }

    @Test
    fun aTokenBoundToOneAddressIsNeverReboundToAnother() {
        emby.on("GET", "/emby/Users/user1") { emby.json("{\"Id\":\"user1\"}") }
        resume(stored())
        val elsewhere = testSession(emby.address.copy(host = "localhost"), token)
        assertIs<MediaServerError.ServerMismatch>(runBlocking { adapter.revoke(elsewhere) }.errorOrNull())
    }

    @Test
    fun revokePostsToSessionsLogoutWithTheToken() {
        emby.on("POST", "/emby/Sessions/Logout") { emby.status(204) }
        assertEquals(ServerResult.Success(Unit), runBlocking { adapter.revoke(testSession(emby.address, token)) })
        val sent = emby.requests("/emby/Sessions/Logout").single()
        assertEquals("POST", sent.method)
        assertEquals(token, sent.headers["X-Emby-Token"])
    }

    @Test
    fun revokeSwallowsEveryFailureAndAnAlreadyRejectedTokenCountsAsRevoked() {
        val session = testSession(emby.address, token)
        emby.on("POST", "/emby/Sessions/Logout") { emby.status(401) }
        assertEquals(ServerResult.Success(Unit), runBlocking { adapter.revoke(session) })
        emby.on("POST", "/emby/Sessions/Logout") { emby.status(500) }
        assertIs<MediaServerError.ServerError>(runBlocking { adapter.revoke(session) }.errorOrNull())
        emby.on("POST", "/emby/Sessions/Logout") { emby.redirect("http://127.0.0.1:1/") }
        assertIs<MediaServerError.Redirected>(runBlocking { adapter.revoke(session) }.errorOrNull())
    }

    @Test
    fun aSlowServerIsATimeoutWithinTheShortLimit() {
        emby.on("POST", "/emby/Sessions/Logout") {
            emby
                .status(204)
                .newBuilder()
                .headersDelay(5, TimeUnit.SECONDS)
                .build()
        }
        val quick = testAdapter(tuning = QUICK.copy(revokeTimeout = 300.milliseconds))
        assertIs<MediaServerError.Timeout>(runBlocking { quick.revoke(testSession(emby.address, token)) }.errorOrNull())
    }

    @Test
    fun anUnreachableServerDoesNotThrow() {
        val dead = testSession(emby.address, token)
        emby.close()
        assertIs<MediaServerError>(runBlocking { adapter.revoke(dead) }.errorOrNull())
    }

    @Test
    fun aStoredTokenTheHeadersCannotCarryIsNeverSentOrEchoed() {
        val logged = java.util.concurrent.CopyOnWriteArrayList<String>()
        val logging = testAdapter(log = { logged += it })
        for (bad in listOf("t\n", "tö", "t u")) {
            val error = runBlocking { logging.resume(stored().copy(token = AccessToken(bad))) }.errorOrNull()
            assertIs<MediaServerError.SessionExpired>(error, bad)
            assertFalse("tö" in error.toString())
        }
        assertTrue(emby.requests("/emby/Users/user1").isEmpty())
        assertTrue(logged.none { "tö" in it })
    }

    @Test
    fun aProfileOfAnotherUserFailsTheResume() {
        emby.on("GET", "/emby/Users/user1") { emby.json("{\"Id\":\"someone-else\"}") }
        assertIs<MediaServerError.ServerMismatch>(resume(stored()).errorOrNull())
    }

    private fun probes() = emby.requests("/emby/System/Info/Public").size

    private fun revokeProbes(): Int {
        emby.on("POST", "/emby/Sessions/Logout") { emby.status(204) }
        val before = probes()
        runBlocking { adapter.revoke(testSession(emby.address, token)) }
        return probes() - before
    }

    @Test
    fun aResumeThatFailsItsProfileCheckLeavesTheTokenUnbound() {
        val answers =
            mapOf(
                "another user" to { emby.json("{\"Id\":\"someone-else\"}") },
                "unparseable" to { emby.json("not json") },
                "5xx" to { emby.status(500) },
            )
        for ((name, answer) in answers) {
            emby.on("GET", "/emby/Users/user1") { answer() }
            assertIs<MediaServerError>(resume(stored()).errorOrNull(), name)
            assertEquals(1, revokeProbes(), name)
        }
    }

    @Test
    fun aSuccessfulResumeLeavesTheSessionBound() {
        emby.on("GET", "/emby/Users/user1") { emby.json("{\"Id\":\"user1\",\"Policy\":{\"IsAdministrator\":true}}") }
        assertTrue(resume(stored()).getOrNull()!!.isAdministrator)
        assertEquals(0, revokeProbes())
    }

    @Test
    fun theInterceptorTurnsAnUnbuildableHeaderIntoAnIoErrorWithoutTheToken() {
        val secret = "tö-" + fake("x")
        val interceptor = EmbyAuthInterceptor(EmbyAuthHeaders(TEST_IDENTITY))
        val request =
            okhttp3.Request
                .Builder()
                .url(emby.server.url("/x"))
                .tag(EmbyAuthTag::class.java, EmbyAuthTag("d", AccessToken(secret)))
                .build()
        val client =
            okhttp3.OkHttpClient
                .Builder()
                .addInterceptor(interceptor)
                .build()
        val error = runCatching { client.newCall(request).execute() }.exceptionOrNull()
        assertIs<java.io.IOException>(error)
        assertFalse(secret in error.toString())
        assertEquals(null, error.cause)
    }
}

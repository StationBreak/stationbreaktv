// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The player's media requests to an Emby server: the token goes as a header to the session's own server only, never in
 * a URL, never to another host, never for a session that is not an Emby one or is not cleared to carry it.
 */
class EmbyMediaCallFactoryTest {
    private val emby = FakeEmby()
    private val other = FakeEmby()
    private val token = fake("token")
    private val adapter = testAdapter()

    @AfterTest
    fun tearDown() {
        emby.close()
        other.close()
    }

    /** A session the adapter has bound to the fake server (a resume confirms the token there). */
    private fun bound(): Session {
        emby.on("GET", "/emby/Users/user1") { emby.json("{\"Id\":\"user1\",\"Policy\":{\"IsAdministrator\":false}}") }
        val stored =
            StoredSession(UserId("user1"), AccessToken(token), ServerId(SERVER_ID), emby.address, null, ServerKind.Emby)
        return runBlocking { adapter.resume(stored) }.getOrNull()!!
    }

    private fun send(
        session: Session?,
        build: Request.Builder,
    ): okhttp3.Response = adapter.mediaCallFactory { session }.newCall(build.build()).execute()

    private fun get(url: okhttp3.HttpUrl) = Request.Builder().url(url)

    /** The fake's URL on the loopback address the sessions use (MockWebServer says `localhost`). */
    private fun FakeEmby.at(path: String) =
        server
            .url(path)
            .newBuilder()
            .host(LOOPBACK)
            .build()

    private fun serveOk(fake: FakeEmby) = fake.on("GET", "/emby/videos/1/master.m3u8") { fake.json("ok") }

    @Test
    fun theTokenTravelsAsAHeaderToTheSessionsOwnServer() {
        serveOk(emby)
        send(bound(), get(emby.at("/emby/videos/1/master.m3u8"))).close()
        val sent = emby.requests("/emby/videos/1/master.m3u8").single()
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertNull(sent.headers["Authorization"])
        assertNull(sent.url.query)
    }

    @Test
    fun aTokenQueryParameterIsRemovedAndTheTokenStillTravelsAsAHeader() {
        serveOk(emby)
        send(bound(), get(emby.at("/emby/videos/1/master.m3u8?PlaySessionId=P1&api_key=leak&ApiKey=leak2"))).close()
        val sent = emby.requests("/emby/videos/1/master.m3u8").single()
        assertEquals("PlaySessionId=P1", sent.url.query)
        assertEquals(token, sent.headers["X-Emby-Token"])
    }

    @Test
    fun aRequestToAnotherHostCarriesNoCredentialAndLosesAnyTokenParameter() {
        serveOk(other)
        send(bound(), get(other.at("/emby/videos/1/master.m3u8?api_key=leak"))).close()
        val sent = other.requests("/emby/videos/1/master.m3u8").single()
        assertNull(sent.headers["X-Emby-Token"])
        assertNull(sent.headers["X-Emby-Authorization"])
        assertNull(sent.url.query)
    }

    @Test
    fun noCredentialWithoutASessionForAJellyfinSessionOrAnUnboundToken() {
        serveOk(emby)
        val url = emby.at("/emby/videos/1/master.m3u8")
        val session = bound()
        send(null, get(url)).close()
        send(session.copy(server = session.server.copy(kind = ServerKind.Jellyfin)), get(url)).close()
        send(testSession(emby.address, token = fake("never-bound")), get(url)).close()
        emby.requests("/emby/videos/1/master.m3u8").forEach {
            assertNull(it.headers["X-Emby-Token"])
        }
        assertEquals(3, emby.requests("/emby/videos/1/master.m3u8").size)
    }

    @Test
    fun onlyAPlainReadOfACleanPathCarriesTheToken() {
        emby.on("POST", "/emby/videos/1/master.m3u8") { emby.json("ok") }
        serveOk(emby)
        emby.on("GET", "/emby/videos/1%2f..%2fx") { emby.json("ok") }
        val session = bound()
        val body = "x".toRequestBody("text/plain".toMediaType())
        send(session, Request.Builder().url(emby.at("/emby/videos/1/master.m3u8")).post(body)).close()
        send(session, get(emby.at("/emby/videos/1%2f..%2fx"))).close()
        assertTrue(emby.log.none { it.headers["X-Emby-Token"] != null && it.url.encodedPath != "/emby/Users/user1" })
    }

    @Test
    fun aCredentialTheCallerSuppliedIsDropped() {
        serveOk(other)
        val request =
            get(other.at("/emby/videos/1/master.m3u8"))
                .header("X-Emby-Token", "caller")
                .header("Authorization", "caller")
                .header("X-Emby-Authorization", "caller")
        send(bound(), request).close()
        val sent = other.requests("/emby/videos/1/master.m3u8").single()
        assertNull(sent.headers["X-Emby-Token"])
        assertNull(sent.headers["Authorization"])
        assertNull(sent.headers["X-Emby-Authorization"])
    }

    @Test
    fun aRedirectIsNotFollowedSoTheTokenCannotLeaveTheServer() {
        emby.on("GET", "/emby/videos/1/master.m3u8") { emby.redirect(other.at("/steal").toString()) }
        other.on("GET", "/steal") { other.json("ok") }
        send(bound(), get(emby.at("/emby/videos/1/master.m3u8"))).use { assertEquals(302, it.code) }
        assertTrue(other.log.isEmpty())
    }
}

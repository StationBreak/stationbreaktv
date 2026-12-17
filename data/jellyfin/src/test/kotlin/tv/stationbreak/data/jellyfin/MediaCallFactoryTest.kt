// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.data.net.KindRoutedMediaCalls
import tv.stationbreak.data.net.ProbeTimeouts
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Answers every call itself and keeps what each carried when it got here: the `Authorization` header and the URL. */
private class Recorder : Interceptor {
    val seen = CopyOnWriteArrayList<Pair<String, String?>>()

    /** Off while the test signs in against the real fake server; on, nothing leaves the process. */
    @Volatile
    var armed = false

    /** The status every armed call is answered with. */
    @Volatile
    var code = 200

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!armed) return chain.proceed(request)
        seen += request.url.toString() to request.header("Authorization")
        return Response
            .Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body("".toResponseBody())
            .build()
    }
}

class MediaCallFactoryTest {
    private val jellyfin = FakeJellyfin()
    private val recorder = Recorder()
    private val token = fake("token")

    @AfterTest
    fun tearDown() = jellyfin.close()

    private fun adapter() = testAdapter(tuning = AdapterTuning(ProbeTimeouts(), listOf(recorder)))

    /** A session this adapter issued, so it is bound to its server. */
    private fun signedIn(
        adapter: JellyfinMediaServer,
        address: ServerAddress = jellyfin.address,
        acknowledgement: CleartextAcknowledgement? = null,
    ): Session {
        jellyfin.on("POST", "/Users/AuthenticateByName") { jellyfin.json(authResult(token)) }
        return runBlocking {
            adapter.signIn(SignInRequest(address, "alice", "pw".toCharArray(), acknowledgement)).getOrNull()!!
        }.also {
            recorder.seen.clear()
            recorder.armed = true
        }
    }

    private fun Call.Factory.get(url: String): String? {
        newCall(Request.Builder().url(url).build()).execute().close()
        return recorder.seen.last().second
    }

    private val origin get() = "http://127.0.0.1:${jellyfin.server.port}"

    @Test
    fun theHeaderGoesToTheSessionOriginAndBasePath() {
        val adapter = adapter()
        val session = signedIn(adapter, jellyfin.address.copy(subpath = "/media/jf"))
        val factory = adapter.mediaCallFactory { session }

        val header = factory.get("$origin/media/jf/Videos/i1/master.m3u8?x=1")

        assertTrue(header!!.contains("Token=\"$token\""), header)
        assertTrue(header.contains("DeviceId=\"$TEST_DEVICE_ID\""), header)
        assertNotNull(factory.get("$origin/media/jf"))
    }

    // Why the app must share one adapter (R24): a session another adapter signed in is not bound here.
    @Test
    fun aSessionAnotherAdapterSignedInCarriesNoHeader() {
        val signer = adapter()
        val session = signedIn(signer)
        assertNotNull(signer.mediaCallFactory { session }.get("$origin/Videos/i1/master.m3u8"), "same adapter")
        assertNull(adapter().mediaCallFactory { session }.get("$origin/Videos/i1/master.m3u8"), "another adapter")
    }

    @Test
    fun theHeaderNeverGoesToAnotherOrigin() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        assertNull(factory.get("http://localhost:${jellyfin.server.port}/Videos/i1/master.m3u8"), "host")
        assertNull(factory.get("http://127.0.0.1:${jellyfin.server.port + 1}/Videos/i1/master.m3u8"), "port")
        assertNull(factory.get("https://127.0.0.1:${jellyfin.server.port}/Videos/i1/master.m3u8"), "scheme")
        assertNull(factory.get("http://127.0.0.1.evil.example:${jellyfin.server.port}/x"), "lookalike host")
        assertNull(factory.get("http://127.0.0.1:${jellyfin.server.port}@evil.example/x"), "userinfo")
    }

    @Test
    fun theHeaderNeverGoesToAnotherPathOnTheSameOrigin() {
        val adapter = adapter()
        val session = signedIn(adapter, jellyfin.address.copy(subpath = "/media/jf"))
        val factory = adapter.mediaCallFactory { session }

        assertNull(factory.get("$origin/Videos/i1/master.m3u8"), "root")
        assertNull(factory.get("$origin/media/jf2/Videos/i1/master.m3u8"), "sibling prefix")
        assertNull(factory.get("$origin/media/jf/../other/x"), "dot segments")
        assertNull(factory.get("$origin/media/%2e%2e/other/x"), "encoded dot segments")
    }

    @Test
    fun aCallerSuppliedAuthorizationNeverTravelsOn() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        factory
            .newCall(
                Request
                    .Builder()
                    .url("http://localhost:${jellyfin.server.port}/x")
                    .header("Authorization", "x")
                    .build(),
            ).execute()
            .close()

        assertNull(recorder.seen.last().second)
    }

    @Test
    fun anUnacknowledgedCleartextSessionGetsNoHeader() {
        val adapter = adapter()
        val address = jellyfin.fallbackAddress
        val acknowledged = signedIn(adapter, address, CleartextAcknowledgement(address))
        val factory = adapter.mediaCallFactory { acknowledged.copy(acknowledgement = null) }

        assertNull(factory.get("$origin/Videos/i1/master.m3u8"))
        assertNotNull(adapter.mediaCallFactory { acknowledged }.get("$origin/Videos/i1/master.m3u8"))
    }

    @Test
    fun afterRevokeTheSessionIsNoLongerCleared() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }
        assertNotNull(factory.get("$origin/Videos/i1/master.m3u8"))
        assertTrue(adapter.calls.isCleared(session))

        runBlocking { adapter.revoke(session) }

        assertFalse(adapter.calls.isCleared(session))
        // The caller's lambda still hands out the dead session; the binding alone keeps the header off.
        assertNull(factory.get("$origin/Videos/i1/master.m3u8"))
    }

    @Test
    fun aFailedRevokeForgetsTheBindingToo() {
        val adapter = adapter()
        val session = signedIn(adapter)
        recorder.code = 500

        runBlocking { adapter.revoke(session) }

        assertFalse(adapter.calls.isCleared(session))
    }

    @Test
    fun aSessionExpiredResultForgetsTheBinding() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }
        recorder.code = 401

        runBlocking { adapter.libraries(session) }
        recorder.code = 200

        assertFalse(adapter.calls.isCleared(session))
        assertNull(factory.get("$origin/Videos/i1/master.m3u8"))
    }

    @Test
    fun otherFailuresKeepTheBinding() {
        val adapter = adapter()
        val session = signedIn(adapter)
        recorder.code = 500

        runBlocking { adapter.libraries(session) }

        assertTrue(adapter.calls.isCleared(session))
    }

    // The player's routed factory: a token this adapter issued still gets no header once the session says another kind.
    @Test
    fun theRoutedFactoryGivesTheHeaderOnlyToAJellyfinSession() {
        val adapter = adapter()
        val session = signedIn(adapter)
        var current: Session? = session
        val routed = KindRoutedMediaCalls(mapOf(ServerKind.Jellyfin to adapter), ServerKind.Jellyfin) { current }
        val url = "$origin/Videos/i1/master.m3u8"

        assertTrue(routed.get(url)!!.contains("Token=\"$token\""))
        current = session.copy(server = session.server.copy(kind = ServerKind.Emby))
        assertNull(routed.get(url), "another kind's session")
        current = null
        assertNull(routed.get(url), "no session")
    }

    // Defence in depth: the factory itself, with no router in front of it, refuses a cleared session of another kind.
    @Test
    fun aClearedSessionOfAnotherKindGetsNoHeaderButTheRequestGoesThrough() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val emby = session.copy(server = session.server.copy(kind = ServerKind.Emby))
        assertTrue(adapter.calls.isCleared(emby), "cleared: the binding does not cover the kind")
        val url = "$origin/Videos/i1/master.m3u8"

        assertNull(adapter.mediaCallFactory { emby }.get(url))
        assertEquals(url, recorder.seen.last().first)
        assertNotNull(adapter.mediaCallFactory { session }.get(url), "the Jellyfin session still gets it")
    }

    @Test
    fun anUnboundSessionGetsNoHeader() {
        val adapter = adapter()
        recorder.armed = true
        val foreign = testSession(jellyfin.address, token)

        assertNull(adapter.mediaCallFactory { foreign }.get("$origin/Videos/i1/master.m3u8"))
        assertNull(adapter.mediaCallFactory { null }.get("$origin/Videos/i1/master.m3u8"))
    }

    @Test
    fun theSessionIsResolvedPerRequest() {
        val adapter = adapter()
        val session = signedIn(adapter)
        var current: Session? = null
        val factory = adapter.mediaCallFactory { current }

        assertNull(factory.get("$origin/Videos/i1/master.m3u8"))
        current = session
        assertNotNull(factory.get("$origin/Videos/i1/master.m3u8"))
        current = null
        assertNull(factory.get("$origin/Videos/i1/master.m3u8"))
    }

    @Test
    fun aRedirectIsNotFollowed() {
        val plain = testAdapter()
        val session = signedIn(plain)
        jellyfin.on("GET", "/Videos/i1/master.m3u8") { jellyfin.redirect("http://127.0.0.1:1/elsewhere") }

        val request = Request.Builder().url("$origin/Videos/i1/master.m3u8").build()
        val response = plain.mediaCallFactory { session }.newCall(request).execute()

        response.use { assertEquals(302, it.code) }
        assertEquals(1, jellyfin.requests("/Videos/i1/master.m3u8").size)
    }

    private fun Call.Factory.send(request: Request): String? {
        newCall(request).execute().close()
        return recorder.seen.last().second
    }

    @Test
    fun anApiKeyInTheQueryIsStrippedOnTheSessionOrigin() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        val header = factory.get("$origin/Videos/i1/main.m3u8?api_key=SECRET&a=1&ApiKey=SECRET&APIKEY=SECRET&API_KEY=S")

        assertNotNull(header)
        assertEquals("$origin/Videos/i1/main.m3u8?a=1", recorder.seen.last().first)
    }

    @Test
    fun anApiKeyInTheQueryIsStrippedOnAnotherOriginToo() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        val header = factory.get("http://localhost:${jellyfin.server.port}/x.ts?ApiKey=SECRET&api_key=SECRET&b=2")

        assertNull(header)
        assertEquals("http://localhost:${jellyfin.server.port}/x.ts?b=2", recorder.seen.last().first)
    }

    // #898: a value that stays keeps its raw bytes, so a CDN or proxy URL signed over the query still validates.
    @Test
    fun keptQueryValuesKeepTheirRawBytesWhenATokenIsStripped() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }
        val kept = "Signature=a%2Cb,c/d:e&p=1+2&bad=%zz&x=%41"

        factory.get("$origin/x.ts?$kept&api_key=SECRET&e=")

        assertEquals("$origin/x.ts?$kept&e=", recorder.seen.last().first)
    }

    @Test
    fun aPercentEncodedTokenNameIsStrippedToo() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        factory.get("$origin/x.ts?api%5Fkey=SECRET&a=1&Api%4Bey=SECRET&X-Emby-Token=SECRET&x%2Demby-TOKEN=S&b=2")

        assertEquals("$origin/x.ts?a=1&b=2", recorder.seen.last().first)
    }

    @Test
    fun emptyPairsAndBareNamesStayWhereTheyWere() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        factory.get("$origin/x.ts?a=1&&api_key=SECRET&flag&=v&")

        assertEquals("$origin/x.ts?a=1&&flag&=v&", recorder.seen.last().first)
    }

    @Test
    fun aQueryWithNoTokenIsSentAsItCame() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }
        val url = "$origin/x.ts?Signature=a%2Cb,c/d:e&p=1+2&bad=%zz&x=%41"

        factory.get(url)

        assertEquals(url, recorder.seen.last().first)
    }

    @Test
    fun aQueryOfOnlyTokensLeavesNoQuery() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        factory.get("$origin/x.ts?api_key=SECRET&ApiKey=SECRET")

        assertEquals("$origin/x.ts", recorder.seen.last().first)
    }

    @Test
    fun anEncodedSeparatorInThePathGetsNoHeader() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        assertNull(factory.get("$origin/Videos/i1%2fx/master.m3u8"), "%2f")
        assertNull(factory.get("$origin/Videos/i1%2Fx/master.m3u8"), "%2F")
        assertNull(factory.get("$origin/Videos/i1%5cx/master.m3u8"), "%5c")
        assertNull(factory.get("$origin/Videos/i1%5Cx/master.m3u8"), "%5C")
        assertNotNull(factory.get("$origin/Videos/i1%20x/master.m3u8"), "other escapes are fine")
    }

    private fun Call.Factory.sendAs(method: String): String? {
        val body = if (method == "GET" || method == "HEAD" || method == "DELETE") null else "x".toRequestBody()
        return send(
            Request
                .Builder()
                .url("$origin/Videos/i1/master.m3u8")
                .method(method, body)
                .build(),
        )
    }

    @Test
    fun onlyGetAndHeadCarryTheHeader() {
        val adapter = adapter()
        val session = signedIn(adapter)
        val factory = adapter.mediaCallFactory { session }

        for (method in listOf("GET", "HEAD")) assertNotNull(factory.sendAs(method), method)
        for (method in listOf("POST", "PUT", "DELETE", "PATCH")) assertNull(factory.sendAs(method), method)
    }

    @Test
    fun theMediaClientHasNoCallTimeoutAndAThirtySecondRead() {
        val clients = adapter().clients
        val media = clients.media
        val credentialed = clients.credentialed

        assertEquals(0, media.callTimeoutMillis)
        assertEquals(30_000, media.readTimeoutMillis)
        assertFalse(media.followRedirects)
        assertFalse(media.followSslRedirects)
        assertEquals(credentialed.interceptors.map { it::class }, media.interceptors.map { it::class })
        assertEquals(credentialed.connectionSpecs, media.connectionSpecs)
        assertEquals(credentialed.connectTimeoutMillis, media.connectTimeoutMillis)
        assertEquals(credentialed.hostnameVerifier, media.hostnameVerifier)
        assertEquals(credentialed.certificatePinner, media.certificatePinner)
        assertTrue(credentialed.callTimeoutMillis > 0, "the API client keeps its call timeout")
    }
}

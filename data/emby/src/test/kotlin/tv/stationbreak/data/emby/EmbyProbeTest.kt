// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import java.net.ConnectException
import java.net.InetAddress
import javax.net.ssl.SSLHandshakeException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The credential-free probe of `/emby/System/Info/Public`. Every Emby fact here is from public docs and UNVERIFIED
 * against a real server; the names and ids are invented.
 */
private val CREDENTIAL_HEADERS = setOf("authorization", "x-emby-authorization", "x-emby-token", "cookie")

class EmbyProbeTest {
    private val closeables = mutableListOf<AutoCloseable>()

    @AfterTest
    fun tearDown() = closeables.reversed().forEach { it.close() }

    private fun fake() = FakeEmby().also { closeables += it }

    private fun connect(
        emby: FakeEmby,
        client: OkHttpClient = OkHttpClient(),
    ) = runBlocking { testAdapter(client).connect(emby.address, null) }

    @Test
    fun theProbeAsksTheEmbyPublicInfoWithNoCredentialAndReportsAnEmbyServer() {
        val emby = fake()
        val resolved = connect(emby).getOrNull()!!
        assertEquals(ServerKind.Emby, resolved.server.kind)
        assertEquals("Home Emby", resolved.server.name)
        assertEquals(SERVER_ID, resolved.server.id.value)
        assertEquals(ServerVersion(4, 9, 3), resolved.server.version)
        assertEquals(emby.address, resolved.address)
        val sent = emby.requests("/emby/System/Info/Public").single()
        assertEquals("GET", sent.method)
        for (name in sent.headers.names()) {
            assertTrue(name.lowercase() !in CREDENTIAL_HEADERS, name)
        }
        assertNull(sent.url.query)
    }

    @Test
    fun aProductNameIsUsedOnlyIfPresent() {
        // UNVERIFIED: the docs list no ProductName for Emby; one that is there must say Emby.
        val emby = fake()
        emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo(extra = ",\"ProductName\":\"Emby Server\"")) }
        assertEquals(ServerKind.Emby, connect(emby).getOrNull()!!.server.kind)
        emby.on("GET", "/emby/System/Info/Public") {
            emby.json(publicInfo(extra = ",\"ProductName\":\"Jellyfin Server\""))
        }
        assertIs<MediaServerError.NotAMediaServer>(connect(emby).errorOrNull())
    }

    @Test
    fun aJellyfinAnswerUnderEmbyIsNotEmbyByVersion() {
        // UNVERIFIED: a Jellyfin server also answers under /emby; Emby is 4.x and Jellyfin 10.x or 12.x.
        val emby = fake()
        for (version in listOf("10.10.7", "12.0.0", "12.4.1")) {
            emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo(version = version)) }
            assertIs<MediaServerError.NotAMediaServer>(connect(emby).errorOrNull(), version)
        }
    }

    @Test
    fun aVersionBelowTheMinimumIsUnsupportedAndTheMinimumItselfIsAccepted() {
        val emby = fake()
        emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo(version = "4.7.14.0")) }
        val error = connect(emby).errorOrNull()
        assertEquals(
            MediaServerError.UnsupportedVersion(ServerVersion(4, 7, 14), EmbyProbeChecks.MIN_VERSION.major),
            error,
        )
        emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo(version = "3.9.0.0")) }
        assertIs<MediaServerError.UnsupportedVersion>(connect(emby).errorOrNull())
        emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo(version = "4.8.0.0")) }
        assertIs<ServerResult.Success<ResolvedServer>>(connect(emby))
    }

    @Test
    fun anAnswerThatIsNotThePublicInfoIsNotAMediaServer() {
        val emby = fake()
        for (body in listOf("{}", "not json", "[]", publicInfo(id = " "), publicInfo(version = "x"))) {
            emby.on("GET", "/emby/System/Info/Public") { emby.json(body) }
            assertIs<MediaServerError.NotAMediaServer>(connect(emby).errorOrNull(), body)
        }
        emby.on("GET", "/emby/System/Info/Public") { emby.status(404) }
        assertIs<MediaServerError.NotAMediaServer>(connect(emby).errorOrNull())
    }

    @Test
    fun anAnswerOverTheSizeLimitIsRefusedBeforeItIsParsed() {
        val emby = fake()
        val padding = " ".repeat(EmbyProbeChecks.MAX_BODY_BYTES)
        emby.on("GET", "/emby/System/Info/Public") { emby.json(publicInfo() + padding) }
        assertIs<MediaServerError.NotAMediaServer>(connect(emby).errorOrNull())
    }

    @Test
    fun aServerErrorIsAServerError() {
        val emby = fake()
        emby.on("GET", "/emby/System/Info/Public") { emby.status(500) }
        assertIs<MediaServerError.ServerError>(connect(emby).errorOrNull())
    }

    // Redirects: only the same endpoint of the same server, at most MAX_REDIRECTS (RedirectPolicy).

    private fun loopback(): MockWebServer {
        val server = MockWebServer()
        server.start(InetAddress.getByName(LOOPBACK), 0)
        return server.also { closeables += it }
    }

    private fun MockWebServer.endpoint() = "http://$LOOPBACK:$port/emby/System/Info/Public"

    private fun redirect(location: String) =
        MockResponse
            .Builder()
            .code(302)
            .addHeader("Location", location)
            .build()

    private fun ok() =
        MockResponse
            .Builder()
            .code(200)
            .body(publicInfo())
            .build()

    private fun probe(server: MockWebServer) =
        runBlocking { testAdapter().connect(ServerAddress(Scheme.Http, LOOPBACK, server.port), null) }

    @Test
    fun aRedirectToTheSameEndpointIsFollowed() {
        val server = loopback()
        server.enqueue(redirect(server.endpoint()))
        server.enqueue(ok())
        assertEquals(ServerKind.Emby, probe(server).getOrNull()!!.server.kind)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun aRedirectToAnotherHostOrPathIsRefused() {
        for (target in listOf("http://203.0.113.9/emby/System/Info/Public", "/portal/login")) {
            val server = loopback()
            val location = if (target.startsWith("http")) target else "http://$LOOPBACK:${server.port}$target"
            server.enqueue(redirect(location))
            assertIs<MediaServerError.Redirected>(probe(server).errorOrNull(), target)
            assertEquals(1, server.requestCount)
        }
    }

    @Test
    fun aRedirectWithNoLocationIsRefused() {
        val server = loopback()
        server.enqueue(MockResponse.Builder().code(302).build())
        assertIs<MediaServerError.Redirected>(probe(server).errorOrNull())
    }

    @Test
    fun atMostFiveRedirectsAreFollowed() {
        val five = loopback()
        repeat(5) { five.enqueue(redirect(five.endpoint())) }
        five.enqueue(ok())
        assertIs<ServerResult.Success<ResolvedServer>>(probe(five))

        val six = loopback()
        repeat(6) { six.enqueue(redirect(six.endpoint())) }
        six.enqueue(ok())
        assertIs<MediaServerError.Redirected>(probe(six).errorOrNull())
        assertEquals(6, six.requestCount)
    }

    // https then http, as data:jellyfin's SchemeResolver: http only after a refusal, never after a TLS failure.

    private fun discover(
        server: MockWebServer,
        scheme: SchemeLog,
        input: String = "$LOOPBACK:${server.port}",
    ) = runBlocking {
        val client = OkHttpClient()
        testAdapter(client, QUICK.copy(testInterceptors = listOf(scheme))).discover(input)
    }

    @Test
    fun anAddressWithNoSchemeFallsBackToHttpAfterARefusalOnHttps() {
        val server = loopback()
        server.enqueue(ok())
        val scheme = SchemeLog { if (it == "https") ConnectException("Connection refused") else null }
        val resolved = discover(server, scheme).getOrNull()!!
        assertEquals(ServerAddress(Scheme.Http, LOOPBACK, server.port, viaFallback = true), resolved.address)
        assertEquals(listOf("https", "http"), scheme.schemes.toList())
    }

    @Test
    fun aTlsFailureIsFinalAndHttpIsNeverTried() {
        val server = loopback()
        server.enqueue(ok())
        val scheme = SchemeLog { if (it == "https") SSLHandshakeException("PKIX path building failed") else null }
        assertIs<ServerResult.Failure>(discover(server, scheme))
        assertEquals(listOf("https"), scheme.schemes.toList())
        assertEquals(0, server.requestCount)
    }

    @Test
    fun anExplicitSchemeIsNeverProbedTheOtherWay() {
        val server = loopback()
        val scheme = SchemeLog { ConnectException("Connection refused") }
        assertIs<MediaServerError.ConnectionRefused>(
            discover(server, scheme, "https://$LOOPBACK:${server.port}").errorOrNull(),
        )
        assertEquals(listOf("https"), scheme.schemes.toList())
    }

    @Test
    fun anExplicitHttpAddressIsProbedOnHttpAlone() {
        val server = loopback()
        server.enqueue(ok())
        val scheme = SchemeLog()
        val resolved = discover(server, scheme, "http://$LOOPBACK:${server.port}").getOrNull()!!
        assertEquals(Scheme.Http, resolved.address.scheme)
        assertEquals(listOf("http"), scheme.schemes.toList())
    }
}

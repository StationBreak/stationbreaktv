// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The shared probe: no credential from the base client, its own endpoint, 404 and size handling, redirect policy. */
class CredentialFreeProbeTest {
    private val server = MockWebServer().apply { start() }
    private val other = MockWebServer().apply { start() }
    private val info = ServerInfo("s", ServerId("id"), ServerVersion(1, 0, 0))

    @AfterTest
    fun tearDown() {
        server.close()
        other.close()
    }

    private fun address(of: MockWebServer = server) = ServerAddress(Scheme.Http, of.hostName, of.port, "")

    private fun probe(base: OkHttpClient = OkHttpClient()) =
        CredentialFreeProbe(
            { base },
            ProbeSpec("x/info", MAX, { ServerResult.Success(info) }, { _, _ -> MediaServerError.NetworkUnreachable() }),
        )

    private fun run(
        probe: CredentialFreeProbe,
        of: MockWebServer = server,
    ) = runBlocking { probe.probe(address(of)) }

    @Test
    fun theBaseClientsInterceptorsNeverAddACredentialAndTheEndpointIsTheSpecs() {
        val adding =
            Interceptor {
                it.proceed(
                    it
                        .request()
                        .newBuilder()
                        .header("Authorization", "Basic x")
                        .build(),
                )
            }
        server.enqueue(
            MockResponse
                .Builder()
                .code(200)
                .body("{}")
                .build(),
        )
        assertIs<ServerResult.Success<*>>(run(probe(OkHttpClient.Builder().addInterceptor(adding).build())))
        val sent = server.takeRequest()
        assertEquals("/x/info", sent.url.encodedPath)
        assertNull(sent.headers["Authorization"])
    }

    @Test
    fun a404IsNotAMediaServerAndAnOversizeBodyIsRefusedUnparsed() {
        server.enqueue(MockResponse.Builder().code(404).build())
        assertIs<MediaServerError.NotAMediaServer>((run(probe()) as ServerResult.Failure).error)
        server.enqueue(
            MockResponse
                .Builder()
                .code(200)
                .body(" ".repeat(MAX + 1))
                .build(),
        )
        assertIs<MediaServerError.NotAMediaServer>((run(probe()) as ServerResult.Failure).error)
    }

    @Test
    fun aRedirectToAnotherServerIsRefused() {
        server.enqueue(
            MockResponse
                .Builder()
                .code(302)
                .addHeader("Location", other.url("/x/info").toString())
                .build(),
        )
        assertIs<MediaServerError.Redirected>((run(probe()) as ServerResult.Failure).error)
        assertEquals(0, other.requestCount)
    }

    private companion object {
        const val MAX = 1024
    }
}

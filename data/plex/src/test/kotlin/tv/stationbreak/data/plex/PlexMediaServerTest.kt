// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.HttpClientSource
import tv.stationbreak.data.net.ProbeTimeouts
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class PlexMediaServerTest {
    private val tv = FakePlexTv()
    private val tokens = PlexUserTokens(MemorySecrets())
    private val plex =
        PlexMediaServer(
            PlexSignIn(PlexTvClient(tv.transport()), PlexPinLimits(), AdapterLog.NONE, tokens) {
                ServerResult.Success(emptyList())
            },
            noServerCalls(),
        )

    @AfterTest
    fun tearDown() = tv.close()

    private val address = ServerAddress(Scheme.Https, "media.example.com", 443)
    private val calls: List<Pair<String, suspend () -> ServerResult<*>>> =
        listOf(
            "discover" to { plex.discover("media.example.com") },
            "connect" to { plex.connect(address, null) },
            "trust" to { plex.trust("media.example.com", SpkiPin(ByteArray(32)), PinKind.Leaf) },
        )

    @Test
    fun everyPortCallNotBuiltYetFailsWithNotAMediaServerAndSendsNothing() {
        // The calls here are not built, so nothing reaches a server on the loopback; this pins that they send nothing.
        MockWebServer().use { server ->
            server.start()
            for ((name, call) in calls) {
                val result = runBlocking { call() }
                assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), result, name)
            }
            assertEquals(0, server.requestCount)
        }
    }

    // #1604: Test on a real Plex address. The server's own `/identity` JSON is a Plex server; no credential is sent.
    private fun testedAt(
        server: MockWebServer,
        body: String,
    ): ServerResult<ResolvedServer> {
        server.enqueue(
            MockResponse
                .Builder()
                .body(body)
                .addHeader("Content-Type", "application/json")
                .build(),
        )
        val timeouts = ProbeTimeouts(2.seconds, 2.seconds, 5.seconds)
        val probe = PlexIdentityProbe(HttpClientSource { OkHttpClient() }, timeouts)
        val withProbe =
            PlexMediaServer(
                PlexSignIn(PlexTvClient(tv.transport()), PlexPinLimits(), AdapterLog.NONE, tokens) {
                    ServerResult.Success(emptyList())
                },
                noServerCalls(),
                null,
                probe,
            )
        return runBlocking { withProbe.discover("http://127.0.0.1:${server.port}") }
    }

    @Test
    fun testOnARealPlexIdentityAnswerFindsAPlexServerAndSendsNoCredential() {
        val identity =
            """{"MediaContainer":{"size":0,"machineIdentifier":"m1","version":"1.43.6.11212-fa660d0cd"}}"""
        MockWebServer().use { server ->
            server.start()
            val found = (testedAt(server, identity) as ServerResult.Success).value

            assertEquals(ServerKind.Plex, found.server.kind)
            val sent = server.takeRequest()
            assertEquals("/identity", sent.url.encodedPath)
            assertNull(sent.headers["X-Plex-Token"])
            assertNull(sent.headers["Authorization"])
        }
    }

    @Test
    fun testOnAnAddressThatIsNotPlexIsStillNotAMediaServer() {
        MockWebServer().use { server ->
            server.start()
            val result = testedAt(server, """{"ServerName":"jelly","Version":"10.9.0"}""")

            assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), result)
        }
    }

    @Test
    fun theFlagCapabilityIsQuickConnect() {
        assertTrue(plex.capabilities.quickConnect)
    }
}

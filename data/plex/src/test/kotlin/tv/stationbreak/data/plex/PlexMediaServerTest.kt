// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockWebServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.data.net.AdapterLog
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    @Test
    fun theFlagCapabilityIsQuickConnect() {
        assertTrue(plex.capabilities.quickConnect)
    }
}

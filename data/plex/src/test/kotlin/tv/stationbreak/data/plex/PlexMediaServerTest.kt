// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockWebServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PinKind
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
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
    private val session =
        Session(
            UserId("u1"),
            AccessToken("tok"),
            ServerInfo("Home", ServerId("abc"), ServerVersion(4, 9, 0), ServerKind.Plex),
            address,
            null,
            false,
        )
    private val item = ItemId("i1")
    private val report = PlaybackReport(item, MediaSourceId("s1"), null, 3.seconds)
    private val request =
        PlaybackRequest(
            DeviceCapabilities(setOf("mp4"), emptyList(), setOf("aac"), emptySet(), 2),
            90.seconds,
            audioIndex = null,
            subtitleIndex = null,
            forceTranscode = false,
        )

    private val calls: List<Pair<String, suspend () -> ServerResult<*>>> =
        listOf(
            "discover" to { plex.discover("media.example.com") },
            "connect" to { plex.connect(address, null) },
            "trust" to { plex.trust("media.example.com", SpkiPin(ByteArray(32)), PinKind.Leaf) },
            "collections" to { plex.collections(session, 0, 1, null) },
            "collectionIds" to { plex.collectionIds(session, 0, 1) },
            "collectionMembers" to { plex.collectionMembers(session, item, 0, 1) },
            "playbackInfo" to { plex.playbackInfo(session, item, request) },
            "stopEncoding" to { plex.stopEncoding(session, PlaySessionId("p1")) },
            "reportStart" to { plex.reportStart(session, report) },
            "reportProgress" to { plex.reportProgress(session, report) },
            "reportStopped" to { plex.reportStopped(session, report, false) },
            "userData" to { plex.userData(session, item) },
            "itemDetails" to { plex.itemDetails(session, item) },
            "logo" to { plex.logo(session, ItemLogo(item, "t"), 100) },
            "markPlayed" to { plex.markPlayed(session, item) },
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

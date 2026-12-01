// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockWebServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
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
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.seconds

class EmbyMediaServerTest {
    private val emby = EmbyMediaServer()
    private val address = ServerAddress(Scheme.Https, "media.example.com", 443)
    private val session =
        Session(
            UserId("u1"),
            AccessToken("tok"),
            ServerInfo("Home", ServerId("abc"), ServerVersion(4, 9, 0), ServerKind.Emby),
            address,
            null,
            false,
        )
    private val stored = StoredSession(UserId("u1"), AccessToken("t"), ServerId("a"), address, null, ServerKind.Emby)
    private val library = Library(ItemId("lib"), "Films", LibraryKind.Movies)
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
            "discover" to { emby.discover("media.example.com") },
            "connect" to { emby.connect(address, null) },
            "trust" to { emby.trust("media.example.com", SpkiPin(ByteArray(32)), PinKind.Leaf) },
            "signIn" to { emby.signIn(SignInRequest(address, "u", "pw".toCharArray(), null)) },
            "resume" to { emby.resume(stored) },
            "revoke" to { emby.revoke(session) },
            "libraries" to { emby.libraries(session) },
            "existingLibraryIds" to { emby.existingLibraryIds(session, setOf(item)) },
            "items" to { emby.items(session, library, 0, 1) },
            "libraryItems" to { emby.libraryItems(session, library, 0, 1, null) },
            "libraryItemIds" to { emby.libraryItemIds(session, library, 0, 1) },
            "librarySeries" to { emby.librarySeries(session, library, 0, 1, null) },
            "librarySeriesIds" to { emby.librarySeriesIds(session, library, 0, 1) },
            "seriesById" to { emby.seriesById(session, item) },
            "collections" to { emby.collections(session, 0, 1, null) },
            "collectionIds" to { emby.collectionIds(session, 0, 1) },
            "collectionMembers" to { emby.collectionMembers(session, item, 0, 1) },
            "playbackInfo" to { emby.playbackInfo(session, item, request) },
            "stopEncoding" to { emby.stopEncoding(session, PlaySessionId("p1")) },
            "reportStart" to { emby.reportStart(session, report) },
            "reportProgress" to { emby.reportProgress(session, report) },
            "reportStopped" to { emby.reportStopped(session, report, false) },
            "userData" to { emby.userData(session, item) },
            "itemDetails" to { emby.itemDetails(session, item) },
            "logo" to { emby.logo(session, ItemLogo(item, "t"), 100) },
            "markPlayed" to { emby.markPlayed(session, item) },
        )

    @Test
    fun everyPortCallFailsWithNotAMediaServerAndSendsNothing() {
        // The adapter holds no client, so a server on the loopback is never reached; this pins that it stays so.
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
    fun quickConnectFailsAtOnce() {
        assertEquals(
            listOf(QuickConnectState.Failed(MediaServerError.NotAMediaServer())),
            runBlocking { emby.quickConnect(address).toList() },
        )
    }

    @Test
    fun capabilitiesHaveNoQuickConnect() {
        assertFalse(emby.capabilities.quickConnect)
    }
}

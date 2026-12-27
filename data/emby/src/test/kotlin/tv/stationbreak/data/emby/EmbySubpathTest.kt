// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.SignInRequest
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery
import tv.stationbreak.data.net.NumericIds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** A reverse proxy's subpath survives onto every endpoint and stream URL, once each, ahead of Emby's `emby` root. */
class EmbySubpathTest {
    private val subpaths = listOf("", "/proxy", "/a/b/c", "/with%20space")
    private val item = NumericIds.fromWire("147")
    private val capabilities = DeviceCapabilities(setOf("mp4"), emptyList(), setOf("aac"), emptySet(), 2)

    /** Routes only what later calls depend on; any other endpoint answers 404 and is still in the log. */
    private fun FakeEmby.under(subpath: String) {
        val root = "$subpath/emby"
        on("GET", "$root/System/Info/Public") { json(publicInfo()) }
        on("POST", "$root/Users/AuthenticateByName") { json(authResult(fake("token"))) }
        on("GET", "$root/Users/user1") { json("{\"Id\":\"user1\",\"Policy\":{\"IsAdministrator\":false}}") }
    }

    private fun FakeEmby.paths(): Set<String> = log.map { it.url.encodedPath }.toSet()

    private fun assertPaths(
        subpath: String,
        endpoints: List<String>,
        actual: Set<String>,
    ) = assertEquals(endpoints.map { "$subpath/emby/$it" }.toSet(), actual, "subpath '$subpath'")

    @Test
    fun theProbeAndSignInKeepTheSubpath() {
        for (subpath in subpaths) {
            FakeEmby().use { emby ->
                emby.under(subpath)
                val address = emby.address.copy(subpath = subpath)
                val adapter = testAdapter()
                runBlocking {
                    adapter.connect(address, null)
                    val request = SignInRequest(address, "alice", "pw".toCharArray(), null)
                    val session = (adapter.signIn(request) as ServerResult.Success).value
                    adapter.resume(session.toStored())
                    adapter.revoke(session)
                }
                assertPaths(
                    subpath,
                    listOf("System/Info/Public", "Users/AuthenticateByName", "Users/user1", "Sessions/Logout"),
                    emby.paths(),
                )
            }
        }
    }

    @Test
    fun everyAuthenticatedCallKeepsTheSubpath() {
        for (subpath in subpaths) {
            FakeEmby().use { emby ->
                emby.under(subpath)
                val session = testSession(emby.address.copy(subpath = subpath))
                val adapter = testAdapter()
                val library = Library(NumericIds.fromWire("7"), "Films", LibraryKind.Movies)
                val report = PlaybackReport(item, MediaSourceId("s1"), null, 1.seconds)
                runBlocking {
                    adapter.resume(session.toStored())
                    adapter.libraries(session)
                    adapter.existingLibraryIds(session, setOf(library.id))
                    adapter.items(session, library, 0, 10)
                    adapter.libraryItems(session, library, 0, 10, null)
                    adapter.libraryItemIds(session, library, 0, 10)
                    adapter.playedItemIds(session, library, 0, 10)
                    adapter.librarySeries(session, library, 0, 10, null)
                    adapter.librarySeriesIds(session, library, 0, 10)
                    adapter.seriesById(session, item)
                    adapter.collections(session, 0, 10, null)
                    adapter.collectionIds(session, 0, 10)
                    adapter.seasonIds(session, 0, 10)
                    adapter.collectionMembers(session, item, 0, 10)
                    adapter.playbackInfo(session, item, PlaybackRequest(capabilities, 0.seconds, null, null, false))
                    adapter.stopEncoding(session, PlaySessionId("P1"))
                    adapter.reportStart(session, report)
                    adapter.reportProgress(session, report)
                    adapter.reportStopped(session, report, failed = false)
                    adapter.userData(session, item)
                    adapter.itemDetails(session, item)
                    adapter.logo(session, ItemLogo(item, "tag1"), 100)
                    adapter.markPlayed(session, item)
                }
                assertPaths(
                    subpath,
                    listOf(
                        "System/Info/Public",
                        "Users/user1",
                        "Users/user1/Views",
                        "Users/user1/Items",
                        "Users/user1/Items/147",
                        "Users/user1/PlayedItems/147",
                        "Items/147/PlaybackInfo",
                        "Items/147/Images/Logo",
                        "Videos/ActiveEncodings",
                        "Sessions/Playing",
                        "Sessions/Playing/Progress",
                        "Sessions/Playing/Stopped",
                    ),
                    emby.paths(),
                )
            }
        }
    }

    @Test
    fun theStreamUrlsKeepTheSubpathAndArePlayedWithTheToken() {
        for (subpath in subpaths) {
            FakeEmby().use { emby ->
                emby.under(subpath)
                val address = emby.address.copy(subpath = subpath)
                val token = fake("token")
                val session = testSession(address, token = token)
                val adapter = testAdapter()
                val urls = EmbyHlsUrls(address, item, PlaySessionId("P1"))
                val source =
                    MediaSource(MediaSourceId("s1"), null, "mp4", null, true, true, defaultAudioIndex = 1)
                val subtitle =
                    MediaStreamInfo(
                        4,
                        StreamKind.SUBTITLE,
                        "subrip",
                        "en",
                        null,
                        null,
                        null,
                        true,
                        false,
                        false,
                        SubtitleDelivery.SEPARATE,
                    )
                val streams =
                    listOf(
                        urls.original(source.id),
                        urls.hls(source, null, null, capabilities, forceTranscode = false),
                        urls.subtitle(source.id, subtitle)!!,
                    )
                val expected =
                    listOf("Videos/147/stream", "Videos/147/master.m3u8", "Videos/147/s1/Subtitles/4/0/Stream.vtt")
                assertEquals(expected.map { "$subpath/emby/$it" }, streams.map { it.toHttpUrl().encodedPath })

                runBlocking { adapter.resume(session.toStored()) }.getOrNull()!!
                val client = adapter.mediaCallFactory { session }
                for (url in streams) client.newCall(Request.Builder().url(url).build()).execute().close()
                val played = emby.log.filter { "/Videos/" in it.url.encodedPath }
                assertEquals(expected.map { "$subpath/emby/$it" }, played.map { it.url.encodedPath })
                assertEquals(List(3) { token }, played.map { it.headers["X-Emby-Token"] })
            }
        }
    }
}

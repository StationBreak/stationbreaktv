// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okio.Buffer
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.NumericIds
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * `itemDetails`, `userData`, `markPlayed` and `logo` against answers in the shape embydemo (Emby 4.11.0.24) gave on
 * 2026-12-16 (a 1927 movie with a logo and an episode with none of its own), with the ids and text replaced.
 */
class EmbyDetailsTest {
    private val emby = FakeEmby()
    private val token = fake("token")
    private val session by lazy { testSession(emby.address, token = token) }
    private val logged = CopyOnWriteArrayList<String>()
    private val adapter = testAdapter(log = AdapterLog { logged += it })
    private val item = "/emby/Users/user1/Items/147"

    @AfterTest
    fun tearDown() = emby.close()

    private fun details(id: String = "147") = runBlocking { adapter.itemDetails(session, ItemId(id)) }

    @Test
    fun aMovieAnswerGivesYearRuntimeOverviewGenresRatingScoresTheLogoAndTheTracks() {
        emby.on("GET", item) { emby.json(MOVIE) }
        val result = details().getOrNull()!!
        assertEquals(1927, result.year)
        assertEquals(7135.008.seconds, result.runtime)
        assertEquals("A story.", result.overview)
        assertEquals(listOf("Drama", "Romance"), result.genres)
        assertEquals("NR", result.officialRating)
        assertEquals(7.283, result.communityRating)
        assertEquals(ItemLogo(ItemId("147"), "f9b43e28792d8cf0_639327220956037119"), result.logo)
        val media = result.media!!
        assertEquals(854, media.videoWidth)
        assertEquals(2, media.audioChannels)
        assertEquals(false, media.hasSubtitles)
        val sent = emby.requests(item).single()
        assertEquals("Overview,Genres,MediaSources", sent.url.queryParameter("Fields"))
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun anEpisodeTakesItsSeriesLogoAndHasNoRating() {
        emby.on("GET", "/emby/Users/user1/Items/1460") {
            emby.json(
                "{\"Id\":\"1460\",\"Type\":\"Episode\",\"ProductionYear\":1951,\"ParentLogoItemId\":\"s1\"," +
                    "\"ParentLogoImageTag\":\"serieslogo\",\"ImageTags\":{\"Primary\":\"p\"}}",
            )
        }
        val result = details("1460").getOrNull()!!
        assertEquals(ItemLogo(ItemId("s1"), "serieslogo"), result.logo)
        assertNull(result.officialRating)
        assertNull(result.media)
    }

    @Test
    fun anUnsafeTagIsNoLogoAndAnOddScoreIsDropped() {
        emby.on("GET", item) {
            emby.json(
                "{\"Id\":\"147\",\"ImageTags\":{\"Logo\":\"a b&x=1\"}," +
                    "\"CriticRating\":950,\"CommunityRating\":\"high\"}",
            )
        }
        val result = details().getOrNull()!!
        assertNull(result.logo)
        assertNull(result.criticRating)
        assertNull(result.communityRating)
    }

    @Test
    fun userDataReadsTheItemsOwnWatchedStateAndResumePosition() {
        emby.on("GET", item) {
            emby.json(
                "{\"Id\":\"147\",\"UserData\":{\"PlaybackPositionTicks\":900000000,\"Played\":true}}",
            )
        }
        val state = runBlocking { adapter.userData(session, ItemId("147")) }.getOrNull()!!
        assertEquals(90.seconds, state.position)
        assertTrue(state.played)
        emby.on("GET", item) { emby.json("{\"Id\":\"147\"}") }
        val none = runBlocking { adapter.userData(session, ItemId("147")) }.getOrNull()!!
        assertEquals(0.seconds, none.position)
        assertEquals(false, none.played)
    }

    @Test
    fun markPlayedPostsToThePlayedItemsRoute() {
        emby.on("POST", "/emby/Users/user1/PlayedItems/147") { emby.json("{\"Played\":true,\"PlayCount\":1}") }
        assertEquals(Unit, runBlocking { adapter.markPlayed(session, ItemId("147")) }.getOrNull())
        val sent = emby.requests("/emby/Users/user1/PlayedItems/147").single()
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun theLogoIsFetchedWithTheTagAndAClampedHeightAndTheHeaderOnly() {
        emby.on("GET", "/emby/Items/147/Images/Logo") { image(byteArrayOf(1, 2, 3)) }
        val bytes = runBlocking { adapter.logo(session, ItemLogo(ItemId("147"), "tag1"), 100_000) }.getOrNull()
        assertEquals(listOf<Byte>(1, 2, 3), bytes!!.toList())
        val sent = emby.requests("/emby/Items/147/Images/Logo").single()
        assertEquals("tag1", sent.url.queryParameter("tag"))
        assertEquals("1024", sent.url.queryParameter("maxHeight"))
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun aPosterIsThePrimaryImageAndFallsBackToTheThumbThenTheBackdrop() {
        emby.on("GET", "/emby/Items/147/Images/Backdrop") { image(byteArrayOf(4, 5)) }
        val bytes = runBlocking { adapter.poster(session, ItemId("147"), 270) }.getOrNull()
        assertEquals(listOf<Byte>(4, 5), bytes!!.toList())
        assertEquals(
            "270",
            emby
                .requests("/emby/Items/147/Images/Primary")
                .single()
                .url
                .queryParameter("maxHeight"),
        )
        assertEquals(1, emby.requests("/emby/Items/147/Images/Thumb").size)
        val sent = emby.requests("/emby/Items/147/Images/Backdrop").single()
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun resumePointsAreTheStartedTitlesWithAnEpisodeCountedForItsSeries() {
        emby.on("GET", "/emby/Users/user1/Items/Resume") {
            emby.json(
                "{\"Items\":[{\"Id\":\"9\",\"Type\":\"Episode\",\"SeriesId\":\"5\",\"RunTimeTicks\":18000000000," +
                    "\"UserData\":{\"PlaybackPositionTicks\":6000000000}}," +
                    "{\"Id\":\"147\",\"Type\":\"Movie\",\"UserData\":{\"PlaybackPositionTicks\":0}}," +
                    "{\"Id\":\"10\",\"Type\":\"Episode\",\"SeriesId\":\"5\"," +
                    "\"UserData\":{\"PlaybackPositionTicks\":5}}]}",
            )
        }
        val result = runBlocking { adapter.resumePoints(session, 4) }.getOrNull()!!
        assertEquals(listOf(NumericIds.fromWire("5")), result.map { it.title })
        assertEquals(10.minutes, result.single().position)
        assertEquals(30.minutes, result.single().runtime)
        val sent = emby.requests("/emby/Users/user1/Items/Resume").single()
        assertEquals("12", sent.url.queryParameter("Limit"))
        assertEquals(token, sent.headers["X-Emby-Token"])
    }

    @Test
    fun aLogoThatIsNotAnImageOrIsMissingIsAnError() {
        emby.on("GET", "/emby/Items/147/Images/Logo") { emby.json("{}") }
        val notImage = runBlocking { adapter.logo(session, ItemLogo(ItemId("147"), "t"), 100) }.errorOrNull()
        assertIs<MediaServerError.ServerError>(notImage)
        emby.on("GET", "/emby/Items/147/Images/Logo") { emby.status(404) }
        val missing = runBlocking { adapter.logo(session, ItemLogo(ItemId("147"), "t"), 100) }.errorOrNull()
        assertIs<MediaServerError.NotFound>(missing)
    }

    @Test
    fun aLogoOverTheSizeCapIsRefusedAndOneAtTheCapIsKept() {
        val logo = ItemLogo(ItemId("147"), "t")
        emby.on("GET", "/emby/Items/147/Images/Logo") { image(ByteArray(MediaServer.MAX_LOGO_BYTES + 1)) }
        assertIs<MediaServerError.ServerError>(runBlocking { adapter.logo(session, logo, 100) }.errorOrNull())
        emby.on("GET", "/emby/Items/147/Images/Logo") { image(ByteArray(MediaServer.MAX_LOGO_BYTES)) }
        assertEquals(MediaServer.MAX_LOGO_BYTES, runBlocking { adapter.logo(session, logo, 100) }.getOrNull()?.size)
    }

    @Test
    fun noUrlTokenOrTextReachesTheLog() {
        emby.on("GET", item) { emby.json(MOVIE) }
        emby.on("POST", "/emby/Users/user1/PlayedItems/147") { emby.status(401) }
        emby.on("GET", "/emby/Items/147/Images/Logo") { emby.status(404) }
        details()
        runBlocking {
            adapter.markPlayed(session, ItemId("147"))
            adapter.logo(session, ItemLogo(ItemId("147"), "t"), 100)
        }
        val text = logged.joinToString("\n")
        assertTrue(token !in text && "A story" !in text && "127.0.0.1" !in text && "/emby" !in text)
    }

    private fun image(bytes: ByteArray) =
        MockResponse
            .Builder()
            .addHeader("Content-Type", "image/png")
            .body(Buffer().write(bytes))
            .build()

    private companion object {
        const val MOVIE =
            "{\"Name\":\"A\",\"Id\":\"147\",\"Type\":\"Movie\",\"ProductionYear\":1927,\"RunTimeTicks\":71350080000," +
                "\"OfficialRating\":\"NR\",\"CommunityRating\":7.283,\"Overview\":\"A story.\"," +
                "\"Genres\":[\"Drama\",\"Romance\"],\"ImageTags\":{\"Primary\":\"p\"," +
                "\"Logo\":\"f9b43e28792d8cf0_639327220956037119\"},\"Path\":\"/media/Movies/x.mp4\"," +
                "\"UserData\":{\"PlaybackPositionTicks\":0,\"PlayCount\":0,\"Played\":false}," +
                "\"MediaSources\":[{\"MediaStreams\":[{\"Type\":\"Video\",\"Width\":854,\"Height\":480}," +
                "{\"Type\":\"Audio\",\"Channels\":2,\"IsDefault\":true}]}]}"
    }
}

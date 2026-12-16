// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.StreamKind
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * `playbackInfo` and `stopEncoding` against answers in the shape embydemo (Emby 4.11.0.24) gave on 2026-12-16, with the
 * ids replaced: a movie (one video and one audio track, direct play, direct stream and transcoding all offered) and the
 * server's own `PlanLimitExceeded` answer when `IsPlayback` is not sent as false.
 */
class EmbyPlaybackTest {
    private val emby = FakeEmby()
    private val token = fake("token")
    private val session by lazy { testSession(emby.address, token = token) }
    private val adapter = testAdapter()
    private val request =
        PlaybackRequest(
            DeviceCapabilities(setOf("mp4"), emptyList(), setOf("aac"), emptySet(), 2),
            start = 90.seconds,
            audioIndex = 1,
            subtitleIndex = null,
            forceTranscode = false,
        )

    @AfterTest
    fun tearDown() = emby.close()

    private fun stop() = runBlocking { adapter.stopEncoding(session, PlaySessionId("P1")) }

    private fun info(item: String = "147") = runBlocking { adapter.playbackInfo(session, ItemId(item), request) }

    @Test
    fun aMovieAnswerBecomesSourcesTracksAndAPlaySession() {
        emby.on("POST", "/emby/Items/147/PlaybackInfo") { emby.json(MOVIE) }
        val result = info().getOrNull()!!
        assertEquals(PlaySessionId("8DC19EA8C026-0"), result.playSessionId)
        val source = result.sources.single()
        assertEquals("mediasource_147", source.id.value)
        assertEquals("mp4", source.container)
        assertTrue(source.supportsDirectPlay && source.supportsDirectStream && source.supportsTranscoding)
        assertEquals(7135.008.seconds, source.runtime)
        assertEquals(687430194L, source.sizeBytes)
        assertEquals(1, source.defaultAudioIndex)
        val (video, audio) = source.streams
        assertEquals(StreamKind.VIDEO, video.kind)
        assertEquals("h264", video.codec)
        assertEquals(30, video.videoLevel)
        assertEquals(8, video.bitDepth)
        assertEquals(StreamKind.AUDIO, audio.kind)
        assertEquals(2, audio.channels)
        assertEquals(44100, audio.sampleRate)
    }

    @Test
    fun theBodyAlwaysSendsIsPlaybackFalseAndTheRequestFacts() {
        emby.on("POST", "/emby/Items/147/PlaybackInfo") { emby.json(MOVIE) }
        info()
        val sent = emby.requests("/emby/Items/147/PlaybackInfo").single()
        val body = Json.parseToJsonElement(sent.body!!.utf8()).jsonObject
        assertEquals("false", body.getValue("IsPlayback").jsonPrimitive.content)
        assertEquals("user1", body.getValue("UserId").jsonPrimitive.content)
        assertEquals("900000000", body.getValue("StartTimeTicks").jsonPrimitive.content)
        assertEquals("1", body.getValue("AudioStreamIndex").jsonPrimitive.content)
        assertNull(body["SubtitleStreamIndex"])
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun theServersPlanLimitAnswerIsAServerErrorNotAnEmptyPlayback() {
        emby.on("POST", "/emby/Items/147/PlaybackInfo") { emby.json(PLAN_LIMIT) }
        assertIs<MediaServerError.ServerError>(info().errorOrNull())
    }

    @Test
    fun noPathOrServerUrlSurvivesIntoTheModel() {
        emby.on("POST", "/emby/Items/147/PlaybackInfo") { emby.json(MOVIE) }
        val result = info().getOrNull()!!
        val shown = result.toString() + result.sources.toString()
        assertTrue("/media/Movies" !in shown && "api_key" !in shown && "original.mp4" !in shown)
    }

    @Test
    fun aBlankSourceIdIsNotAMediaServer() {
        emby.on("POST", "/emby/Items/147/PlaybackInfo") {
            emby.json(MOVIE.replace("\"mediasource_147\"", "\" \""))
        }
        assertIs<MediaServerError.NotAMediaServer>(info().errorOrNull())
    }

    @Test
    fun aDotSegmentSourceIdIsNotAMediaServer() {
        emby.on("POST", "/emby/Items/147/PlaybackInfo") { emby.json(MOVIE.replace("\"mediasource_147\"", "\"..\"")) }
        assertIs<MediaServerError.NotAMediaServer>(info().errorOrNull())
    }

    @Test
    fun stopEncodingDeletesByDeviceAndPlaySession() {
        emby.on("DELETE", "/emby/Videos/ActiveEncodings") { emby.status(204) }
        assertEquals(Unit, stop().getOrNull())
        val sent = emby.requests("/emby/Videos/ActiveEncodings").single()
        assertEquals(TEST_DEVICE_ID, sent.url.queryParameter("DeviceId"))
        assertEquals("P1", sent.url.queryParameter("PlaySessionId"))
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun anEncodeThatIsAlreadyGoneIsSuccessButOtherFailuresAreNot() {
        emby.on("DELETE", "/emby/Videos/ActiveEncodings") { emby.status(404) }
        assertEquals(Unit, stop().getOrNull())
        emby.on("DELETE", "/emby/Videos/ActiveEncodings") { emby.status(500) }
        assertIs<MediaServerError.ServerError>(stop().errorOrNull())
        emby.on("DELETE", "/emby/Videos/ActiveEncodings") { emby.status(401) }
        assertIs<MediaServerError.SessionExpired>(stop().errorOrNull())
    }

    private companion object {
        const val PLAN_LIMIT = "{\"MediaSources\":[],\"ErrorCode\":\"PlanLimitExceeded\"}"

        /** embydemo's movie answer, trimmed to the fields the adapter reads plus the URL fields it must ignore. */
        const val MOVIE =
            "{\"MediaSources\":[{\"Chapters\":[],\"Protocol\":\"File\",\"Id\":\"mediasource_147\"," +
                "\"Path\":\"/media/Movies/7th Heaven (1927)/7th Heaven (1927).mp4\",\"Type\":\"Default\"," +
                "\"Container\":\"mp4\",\"Size\":687430194,\"Name\":\"7th Heaven (1927)\",\"IsRemote\":false," +
                "\"RunTimeTicks\":71350080000,\"SupportsTranscoding\":true,\"SupportsDirectStream\":true," +
                "\"SupportsDirectPlay\":true,\"Bitrate\":770768,\"DefaultAudioStreamIndex\":1," +
                "\"DirectStreamUrl\":\"/videos/147/original.mp4?MediaSourceId=mediasource_147&api_key=SECRET\"," +
                "\"MediaStreams\":[{\"Codec\":\"h264\",\"Language\":\"und\",\"Profile\":\"Main\",\"Level\":30," +
                "\"BitDepth\":8,\"Type\":\"Video\",\"Index\":0,\"IsDefault\":true,\"Width\":854,\"Height\":480," +
                "\"RealFrameRate\":23.976},{\"Codec\":\"aac\",\"Language\":\"und\",\"Profile\":\"LC\"," +
                "\"Type\":\"Audio\",\"Index\":1,\"IsDefault\":true,\"Channels\":2,\"SampleRate\":44100}]}]," +
                "\"PlaySessionId\":\"8DC19EA8C026-0\"}"
    }
}

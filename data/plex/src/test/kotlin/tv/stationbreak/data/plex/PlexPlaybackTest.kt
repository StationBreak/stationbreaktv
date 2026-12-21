// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

// DOC-DERIVED fixture: the shape of developer.plex.tv's transcode `decision` answer (field names as documented, values
// invented). Nothing was recorded from a real server for this call. The `file` path is a canary: it must never appear.
private const val DIRECT =
    """{"MediaContainer":{"size":1,"generalDecisionCode":1000,"directPlayDecisionCode":1000,"Metadata":[
{"ratingKey":"7","Media":[{"id":11,"duration":6000000,"bitrate":8000,"container":"mkv","Part":[
{"id":22,"key":"/library/parts/22/1690/file.mkv","file":"/secret/path/Movie.mkv","size":123456,"container":"mkv","Stream":[
{"id":31,"streamType":1,"index":0,"codec":"H264","profile":"high","level":41,"bitDepth":8,"width":1920,"height":1080,"frameRate":"23.976","default":true},
{"id":32,"streamType":2,"index":1,"codec":"aac","channels":2,"languageTag":"en","displayTitle":"English (AAC Stereo)","samplingRate":48000,"selected":true},
{"id":33,"streamType":2,"index":2,"codec":"ac3","channels":6,"languageTag":"fr","displayTitle":"French (AC3 5.1)"},
{"id":34,"streamType":3,"index":3,"codec":"srt","languageTag":"en","displayTitle":"English (SRT)","forced":true,"selected":true},
{"id":35,"streamType":3,"codec":"srt","key":"/library/streams/35","languageTag":"de","hearingImpaired":1}]}]}]}]}}"""

// The same answer after the viewer picked the French track and no subtitle (the `selected` flags moved).
private val FRENCH_NO_SUBTITLE =
    DIRECT
        .replace(
            """"displayTitle":"English (AAC Stereo)","samplingRate":48000,"selected":true""",
            """"displayTitle":"English (AAC Stereo)","samplingRate":48000""",
        ).replace(""""displayTitle":"French (AC3 5.1)"""", """"displayTitle":"French (AC3 5.1)","selected":true""")
        .replace(""","forced":true,"selected":true""", ""","forced":true""")

private const val TRANSCODE =
    """{"MediaContainer":{"generalDecisionCode":1001,"directPlayDecisionCode":3000,"Metadata":[
{"ratingKey":"7","Media":[{"id":11,"Part":[{"id":22,"file":"/secret/path/Movie.mkv","Stream":[
{"id":31,"streamType":1,"codec":"hevc"}]}]}]}]}}"""

private const val TWO_MEDIA =
    """{"MediaContainer":{"directPlayDecisionCode":1000,"Metadata":[{"ratingKey":"7","Media":[
{"id":11,"Part":[{"id":22,"Stream":[{"id":31,"streamType":1}]}]},
{"id":12,"Part":[{"id":23,"Stream":[{"id":41,"streamType":1}]}]}]}]}}"""

class PlexPlaybackTest {
    private val plex = FakePlexTv { json(DIRECT) }
    private val raw = fake("server")
    private val token = AccessToken(raw)
    private val item = ItemId("7")
    private val caps = DeviceCapabilities(setOf("mkv"), emptyList(), setOf("aac"), emptySet(), 6, 20_000_000)
    private val playback = PlexPlayback(plex.transport(), plex.address) { "sess-1" }

    @AfterTest
    fun close() = plex.close()

    private fun request(
        force: Boolean = false,
        audio: Int? = null,
        subtitle: Int? = null,
    ) = PlaybackRequest(caps, 90.seconds, audio, subtitle, force)

    private fun info(request: PlaybackRequest = request()): PlaybackInfo =
        (runBlocking { playback.playbackInfo(token, item, request) } as ServerResult.Success).value

    @Test
    fun theDecisionIsAskedWithTheDocumentedQueryAndTheTokenOnlyInItsHeader() {
        info()

        val sent = plex.log.single()
        assertEquals("GET", sent.method)
        assertEquals("/video/:/transcode/universal/decision", sent.url.encodedPath)
        val query = sent.url.queryParameterNames.associateWith { sent.url.queryParameter(it) }
        assertEquals(
            mapOf(
                "path" to "/library/metadata/7",
                "mediaIndex" to "0",
                "partIndex" to "0",
                "protocol" to "hls",
                "directPlay" to "1",
                "directStream" to "1",
                "offset" to "0",
                "session" to "sess-1",
                "videoBitrate" to "20000",
            ),
            query,
        )
        assertEquals(raw, sent.headers["X-Plex-Token"])
        assertEquals("Android", sent.headers["X-Plex-Platform"])
        assertFalse(raw in sent.url.toString())
        assertFalse("X-Plex-Token" in sent.url.toString())
    }

    @Test
    fun aDirectPlayAnswerIsMappedToSourcesStreamsAndSessions() {
        val got = info()

        assertEquals(PlaySessionId("sess-1"), got.playSessionId)
        val source = got.sources.single()
        assertEquals("11", source.id.value)
        assertTrue(source.supportsDirectPlay)
        assertTrue(source.supportsTranscoding)
        assertEquals("mkv", source.container)
        assertEquals(100.minutes, source.runtime)
        assertEquals(8_000_000, source.bitrate)
        assertEquals(123_456L, source.sizeBytes)
        assertEquals(32, source.defaultAudioIndex)
        assertEquals(34, source.defaultSubtitleIndex)
        assertEquals(listOf(31, 32, 33, 34, 35), source.streams.map { it.index })
        val video = source.streams[0]
        assertEquals(StreamKind.VIDEO, video.kind)
        assertEquals("h264", video.codec)
        assertEquals("high", video.videoProfile)
        assertEquals(23.976, video.frameRate)
        assertEquals(listOf(0, 0, 1, 0, null), source.streams.map { it.positionInKind })
        val sdh = source.streams[4]
        assertTrue(sdh.isExternal && sdh.isHearingImpaired)
        assertEquals(SubtitleDelivery.SEPARATE, sdh.delivery)
        assertEquals(SubtitleDelivery.IN_STREAM, source.streams[3].delivery)
        assertEquals("French (AC3 5.1)", source.streams[2].displayTitle)
    }

    @Test
    fun aForcedTranscodeAsksForNoCopyAndIsNotDirectPlay() {
        plex.reply = { json(TRANSCODE) }

        val got = info(request(force = true))

        val sent = plex.log.single().url
        assertEquals("0", sent.queryParameter("directPlay"))
        assertEquals("0", sent.queryParameter("directStream"))
        assertFalse(got.sources.single().supportsDirectPlay)
        assertTrue(got.sources.single().supportsTranscoding)
    }

    @Test
    fun aDecisionCodeThatIsNotDirectPlayOkIsTranscodeOnlyAndForceAloneBeatsAnOkCode() {
        plex.reply = { json(TRANSCODE) }
        assertFalse(info().sources.single().supportsDirectPlay)

        plex.reply = { json(DIRECT) }
        assertFalse(info(request(force = true)).sources.single().supportsDirectPlay)
    }

    @Test
    fun theFilePathAndEveryServerKeyNeverReachTheResult() {
        val got = info()
        val shown = got.toString() + got.sources.toString() + got.sources.flatMap { it.streams }
        val urls =
            listOf(
                got.streams.original(got.sources.single().id),
                got.streams.hls(got.sources.single(), null, null, caps, false),
            ) +
                got.sources
                    .single()
                    .streams
                    .mapNotNull { got.streams.subtitle(got.sources.single().id, it) }

        for (text in listOf(shown) + urls) {
            assertFalse("secret" in text, text)
            assertFalse("Movie.mkv" in text, text)
            assertFalse("1690" in text, text)
            assertFalse(raw in text, text)
            assertFalse("X-Plex-Token" in text, text)
        }
    }

    @Test
    fun theUrlsAreRebuiltFromNumericIdsOnTheSessionsAddressWithNoCredential() {
        val got = info()
        val source = got.sources.single()
        val base = plex.address.baseUrl

        assertEquals("$base/library/parts/22/file.mkv", got.streams.original(source.id))
        val hls = got.streams.hls(source, 33, 34, caps, false).toHttpUrl()
        assertEquals("/video/:/transcode/universal/start.m3u8", hls.encodedPath)
        assertEquals("/library/metadata/7", hls.queryParameter("path"))
        assertEquals("sess-1", hls.queryParameter("session"))
        assertEquals("1", hls.queryParameter("directStream"))
        assertEquals(
            "0",
            got.streams
                .hls(source, null, null, caps, true)
                .toHttpUrl()
                .queryParameter("directStream"),
        )
        assertEquals("20000", hls.queryParameter("videoBitrate"))
        assertEquals("0", hls.queryParameter("offset"))
        assertEquals(
            setOf(
                "path",
                "mediaIndex",
                "partIndex",
                "protocol",
                "directPlay",
                "directStream",
                "offset",
                "session",
                "videoBitrate",
            ),
            hls.queryParameterNames,
        )
        // Only a sidecar text subtitle has a URL; the embedded one and the audio track have none.
        val urls = source.streams.map { got.streams.subtitle(source.id, it) }
        assertEquals(listOf(null, null, null, null, "$base/library/streams/35"), urls)
    }

    @Test
    fun anOddValueDropsItsOwnFieldAndABadMediaIsDropped() {
        plex.reply =
            {
                json(
                    """{"MediaContainer":{"directPlayDecisionCode":[1000],"Metadata":[{"Media":[
{"id":"x","Part":[{"id":1}]},
{"id":12,"duration":-5,"bitrate":"fast","container":"mk v/../","Part":[{"id":23,"size":-1,"Stream":[
{"id":41,"streamType":2,"codec":"a b","channels":999,"languageTag":5,"displayTitle":"<b>Eng</b>${'\u0007'}lish"},
{"id":-1,"streamType":2},{"streamType":2},{"id":42,"streamType":9}]}]}]}]}}""",
                )
            }

        val got = info()

        val source = got.sources.single()
        assertEquals("12", source.id.value)
        assertFalse(source.supportsDirectPlay)
        assertNull(source.runtime)
        assertNull(source.bitrate)
        assertNull(source.container)
        assertNull(source.sizeBytes)
        val audio = source.streams.single()
        assertNull(audio.codec)
        assertNull(audio.channels)
        assertNull(audio.language)
        assertEquals("English", audio.displayTitle)
        assertTrue(got.streams.original(source.id).endsWith("/library/parts/23/file.bin"))
    }

    @Test
    fun anAnswerWithNoUsableMediaOrNotAContainerIsAServerError() {
        for (body in listOf("""{"MediaContainer":{"Metadata":[{"Media":[]}]}}""", "[]", "nope")) {
            plex.reply = { json(body) }
            val result = runBlocking { playback.playbackInfo(token, item, request()) }
            assertEquals(ServerResult.Failure(MediaServerError.ServerError()), result, body)
        }
    }

    @Test
    fun anItemIdThatIsNotNumericSendsNothing() {
        val result = runBlocking { playback.playbackInfo(token, ItemId("abc"), request()) }

        assertEquals(ServerResult.Failure(MediaServerError.NotFound()), result)
        assertTrue(plex.log.isEmpty())
    }

    @Test
    fun onlyTheFirstMediaMayBeDirectPlayedOnTheStrengthOfTheDecision() {
        plex.reply = { json(TWO_MEDIA) }

        val sources = info().sources

        assertEquals(listOf(true, false), sources.map { it.supportsDirectPlay })
    }

    @Test
    fun stopEncodingEndsTheSessionAndAGoneOneIsSuccess() {
        plex.reply = { status(200) }
        assertEquals(ServerResult.Success(Unit), runBlocking { playback.stopEncoding(token, PlaySessionId("sess-1")) })
        val sent = plex.log.single()
        assertEquals("/video/:/transcode/universal/stop", sent.url.encodedPath)
        assertEquals("sess-1", sent.url.queryParameter("session"))
        assertEquals(raw, sent.headers["X-Plex-Token"])
        assertFalse(raw in sent.url.toString())

        plex.reply = { status(404) }
        assertEquals(ServerResult.Success(Unit), runBlocking { playback.stopEncoding(token, PlaySessionId("sess-1")) })
        plex.reply = { status(500) }
        assertTrue(runBlocking { playback.stopEncoding(token, PlaySessionId("sess-1")) } is ServerResult.Failure)
    }

    @Test
    fun aSessionIdThatIsNotAShortSafeTokenSendsNothing() {
        for (bad in listOf("a&b=1", "a b", "../x", "x".repeat(65), "é")) {
            val result = runBlocking { playback.stopEncoding(token, PlaySessionId(bad)) }
            assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), result, bad)
        }
        assertTrue(plex.log.isEmpty())
    }

    // A PUT (the track pick) answers 200 with no body; a decision gets [afterPick] once a pick was sent, else DIRECT.
    private fun serveWithPick(
        afterPick: String = FRENCH_NO_SUBTITLE,
        pickStatus: Int = 200,
    ) {
        plex.reply = {
            val sent = plex.log.last()
            when {
                sent.method == "PUT" -> status(pickStatus)
                plex.log.any { it.method == "PUT" } && pickStatus == 200 -> json(afterPick)
                else -> json(DIRECT)
            }
        }
    }

    @Test
    fun aPickedAudioAndNoSubtitleAreSentOnTheDocumentedCallAndTheDecisionIsAskedAgain() {
        serveWithPick()

        val got = info(request(audio = 33, subtitle = PlaybackRequest.SUBTITLES_OFF))

        assertEquals(listOf("GET", "PUT", "GET"), plex.log.map { it.method })
        val put = plex.log[1]
        assertEquals("/library/parts/22", put.url.encodedPath)
        assertEquals(
            mapOf("audioStreamID" to "33", "subtitleStreamID" to "0", "allParts" to "1"),
            put.url.queryParameterNames.associateWith { put.url.queryParameter(it) },
        )
        assertEquals(raw, put.headers["X-Plex-Token"])
        assertFalse(raw in put.url.toString())
        assertEquals("/video/:/transcode/universal/decision", plex.log[2].url.encodedPath)
        assertEquals("sess-1", plex.log[2].url.queryParameter("session"))
        assertEquals(33, got.sources.single().defaultAudioIndex)
        assertNull(got.sources.single().defaultSubtitleIndex)
    }

    @Test
    fun aPickedSubtitleIsSentAlone() {
        serveWithPick()

        info(request(subtitle = 35))

        val put = plex.log[1]
        assertEquals(
            mapOf("subtitleStreamID" to "35", "allParts" to "1"),
            put.url.queryParameterNames.associateWith { put.url.queryParameter(it) },
        )
    }

    @Test
    fun noPickIsSentWhenThereIsNoChoiceTheSelectedOneOrAStreamTheSourceDoesNotHave() {
        info()
        info(request(audio = 32, subtitle = 34))
        info(request(audio = 999, subtitle = 33))
        info(request(audio = 31))

        assertEquals(List(4) { "GET" }, plex.log.map { it.method })
    }

    @Test
    fun subtitlesOffWhenNoneIsSelectedSendsNothing() {
        plex.reply = { json(DIRECT.replace(""","forced":true,"selected":true""", ""","forced":true""")) }

        info(request(subtitle = PlaybackRequest.SUBTITLES_OFF))

        assertEquals(listOf("GET"), plex.log.map { it.method })
    }

    @Test
    fun aPickAnsweredWith400KeepsTheServersTracksAndPlaybackGoesOn() {
        // The status a real server gave a refused pick (#1505: 400, nothing changed). The adapter only picks streams
        // of the source, so it sends none the server lacks; the 400 is how a refusal would look.
        serveWithPick(pickStatus = 400)

        val got = info(request(audio = 33))

        assertEquals(listOf("GET", "PUT"), plex.log.map { it.method })
        assertEquals(32, got.sources.single().defaultAudioIndex)
    }

    @Test
    fun aPickTheServerRefusesLeavesTheServersOwnTracksAndPlaybackGoesOn() {
        serveWithPick(pickStatus = 500)

        val got = info(request(audio = 33))

        assertEquals(listOf("GET", "PUT"), plex.log.map { it.method })
        assertEquals(32, got.sources.single().defaultAudioIndex)
    }

    @Test
    fun aFailedSecondDecisionKeepsTheFirstAnswer() {
        plex.reply = {
            if (plex.log.size == 1) {
                json(DIRECT)
            } else if (plex.log.last().method == "PUT") {
                status(200)
            } else {
                status(500)
            }
        }

        val got = info(request(audio = 33))

        assertEquals(listOf("GET", "PUT", "GET"), plex.log.map { it.method })
        assertEquals(32, got.sources.single().defaultAudioIndex)
    }

    @Test
    fun theGeneratedSessionIsASafeToken() {
        val real = PlexPlayback(plex.transport(), plex.address)
        val id = (runBlocking { real.playbackInfo(token, item, request()) } as ServerResult.Success).value.playSessionId
        assertTrue(Regex("[A-Za-z0-9_-]{1,64}").matches(checkNotNull(id).value))
    }
}

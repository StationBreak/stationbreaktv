// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlayMethod
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackReport
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** Check-in bodies in the shape of the Emby Playback Check-ins page. Values are invented. */
class EmbyReportTest {
    private val emby = FakeEmby()
    private val token = fake("token")
    private val session by lazy { testSession(emby.address, token = token) }
    private val report =
        PlaybackReport(
            ItemId("movie1"),
            MediaSourceId("source1"),
            PlaySessionId("play1"),
            3.seconds,
            isPaused = true,
            playMethod = PlayMethod.DirectPlay,
            canSeek = true,
        )

    @AfterTest
    fun tearDown() = emby.close()

    @Test
    fun startPostsTheDocumentedFieldsAndNoTokenInTheUrl() {
        emby.on("POST", "/emby/Sessions/Playing") { emby.json("{}") }
        assertEquals(Unit, runBlocking { testAdapter().reportStart(session, report) }.getOrNull())
        val sent = emby.requests("/emby/Sessions/Playing").single()
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
        val body = Json.parseToJsonElement(sent.body!!.utf8()).jsonObject
        assertEquals("movie1", body.getValue("ItemId").jsonPrimitive.content)
        assertEquals("source1", body.getValue("MediaSourceId").jsonPrimitive.content)
        assertEquals("play1", body.getValue("PlaySessionId").jsonPrimitive.content)
        assertEquals(
            30_000_000L,
            body
                .getValue("PositionTicks")
                .jsonPrimitive.content
                .toLong(),
        )
        assertEquals("true", body.getValue("IsPaused").jsonPrimitive.content)
        assertEquals("DirectPlay", body.getValue("PlayMethod").jsonPrimitive.content)
        assertEquals("true", body.getValue("CanSeek").jsonPrimitive.content)
        assertNull(body["EventName"])
        assertNull(body["Failed"])
    }

    @Test
    fun progressNamesThePeriodicEvent() {
        emby.on("POST", "/emby/Sessions/Playing/Progress") { emby.json("{}") }
        runBlocking { testAdapter().reportProgress(session, report.copy(isPaused = false, playMethod = null)) }
        val body =
            Json
                .parseToJsonElement(
                    emby
                        .requests("/emby/Sessions/Playing/Progress")
                        .single()
                        .body!!
                        .utf8(),
                ).jsonObject
        assertEquals("TimeUpdate", body.getValue("EventName").jsonPrimitive.content)
        assertEquals("false", body.getValue("IsPaused").jsonPrimitive.content)
        assertFalse("PlayMethod" in body)
    }

    @Test
    fun aFailedStopSendsFailedAndLeavesTheProgressFieldsOff() {
        emby.on("POST", "/emby/Sessions/Playing/Stopped") { emby.json("{}") }
        runBlocking { testAdapter().reportStopped(session, report, failed = true) }
        val body =
            Json
                .parseToJsonElement(
                    emby
                        .requests("/emby/Sessions/Playing/Stopped")
                        .single()
                        .body!!
                        .utf8(),
                ).jsonObject
        assertEquals("true", body.getValue("Failed").jsonPrimitive.content)
        assertFalse("IsPaused" in body)
        assertFalse("PlayMethod" in body)
        assertFalse("CanSeek" in body)
        assertFalse("EventName" in body)
    }

    @Test
    fun aNormalStopOmitsFailed() {
        emby.on("POST", "/emby/Sessions/Playing/Stopped") { emby.json("{}") }
        runBlocking { testAdapter().reportStopped(session, report, failed = false) }
        val body =
            Json
                .parseToJsonElement(
                    emby
                        .requests("/emby/Sessions/Playing/Stopped")
                        .single()
                        .body!!
                        .utf8(),
                ).jsonObject
        assertFalse("Failed" in body)
    }

    @Test
    fun aRejectedTokenIsSessionExpired() {
        emby.on("POST", "/emby/Sessions/Playing") { emby.status(401) }
        val error = runBlocking { testAdapter().reportStart(session, report) }.errorOrNull()
        assertIs<MediaServerError.SessionExpired>(error)
    }
}

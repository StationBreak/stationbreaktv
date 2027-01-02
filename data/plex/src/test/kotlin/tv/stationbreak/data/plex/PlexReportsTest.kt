// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.UserItemState
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

// Shapes recorded in #1505 (timeline, scrobble and the item's viewOffset/viewCount) and the documented metadata
// fields; ids and values are invented. The timeline answer is not read, so none is modelled.
private const val ITEM_JSON = """{"MediaContainer":{"Metadata":[{"ratingKey":"7","duration":6000000}]}}"""

class PlexReportsTest {
    private val plex = FakePlexTv { json(ITEM_JSON) }
    private val raw = fake("server")
    private val token = AccessToken(raw)
    private val item = NumericIds.fromWire("7")
    private val memo = PlexDurationMemo()
    private val reports = PlexReports(plex.transport(), plex.address, memo)

    @AfterTest
    fun close() = plex.close()

    private fun report(
        position: Duration = 75.seconds,
        paused: Boolean = false,
    ) = PlaybackReport(item, MediaSourceId("11"), null, position, isPaused = paused)

    private fun <T> ok(result: ServerResult<T>): T = (result as ServerResult.Success).value

    private fun entry(fields: String) = json("""{"MediaContainer":{"Metadata":[{"ratingKey":"7"$fields}]}}""")

    private fun timelines() = plex.log.filter { it.url.encodedPath == "/:/timeline" }

    @Test
    fun aStartIsOneTimelinePutWithTheItemsDurationAndTheTokenInTheHeaderOnly() =
        runBlocking {
            ok(reports.start(token, report()))

            assertEquals(listOf("/library/metadata/7", "/:/timeline"), plex.log.map { it.url.encodedPath })
            val sent = timelines().single()
            assertEquals("PUT", sent.method)
            val query = sent.url.queryParameterNames.associateWith { sent.url.queryParameter(it) }
            assertEquals(
                mapOf(
                    "ratingKey" to "7",
                    "key" to "/library/metadata/7",
                    "state" to "playing",
                    "time" to "75000",
                    "duration" to "6000000",
                    "identifier" to "com.plexapp.plugins.library",
                ),
                query,
            )
            assertTrue(plex.log.all { it.headers["X-Plex-Token"] == raw })
            assertFalse(plex.log.any { raw in it.url.toString() })
        }

    @Test
    fun theDurationIsReadOnceForTheItemBeingPlayed() =
        runBlocking {
            ok(reports.start(token, report(Duration.ZERO)))
            ok(reports.progress(token, report(10.seconds)))
            ok(reports.progress(token, report(20.seconds)))

            assertEquals(1, plex.log.count { it.url.encodedPath == "/library/metadata/7" })
            assertEquals(listOf("0", "10000", "20000"), timelines().map { it.url.queryParameter("time") })
        }

    @Test
    fun aMissingDurationIsNotKeptAndAnotherServersItemNeverBorrowsOne() =
        runBlocking {
            plex.reply = { entry("") }
            ok(reports.start(token, report()))
            ok(reports.progress(token, report()))
            assertEquals(2, plex.log.count { it.url.encodedPath == "/library/metadata/7" })
            // The item named no length, so none is sent.
            assertTrue(timelines().all { it.url.queryParameter("duration") == null })

            plex.reply = { json(ITEM_JSON) }
            ok(reports.progress(token, report()))
            val other = ServerAddress(Scheme.Https, "other.example.net", 443)
            assertEquals(6_000_000L, memo.get(plex.address, item))
            assertEquals(null, memo.get(other, item))
        }

    @Test
    fun pausedAndStoppedStatesAreSentAtTheReportedPosition() =
        runBlocking {
            ok(reports.progress(token, report(paused = true)))
            ok(reports.stopped(token, report(90500.milliseconds)))

            val timelines = timelines()
            assertEquals(listOf("paused", "stopped"), timelines.map { it.url.queryParameter("state") })
            assertEquals("90500", timelines.last().url.queryParameter("time"))
        }

    @Test
    fun aFailedDurationReadIsTheFailureAndNothingIsReported() =
        runBlocking {
            plex.reply = { status(404) }

            val result = reports.start(token, report())

            assertEquals(ServerResult.Failure(MediaServerError.NotFound()), result)
            assertTrue(timelines().isEmpty())
        }

    @Test
    fun markPlayedIsAScrobbleWithTheLibraryIdentifier() =
        runBlocking {
            plex.reply = { json("") }

            ok(reports.markPlayed(token, item))

            val sent = plex.log.single()
            assertEquals("PUT", sent.method)
            assertEquals("/:/scrobble", sent.url.encodedPath)
            assertEquals("com.plexapp.plugins.library", sent.url.queryParameter("identifier"))
            assertEquals("7", sent.url.queryParameter("key"))
            assertEquals(raw, sent.headers["X-Plex-Token"])
        }

    @Test
    fun userDataReadsViewOffsetAndViewCountAndAnUnplayedItemHasNeither() =
        runBlocking {
            plex.reply = { entry(""","viewOffset":70000,"viewCount":2""") }
            assertEquals(UserItemState(70.seconds, true), ok(reports.userData(token, item)))

            plex.reply = { entry("") }
            assertEquals(UserItemState(Duration.ZERO, false), ok(reports.userData(token, item)))

            plex.reply = { entry(""","viewOffset":"x","viewCount":-1""") }
            assertEquals(UserItemState(Duration.ZERO, false), ok(reports.userData(token, item)))

            plex.reply = { entry(""","viewOffset":-5000""") }
            assertEquals(UserItemState(Duration.ZERO, false), ok(reports.userData(token, item)))
        }

    @Test
    fun resumePointsAreTheOnDeckItemsWithAnOffsetAndAnEpisodeCountsForItsShow() =
        runBlocking {
            plex.reply = {
                json(
                    """{"MediaContainer":{"Metadata":[
                    {"ratingKey":"21","type":"episode","grandparentRatingKey":"5","viewOffset":600000,"duration":1800000},
                    {"ratingKey":"22","type":"episode","grandparentRatingKey":"6","duration":1800000},
                    {"ratingKey":"7","type":"movie","viewOffset":1200000},
                    {"ratingKey":"23","type":"episode","grandparentRatingKey":"5","viewOffset":5000}]}}""",
                )
            }

            val result = ok(reports.resumePoints(token, 5))

            assertEquals(listOf(NumericIds.fromWire("5"), item), result.map { it.title })
            assertEquals(10.minutes, result[0].position)
            assertEquals(30.minutes, result[0].runtime)
            assertEquals(20.minutes, result[1].position)
            assertEquals(listOf("/library/onDeck"), plex.log.map { it.url.encodedPath })
            assertEquals(1, ok(reports.resumePoints(token, 1)).size)
        }
}

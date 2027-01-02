// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.ItemId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/** `resumePoints`: the titles the user started, an episode counted for its series. */
class ResumeCallTest {
    private val jellyfin = FakeJellyfin()
    private val movie = "a".repeat(32)
    private val show = "b".repeat(32)

    @AfterTest
    fun tearDown() = jellyfin.close()

    private val session by lazy { testSession(jellyfin.address) }

    private fun points(limit: Int = 10) = runBlocking { testAdapter().resumePoints(session, limit) }

    @Test
    fun aMovieIsItselfAndTwoEpisodesOfOneShowAreTheShowAtTheFirstOne() {
        jellyfin.on("GET", "/UserItems/Resume") {
            jellyfin.json(
                """{"Items":[
                {"Id":"e1","Type":"Episode","SeriesId":"$show","RunTimeTicks":18000000000,
                 "UserData":{"PlaybackPositionTicks":6000000000}},
                {"Id":"$movie","Type":"Movie","RunTimeTicks":54000000000,
                 "UserData":{"PlaybackPositionTicks":12000000000}},
                {"Id":"e2","Type":"Episode","SeriesId":"$show","UserData":{"PlaybackPositionTicks":1000}},
                {"Id":"m2","Type":"Movie","UserData":{"PlaybackPositionTicks":0}}]}""",
            )
        }

        val result = points(limit = 5).getOrNull()!!

        assertEquals(listOf(ItemId(show), ItemId(movie)), result.map { it.title })
        assertEquals(10.minutes, result[0].position)
        assertEquals(30.minutes, result[0].runtime)
        assertEquals(20.minutes, result[1].position)
    }

    @Test
    fun theCallAsksForTheSignedInUsersVideoAndTheAnswerIsCutToTheLimit() {
        jellyfin.on("GET", "/UserItems/Resume") {
            jellyfin.json(
                """{"Items":[
                {"Id":"$movie","Type":"Movie","UserData":{"PlaybackPositionTicks":10}},
                {"Id":"$show","Type":"Movie","UserData":{"PlaybackPositionTicks":10}}]}""",
            )
        }

        assertEquals(1, points(limit = 1).getOrNull()!!.size)
        val sent = jellyfin.requests("/UserItems/Resume").single()
        assertEquals("Video", sent.url.queryParameter("mediaTypes"))
        assertEquals("3", sent.url.queryParameter("limit"))
        assertEquals(session.userId.value, sent.url.queryParameter("userId"))
    }
}

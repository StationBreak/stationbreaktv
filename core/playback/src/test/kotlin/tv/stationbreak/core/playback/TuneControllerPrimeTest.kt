// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.tracks.TrackPreferences
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.playback.PlaybackTestData.insigniaLike
import tv.stationbreak.core.playback.PlaybackTestData.session
import tv.stationbreak.core.playback.PlaybackTestData.source
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** #1215: a direct play resolved while the listings load is not resolved again when it is tuned. */
class TuneControllerPrimeTest {
    private val server = FakeMediaServer()
    private val urls = RecordingUrls()
    private val player = FakeVideoPlayer()
    private val item = ItemId("item1")
    private val controller = TuneController(PlaybackResolver(server) { insigniaLike() }, server, player) { 1_000L }

    private fun answer() {
        server.playbackInfoResult =
            ServerResult.Success(PlaybackInfo(item, PlaySessionId("ps1"), listOf(source()), urls))
    }

    @Test
    fun aPrimedDirectPlayIsNotResolvedAgain() =
        runTest {
            answer()
            player.script = listOf(playing(1_400, 30.seconds))
            controller.prime(session, item)
            val outcome = controller.tune(session, item, 30.seconds, null) as TuneResult.Played
            assertEquals(1, server.playbackInfoCalls.size)
            assertEquals(listOf("prime", "play"), player.calls.filter { it == "prime" || it == "play" })
            assertEquals(item.value, player.played.single().itemKey)
            assertEquals(Route.DIRECT_PLAY, outcome.resolved.route)
        }

    @Test
    fun aPrimeResolvedWithTheSamePreferencesIsKept() =
        runTest {
            answer()
            player.script = listOf(playing(1_400, 30.seconds))
            val preferences = TrackPreferences(audioLanguage = "eng")
            controller.prime(session, item, preferences)
            val outcome = controller.tune(session, item, 30.seconds, null, preferences) as TuneResult.Played
            assertEquals(1, server.playbackInfoCalls.size)
            assertEquals(listOf("prime", "play"), player.calls.filter { it == "prime" || it == "play" })
            assertEquals(Route.DIRECT_PLAY, outcome.resolved.route)
        }

    @Test
    fun aPrimeResolvedWithOtherPreferencesIsNotReused() =
        runTest {
            answer()
            player.script = listOf(playing(1_400, Duration.ZERO))
            controller.prime(session, item, TrackPreferences(audioLanguage = "eng"))
            val outcome =
                controller.tune(session, item, Duration.ZERO, null, TrackPreferences(audioLanguage = "spa"))
            assertTrue(outcome is TuneResult.Played)
            assertEquals(2, server.playbackInfoCalls.size)
            val opening = player.calls.filter { it == "prime" || it == "dropPrime" || it == "play" }
            assertEquals(listOf("prime", "dropPrime", "play"), opening)
        }

    @Test
    fun aPrimeOfAnotherItemIsDroppedForADifferentTune() =
        runTest {
            answer()
            player.script = listOf(playing(1_400, Duration.ZERO))
            controller.prime(session, item)
            val outcome = controller.tune(session, ItemId("other"), Duration.ZERO, null)
            assertTrue(outcome is TuneResult.Played)
            assertEquals(2, server.playbackInfoCalls.size)
            assertEquals(1, player.played.size)
        }

    private fun playing(
        atMs: Long,
        position: Duration,
    ) = listOf(
        Step { PlayerEvent.FirstFrame(atMs - 50, it) },
        Step { PlayerEvent.Playing(atMs, position, it) },
    )
}

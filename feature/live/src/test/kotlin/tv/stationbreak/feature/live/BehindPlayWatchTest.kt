// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.itemOf
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.playback.PlayControl
import tv.stationbreak.core.playback.PlayNote

/** What a behind play watches and shows (spec 20, #521, #522): its notes, the linger, a play with no controls. */
class BehindPlayWatchTest {
    private val timings = LiveTimings()

    private class Keys(
        val r: Rig,
        val keys: Channel<LiveCommand>,
    ) {
        fun press(command: LiveCommand) {
            keys.trySend(command)
            r.scope.testScheduler.runCurrent()
        }
    }

    /** CH7 with item 1 from minute 0 to 60 and item 2 to 120, joined at minute 10, item 1 playing as [play] says. */
    private suspend fun TestScope.keys(play: (suspend () -> TuneOutcome)? = null): Keys {
        val r = Rig(this, startMin = 10)
        r.schedule.channel(CH7, 7, listOf(program(0, 60, 1), program(60, 120, 2)))
        if (play != null) r.tune.script(itemOf(1), play)
        val keys = Channel<LiveCommand>(Channel.UNLIMITED)
        r.start(commands = keys.receiveAsFlow())
        return Keys(r, keys)
    }

    private fun Rig.stalls() = reports.filterIsInstance<TuneReport.Stalling>().map { it.line() }

    @Test
    fun aStallWhileBehindIsReportedWhenItComes() =
        runTest {
            // The notes are one channel, as the controller's are: the live hold's collector leaves it when the viewer
            // pauses, and the behind play's takes over.
            val notes = Channel<PlayNote>(Channel.UNLIMITED)
            val k =
                keys {
                    TuneOutcome.Playing(flow { delay(3_600_000) }, PlayControl.None, notes = notes.receiveAsFlow())
                }
            k.r.atMin(1)
            k.press(LiveCommand.PlayPause)
            k.press(LiveCommand.PlayPause)
            assertTrue(k.r.stalls().isEmpty())
            notes.trySend(PlayNote.Stall(120_100, 20, 4_000))
            k.r.at(MIN_MS + 1_000)
            assertEquals(listOf("stall posMs=120100 bufferedMs=20 afterMs=4000"), k.r.stalls())
            notes.trySend(PlayNote.Resumed(1_500))
            k.r.at(MIN_MS + 2_000)
            assertEquals("stall resumed ms=1500", k.r.stalls().last())
            assertEquals(2, k.r.stalls().size)
        }

    @Test
    fun theTransportViewHidesAfterTheLingerOnceThePlayResumes() =
        runTest {
            val k = keys()
            k.r.atMin(1)
            k.press(LiveCommand.PlayPause)
            // Paused: the view stays up for as long as the viewer likes.
            k.r.at(MIN_MS + 60_000)
            assertTrue(checkNotNull(k.r.live.transport.value).visible)
            k.press(LiveCommand.PlayPause)
            val lingerMs = timings.bannerLinger.inWholeMilliseconds
            assertTrue(checkNotNull(k.r.live.transport.value).visible)
            k.r.at(2 * MIN_MS + lingerMs - 1)
            assertTrue(checkNotNull(k.r.live.transport.value).visible)
            k.r.at(2 * MIN_MS + lingerMs)
            assertFalse(checkNotNull(k.r.live.transport.value).visible)
        }

    @Test
    fun aToggleOnAPlayWithNoControlsPausesAndResumesWithoutATune() =
        runTest {
            val noControls = object : PlayControl by PlayControl.None {}
            val k = keys { TuneOutcome.Playing(flow { delay(3_600_000) }, noControls) }
            k.r.atMin(1)
            k.press(LiveCommand.PlayPause)
            assertTrue(checkNotNull(k.r.live.transport.value).paused)
            assertFalse(checkNotNull(k.r.live.transport.value).seekable)
            k.press(LiveCommand.PlayPause)
            assertFalse(checkNotNull(k.r.live.transport.value).paused)
            assertEquals(
                1,
                k.r.tune.calls
                    .count { it is Call.Tune || it is Call.TuneHandle },
            )
        }

    private companion object {
        const val MIN_MS = 60_000L
    }
}

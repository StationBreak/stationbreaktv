// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.itemOf
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import kotlin.time.Instant

/** Start over (#1922): one press seeks the item back to the block's in-point, through the behind play's seek. */
class BehindStartOverTest {
    private class Keys(
        val r: Rig,
        val keys: Channel<LiveCommand>,
    ) {
        fun press(command: LiveCommand) {
            keys.trySend(command)
            r.scope.testScheduler.runCurrent()
        }

        val control get() = checkNotNull(r.tune.controlOf(itemOf(1)))
    }

    private val twoShows = listOf(program(0, 60, 1), program(60, 120, 2))

    private suspend fun TestScope.keys(blocks: List<AiringBlock> = twoShows): Keys {
        val r = Rig(this, startMin = 10)
        r.schedule.channel(CH7, 7, blocks)
        val keys = Channel<LiveCommand>(Channel.UNLIMITED)
        r.start(commands = keys.receiveAsFlow())
        return Keys(r, keys)
    }

    private fun Rig.tuneCount() = tune.calls.count { it is Call.Tune || it is Call.TuneHandle }

    @Test
    fun onePressFromLiveSeeksToTheStartAndLeavesTheViewerBehind() =
        runTest {
            val k = keys()
            k.r.atMin(1)
            k.press(LiveCommand.StartOver)
            assertEquals(listOf("seek:0"), k.control.calls)
            val view = checkNotNull(k.r.live.transport.value)
            assertEquals(0L, view.mediaMs)
            assertTrue(view.visible)
            assertEquals(1, k.r.tuneCount())
        }

    @Test
    fun onePressWhileAlreadyBehindSeeksToTheStart() =
        runTest {
            val k = keys()
            k.r.atMin(1)
            k.press(LiveCommand.PlayPause)
            k.press(LiveCommand.Seek(SeekDirection.Back))
            k.press(LiveCommand.SeekReleased)
            k.r.at(MIN + 5_000)
            k.press(LiveCommand.StartOver)
            assertEquals("seek:0", k.control.calls.last())
        }

    @Test
    fun aSplitItemGoesToTheBlocksInPoint() =
        runTest {
            val inPoint = 20 * MIN
            val k = keys(listOf(program(0, 60, 1, mediaStartMs = inPoint), program(60, 120, 2)))
            k.r.atMin(1)
            k.press(LiveCommand.StartOver)
            assertEquals(listOf("seek:$inPoint"), k.control.calls)
        }

    @Test
    fun aPausedPlayStaysPausedAtTheStart() =
        runTest {
            val k = keys()
            k.r.atMin(1)
            k.press(LiveCommand.PlayPause)
            k.press(LiveCommand.StartOver)
            assertEquals(listOf("pause", "seek:0"), k.control.calls)
            assertTrue(checkNotNull(k.r.live.transport.value).paused)
        }

    @Test
    fun nothingHappensOnANonSeekablePlay() =
        runTest {
            val k = keys()
            k.r.atMin(1)
            k.control.seekableValue = false
            k.press(LiveCommand.StartOver)
            assertTrue(k.control.calls.isEmpty())
            assertNull(k.r.live.transport.value)
            k.press(LiveCommand.PlayPause)
            k.press(LiveCommand.StartOver)
            assertEquals(listOf("pause"), k.control.calls)
        }

    @Test
    fun theScheduleIsUnchanged() =
        runTest {
            val k = keys()
            k.r.atMin(1)
            val at = Instant.fromEpochMilliseconds(k.r.nowMs())
            val before = k.r.schedule.airings(at)
            k.press(LiveCommand.StartOver)
            assertEquals(before, k.r.schedule.airings(at))
        }
}

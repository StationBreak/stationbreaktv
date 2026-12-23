// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH9
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import kotlin.time.Duration.Companion.seconds

/** Early presses and the guide's tune when the lineup read fails, succeeds or mixes presses: one line each. */
class TuneEarlyPressesLogTest {
    // A cold launch (day build 20 s), [gaps] seconds apart before each tap; the sitting lands; a slow (10 s) read
    // for the presses; the guide's tune [tuneAfter] seconds after landing; then everything settles.
    private suspend fun TestScope.cold(
        gaps: List<Long>,
        tuneAfter: Long,
        setup: Rig.() -> Unit = {},
    ): Rig {
        val r = Rig(this)
        r.schedule.channel(CH2, 2, listOf(program(0, 600, 2)))
        r.schedule.channel(CH5, 5, listOf(program(0, 600, 5)))
        r.schedule.channel(CH9, 9, listOf(program(0, 600, 9)))
        r.lastChannel.save(r.account, CH5)
        r.setup()
        r.tune.preResolveResult = { false }
        r.schedule.airingsDelayMs = 20_000
        val keys = Channel<LiveCommand>(Channel.UNLIMITED)
        r.start(commands = keys.receiveAsFlow())
        advanceTimeBy(1.seconds)
        r.schedule.airingsDelayMs = 10_000
        for (gap in gaps) {
            advanceTimeBy(gap.seconds)
            keys.trySend(LiveCommand.Flip(FlipDirection.Up))
            keys.trySend(LiveCommand.FlipReleased)
            runCurrent()
        }
        advanceTimeBy((20 + tuneAfter).seconds - gaps.sum().seconds)
        runCurrent()
        keys.trySend(LiveCommand.Tune(CH2))
        advanceTimeBy(60.seconds)
        runCurrent()
        return r
    }

    private fun Rig.droppedReasons() = reports.filterIsInstance<TuneReport.PressDropped>().map { it.reason }

    private fun Rig.earlyFlipLines(): List<String> {
        val flips = reports.filterIsInstance<TuneReport.Flip>()
        return flips.filter { it.via == null }.map { it.outcome }
    }

    @Test
    fun aFailedLineupReadClearsTheQueueAndEveryPressHasOneLine() =
        runTest {
            // The read made for the handed-on presses fails (reads 2 and 3 are the refresh and the presses'); the tune
            // that follows finds nothing queued, so it adds no dropped line.
            val r = cold(listOf(0, 5), tuneAfter = 30) { schedule.airingsFailOn = setOf(2, 3) }
            assertEquals(emptyList<String>(), r.droppedReasons())
            assertEquals(listOf("superseded", "failed"), r.earlyFlipLines())
        }

    @Test
    fun aLaterTuneAfterASuccessfulReadAddsNoLineForTheEarlyPresses() =
        runTest {
            // The presses were applied by a read that finished before the tune: they left their lines then, and the
            // tune finds none of them queued or logged (a fresh press later is its own press).
            val r = cold(listOf(0, 5), tuneAfter = 30)
            assertEquals(emptyList<String>(), r.droppedReasons())
            assertEquals(2, r.earlyFlipLines().size)
        }

    @Test
    fun loggedAndAbsorbedEarlyPressesEachHaveExactlyOneLine() =
        runTest {
            // Taps at 0, 5, 5 and 10 s: the first and third waited out the settle (a line each), the second was
            // absorbed by the third (none of its own, dropped by the tune); the fourth is the tail (line: the tune).
            val r = cold(listOf(0, 5, 0, 5), tuneAfter = 1)
            assertEquals(listOf("superseded-by-tune"), r.droppedReasons())
            assertEquals(listOf("superseded", "superseded", "superseded"), r.earlyFlipLines())
        }
}

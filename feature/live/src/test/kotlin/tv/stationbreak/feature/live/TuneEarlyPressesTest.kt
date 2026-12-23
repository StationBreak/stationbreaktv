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

/** Early presses (made before the first sitting) handed on, then replaced by the guide's tune: one line per press. */
class TuneEarlyPressesTest {
    // A cold launch: the day build takes 20 s; [presses] taps are made at [gaps] apart, then the sitting lands and the
    // guide's tune replaces the presses while they wait for a (slow, 10 s) lineup read.
    private suspend fun TestScope.tuneOverEarlyPresses(gaps: List<Long>): Rig {
        val r = Rig(this)
        r.schedule.channel(CH2, 2, listOf(program(0, 600, 2)))
        r.schedule.channel(CH5, 5, listOf(program(0, 600, 5)))
        r.schedule.channel(CH9, 9, listOf(program(0, 600, 9)))
        r.lastChannel.save(r.account, CH5)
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
        // The sitting lands 20 s in; the presses then wait 10 s for the lineup read, and the tune comes 1 s into it.
        advanceTimeBy(21.seconds - gaps.sum().seconds)
        runCurrent()
        keys.trySend(LiveCommand.Tune(CH2))
        advanceTimeBy(40.seconds)
        runCurrent()
        return r
    }

    private fun Rig.supersededByTune(): List<TuneReport.PressDropped> {
        val dropped = reports.filterIsInstance<TuneReport.PressDropped>()
        return dropped.filter { it.reason == "superseded-by-tune" }
    }

    private fun Rig.earlyFlipLines(): List<String> {
        val flips = reports.filterIsInstance<TuneReport.Flip>()
        return flips.filter { it.via == null }.map { it.outcome }
    }

    @Test
    fun earlyPressesThatWaitedOutTheSettleHaveTheirFlipLineAndNoDroppedLine() =
        runTest {
            // Three taps, each well past the settle after the one before: the first two have their flip line when the
            // sitting lands, the third (the tail) when the tune replaces it.
            val r = tuneOverEarlyPresses(listOf(0, 5, 5))
            assertEquals(emptyList<TuneReport>(), r.supersededByTune())
            assertEquals(listOf("superseded", "superseded", "superseded"), r.earlyFlipLines())
        }

    @Test
    fun twoEqualEarlyPressesAreTwoPressesNotOne() =
        runTest {
            // Two taps in the same instant (equal direction and instant): the second is the tail and has its flip line;
            // the first was absorbed inside the settle, wrote none, and is dropped by the tune. Not both skipped.
            val r = tuneOverEarlyPresses(listOf(0, 0))
            assertEquals(1, r.supersededByTune().size)
            assertEquals(listOf("superseded"), r.earlyFlipLines())
        }
}

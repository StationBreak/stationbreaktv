// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH9
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import kotlin.time.Duration.Companion.seconds

/**
 * A cold launch (day build 20 s), [gaps] seconds apart before each early tap; the sitting lands; a slow (10 s) lineup
 * read for the presses; the guide's tune [tuneAfter] seconds after landing; then [settle] seconds to end.
 */
internal suspend fun TestScope.coldLaunchWithEarlyPresses(
    gaps: List<Long>,
    tuneAfter: Long,
    settle: Long,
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
    advanceTimeBy(settle.seconds)
    runCurrent()
    return r
}

/** The outcomes of the flip lines the early presses wrote (those without a `via`). */
internal fun Rig.earlyFlipLines(): List<String> {
    val flips = reports.filterIsInstance<TuneReport.Flip>()
    return flips.filter { it.via == null }.map { it.outcome }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.lineup.ChannelAiring
import tv.stationbreak.core.domain.lineup.FakeSchedule
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.domain.lineup.ScheduleSource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** [Flipper.lineup] joins the refresh in flight, also when a newer refresh replaces it (#395). */
class FlipperLineupTest {
    @Test
    fun aRefreshReplacedByANewerRefreshIsStillOneRead() =
        runTest {
            val schedule =
                FakeSchedule().also {
                    it.channel(CH5, 5, listOf(program(0, 600, 5)))
                    it.airingsDelayMs = 500
                }
            val flipper =
                Flipper(
                    schedule,
                    Clock.System,
                    LiveTimings(),
                    Screen(LiveState.BuildingChannels),
                    Tuned(),
                    {},
                    backgroundScope,
                    { null },
                    { FlipOrder(emptyList()) },
                ) {}
            flipper.refresh()
            runCurrent()
            val waiter = async { flipper.lineup() }
            runCurrent()
            advanceTimeBy(100.milliseconds)
            flipper.refresh()
            advanceTimeBy(1000.milliseconds)
            runCurrent()
            waiter.await()
            // Two refreshes (the first cancelled mid-read) and no third read by the waiter.
            assertEquals(2, schedule.airingsCalls)
        }

    // #536: a read started before the change holds the old lineup, and must not land over the newer one.
    @Test
    fun aLineupChangeCancelsTheRefreshInFlight() =
        runTest {
            val schedule = FakeSchedule().also { it.channel(CH5, 5, listOf(program(0, 600, 5))) }
            var readMs = 500L
            val held =
                object : ScheduleSource by schedule {
                    // Takes its snapshot when asked, then takes its time handing it back.
                    override suspend fun airings(at: Instant): List<ChannelAiring> {
                        val snapshot = schedule.airings(at)
                        delay(readMs)
                        return snapshot
                    }
                }
            val flipper =
                Flipper(
                    held,
                    Clock.System,
                    LiveTimings(),
                    Screen(LiveState.BuildingChannels),
                    Tuned(),
                    {},
                    backgroundScope,
                    { null },
                    { FlipOrder(emptyList()) },
                ) {}
            flipper.refresh()
            runCurrent()
            schedule.channel(CH7, 7, listOf(program(0, 600, 7)))
            readMs = 50
            flipper.lineupChanged()
            advanceTimeBy(1000.milliseconds)
            runCurrent()

            assertEquals(2, flipper.lineup().size)
        }
}

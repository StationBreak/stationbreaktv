// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import tv.stationbreak.core.domain.lineup.RebuildPending
import tv.stationbreak.core.domain.lineup.RestOfTodayService
import tv.stationbreak.core.domain.lineup.RestOfTodayStatus
import tv.stationbreak.core.domain.lineup.TodayRebuild
import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.domain.lineup.starter
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/** The action's status and guard (#1634): pending from the household's changes and the record; one run at a time. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RestOfTodayTest : HouseholdRepairTestBase() {
    private val movies = (0 until 4).map { film(400 + it, "Comedy", rating = "PG-13") }
    private val teens = starter("frights", 70, ChannelState.On, rules("Teens", Source.Genre("Comedy")))

    private var nowMs = atMs

    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(nowMs)
        }

    // The status of the active account's changes over [rig], with the rebuild [rebuilder] gives.
    private fun TestScope.pendingOf(rig: Rig): RebuildPending =
        RebuildPending(rig.household, flowOf(ACCOUNT), rig.service, rig.repairer, backgroundScope, clock)

    // The background work answers on real threads (a day's read): run the scope until [done].
    private fun TestScope.settle(done: () -> Boolean) {
        repeat(SETTLE_TRIES) {
            runCurrent()
            if (done()) return
            Thread.sleep(SETTLE_MS)
        }
        check(done()) { "did not settle" }
    }

    private fun rebuilder(outcome: RebuildOutcome = RebuildOutcome.Done): Pair<TodayRebuild, () -> Int> {
        var calls = 0
        return TodayRebuild {
            calls++
            outcome
        } to { calls }
    }

    private fun rigWith(): Rig = household(movies, teens)

    @Test
    fun withNothingChanged_itIsUpToDate_andARebuildHasNothingToDo() =
        runTest {
            val rig = rigWith()
            val (rebuilder, calls) = rebuilder()
            val service = RestOfTodayService(rebuilder, pendingOf(rig), backgroundScope)
            runCurrent()

            assertEquals(RestOfTodayStatus.Idle(false), service.status.value)
            assertEquals(RebuildOutcome.NothingToDo, service.rebuild())
            assertEquals(0, calls())
        }

    @Test
    fun aChangeOfTheList_isPending_untilARebuild() =
        runTest {
            val rig = rigWith()
            val (rebuilder, calls) = rebuilder()
            val service = RestOfTodayService(rebuilder, pendingOf(rig), backgroundScope)
            runCurrent()

            rig.household.moveToBand(ACCOUNT, movies[0].item.id, NumberBand.Adults)
            settle { service.status.value == RestOfTodayStatus.Idle(true) }

            assertEquals(RebuildOutcome.Done, service.rebuild())
            runCurrent()
            assertEquals(1, calls())
            assertEquals(RestOfTodayStatus.Idle(false), service.status.value)
            assertEquals(RebuildOutcome.NothingToDo, service.rebuild())
        }

    @Test
    fun aRebuildThatFails_leavesItPending() =
        runTest {
            val rig = rigWith()
            val (rebuilder, _) = rebuilder(RebuildOutcome.Failed)
            val service = RestOfTodayService(rebuilder, pendingOf(rig), backgroundScope)
            runCurrent()
            rig.household.moveToBand(ACCOUNT, movies[0].item.id, NumberBand.Adults)
            settle { service.status.value == RestOfTodayStatus.Idle(true) }

            assertEquals(RebuildOutcome.Failed, service.rebuild())
            runCurrent()
            assertEquals(RestOfTodayStatus.Idle(true), service.status.value)
        }

    @Test
    fun theDayRoll_clearsIt() =
        runTest {
            val rig = rigWith()
            val (rebuilder, _) = rebuilder()
            val pending = pendingOf(rig)
            val service = RestOfTodayService(rebuilder, pending, backgroundScope)
            runCurrent()
            rig.household.moveToBand(ACCOUNT, movies[0].item.id, NumberBand.Adults)
            settle { service.status.value == RestOfTodayStatus.Idle(true) }

            val dayEnd = rig.day(teens.id).epochEndMs
            nowMs = dayEnd
            advanceTimeBy(dayEnd - atMs + 1)
            runCurrent()

            assertEquals(RestOfTodayStatus.Idle(false), service.status.value)
        }

    @Test
    fun aHouseholdFixWithABlockAhead_isPending_afterARestart() =
        runTest {
            val rig = rigWith()
            rig.hide(movies[0].item.id)
            assertEquals(true, rig.checked() > 0)
            val restarted = rig.restarted(lineupOf(teens))
            // The record is read by the service once the lineup is loaded, as at the app's start.
            assertEquals(true, restarted.record().fixes.any { it.household })
            val (rebuilder, _) = rebuilder()
            val service = RestOfTodayService(rebuilder, pendingOf(restarted), backgroundScope)
            settle { service.status.value == RestOfTodayStatus.Idle(true) }
        }

    @Test
    fun aSecondCallWhileOneRuns_isRefused_andDoesNotQueue() =
        runTest {
            val rig = rigWith()
            val gate = CompletableDeferred<Unit>()
            var calls = 0
            val slow =
                TodayRebuild {
                    calls++
                    gate.await()
                    RebuildOutcome.Done
                }
            val service = RestOfTodayService(slow, pendingOf(rig), backgroundScope)
            runCurrent()
            rig.household.moveToBand(ACCOUNT, movies[0].item.id, NumberBand.Adults)
            settle { service.status.value == RestOfTodayStatus.Idle(true) }

            val first = async { service.rebuild() }
            runCurrent()
            assertEquals(RestOfTodayStatus.Running, service.status.value)
            assertEquals(RebuildOutcome.AlreadyRunning, service.rebuild())
            gate.complete(Unit)

            assertEquals(RebuildOutcome.Done, first.await())
            assertEquals(1, calls)
            runCurrent()
            assertEquals(RestOfTodayStatus.Idle(false), service.status.value)
        }

    private companion object {
        const val SETTLE_TRIES = 200
        const val SETTLE_MS = 25L
    }
}

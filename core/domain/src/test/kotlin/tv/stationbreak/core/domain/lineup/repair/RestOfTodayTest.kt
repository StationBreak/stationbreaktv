// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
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
import tv.stationbreak.core.domain.lineup.TodayEnds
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

    // The end of today the changes read: fixed, so that every step runs on the test's own scheduler.
    private var endMs: Long? = atMs + DAY_MS

    private val ends = TodayEnds { _, _ -> endMs }

    // The status of the active account's changes over [rig].
    private fun TestScope.pendingOf(rig: Rig): RebuildPending =
        RebuildPending(rig.household, flowOf(ACCOUNT), rig.service, ends, backgroundScope, clock)

    // The timers and collectors the scope holds now.
    private fun TestScope.jobs(): Int = backgroundScope.coroutineContext[Job]!!.children.count()

    private var moved = 0

    // [count] changes of the list, each a move of a title to a band other than the one it was in.
    private suspend fun Rig.changes(count: Int) {
        repeat(count) {
            val band = if (moved / movies.size % 2 == 0) NumberBand.Adults else NumberBand.Kids
            household.moveToBand(ACCOUNT, movies[moved % movies.size].item.id, band)
            moved++
        }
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
            runCurrent()

            assertEquals(RebuildOutcome.Done, service.rebuild())
            runCurrent()
            assertEquals(1, calls())
            assertEquals(RestOfTodayStatus.Idle(false), service.status.value)
            assertEquals(RebuildOutcome.NothingToDo, service.rebuild())
        }

    // #1817: the app builds the signal at start, and the action only when a screen first asks for it.
    @Test
    fun aChangeMadeBeforeTheActionIsFirstAskedFor_isOnOffer() =
        runTest {
            val rig = rigWith()
            val pending = pendingOf(rig)
            runCurrent()
            rig.household.moveToBand(ACCOUNT, movies[0].item.id, NumberBand.Adults)
            runCurrent()

            val service = RestOfTodayService(rebuilder().first, pending, backgroundScope)
            runCurrent()

            assertEquals(RestOfTodayStatus.Idle(true), service.status.value)
        }

    // #1817: the line a TV log shows says whether a day on air gave an end, never which title.
    @Test
    fun aChangeIsReported_withWhetherADayGaveAnEnd() =
        runTest {
            val rig = rigWith()
            val lines = mutableListOf<String>()
            val pending =
                RebuildPending(rig.household, flowOf(ACCOUNT), rig.service, ends, backgroundScope, clock, lines::add)
            val service = RestOfTodayService(rebuilder().first, pending, backgroundScope)
            runCurrent()

            rig.household.moveToBand(ACCOUNT, movies[0].item.id, NumberBand.Adults)
            runCurrent()
            endMs = null
            rig.household.moveToBand(ACCOUNT, movies[1].item.id, NumberBand.Adults)
            runCurrent()

            assertEquals(listOf("RebuildPending noted end=ahead", "RebuildPending noted end=none"), lines)
            assertEquals(RestOfTodayStatus.Idle(true), service.status.value)
        }

    @Test
    fun aRebuildThatFails_leavesItPending() =
        runTest {
            val rig = rigWith()
            val (rebuilder, _) = rebuilder(RebuildOutcome.Failed)
            val service = RestOfTodayService(rebuilder, pendingOf(rig), backgroundScope)
            runCurrent()
            rig.household.moveToBand(ACCOUNT, movies[0].item.id, NumberBand.Adults)
            runCurrent()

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
            runCurrent()

            nowMs = atMs + DAY_MS
            advanceTimeBy(DAY_MS + 1)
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
            runCurrent()

            assertEquals(RestOfTodayStatus.Idle(true), service.status.value)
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
            runCurrent()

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

    @Test
    fun aBatchOfChanges_leavesOneTimer_whichEndsWithTheDay() =
        runTest {
            val rig = rigWith()
            val pending = pendingOf(rig)
            runCurrent()
            val base = jobs()

            rig.changes(15)
            runCurrent()

            assertEquals(base + 1, jobs(), "one timer for the account, not one per change")
            assertEquals(true, pending.pending.value)
            advanceTimeBy(DAY_MS - 1)
            assertEquals(true, pending.pending.value)
            nowMs = atMs + DAY_MS
            advanceTimeBy(1)
            runCurrent()
            assertEquals(false, pending.pending.value)
            assertEquals(base, jobs(), "the timer is gone with the day")
        }

    @Test
    fun aRebuild_cancelsTheTimer_butNotAChangeMadeDuringIt() =
        runTest {
            val rig = rigWith()
            val pending = pendingOf(rig)
            runCurrent()
            val base = jobs()
            rig.changes(3)
            runCurrent()
            val mark = pending.mark()

            rig.changes(1)
            runCurrent()
            pending.rebuilt(mark)
            runCurrent()
            assertEquals(true, pending.pending.value, "the change made after the mark is not in the rebuild")
            assertEquals(base + 1, jobs())

            pending.rebuilt(pending.mark())
            runCurrent()

            assertEquals(false, pending.pending.value)
            assertEquals(base, jobs(), "no timer sleeps on after a rebuild")
        }

    @Test
    fun aChangeWithNoDayBuilt_staysPending_withNoTimer_untilARebuild() =
        runTest {
            val rig = rigWith()
            val pending = pendingOf(rig)
            runCurrent()
            val base = jobs()
            endMs = null

            rig.changes(2)
            runCurrent()

            assertEquals(true, pending.pending.value)
            assertEquals(base, jobs(), "no end to wait for")
            advanceTimeBy(DAY_MS * 2)
            assertEquals(true, pending.pending.value)

            pending.rebuilt(pending.mark())
            runCurrent()
            assertEquals(false, pending.pending.value)
        }

    @Test
    fun aLaterChange_setsTheEndAChangeWithNoDayBuiltCouldNotRead() =
        runTest {
            val rig = rigWith()
            val pending = pendingOf(rig)
            runCurrent()
            val base = jobs()
            endMs = null
            rig.changes(1)
            runCurrent()

            endMs = atMs + DAY_MS
            rig.changes(1)
            runCurrent()
            assertEquals(base + 1, jobs())
            nowMs = atMs + DAY_MS
            advanceTimeBy(DAY_MS)
            runCurrent()

            assertEquals(false, pending.pending.value)
            assertEquals(base, jobs())
        }

    private companion object {
        const val DAY_MS = 6 * 3_600_000L
    }
}

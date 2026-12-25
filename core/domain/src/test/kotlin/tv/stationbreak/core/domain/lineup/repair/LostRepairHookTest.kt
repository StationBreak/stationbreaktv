// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.LineupEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal class LostRepairHookTest : RepairTestBase() {
    private val events = mutableListOf<LineupEvent>()
    private val asked = mutableListOf<Long>()
    private val lines = mutableListOf<String>()
    private var answers = ArrayDeque<RepairOutcome<Int>>()

    private fun hook() =
        LostRepairHook(
            repair = { _: LibraryAccount, at: Long ->
                asked += at
                answers.removeFirst()
            },
            nowMs = { atMs },
            report = { events += it },
            log = { lines += it },
        )

    private fun run(vararg outcomes: RepairOutcome<Int>) {
        answers = ArrayDeque(outcomes.toList())
        runBlocking { hook()(ACCOUNT) }
    }

    @Test
    fun saved_isDone() {
        run(RepairOutcome.Saved(2))
        assertEquals(1, asked.size)
        assertTrue(events.isEmpty())
    }

    // #1817: the line a TV log shows says how the check ended, with a count and no title.
    @Test
    fun theOutcomeIsLogged_afterTheRetry() {
        run(RepairOutcome.Stale, RepairOutcome.Saved(3))
        assertEquals(listOf("LostRepair saved fixes=3"), lines)
    }

    @Test
    fun stale_isRetriedOnce_andThenDone() {
        run(RepairOutcome.Stale, RepairOutcome.Saved(1))
        assertEquals(2, asked.size)
        assertTrue(events.isEmpty())
    }

    @Test
    fun stale_twice_isReported_andNotRetriedAgain() {
        run(RepairOutcome.Stale, RepairOutcome.Stale)
        assertEquals(2, asked.size)
        assertEquals(listOf(LineupEvent.LostRepairNotSaved), events)
    }

    @Test
    fun selectionUnknown_andNoLineup_doNothingFurther() {
        run(RepairOutcome.SelectionUnknown)
        run(RepairOutcome.NoLineup)
        assertEquals(2, asked.size)
        assertTrue(events.isEmpty())
    }

    @Test
    fun otherOutcomes_areReported_notRetried() {
        val others = listOf(RepairOutcome.Refused, RepairOutcome.UndoFailed, RepairOutcome.Unsaved)
        for (outcome in others + RepairOutcome.AlreadySaved) {
            events.clear()
            asked.clear()
            run(outcome)
            assertEquals(1, asked.size, "$outcome")
            assertEquals(listOf(LineupEvent.LostRepairNotSaved), events, "$outcome")
        }
    }

    @Test
    fun theRepairIsAskedAtTheTimeNow_andReadsThePlayableLibrariesItself() {
        run(RepairOutcome.Saved(0))
        assertEquals(listOf(atMs), asked)
    }

    @Test
    fun cancellation_reachesTheCaller() {
        val cancelling =
            LostRepairHook({ _, _ -> throw CancellationException("stop") }, { atMs }, report = { events += it })
        assertFailsWith<CancellationException> { runBlocking { cancelling(ACCOUNT) } }
    }
}

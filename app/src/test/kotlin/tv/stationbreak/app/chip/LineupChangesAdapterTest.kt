// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.lineup.InMemoryHouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import tv.stationbreak.core.domain.lineup.RestOfToday
import tv.stationbreak.core.domain.lineup.RestOfTodayStatus
import tv.stationbreak.core.domain.lineup.chip.ChangeTitle
import tv.stationbreak.core.domain.lineup.chip.ChipPin
import tv.stationbreak.core.domain.lineup.chip.LineupChanges
import tv.stationbreak.core.domain.lineup.chip.PinGrace
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.ui.chip.ChangeRow
import tv.stationbreak.core.ui.chip.ChangeTitleKind
import tv.stationbreak.core.ui.chip.ChangeWhat
import tv.stationbreak.core.ui.chip.ChipBand
import tv.stationbreak.core.ui.chip.ChipReply
import tv.stationbreak.core.ui.chip.RebuildReply
import tv.stationbreak.core.ui.chip.RebuildState

/** The Lineup changes port over the real list: names map one to one, and a row listed is the row undone. */
class LineupChangesAdapterTest {
    private val account = LibraryAccount(ServerId("s"), UserId("u"))
    private val id = CanonicalId.parse("1".repeat(32))
    private val store = InMemoryHouseholdOverrideStore()
    private val lock = FakeKidsLock()
    private val gate = ChipPin(lock, PinGrace(MonotonicClock { 0L }))
    private val changes =
        LineupChanges(
            store,
            InMemoryLibraryRepository(),
            MutableStateFlow<LibraryAccount?>(account),
            gate,
            FakeProEntitlement(initial = true),
        )
    private val rest = FakeRestOfToday()
    private val port = LineupChangesAdapter(changes, rest, gate)

    private class FakeRestOfToday : RestOfToday {
        override val status = MutableStateFlow<RestOfTodayStatus>(RestOfTodayStatus.Idle(pending = true))
        var outcome = RebuildOutcome.Done
        var calls = 0

        override suspend fun rebuild(): RebuildOutcome {
            calls++
            return outcome
        }
    }

    @Test
    fun everyMirroredNameIsInTheDomain() {
        ChangeTitle.entries.forEach { ChangeTitleKind.valueOf(it.name) }
        assertEquals(ChangeTitle.entries.size, ChangeTitleKind.entries.size)
        NumberBand.entries.forEach { ChipBand.valueOf(it.name) }
    }

    @Test
    fun aListedRowIsUndoneByItsOwnEntry() =
        runBlocking {
            store.hide(account, id)
            val row = checkNotNull(port.list()).rows.single()
            assertEquals(ChangeWhat.Hidden, row.what)
            assertEquals(ChangeTitleKind.Gone, row.title)
            assertNull(row.name)
            assertEquals(ChipReply.Saved, port.undo(row, null))
            assertTrue(checkNotNull(port.list()).rows.isEmpty())
        }

    @Test
    fun aMoveAndAMarkRoundTripThroughTheirBand() =
        runBlocking {
            store.moveToBand(account, id, NumberBand.Teens)
            val moved = checkNotNull(port.list()).rows.single()
            assertEquals(ChipBand.Teens, moved.band)
            assertEquals(ChangeWhat.Moved, moved.what)
            assertEquals(ChipReply.Saved, port.undo(moved, null))
            store.markExplicit(account, id)
            store.hide(account, id)
            val hidden = checkNotNull(port.list()).rows.single()
            assertEquals(ChangeWhat.HiddenMarkedExplicit, hidden.what)
            port.undo(hidden, null)
            assertEquals(ChangeWhat.Explicit, checkNotNull(port.list()).rows.single().what)
        }

    @Test
    fun aRowWithABadIdOrAMoveWithNoBandIsRefused() =
        runBlocking {
            val bad = ChangeRow("nope", ChangeTitleKind.Movie, ChangeWhat.Hidden, null, null, null)
            assertEquals(ChipReply.Refused, port.undo(bad, null))
            val noBand = ChangeRow(id.value, ChangeTitleKind.Movie, ChangeWhat.Moved, null, null, null)
            assertEquals(ChipReply.Refused, port.undo(noBand, null))
        }

    @Test
    fun aPinIsAskedForThenTaken() =
        runBlocking {
            lock.pin = "1234"
            lock.current.value = lock.current.value.copy(pinSet = true)
            store.hide(account, id)
            val row = checkNotNull(port.list()).rows.single()
            assertEquals(ChipReply.NeedsPin, port.undo(row, null))
            assertEquals(ChipReply.Wrong(triesLeft = 1), port.undo(row, "0000"))
            assertEquals(ChipReply.Saved, port.undo(row, "1234"))
        }

    @Test
    fun theRebuildStateFollowsTheDomainStatus() =
        runBlocking {
            assertEquals(RebuildState.Pending, port.rebuild.first())
            rest.status.value = RestOfTodayStatus.Running
            assertEquals(RebuildState.Running, port.rebuild.first())
            rest.status.value = RestOfTodayStatus.Idle(pending = false)
            assertEquals(RebuildState.UpToDate, port.rebuild.first())
        }

    @Test
    fun everyRebuildOutcomeIsAnswered() =
        runBlocking {
            val expected =
                mapOf(
                    RebuildOutcome.Done to RebuildReply.Done,
                    RebuildOutcome.NothingToDo to RebuildReply.UpToDate,
                    RebuildOutcome.AlreadyRunning to RebuildReply.Running,
                    RebuildOutcome.NoLineup to RebuildReply.Failed,
                    RebuildOutcome.Failed to RebuildReply.Failed,
                    RebuildOutcome.Unavailable to RebuildReply.Failed,
                )
            assertEquals(RebuildOutcome.entries.toSet(), expected.keys)
            for ((outcome, reply) in expected) {
                rest.outcome = outcome
                assertEquals(reply, port.rebuild(null))
            }
        }

    @Test
    fun theRebuildAsksForThePinLikeAnUndoAndDoesNotRunWithoutIt() =
        runBlocking {
            lock.pin = "1234"
            lock.current.value = lock.current.value.copy(pinSet = true)
            assertEquals(RebuildReply.NeedsPin, port.rebuild(null))
            assertEquals(RebuildReply.Wrong(triesLeft = 1), port.rebuild("0000"))
            assertEquals(0, rest.calls)
            assertEquals(RebuildReply.Done, port.rebuild("1234"))
            assertEquals(1, rest.calls)
            // The right PIN opened the grace window, so the next rebuild and an undo need none.
            assertEquals(RebuildReply.Done, port.rebuild(null))
        }
}

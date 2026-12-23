// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import kotlinx.coroutines.flow.MutableStateFlow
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

/** The Lineup changes port over the real list: names map one to one, and a row listed is the row undone. */
class LineupChangesAdapterTest {
    private val account = LibraryAccount(ServerId("s"), UserId("u"))
    private val id = CanonicalId.parse("1".repeat(32))
    private val store = InMemoryHouseholdOverrideStore()
    private val lock = FakeKidsLock()
    private val changes =
        LineupChanges(
            store,
            InMemoryLibraryRepository(),
            MutableStateFlow<LibraryAccount?>(account),
            ChipPin(lock, PinGrace(MonotonicClock { 0L })),
            FakeProEntitlement(initial = true),
        )
    private val port = LineupChangesAdapter(changes)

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
}

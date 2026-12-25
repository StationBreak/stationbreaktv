// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.lineup.InMemoryHouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideEntry
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.domain.lineup.TitleWhereabouts
import tv.stationbreak.core.domain.lineup.WhereChannel
import tv.stationbreak.core.domain.lineup.Whereabouts
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The Lineup changes screen's logic (#991): its rows, their order and names, and undo behind the PIN. */
class LineupChangesTest {
    private val account = LibraryAccount(ServerId("s"), UserId("u"))
    private val movie = CanonicalId.parse("1".repeat(32))
    private val episode = CanonicalId.parse("2".repeat(32))
    private val series = CanonicalId.parse("3".repeat(32))
    private val gone = CanonicalId.parse("4".repeat(32))
    private val store = InMemoryHouseholdOverrideStore()
    private val library = InMemoryLibraryRepository()
    private val lock = FakeKidsLock()
    private val pro = FakeProEntitlement(initial = true)
    private var now = 10_000L
    private val grace = PinGrace(MonotonicClock { now })
    private val accounts = MutableStateFlow<LibraryAccount?>(account)
    private val changes = LineupChanges(store, library, accounts, ChipPin(lock, grace), pro)

    init {
        val lib = ItemId("lib")
        library.seed(
            account,
            lib,
            MediaItem(ItemId(movie.value), "Sky High", ItemKind.Movie, null, null),
            MediaItem(
                ItemId(episode.value),
                "Pilot",
                ItemKind.Episode,
                null,
                null,
                seriesId = ItemId(series.value),
                seriesName = "Golden Girls",
            ),
        )
        library.seedSeriesName(account, series, "Golden Girls")
    }

    private fun list() = runBlocking { checkNotNull(changes.list()) }

    private fun put(what: suspend () -> OverrideResult) = runBlocking { assertEquals(OverrideResult.Saved, what()) }

    private fun withPin() {
        lock.pin = "1234"
        lock.current.value = lock.current.value.copy(pinSet = true)
    }

    private fun stored() = runBlocking { store.load(account).overrides }

    private fun undoOf(
        id: CanonicalId,
        pin: String? = null,
    ): ChipAnswer =
        runBlocking {
            val row = store.load(account).entries.first { it.id == id }
            changes.undo(row, pin)
        }

    @Test
    fun noAccountMeansNoList() {
        accounts.value = null
        assertNull(runBlocking { changes.list() })
        assertEquals(ChipAnswer.Unavailable, runBlocking { changes.undo(OverrideEntry(movie, TitleOverride.Hide)) })
    }

    @Test
    fun anEmptyHouseholdHasAnEmptyList() {
        assertTrue(list().changes.isEmpty())
        assertFalse(list().fromPro)
    }

    @Test
    fun aHiddenSeriesAndAHiddenEpisodeAreToldApart() {
        put { store.hide(account, series) }
        put { store.hide(account, episode) }
        val rows = list().changes
        assertEquals(setOf(ChangeTitle.Series, ChangeTitle.Episode), rows.map { it.title }.toSet())
        val ep = rows.first { it.title == ChangeTitle.Episode }
        assertEquals("Pilot", ep.name)
        assertEquals("Golden Girls", ep.seriesName)
        assertEquals("Golden Girls", rows.first { it.title == ChangeTitle.Series }.name)
        assertTrue(rows.all { it.action == ChangeAction.Hidden })
    }

    @Test
    fun aMovieIsNamedAndAMissingTitleFallsBackAndCanStillBeUndone() {
        put { store.hide(account, movie) }
        put { store.hide(account, gone) }
        val rows = list().changes
        assertEquals("Sky High", rows.first { it.entry.id == movie }.name)
        assertEquals(ChangeTitle.Movie, rows.first { it.entry.id == movie }.title)
        val missing = rows.first { it.entry.id == gone }
        assertEquals(ChangeTitle.Gone, missing.title)
        assertNull(missing.name)
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(gone))
        assertNull(stored()[gone])
    }

    @Test
    fun theOrderIsByNameWithMissingTitlesLastAndIsStable() {
        put { store.hide(account, gone) }
        put { store.hide(account, movie) }
        put { store.hide(account, series) }
        val first = list().changes.map { it.entry.id }
        assertEquals(listOf(series, movie, gone), first)
        assertEquals(first, list().changes.map { it.entry.id })
    }

    @Test
    fun everyKindOfChangeIsWorded() {
        put { store.moveToBand(account, movie, NumberBand.Kids) }
        put { store.markExplicit(account, series) }
        put { store.hide(account, episode) }
        val actions = list().changes.associate { it.entry.id to it.action }
        assertEquals(ChangeAction.Moved(NumberBand.Kids), actions[movie])
        assertEquals(ChangeAction.Explicit, actions[series])
        assertEquals(ChangeAction.Hidden, actions[episode])
    }

    @Test
    fun aHideOverAnExplicitMarkIsWordedAsSuch() {
        put { store.markExplicit(account, movie) }
        put { store.hide(account, movie) }
        assertEquals(ChangeAction.HiddenMarkedExplicit, list().changes.single().action)
    }

    @Test
    fun aFreeViewerWithOnlyHidesHasNoProNote() {
        pro.set(false)
        put { store.hide(account, movie) }
        assertFalse(list().fromPro)
    }

    @Test
    fun aLapsedProViewerStillSeesAMoveAndAMarkWithTheNote() {
        put { store.moveToBand(account, movie, NumberBand.Teens) }
        put { store.markExplicit(account, series) }
        pro.set(false)
        val shown = list()
        assertEquals(2, shown.changes.size)
        assertTrue(shown.fromPro)
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(movie))
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(series))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun aProViewerGetsNoNote() {
        put { store.moveToBand(account, movie, NumberBand.Teens) }
        assertFalse(list().fromPro)
    }

    // Undo.

    @Test
    fun undoingEachKindPutsTheTitleBack() {
        put { store.moveToBand(account, movie, NumberBand.Kids) }
        put { store.markExplicit(account, series) }
        put { store.hide(account, episode) }
        for (id in listOf(movie, series, episode)) assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(id))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun undoingAHideOverAnExplicitMarkGivesTheMarkBack() {
        put { store.markExplicit(account, movie) }
        put { store.hide(account, movie) }
        undoOf(movie)
        assertEquals(ChangeAction.Explicit, list().changes.single().action)
    }

    @Test
    fun aRowThatChangedMeanwhileIsNotUndone() {
        put { store.hide(account, movie) }
        val stale = OverrideEntry(movie, TitleOverride.Hide)
        put { store.unhide(account, movie) }
        put { store.moveToBand(account, movie, NumberBand.Kids) }
        runBlocking { changes.undo(stale) }
        assertEquals(1, stored().size)
    }

    // The PIN.

    @Test
    fun withNoPinSetUndoIsASelection() {
        put { store.hide(account, movie) }
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(movie))
    }

    @Test
    fun withAPinSetUndoNeedsItAndChangesNothingWithout() {
        withPin()
        put { store.hide(account, movie) }
        assertEquals(ChipAnswer.NeedsPin, undoOf(movie))
        assertEquals(1, stored().size)
        assertEquals(ChipAnswer.Wrong(1), undoOf(movie, "0000"))
        assertEquals(1, stored().size)
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(movie, "1234"))
        assertTrue(stored().isEmpty())
    }

    @Test
    fun theGraceWindowSkipsThePinAndEachUndoRenewsIt() {
        withPin()
        put { store.hide(account, movie) }
        put { store.hide(account, series) }
        put { store.hide(account, episode) }
        undoOf(movie, "1234")
        now += 4.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(series))
        now += 4.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.Done(OverrideResult.Saved), undoOf(episode))
    }

    @Test
    fun thePinIsAskedAgainOnceTheWindowHasRunOut() {
        withPin()
        put { store.hide(account, movie) }
        put { store.hide(account, series) }
        undoOf(movie, "1234")
        now += 5.minutes.inWholeMilliseconds + 1
        assertEquals(ChipAnswer.NeedsPin, undoOf(series))
    }

    @Test
    fun theWindowEndsWhenTheAppSaysSo() {
        withPin()
        put { store.hide(account, movie) }
        put { store.hide(account, series) }
        undoOf(movie, "1234")
        grace.end()
        assertEquals(ChipAnswer.NeedsPin, undoOf(series))
    }

    @Test
    fun anUndoThatCouldNotBeWrittenDoesNotRenewTheWindow() {
        withPin()
        put { store.hide(account, movie) }
        undoOf(movie, "1234")
        put { store.hide(account, series) }
        store.failWrites = true
        now += 4.minutes.inWholeMilliseconds
        assertEquals(ChipAnswer.Done(OverrideResult.Unavailable), undoOf(series))
        now += 2.minutes.inWholeMilliseconds
        store.failWrites = false
        assertEquals(ChipAnswer.NeedsPin, undoOf(series))
    }

    private val retro = WhereChannel(ChannelId("retro"), 12, "Retro")

    private fun withWhere(ask: MutableList<Set<CanonicalId>>): LineupChanges =
        LineupChanges(
            store,
            library,
            accounts,
            ChipPin(lock, grace),
            pro,
            TitleWhereabouts { ids ->
                ask += ids
                ids.associateWith { Whereabouts(listOf(retro), null) }
            },
        )

    @Test
    fun aMovedTitleCarriesWhereItIs() {
        put { store.moveToBand(account, movie, NumberBand.Kids) }
        val asked = mutableListOf<Set<CanonicalId>>()

        val row = runBlocking { checkNotNull(withWhere(asked).list()).changes.single() }

        assertEquals(Whereabouts(listOf(retro), null), row.where)
        assertEquals(listOf(setOf(movie)), asked)
    }

    @Test
    fun aHiddenTitleAndAGoneOneAreNeverLookedFor() {
        put { store.hide(account, series) }
        put { store.hide(account, gone) }
        val asked = mutableListOf<Set<CanonicalId>>()

        val rows = runBlocking { checkNotNull(withWhere(asked).list()).changes }

        assertTrue(rows.all { it.where == null })
        assertTrue(asked.isEmpty())
    }

    @Test
    fun noLineupToLookInLeavesTheRowsWithoutWhereabouts() {
        put { store.moveToBand(account, movie, NumberBand.Kids) }

        assertNull(list().changes.single().where)
    }
}

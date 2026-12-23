// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The list's own rules (#991), through the store port every implementation shares. */
class HouseholdOverrideListTest {
    private val account = LibraryAccount(ServerId("s"), UserId("u"))
    private val title = CanonicalId.parse("1".repeat(32))
    private val store = InMemoryHouseholdOverrideStore()

    private fun entries() = runBlocking { store.load(account).entries }

    @Test
    fun theBandNamesAreThePlacements() {
        assertEquals(NumberBand.entries.map { it.name }, HouseholdPlacement.entries.take(4).map { it.name })
        for (band in NumberBand.entries) assertEquals(band.name, band.placement().name)
    }

    @Test
    fun hideAndUnhide() =
        runBlocking {
            assertEquals(OverrideResult.Saved, store.hide(account, title))
            assertEquals(listOf(OverrideEntry(title, TitleOverride.Hide)), entries())
            assertEquals(OverrideResult.Saved, store.unhide(account, title))
            assertTrue(entries().isEmpty())
        }

    @Test
    fun unhideLeavesAPlacementAlone() =
        runBlocking {
            store.moveToBand(account, title, NumberBand.Teens)
            store.unhide(account, title)
            assertEquals(TitleOverride.Place(HouseholdPlacement.Teens), entries().single().override)
        }

    @Test
    fun aTitleHasOneOverrideAndTheLastOneWins() =
        runBlocking {
            store.moveToBand(account, title, NumberBand.Teens)
            store.moveToBand(account, title, NumberBand.Kids)
            assertEquals(TitleOverride.Place(HouseholdPlacement.Kids), entries().single().override)
            store.hide(account, title)
            assertEquals(TitleOverride.Hide, entries().single().override)
        }

    @Test
    fun aTitleMarkedExplicitIsRefusedEveryYoungBandAndMayGoToAdults() =
        runBlocking {
            store.markExplicit(account, title)
            for (band in listOf(NumberBand.Tots, NumberBand.Kids, NumberBand.Teens)) {
                assertEquals(OverrideResult.Refused, store.moveToBand(account, title, band))
            }
            assertEquals(TitleOverride.Place(HouseholdPlacement.Explicit), entries().single().override)
            assertEquals(OverrideResult.Saved, store.moveToBand(account, title, NumberBand.Adults))
        }

    @Test
    fun aHideOverAnExplicitMarkKeepsItSoNoYoungBandTakesTheTitle() =
        runBlocking {
            store.markExplicit(account, title)
            store.hide(account, title)
            assertEquals(TitleOverride.HideMarkedExplicit, entries().single().override)
            for (band in listOf(NumberBand.Tots, NumberBand.Kids, NumberBand.Teens)) {
                assertEquals(OverrideResult.Refused, store.moveToBand(account, title, band))
            }
            assertEquals(TitleOverride.HideMarkedExplicit, entries().single().override)
            store.hide(account, title)
            assertEquals(TitleOverride.HideMarkedExplicit, entries().single().override)
        }

    @Test
    fun unhideAndUndoOfAHideOverAnExplicitMarkGiveTheMarkBack() =
        runBlocking {
            val marked = TitleOverride.Place(HouseholdPlacement.Explicit)
            store.markExplicit(account, title)
            store.hide(account, title)
            assertEquals(OverrideResult.Saved, store.unhide(account, title))
            assertEquals(marked, entries().single().override)
            assertEquals(OverrideResult.Refused, store.moveToBand(account, title, NumberBand.Teens))

            store.hide(account, title)
            assertEquals(OverrideResult.Saved, store.undo(account, entries().single()))
            assertEquals(marked, entries().single().override)
        }

    @Test
    fun aHideOverAnOrdinaryPlacementIsAnOrdinaryHide() =
        runBlocking {
            store.moveToBand(account, title, NumberBand.Teens)
            store.hide(account, title)
            assertEquals(TitleOverride.Hide, entries().single().override)
            assertEquals(OverrideResult.Saved, store.moveToBand(account, title, NumberBand.Kids))
        }

    @Test
    fun undoRemovesExactlyThatRowAndOnlyWhileItIsStillThere() =
        runBlocking {
            store.moveToBand(account, title, NumberBand.Kids)
            val stale = OverrideEntry(title, TitleOverride.Place(HouseholdPlacement.Teens))
            assertEquals(OverrideResult.Saved, store.undo(account, stale))
            assertEquals(1, entries().size)
            assertEquals(OverrideResult.Saved, store.undo(account, entries().single()))
            assertTrue(entries().isEmpty())
        }

    @Test
    fun anEmptyListKeysAsTheLibraryAlone() {
        assertEquals(42L, HouseholdOverrideList.EMPTY.keyed(42L))
        val absent = OverrideEntry(title, TitleOverride.Hide)
        assertSame(HouseholdOverrideList.EMPTY, HouseholdOverrideList.EMPTY.without(absent))
        assertNull(
            HouseholdOverrideList.EMPTY
                .with(title, TitleOverride.Place(HouseholdPlacement.Explicit))
                ?.with(title, TitleOverride.Place(HouseholdPlacement.Kids)),
        )
    }

    @Test
    fun aFailedWriteIsUnavailableAndTheListIsUnchanged() =
        runBlocking {
            store.hide(account, title)
            store.failWrites = true
            assertEquals(OverrideResult.Unavailable, store.unhide(account, title))
            assertEquals(listOf(OverrideEntry(title, TitleOverride.Hide)), entries())
            store.failWrites = false
            assertEquals(OverrideResult.Saved, store.unhide(account, title))
            assertTrue(entries().isEmpty())
        }
}

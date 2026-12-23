// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.chip

import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.TitleOverride
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the chip offers (#991): free, Pro, store not offered, hidden and moved titles, and the hard limit. */
class TitleChipMenuTest {
    private fun menu(
        override: TitleOverride? = null,
        limited: Boolean = false,
        pro: Boolean = false,
        offered: Boolean = true,
    ) = ChipMenu.of(override, limited, pro, offered)

    @Test
    fun aFreeViewerWithAStoreSeesHideAndTheProUpsell() {
        val menu = menu()
        assertEquals(ChipState.Normal, menu.state)
        assertEquals(listOf(ChipRow.Hide, ChipRow.MoveToBandPro, ChipRow.MarkExplicitPro), menu.rows)
        assertTrue(menu.bands.isEmpty())
    }

    @Test
    fun aFreeViewerWithNoStoreSeesHideAlone() {
        assertEquals(listOf(ChipRow.Hide), menu(offered = false).rows)
    }

    @Test
    fun aProViewerSeesAllFourBandsAndMarkExplicit() {
        val menu = menu(pro = true, offered = false)
        assertEquals(listOf(ChipRow.Hide, ChipRow.MoveToBand, ChipRow.MarkExplicit), menu.rows)
        assertEquals(NumberBand.entries, menu.bands)
    }

    @Test
    fun theUpsellNeverShowsToAProViewerAndNeverNeedsTheStore() {
        val rows = menu(pro = true, offered = true).rows
        assertFalse(ChipRow.MoveToBandPro in rows || ChipRow.MarkExplicitPro in rows)
    }

    @Test
    fun theHardLimitOffersAdultsAlone() {
        val menu = menu(limited = true, pro = true)
        assertEquals(listOf(NumberBand.Adults), menu.bands)
        assertTrue(ChipRow.MoveToBand in menu.rows)
    }

    @Test
    fun aHiddenTitleOffersUnhideAndNothingElse() {
        for (hidden in listOf(TitleOverride.Hide, TitleOverride.HideMarkedExplicit)) {
            val menu = menu(hidden, pro = true)
            assertEquals(ChipState.Hidden, menu.state)
            assertEquals(listOf(ChipRow.Unhide), menu.rows)
            assertTrue(menu.bands.isEmpty())
        }
    }

    @Test
    fun aMovedTitleOffersAnotherBandAndPuttingItBack() {
        val menu = menu(TitleOverride.Place(HouseholdPlacement.Kids), pro = true)
        assertEquals(ChipState.Moved, menu.state)
        assertEquals(NumberBand.Kids, menu.placedOn)
        assertEquals(listOf(NumberBand.Tots, NumberBand.Teens, NumberBand.Adults), menu.bands)
        assertEquals(ChipRow.Restore, menu.rows.last())
    }

    @Test
    fun aFreeViewerCanPutAMoveBackWhateverPro() {
        val menu = menu(TitleOverride.Place(HouseholdPlacement.Teens), pro = false, offered = false)
        assertEquals(listOf(ChipRow.Hide, ChipRow.Restore), menu.rows)
    }

    @Test
    fun anExplicitTitleOffersNoMarkAndNoYoungBand() {
        val menu = menu(TitleOverride.Place(HouseholdPlacement.Explicit), limited = true, pro = true)
        assertEquals(ChipState.Explicit, menu.state)
        assertFalse(ChipRow.MarkExplicit in menu.rows)
        assertEquals(listOf(NumberBand.Adults), menu.bands)
        assertEquals(ChipRow.Restore, menu.rows.last())
    }

    @Test
    fun aMenuAllowsOnlyWhatItLists() {
        val menu = menu(limited = true, pro = true)
        assertTrue(menu.allows(ChipAction.Hide))
        assertTrue(menu.allows(ChipAction.MoveTo(NumberBand.Adults)))
        assertTrue(menu.allows(ChipAction.MarkExplicit))
        assertFalse(menu.allows(ChipAction.MoveTo(NumberBand.Teens)))
        assertFalse(menu.allows(ChipAction.Unhide))
        assertFalse(menu.allows(ChipAction.Restore))
    }
}

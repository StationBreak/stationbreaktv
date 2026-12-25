// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.lineup.HiddenReason
import tv.stationbreak.core.domain.lineup.leftovers
import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A channel hidden for today says the same thing whichever way the day was reached (#538): built whole, or after a
 * library change recorded its tail's reason (spec 26).
 */
internal class HiddenReasonStabilityTest : RepairTestBase() {
    private val strict = custom("custom-strict", 620, rules("Strict", Source.Genre("Thriller"), maxRating = "G"))
    private val thrillersA = (0 until 3).map { film(700 + it, "Thriller", library = libA) }
    private val thrillersB = (0 until 3).map { film(710 + it, "Thriller", library = libB) }
    private val easyB = (0 until 3).map { film(720 + it, "Thriller", library = libB, rating = "G") }

    private val items = comedies + thrillersA + thrillersB + easyB

    private val lineup = lineupOf(laughs, strict)

    private fun builtWhole(chosen: Set<ItemId>) = Rig(lineup, items, chosen).day(strict.id).hiddenAt(atMs)

    @Test
    fun aCeilingBlockedChannelKeepsItsReasonAcrossALibraryChange() {
        val whole = builtWhole(setOf(libA))
        assertEquals(HiddenReason.AllBlockedByCeiling, whole)
        val rig = Rig(lineup, items, setOf(libA, libB))

        rig.change(before = setOf(libA, libB), after = setOf(libA))

        val repair = rig.repairOf(strict.id)
        assertEquals(whole, repair.tailHidden, "repaired")
        assertEquals(null, rig.day(strict.id).hiddenAt(atMs), "its programme on air at the change is kept")
        assertEquals(whole, rig.day(strict.id, repair.pinEndMs).hiddenAt(repair.pinEndMs), "hidden from the pin's end")
    }

    @Test
    fun aShownChannelThatTheChangeEmptiesTakesTheReasonOfTheNewDay() {
        val rig = Rig(lineup, items, setOf(libA, libB))
        assertEquals(null, rig.day(strict.id).hiddenAt(atMs), "airs the G thrillers of B")

        rig.change(before = setOf(libA, libB), after = setOf(libA))

        val pinEnd = rig.repairOf(strict.id).pinEndMs
        assertEquals(builtWhole(setOf(libA)), rig.day(strict.id, pinEnd).hiddenAt(pinEnd))
    }

    @Test
    fun twoChangesInARowLeaveNoStaleReason() {
        val rig = Rig(lineup, items, setOf(libA, libB))
        rig.change(before = setOf(libA, libB), after = setOf(libA))
        val pinEnd = rig.repairOf(strict.id).pinEndMs
        val first = rig.day(strict.id, pinEnd).hiddenAt(pinEnd)
        val secondAt = pinEnd + 5 * minute

        rig.change(before = setOf(libA), after = setOf(libA, libB), at = secondAt)
        val second = rig.day(strict.id, secondAt).hiddenAt(secondAt)

        assertEquals(HiddenReason.AllBlockedByCeiling, first)
        assertEquals(null, second, "the G thrillers of B are back")
    }

    // #1444: the new `NoTitleSaysWhoItIsFor` is recorded under the label a strict catch-all's emptied tail had
    // before, so the lineup file keeps its format; a day built whole says the new reason.
    @Test
    fun anEmptiedStrictCatchAllIsRecordedUnderTheOldLabel() {
        val odds = leftovers("odds-and-ends", 199, null).copy(numberOverride = 60)
        val unsaidA = (0 until 3).map { film(730 + it, "Documentary", library = libA, rating = "PG") }
        val kidsB = (0 until 3).map { film(740 + it, "Animation", library = libB, rating = "TV-Y") }
        val rig = Rig(lineupOf(laughs, odds), comedies + unsaidA + kidsB, setOf(libA, libB))
        assertEquals(null, rig.day(odds.id).hiddenAt(atMs), "airs the TV-Y films of B")

        rig.change(before = setOf(libA, libB), after = setOf(libA))

        val repair = rig.repairOf(odds.id)
        assertEquals(HiddenReason.NothingMadeForKids, repair.tailHidden, "recorded under the label of the file")
        val whole = Rig(lineupOf(laughs, odds), comedies + unsaidA + kidsB, setOf(libA)).day(odds.id).hiddenAt(atMs)
        assertEquals(HiddenReason.NoTitleSaysWhoItIsFor, whole, "the day built whole says the new reason")
    }
}

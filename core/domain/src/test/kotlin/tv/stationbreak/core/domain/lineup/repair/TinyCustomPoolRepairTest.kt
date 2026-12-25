// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A custom channel whose pool is two titles (one in each library), through two selection changes in one day (#650):
 * the titles it aired before a change may air again after it, so the rest of the day is a tail of programmes, never
 * hidden.
 */
internal class TinyCustomPoolRepairTest : RepairTestBase() {
    @Test
    fun aTwoTitleCustomChannelKeepsAirTheRestOfTheDayThroughTwoChanges() {
        // One title in each library, so the first change takes half the pool away and the second gives it back.
        val horror = listOf(film(160, "Horror"), film(161, "Horror", library = libB))
        val others = comedies + comediesB
        val mine = custom("custom-1", 600, rules("Mine", Source.Genre("Horror")))
        val rig = Rig(lineupOf(mine), horror + others, setOf(libA, libB))
        rig.days()

        rig.change(before = setOf(libA, libB), after = setOf(libA))
        rig.change(before = setOf(libA), after = setOf(libA, libB), at = atMs + hour)

        val repair = rig.repairOf(mine.id)
        assertNull(repair.tailHidden)
        assertTrue(repair.tail().isNotEmpty(), "the channel airs through the rest of the day")
    }
}

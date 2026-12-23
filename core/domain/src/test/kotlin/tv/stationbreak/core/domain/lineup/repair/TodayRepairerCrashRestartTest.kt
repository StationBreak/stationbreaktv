// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.lineupOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A crash between recording a change and saving it (spec 26): the next start repairs the lost block again.
 * The crash is modelled by its state (a recorded change above the TV's saved seq), not by killing a save in flight.
 */
internal class TodayRepairerCrashRestartTest : RepairTestBase() {
    @Test
    fun aCrashBetweenRecordingAndSaving_thenARestart_repairsTheLostBlockWithANewRepairer() {
        // The change (seq 3) was recorded and the process died before its save: the TV's saved seq is still 2.
        val before = lostRig()
        before.applied = 2
        assertEquals(listOf(3L), before.record().selection.map { it.seq }, "the change is on disk, unsaved")

        val after = before.restarted(lineupOf(laughs))

        assertTrue(after.repairer !== before.repairer, "a new repairer over the same stores")
        val repaired = after.lost(setOf(libA))
        assertTrue(repaired > 0, "the lost block is repaired again: $repaired")
        assertEquals(emptyList(), after.record().selection, "the unsaved change was dropped")
        val fixes = after.record().fixes
        assertEquals(repaired, fixes.size, "each repair is recorded")
        assertTrue(fixes.all { it.gone == lost.item.id }, "all of the gone programme's blocks")
        for (fix in fixes) {
            val shown = assertNotNull(after.onAir(laughs.id, fix.blockStartMs + minute)).now.airing
            assertTrue((shown as? Airing.Program)?.itemId != lost.item.id, "the gone programme no longer airs")
        }
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.selection

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.lineup.RebuildOutcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The explicit rebuild of the rest of today, through the selection's own lock and save (#1634). */
internal class LibrarySelectionRebuildTest : SelectionTestBase() {
    private fun Tv.rebuild(): RebuildOutcome = runBlocking { selection.rebuildRestOfToday() }

    @Test
    fun aRebuild_savesTheSameChoiceUnderTheNextSeq_andPublishesIt() {
        val tv = Tv().ready(setOf(libA, libB))
        val before = assertNotNull(tv.stored())
        val published = tv.selection.selectionChanges.value

        assertEquals(RebuildOutcome.Done, tv.rebuild())

        val after = assertNotNull(tv.stored())
        assertEquals(before.chosen, after.chosen, "the choice is as it was")
        assertTrue(after.seq > before.seq)
        assertEquals(after.seq, tv.selection.selectionChanges.value, "the refresher follows it, as for a change")
        assertTrue(after.seq > published)
        assertEquals(after.seq, tv.rig.record().latestSeq(), "every channel's day has the repair of this seq")
        assertTrue(
            tv.rig
                .record()
                .selection
                .all { it.seq == after.seq },
        )
    }

    @Test
    fun aSaveThatFails_isFailed_andLeavesTheRecordAndTheSeqAsTheyWere() {
        val tv = Tv().ready(setOf(libA, libB))
        val seq = assertNotNull(tv.stored()).seq
        val record = tv.rig.record()
        tv.settings.failSaves = 1

        assertEquals(RebuildOutcome.Failed, tv.rebuild())

        assertEquals(seq, assertNotNull(tv.stored()).seq)
        assertEquals(record, tv.rig.record(), "the repair was undone")
        assertEquals(seq, tv.selection.selectionChanges.value)
    }

    @Test
    fun withNoStoredChoice_itIsUnavailable() {
        val tv = Tv(stored = null).ready(setOf(libA, libB))

        assertEquals(RebuildOutcome.Unavailable, tv.rebuild())
    }
}

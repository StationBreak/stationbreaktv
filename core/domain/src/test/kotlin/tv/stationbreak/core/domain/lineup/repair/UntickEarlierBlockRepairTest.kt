// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.model.schedule.ScheduleContent
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Unticking a library under a back-to-back channel (#650): a programme of the library that already aired in the
 * kept half hour, before the pinned one, stays as the viewer saw it, also once its row is gone: nothing fills it.
 */
internal class UntickEarlierBlockRepairTest : RepairTestBase() {
    @Test
    fun aProgrammeThatAiredBeforeThePinInTheKeptHalfHour_staysAsItAired() {
        val a = (0 until 8).map { film(500 + it, "Comedy", minutes = 8) }
        val b = (0 until 8).map { film(520 + it, "Comedy", library = libB, minutes = 8) }
        val base = rules("Back", Source.Genre("Comedy"))
        val back = custom("custom-back", 650, base.copy(timing = base.timing.copy(alignToGrid = false)))
        val rig = Rig(lineupOf(back), a + b, setOf(libA, libB))
        val libraryOf = (a.map { it.item.id to libA } + b.map { it.item.id to libB }).toMap()
        val blocks = rig.day(back.id).day.blocks
        // A moment whose pin is of libB with a libA programme before it in the same half hour.
        val pick =
            (1 until 60)
                .map { noonMs + it * minute }
                .firstNotNullOfOrNull { at ->
                    val step = at - Math.floorMod(at, 30 * minute)
                    val pinIdx = blocks.indexOfFirst { at >= it.startMs && at < it.endMs }
                    val pin = blocks[pinIdx].content as? ScheduleContent.Program
                    val early = blocks.getOrNull(pinIdx - 1)
                    val before = early?.takeIf { it.startMs >= step }?.content as? ScheduleContent.Program
                    val pinLibrary = pin?.let { libraryOf[it.itemId] }
                    val earlyLibrary = before?.let { libraryOf[it.itemId] }
                    if (pinLibrary == libB && earlyLibrary == libA) at to early else null
                }
        val (at, early) = assertNotNull(pick, "a pin of libB after a libA programme in its half hour")

        rig.change(before = setOf(libA, libB), after = setOf(libB), at = at)
        val earlyId = (early.content as ScheduleContent.Program).itemId
        // The unticked library's rows go once the hold ends; the cell that already aired is not touched.
        rig.gone(earlyId)
        assertEquals(0, rig.lost(setOf(libB), at))
        val later = rig.day(back.id, at).blockAt(early.startMs)
        assertEquals(early.content, later.content)
    }
}

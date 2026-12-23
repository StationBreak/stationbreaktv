// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.LineupEvent
import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.RuleItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What a full record does with the household's fixes (#1611), and how a hidden series is found on a repaired day. */
internal class TodayRepairerHouseholdCapTest : HouseholdRepairTestBase() {
    private val show = CanonicalId.parse("5".repeat(32))
    private val episodes = (1..30).map { short(1000 + it, it) }

    // A 22-minute episode: about 65 fill a day.
    private fun short(
        n: Int,
        number: Int,
    ): RuleItem {
        val hourLong = episode(n, show, number, libA, listOf("Comedy"))
        return hourLong.copy(item = hourLong.item.copy(runtimeMs = 22 * minute))
    }

    @Test
    fun aFixTheCapDrops_isReported_andTheCheckIsNotDone_soTheNextOneTriesAgain() {
        val rig = household(episodes + comedies.take(1), laughs, config = RepairConfig(maxFixes = 5))
        rig.hide(show)

        val fixed = rig.checked()

        assertTrue(fixed > 5, "more fixes than the record keeps ($fixed)")
        assertEquals(5, rig.record().fixes.size)
        assertEquals(listOf(LineupEvent.LostRepairNotSaved), rig.events.toList())
        assertNull(rig.record().lostCheck, "the check is not recorded as done")

        assertTrue(rig.checked() > 5, "the next check runs again")
        assertEquals(2, rig.events.count { it == LineupEvent.LostRepairNotSaved })
    }

    @Test
    fun aFixThatFits_isNoAlarm_andTheCheckIsDone() {
        val rig = household(episodes + comedies.take(1), laughs, config = RepairConfig(maxFixes = 1024))
        rig.hide(show)

        assertTrue(rig.checked() > 0)

        assertTrue(rig.events.none { it == LineupEvent.LostRepairNotSaved })
        assertNotNull(rig.record().lostCheck)
        assertEquals(0, rig.checked(), "nothing more to do")
    }

    @Test
    fun onARepairedDay_theFixesKeepTheirSeq_andRaiseNoAlarm() {
        val rig = household(comedies + comediesB, laughs)
        val later = rig.ahead(laughs.id).first { it.startMs > atMs }.itemId()
        assertNotNull(rig.change(before = setOf(libA), after = setOf(libA, libB)))
        rig.hide(assertNotNull(later))

        assertTrue(rig.lost(setOf(libA, libB)) > 0)

        assertTrue(rig.record().fixes.isNotEmpty() && rig.record().fixes.all { it.seq > 0 }, "of the repair shown")
        assertTrue(rig.events.none { it == LineupEvent.LostRepairNotSaved })
    }

    @Test
    fun aHiddenSeries_isFoundOnARepairedDayThatKeepsNoPool() {
        val rig = household(episodes + comedies.take(2) + comediesB, laughs)
        assertNotNull(rig.change(before = setOf(libA), after = setOf(libA, libB)))
        // The library's rows name each episode's series, which the restarted day's pool no longer does.
        for (episode in episodes) {
            val row = MediaItem(ItemId(episode.item.id.value), "Synthetic", ItemKind.Episode, null, null)
            rig.library.delegate.seed(ACCOUNT, libA, row.copy(seriesId = ItemId(show.value)))
        }
        // After a restart the day is made from its record: it has no pool to name the episodes' series.
        val cold =
            rig.restarted(
                tv.stationbreak.core.domain.lineup
                    .lineupOf(laughs),
            )
        cold.hide(show)

        assertTrue(cold.lost(setOf(libA, libB)) > 0)

        cold.assertGone(laughs.id, ids(episodes))
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** What a full record drops: a household's fixes after a lost item's, the latest airing of them first (#1628). */
class TodayRepairsHouseholdTrimTest {
    private val day1End = NOW_MS + 6 * 3_600_000L
    private val day2End = day1End + 24 * 3_600_000L

    // Size stands in for bytes: a fix is 10.
    private fun sizeOf(record: TodayRepairs) = record.fixes.size * 10

    private val config = RepairConfig()

    // Household fixes the oldest day first in the record, and a lost fix of the newest day: oldest-first would drop the
    // household's first.
    private val houseNear = fixOf(n = 1L, dayEndMs = day1End, blockStartMs = NOW_MS + HALF_HOUR_MS, household = true)
    private val houseMid = fixOf(n = 2L, dayEndMs = day2End, blockStartMs = day1End, household = true)
    private val houseFar =
        fixOf(n = 2L, dayEndMs = day2End, blockStartMs = day1End + 2 * HALF_HOUR_MS, household = true)
    private val lostOld = fixOf(n = 1L, dayEndMs = day1End, blockStartMs = NOW_MS + 2 * HALF_HOUR_MS, gone = 91)
    private val lostNew = fixOf(n = 3L, dayEndMs = day2End + 1, blockStartMs = day2End, gone = 92)
    private val onAirHouse = fixOf(n = 1L, dayEndMs = day1End, blockStartMs = NOW_MS - HALF_HOUR_MS, household = true)
    private val onAirLost = fixOf(n = 1L, dayEndMs = day1End, blockStartMs = NOW_MS - HALF_HOUR_MS, gone = 93)

    private fun record(vararg fixes: LostFix) = TodayRepairs(fixes = fixes.toList())

    @Test
    fun fitted_dropsLostFixesBeforeAHouseholdsEvenWhenTheHouseholdsAreOlder() {
        val all = record(houseNear, houseMid, lostOld, lostNew)
        val one = assertNotNull(all.fitted(NOW_MS, config, 30, ::sizeOf))
        assertEquals(setOf(houseNear, houseMid, lostNew), one.fixes.toSet(), "the oldest lost fix went")
        val two = assertNotNull(all.fitted(NOW_MS, config, 20, ::sizeOf))
        assertEquals(setOf(houseNear, houseMid), two.fixes.toSet(), "both lost fixes went before any household fix")
    }

    @Test
    fun fitted_dropsAHouseholdsFixesLatestAiringFirst() {
        val all = record(houseNear, houseFar, houseMid)
        val two = assertNotNull(all.fitted(NOW_MS, config, 20, ::sizeOf))
        assertEquals(setOf(houseNear, houseMid), two.fixes.toSet(), "the latest airing went")
        val one = assertNotNull(all.fitted(NOW_MS, config, 10, ::sizeOf))
        assertEquals(listOf(houseNear), one.fixes, "then the next latest: the nearest airing stays longest")
    }

    @Test
    fun fitted_neverDropsAFixOnAir_whateverItsKind() {
        val all = record(onAirHouse, onAirLost, houseFar)
        assertNull(all.fitted(NOW_MS, config, 10, ::sizeOf), "two on air do not fit in 10 and nothing else may go")
        val kept = assertNotNull(all.fitted(NOW_MS, config, 20, ::sizeOf))
        assertEquals(setOf(onAirHouse, onAirLost), kept.fixes.toSet())
    }

    @Test
    fun fitted_theMaxFixesCapDropsInTheSameOrder() {
        val capped = RepairConfig(maxFixes = 2)
        val kept = assertNotNull(record(houseNear, houseFar, lostOld).fitted(NOW_MS, capped, 1_000, ::sizeOf))
        assertEquals(setOf(houseNear, houseFar), kept.fixes.toSet(), "the lost fix went at the cap")
    }

    @Test
    fun trimmedToFit_dropsLostFixesThenHouseholdFixesLatestFirstThenOnAirOnes() {
        val all = record(houseNear, houseFar, houseMid, lostOld, lostNew, onAirHouse, onAirLost)

        fun trim(limit: Int) = all.trimmedToFit(NOW_MS, limit, null, resetSeq = 0L, ::sizeOf)

        val first = trim(60).record.fixes.toSet()
        assertEquals(setOf(houseNear, houseFar, houseMid, lostNew, onAirHouse, onAirLost), first)
        assertEquals(setOf(houseNear, houseFar, houseMid, onAirHouse, onAirLost), trim(50).record.fixes.toSet())
        assertEquals(setOf(houseNear, houseMid, onAirHouse, onAirLost), trim(40).record.fixes.toSet())
        val household = trim(30)
        assertEquals(setOf(houseNear, onAirHouse, onAirLost), household.record.fixes.toSet())
        assertEquals(Triple(4, 0, 0), Triple(household.fixes, household.coveringFixes, household.selection))
        val onAir = trim(10)
        assertEquals(listOf(onAirHouse), onAir.record.fixes, "an on-air lost fix goes before an on-air household one")
        assertEquals(Triple(5, 1, 0), Triple(onAir.fixes, onAir.coveringFixes, onAir.selection))
    }

    @Test
    fun trimmedToFit_aRecordWithNoHouseholdFixKeepsTheOldOrder() {
        val a = fixOf(n = 1L, dayEndMs = day1End, blockStartMs = NOW_MS + HALF_HOUR_MS)
        val b = fixOf(n = 2L, dayEndMs = day2End, blockStartMs = day1End)
        val kept = record(b, a).trimmedToFit(NOW_MS, 10, null, resetSeq = 0L, ::sizeOf).record
        assertEquals(listOf(b), kept.fixes, "the oldest day goes first")
    }
}

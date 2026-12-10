// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.model.schedule.ScheduleItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

/**
 * The pinned geometry of docs/rules-format.md, "Curated passes, version 6", worked by hand from the spec on one series
 * of 60 episodes of 40 minutes (no pairing: 40 > 35), seed 77, an unaligned 24-hour epoch.
 *
 * `L = 60 x 40 min = 40 h`, over 1.5 epochs, so passes apply. `m = ceil(40 / 24) = 2`, `s = max(1, 2 / 4) = 1`, so
 * `P = 2`. One group, so the cycle of a pass is the group's runs rotated to run `mulHigh(key, 60)`, with
 * `key = splitmix64(passSeed + fnv1a64(groupId))`, and the pass seed is
 * `splitmix64((77 xor TAG) + (p mod 2^64) * 0x9E3779B97F4A7C15)`. The starts below (pass -2: 48, -1: 33, 0: 21, 1: 26;
 * `key mod 60` would give 1 and 53 for passes -1 and 0) were computed apart from the code, with a spec-text
 * implementation of the primitives.
 */
class CuratedPassesGeometryTest {
    private val pool: List<ScheduleItem> = (1..60).map { episodeOf(1, it, 40) }
    private val settings = passSettings(aligned = false, seed = Seed(77uL))
    private val origin = CuratedPasses.ORIGIN
    private val byId = pool.associate { it.id to checkNotNull(it.episodeNumber) }

    private fun plan(n: Long) = assertNotNull(CuratedPasses.of(settings, pool, n, noGroups(), noKeeps()))

    private fun episodes(day: Day): List<Int> = day.programIds().map { id -> byId.getValue(id) }

    @Test
    fun theTagIsTheFnvOfItsString() {
        assertEquals(0x96ACE978B91BA04DuL, CuratedPasses.TAG)
    }

    @Test
    fun theOriginMinusOneIsPassMinusOneDayPMinusOne() {
        val plan = plan(origin - 1)
        assertEquals(40 * MS_HOUR, plan.length)
        assertEquals(2L, plan.periodEpochs)
        assertEquals(-1L, plan.pass)
        // d = P - 1 = 1, so pos = (1 x 24 h) mod 40 h = 24 h, which is the start of run 36 (36 x 40 min).
        assertEquals(24 * MS_HOUR, plan.pos)
        assertEquals(36, plan.startRun)
    }

    @Test
    fun aGroupStartsAtMulHighOfItsKeyNotAtItsKeyModTheCount() {
        // Pass -1 rotates to run 33 (mulHigh); `key mod 60` is 1. Run 36 of that cycle is episode (33 + 36) mod 60 + 1.
        assertEquals(
            34,
            plan(origin - 1)
                .cycle
                .first()
                .items
                .first()
                .episodeNumber,
        )
        assertEquals((10..45).toList(), episodes(passDay(settings, pool, origin - 1)))
    }

    @Test
    fun aDayAPeriodLaterHasTheSamePosAndADifferentCycle() {
        val first = plan(origin - 1)
        val later = plan(origin - 1 + first.periodEpochs)
        assertEquals(first.pos, later.pos)
        assertEquals(first.startRun, later.startRun)
        assertEquals(0L, later.pass)
        assertNotEquals(first.cycle, later.cycle)
        // Pass 0 rotates to run 21; its run 36 is episode (21 + 36) mod 60 + 1 = 58, then 59, 60, 1, 2 and so on.
        val day = passDay(settings, pool, origin + 1)
        assertEquals(listOf(58, 59, 60) + (1..21).toList() + (22..33).toList(), episodes(day))
    }

    @Test
    fun posAcrossAPassBoundary() {
        // n, pass, pos in hours, first episode: P = 2, so a pass starts every second day.
        val expected =
            listOf(
                Triple(origin - 2, -1L, 0L) to 34,
                Triple(origin - 1, -1L, 24L) to 10,
                Triple(origin, 0L, 0L) to 22,
                Triple(origin + 1, 0L, 24L) to 58,
                Triple(origin + 2, 1L, 0L) to 27,
            )
        for ((key, firstEpisode) in expected) {
            val (n, pass, hours) = key
            val plan = plan(n)
            assertEquals(pass, plan.pass, "day $n")
            assertEquals(hours * MS_HOUR, plan.pos, "day $n")
            assertEquals(firstEpisode, episodes(passDay(settings, pool, n)).first(), "day $n")
        }
    }

    @Test
    fun theLastDayOfAPeriodReplaysTheHeadOfItsPassInOrder() {
        // P x E - L = 48 h - 40 h = 8 h: day d = 1 runs 16 h to the end of the cycle, then 8 h of its head (12 runs).
        val plan = plan(origin - 1)
        val day = passDay(settings, pool, origin - 1)
        val expected = (plan.cycle.drop(plan.startRun) + plan.cycle.take(12)).flatMap { run -> run.items.map { it.id } }
        assertEquals(expected, day.programIds())
        assertEquals(36, day.programIds().size)
    }
}

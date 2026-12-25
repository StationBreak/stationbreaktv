// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.testing.forAllCases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The pieces of the fair walk of rules format 7 (docs/rules-format.md, "The fair walk, version 7"). */
class CuratedFairWalkTest {
    @Test
    fun equalFractionsCompareEqualAndTheOrderFollowsTheValue() {
        assertEquals(0, compareFractions(1, 2, 2, 4))
        assertEquals(-1, compareFractions(1, 3, 1, 2).coerceIn(-1, 1))
        assertEquals(1, compareFractions(2, 3, 1, 2).coerceIn(-1, 1))
        assertEquals(-1, compareFractions(0, 5, 1, 5).coerceIn(-1, 1))
    }

    // The fast path (all operands below 2^32) and the 128-bit path meet at 2^32. Expected signs are worked by hand.
    @Test
    fun operandsAtTwoToThe32MinusOneTakeTheFastPathAndCompareExactly() {
        val m = 1L shl 32
        // (2^32 - 1)^2 is the largest product that still fits in 64 bits.
        assertEquals(0, compareFractions(m - 1, m - 1, m - 1, m - 1))
        assertEquals(1, compareFractions(m - 1, m - 1, m - 2, m - 1).coerceIn(-1, 1))
        assertEquals(-1, compareFractions(m - 2, m - 1, m - 1, m - 1).coerceIn(-1, 1))
    }

    // 2^32 * 2^32 = 2^64: the low 64 bits are 0, so comparing them alone says "smaller" where the product is larger.
    @Test
    fun operandsAtTwoToThe32TakeTheWidePathWhereTheLowHalfAloneIsWrong() {
        val m = 1L shl 32
        assertEquals(1, compareFractions(m, 1, 1, m).coerceIn(-1, 1)) // 2^64 against 1
        assertEquals(-1, compareFractions(1, m, m, 1).coerceIn(-1, 1)) // 1 against 2^64
        // Equal high halves (1 each), the low halves decide: 2^64 + 2^32 against 2^64.
        assertEquals(1, compareFractions(m, m, m, m + 1).coerceIn(-1, 1))
        assertEquals(-1, compareFractions(m, m + 1, m, m).coerceIn(-1, 1))
    }

    @Test
    fun equalFractionsCompareEqualAcrossTheBoundary() {
        val m = 1L shl 32
        assertEquals(0, compareFractions(3 * m, 5 * m, 3, 5)) // one side at 2^32 and over, the other below
        // Both products are 15 * 2^70: they overflow 64 bits with equal, non-zero high halves.
        assertEquals(0, compareFractions(3L shl 40, 5L shl 40, 3L shl 30, 5L shl 30))
    }

    // `a` is below 2^49 and `u` below 2^26, so a product is below 2^75: it does not fit in a Long, and a Long compare
    // of the products would wrap. The compare is of the exact products.
    @Test
    fun theLargestInputsCompareExactlyWhereALongProductWraps() {
        val u = (1L shl 26) - 1
        val a = (1L shl 49) - 1
        assertEquals(0, compareFractions(a, u, a, u))
        assertEquals(1, compareFractions(a, u, a - 1, u).coerceIn(-1, 1))
        assertEquals(-1, compareFractions(a - 1, u, a, u).coerceIn(-1, 1))
        // k * x and k * y on one side, x and y on the other: the same fractions however large the scale.
        val x = 3_000_000_000_001L
        val y = 33_554_431L
        assertEquals(0, compareFractions(x * 2, y * 2, x, y))
        assertEquals(0, compareFractions(x * 150, y * 1, x * 150, y))
        assertEquals(-1, compareFractions(x, y * 2, x * 2 + 1, y * 2).coerceIn(-1, 1))
        // The wrap would make the first product look smaller: (2^49 - 1) * (2^26 - 1) is about 2^75.
        assertEquals(1, compareFractions(a, u, a / 2, u).coerceIn(-1, 1))
    }

    @Test
    fun theCompareAgreesWithTheLongProductsWhereThoseFit() {
        forAllCases("compareFractions", 0xFA1Cu, cases = 2000) { gen ->
            val a = gen.nextInt(1 shl 20).toLong() * 5_400_000L / 1000 + gen.nextInt(5_400)
            val b = gen.nextInt(1 shl 20).toLong() * 5_400_000L / 1000 + gen.nextInt(5_400)
            val u = 1L + gen.nextInt(1 shl 20)
            val v = 1L + gen.nextInt(1 shl 20)
            // a, b below 2^43 and u, v below 2^20: the products fit in a Long.
            val expected = (a * v).compareTo(b * u)
            assertEquals(expected, compareFractions(a, u, b, v).coerceIn(-1, 1), "$a/$u against $b/$v")
        }
    }

    @Test
    fun aGroupThatNeedsMoreThanThreeQuartersOfThePassBetweenItsTurnsHasASmallerGap() {
        val hour = MS_HOUR
        val length = 383 * hour
        // 142 turns at 3 hours is 426 hours, above 0.75 * 383 = 287.25: saturated, gap 0.6 * 383 / 142 hours.
        assertEquals(3 * length / (5 * 142), fairGapMs(142, length, 3 * hour))
        assertTrue(fairGapMs(142, length, 3 * hour) < 3 * hour)
        // 60 turns at 3 hours is 180 hours: the gap is the tuning's.
        assertEquals(3 * hour, fairGapMs(60, length, 3 * hour))
    }

    @Test
    fun theSaturationBoundaryIsStrictlyAboveThreeQuarters() {
        val gap = 3 * MS_HOUR
        val units = 100
        // units * gap * 4 == 3 * length exactly: not above, so not saturated.
        val exact = units * gap * 4 / 3
        assertEquals(gap, fairGapMs(units, exact, gap))
        assertEquals(3 * (exact - 1) / (5 * units.toLong()), fairGapMs(units, exact - 1, gap))
        assertEquals(gap, fairGapMs(units, exact + 1, gap))
    }

    @Test
    fun noGapIsEverLongerThanTheTuningsAndAZeroGapStaysZero() {
        forAllCases("fairGapMs", 0x5A7u, cases = 1000) { gen ->
            val units = 1 + gen.nextInt(5_000)
            val length = (1L + gen.nextInt(100_000)) * MS_HOUR / 10
            val gap = gen.nextInt(24 * 60).toLong() * MS_MINUTE
            val got = fairGapMs(units, length, gap)
            assertTrue(got in 0..gap, "gap $got of $gap")
            assertTrue(got > 0 || gap == 0L)
        }
    }

    private fun library(): List<ScheduleItem> {
        val series = (1..6).flatMap { s -> (1..(5 + s * 8)).map { episodeOf(s, it, 40) } }
        return series + (1..30).map { filmOf(it, 100) }
    }

    private fun planOf(
        policy: CuratedPolicy,
        pool: List<ScheduleItem> = library(),
    ): CuratedPasses.Plan {
        val settings = passSettings(aligned = false, policy = policy)
        val groups = GroupRules(noFilms(), noWeights())
        return assertNotNull(CuratedPasses.of(settings, pool, CuratedPasses.ORIGIN, groups, TitleKeeps.NONE))
    }

    // The walk is chosen by the rules file's version: 7 has the same pass (length, period, keys, rotations) as 6 and
    // plays the same runs, in another order.
    @Test
    fun theFileVersionChoosesTheWalkAndNothingElseOfThePassChanges() {
        val six = planOf(CuratedPolicy.Passes)
        val seven = planOf(CuratedPolicy.PassesFair)
        assertEquals(six.length, seven.length)
        assertEquals(six.periodEpochs, seven.periodEpochs)
        assertEquals(six.groups.map { it.key }, seven.groups.map { it.key })
        assertNotEquals(six.cycle, seven.cycle, "another walk")

        fun sorted(plan: CuratedPasses.Plan): List<List<String>> {
            val runs = plan.cycle.map { run -> run.items.map { it.id.value } }
            return runs.sortedBy { it.first() }
        }
        assertEquals(sorted(six), sorted(seven), "the same runs")
    }

    @Test
    fun theFairWalkIsAPureFunctionOfThePool() {
        val reversed = planOf(CuratedPolicy.PassesFair, library().reversed())
        assertEquals(planOf(CuratedPolicy.PassesFair).cycle, reversed.cycle)
    }

    // The point of the fraction: every group is spread over the whole pass, so the deepest series does not play alone
    // at the end after the short groups ran out.
    @Test
    fun everyGroupStillHasATurnInTheLastTenthOfThePass() {
        val plan = planOf(CuratedPolicy.PassesFair)
        val settings = passSettings(aligned = false)
        val lastTenth = plan.cycle.takeLast(plan.cycle.size / 10)
        val groups = GroupRules(noFilms(), noWeights())
        val inLastTenth = lastTenth.map { groups.groupId(it.items.first()) }.toSet()
        assertTrue(inLastTenth.size > 4, "only ${inLastTenth.size} groups in the last tenth of ${plan.cycle.size} runs")
        assertEquals(plan.length, plan.cycle.sumOf { Timeline.slotMs(settings, it) })
    }
}

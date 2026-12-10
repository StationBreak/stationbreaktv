// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Production-shape sims of the version 6 passes on synthetic libraries (no real titles). Each is a fast pre-merge check
 * of the invariants a viewer would notice: no empty day, never the same day twice in a row, a day that depends on
 * nothing but its own index, and coverage of the pool over a stretch of days. The floors are set from the numbers of
 * the first run of this suite (pr2 report) and sit below them; the spike's 120-day figures are in the ADR.
 */
class CuratedPassesSimTest {
    private val epochMs = MS_DAY

    private fun deepPool(): List<ScheduleItem> {
        val series = (1..40).flatMap { s -> (1..30).map { episodeOf(s, it, 19 + (s * 7 + it * 3) % 29) } }
        return series + (1..60).map { filmOf(it, 80 + (it * 11) % 50) }
    }

    private fun lengthOf(
        settings: tv.stationbreak.core.model.schedule.SchedulerSettings,
        pool: List<ScheduleItem>,
        n: Long,
        keeps: TitleKeeps = TitleKeeps.NONE,
        weights: TitleWeights = TitleWeights.NONE,
    ): CuratedPasses.Plan? {
        val dayPool = EpochPool.dayPool(EpochPool.build(settings, pool, n), n, keeps)
        return CuratedPasses.of(settings, dayPool, n, GroupRules(noFilms(), weights), keeps)
    }

    // A day is a function of the settings, the side inputs and its index: built alone, after other days, and from the
    // same items in another order, it is the same day.
    private fun assertOutOfOrderEqualsInSequence(
        settings: tv.stationbreak.core.model.schedule.SchedulerSettings,
        pool: List<ScheduleItem>,
        keeps: TitleKeeps = TitleKeeps.NONE,
        weights: TitleWeights = TitleWeights.NONE,
    ) {
        val inSequence = passDays(settings, pool, 30, weights = weights, keeps = keeps)
        val reversed = pool.reversed()
        for (index in listOf(29, 3, 17, 0, 11)) {
            val alone = passDay(settings, reversed, SIM_START + index, weights, keeps)
            assertEquals(inSequence[index].blocks, alone.blocks, "day ${SIM_START + index} out of order")
        }
    }

    @Test
    fun anUnalignedDeepPoolAirsMostOfItsTitlesAndTheCycleIsExactlyL() {
        val pool = deepPool()
        val settings = passSettings(aligned = false)
        val days = passDays(settings, pool, 40)
        assertWholeDays(days)
        assertOutOfOrderEqualsInSequence(settings, pool)
        val plan = assertNotNull(lengthOf(settings, pool, SIM_START))
        assertEquals(plan.length, plan.cycle.sumOf { Timeline.slotMs(settings, it) })
        assertTrue(coveragePercent(days, pool) >= 90, "coverage ${coveragePercent(days, pool)}")
    }

    @Test
    fun anAlignedDeepPoolAirsAboutHalfOfItsTitlesInFortyDays() {
        val pool = deepPool()
        val settings = passSettings(aligned = true)
        val days = passDays(settings, pool, 40)
        assertWholeDays(days)
        val plan = assertNotNull(lengthOf(settings, pool, SIM_START))
        assertEquals(plan.length, plan.cycle.sumOf { Timeline.slotMs(settings, it) })
        assertTrue(coveragePercent(days, pool) >= 55, "coverage ${coveragePercent(days, pool)}")
    }

    /** Two mega series kept to three days each by a share-cap keep, so the trim window slides every day. */
    private fun starterPool(): List<ScheduleItem> {
        val mega = (1..2).flatMap { s -> (1..500).map { episodeOf(s, it, 20 + (it * 5) % 11) } }
        val others = (3..27).flatMap { s -> (1..12).map { episodeOf(s, it, 21 + (s * 3 + it) % 25) } }
        return mega + others + (1..40).map { filmOf(it, 85 + (it * 7) % 40) }
    }

    @Test
    fun aStarterPoolWithShareCapKeepsKeepsItsPeriodWhileTheWindowSlides() {
        val pool = starterPool()
        val keeps = TitleKeeps.of(mapOf(seriesIdOf(1) to 3 * MS_DAY, seriesIdOf(2) to 3 * MS_DAY))
        val settings = passSettings(aligned = false)
        val days = passDays(settings, pool, 40, keeps = keeps)
        assertWholeDays(days)
        assertOutOfOrderEqualsInSequence(settings, pool, keeps = keeps)
        val periods = (0 until 40).map { assertNotNull(lengthOf(settings, pool, SIM_START + it, keeps)).periodEpochs }
        assertEquals(1, periods.toSet().size, "the sliding window moved the period: $periods")
        val stable = pool.filter { it.seriesId != seriesIdOf(1) && it.seriesId != seriesIdOf(2) }
        val stableIds = stable.map { it.id }.toSet()
        val covered =
            days
                .flatMap { it.programIds() }
                .filter { it in stableIds }
                .toSet()
                .size * 100 / stable.size
        assertTrue(covered >= 85, "coverage $covered")
    }

    @Test
    fun oneNewEpisodeADayNeverEmptiesADay() {
        val base = deepPool()
        val settings = passSettings(aligned = false)
        val days =
            (0 until 40).map { index ->
                val n = SIM_START + index
                val added =
                    (1..index).map {
                        episodeOf(1, 100 + it, 24).copy(
                            createdAtMs =
                                Epochs.epochStart(settings, SIM_START + it) - 7 * MS_HOUR,
                        )
                    }
                passDay(settings, base + added, n)
            }
        assertWholeDays(days)
        assertTrue(coveragePercent(days, base) >= 85, "coverage ${coveragePercent(days, base)}")
    }

    @Test
    fun aChannelToggledMidRunNeverEmptiesADayAndComesBackExactly() {
        val full = deepPool()
        val gone = (5..12).map { seriesIdOf(it) }.toSet()
        val reduced = full.filter { it.seriesId !in gone }
        val settings = passSettings(aligned = false)
        val days =
            (0 until 40).map { index ->
                passDay(settings, if (index in 10..19) reduced else full, SIM_START + index)
            }
        assertWholeDays(days)
        val baseline = passDays(settings, full, 40)
        for (index in listOf(0, 9, 20, 21, 39)) assertEquals(baseline[index].blocks, days[index].blocks, "day $index")
        assertTrue(days[10].blocks != baseline[10].blocks)
    }

    @Test
    fun anAlignedShortPairKidsShapeIsNeverTheSameDayTwice() {
        val pool = (1..12).flatMap { s -> (1..40).map { episodeOf(s, it, 11) } }
        val settings = passSettings(aligned = true)
        val days = passDays(settings, pool, 60)
        assertWholeDays(days)
        val plan = assertNotNull(lengthOf(settings, pool, SIM_START))
        assertEquals(plan.length, plan.cycle.sumOf { Timeline.slotMs(settings, it) })
        val distinct = days.map { it.programIds() }.toSet().size
        assertTrue(distinct >= 55, "only $distinct distinct days in 60")
        assertTrue(coveragePercent(days, pool) >= 90)
    }

    @Test
    fun aDeepWeightedPoolAirsAWeightWTitleAboutWTimesAPass() {
        val series = (1..30).flatMap { s -> (1..20).map { episodeOf(s, it, 20 + (s + it) % 20) } }
        val pool = series + (1..40).map { filmOf(it, 90 + (it * 13) % 40) }
        val weights =
            TitleWeights.of(
                (1..4).associate { seriesIdOf(it) to 3 } + (5..8).associate { seriesIdOf(it) to 2 } +
                    (1..10).associate { filmIdOf(it) to 3 } + (11..16).associate { filmIdOf(it) to 2 },
            )
        val settings = passSettings(aligned = false)
        val plan = assertNotNull(lengthOf(settings, pool, SIM_START, weights = weights))
        val first = SIM_START + (CuratedPasses.ORIGIN - SIM_START).mod(plan.periodEpochs)
        val days = passDays(settings, pool, plan.periodEpochs.toInt(), from = first, weights = weights)
        assertWholeDays(days)
        val airings = days.flatMap { it.programIds() }.groupingBy { it }.eachCount()

        fun mean(ids: List<CanonicalId>) = ids.sumOf { airings[it] ?: 0 }.toDouble() / ids.size
        val heavy = mean((1..10).map { filmIdOf(it) })
        val medium = mean((11..16).map { filmIdOf(it) })
        val light = mean((17..40).map { filmIdOf(it) })
        assertTrue(heavy in 2.5..4.0, "weight 3 aired $heavy per pass")
        assertTrue(medium in 1.7..3.0, "weight 2 aired $medium per pass")
        assertTrue(light in 0.7..1.7, "weight 1 aired $light per pass")
        assertTrue(heavy > 2 * light && medium > 1.4 * light)
    }

    @Test
    fun aPoolJustAboveOneAndAHalfEpochsPlaysPassesAndJustBelowKeepsTheDayByDayWalk() {
        fun films(count: Int) = (1..count).map { filmOf(it, 90) }
        val passes = passSettings(aligned = false)
        val perDay = passSettings(aligned = false, policy = CuratedPolicy.PerDay)
        // 24 films of 90 minutes are exactly 36 hours, 1.5 epochs: not above it.
        for (count in listOf(10, 23, 24)) {
            assertNull(lengthOf(passes, films(count), SIM_START), "$count films")
            for (n in SIM_START..SIM_START + 5) {
                val expected = passDay(perDay, films(count), n).blocks
                assertEquals(expected, passDay(passes, films(count), n).blocks, "$count films, day $n")
            }
        }
        for (count in listOf(25, 26, 30)) {
            val plan = assertNotNull(lengthOf(passes, films(count), SIM_START), "$count films")
            assertEquals(count * 90 * MS_MINUTE, plan.length)
            assertWholeDays(passDays(passes, films(count), 10))
        }
    }

    @Test
    fun aCappedSeriesWhoseSlotsRoundUpPastItsCapStillGetsAPeriodThatHoldsThePass() {
        val capped = (1..300).map { episodeOf(1, it, 22) }
        val rest = (1..22).map { filmOf(it, 90) } + (23..33).map { filmOf(it, 60) }
        val pool = capped + rest
        // Ten episodes of 22 minutes fit the cap of 220 minutes. Aligned on 30 minutes they pair into five 60-minute
        // slots, 300 minutes: past the cap. L is 2640 + 300 = 2940 minutes, over two epochs; the cap alone gives 2860.
        val keeps = TitleKeeps.of(mapOf(seriesIdOf(1) to 220 * MS_MINUTE))
        val settings = passSettings(aligned = true)
        val plan = assertNotNull(lengthOf(settings, pool, SIM_START, keeps))
        assertEquals(2940 * MS_MINUTE, plan.length)
        assertEquals(3L, plan.periodEpochs)
        assertTrue(plan.periodEpochs * epochMs >= plan.length)
        val days = passDays(settings, pool, 30, keeps = keeps)
        assertWholeDays(days)
    }

    @Test
    fun aTenPercentChangeOfThePoolNeverBreaksADay() {
        val before = deepPool()
        val after = before.filterIndexed { index, _ -> index % 10 != 3 } + (200..320).map { filmOf(it, 100) }
        val settings = passSettings(aligned = false)
        val days = (0 until 30).map { passDay(settings, if (it < 12) before else after, SIM_START + it) }
        assertWholeDays(days)
        val plan = assertNotNull(lengthOf(settings, after, SIM_START))
        assertTrue(plan.cycle.isNotEmpty())
    }

    @Test
    fun theLadderRoundsThePeriodUpToAQuarterOfItsPowerOfTwo() {
        val expected =
            mapOf(
                1L to 1L,
                2L to 2L,
                3L to 3L,
                7L to 7L,
                8L to 8L,
                9L to 10L,
                15L to 16L,
                16L to 16L,
                17L to 20L,
                33L to 40L,
                100L to 112L,
            )
        for ((m, p) in expected) assertEquals(p, CuratedPasses.period(m * epochMs, epochMs), "m=$m")
        // Lr just over a whole number of epochs rounds m up.
        assertEquals(10L, CuratedPasses.period(8 * epochMs + 1, epochMs))
    }

    @Test
    fun aCuratedDayTakesFewerThanTwoToTheTwentyFourItemsAndNothingIsReadFirst() {
        val settings = passSettings(aligned = false)
        val tooMany =
            object : AbstractList<ScheduleItem>() {
                override val size = 1 shl 24

                override fun get(index: Int): ScheduleItem = error("an item was read before the limit was checked")
            }
        val failure = runCatching { buildDay(settings, tooMany, SIM_START, noFilms(), noWeights()) }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException, "$failure")
        assertTrue(failure.message.orEmpty().contains("16777215"))
    }

    @Test
    fun aCuratedDayAcceptsTheLargestInputBelowTheLimit() {
        val settings = passSettings(aligned = false)
        val atTheLimit =
            object : AbstractList<ScheduleItem>() {
                override val size = (1 shl 24) - 1

                override fun get(index: Int): ScheduleItem = error("read")
            }
        // Past the limit check the build reads the items, which is where this list stops it.
        val build = { buildDay(settings, atTheLimit, SIM_START, noFilms(), noWeights()) }
        val failure = runCatching(build).exceptionOrNull()
        assertTrue(failure is IllegalStateException && failure.message == "read", "$failure")
    }
}

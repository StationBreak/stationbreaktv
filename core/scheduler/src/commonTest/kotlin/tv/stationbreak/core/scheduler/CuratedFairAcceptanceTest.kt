// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.ScheduleContent.Program
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import tv.stationbreak.core.testing.SeededGen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The acceptance of the fair walk (rules format 7, ADR-0035, issue #1303) on two synthetic libraries and a stand-in
 * pool. Every pool is generated here from a seed and holds nothing real: [Library.SecondSeasons] gives each channel
 * series of at most two seasons, [Library.Full] series of any depth, and each library holds one channel that is mostly
 * one series (the known limit). Each channel is walked over three passes under the version 6 walk and the version 7
 * walk, and the numbers are the issue's: the lone-series tail of a pass, the gap between the two airings of a weight-2
 * film, the airings of a title in a pass, and the share of airings that start under the repeat gap.
 */
class CuratedFairAcceptanceTest {
    private enum class Library(
        val seed: ULong,
    ) {
        SecondSeasons(0x52uL),
        Full(0xF011uL),
    }

    private class Channel(
        val name: String,
        val pool: List<ScheduleItem>,
        val weights: TitleWeights,
    )

    // One channel's pool: series of a depth drawn per series, and films, some with weight 2 or 3. The generator numbers
    // series and films from 1 in each channel.
    @Suppress("CyclomaticComplexMethod") // A generator: one branch per shape of the library.
    private fun channel(
        library: Library,
        number: Int,
    ): Channel {
        val gen = SeededGen(library.seed * 1_000uL + number.toULong())
        val deep = library == Library.Full
        val seriesCount = 6 + gen.nextInt(if (deep) 40 else 70)
        val filmCount = 10 + gen.nextInt(if (deep) 100 else 180)
        val weights = HashMap<CanonicalId, Int>()
        val items = ArrayList<ScheduleItem>()
        for (s in 1..seriesCount) {
            val depth =
                when {
                    !deep -> 6 + gen.nextInt(19)
                    gen.chance(DEEP_PERCENT) -> 80 + gen.nextInt(220)
                    else -> 8 + gen.nextInt(40)
                }
            val minutes = if (gen.chance(25)) 40 + gen.nextInt(25) else 20 + gen.nextInt(24)
            for (e in 1..depth) items.add(episodeOf(s, e, minutes + (s + e) % 3))
            if (gen.chance(15)) weights[seriesIdOf(s)] = 2
        }
        for (f in 1..filmCount) {
            items.add(filmOf(f, 78 + gen.nextInt(60)))
            if (gen.chance(25)) weights[filmIdOf(f)] = if (gen.chance(30)) 3 else 2
        }
        if (number == DOMINANT_CHANNEL) {
            // A single series of about two thirds of the pass: the known limit of ADR-0035 (no walk can spread it).
            val total = items.sumOf { it.runtimeMs }
            val extra = (total * 2 / (40 * MS_MINUTE)).toInt()
            for (e in 1..extra) items.add(episodeOf(seriesCount + 1, e, 40))
        }
        return Channel("${library.name} $number", items, TitleWeights.of(weights))
    }

    private fun planOf(
        channel: Channel,
        policy: CuratedPolicy,
        pass: Long,
    ): Pair<CuratedPasses.Plan, GroupRules> {
        val settings = passSettings(aligned = false, policy = policy)
        val groups = GroupRules(noFilms(), channel.weights)

        fun at(n: Long) = assertNotNull(CuratedPasses.of(settings, channel.pool, n, groups, TitleKeeps.NONE))
        return at(CuratedPasses.ORIGIN + pass * at(CuratedPasses.ORIGIN).periodEpochs) to groups
    }

    /** What one pass of one channel looks like, read from its cycle. */
    private class Measure(
        val tailShare: Double,
        val filmGapShares: List<Double>,
        val titlesRightCount: Boolean,
        val airings: Int,
        val underGap: Int,
        val longestRunHours: Double,
    )

    @Suppress("CyclomaticComplexMethod", "LongMethod") // One reading per column of the issue's table.
    private fun measure(
        channel: Channel,
        policy: CuratedPolicy,
        pass: Long,
    ): Measure {
        val (plan, rules) = planOf(channel, policy, pass)
        val settings = passSettings(aligned = false, policy = policy)
        val gapMs = settings.curated!!.repeatGapMs
        val group = { run: Run -> rules.groupId(run.items.first()) }
        val starts = ArrayList<Long>()
        var clock = 0L
        for (run in plan.cycle) {
            starts.add(clock)
            clock += Timeline.slotMs(settings, run)
        }
        // The lone tail: the longest end of the cycle that is one group.
        var tailStart = plan.cycle.size - 1
        while (tailStart > 0 && group(plan.cycle[tailStart - 1]) == group(plan.cycle.last())) tailStart--
        val tail = (clock - starts[tailStart]).toDouble() / clock
        // The longest stretch of one group, in hours.
        var longest = 0L
        var from = 0
        for (i in 1..plan.cycle.size) {
            if (i == plan.cycle.size || group(plan.cycle[i]) != group(plan.cycle[from])) {
                longest = maxOf(longest, (if (i == plan.cycle.size) clock else starts[i]) - starts[from])
                from = i
            }
        }
        val airings = HashMap<CanonicalId, Int>()
        for (run in plan.cycle) for (item in run.items) airings[item.id] = (airings[item.id] ?: 0) + 1
        val right = channel.pool.all { airings[it.id] == (channel.weights[it.seriesId ?: it.id]) }
        // Two airings of a weight-2 film: their distance in the cycle as a share of half a pass.
        val filmGaps = ArrayList<Double>()
        for (g in plan.groups.filter { it.weight == 2 && !it.pairs && it.units == 2 }) {
            val at =
                plan.cycle.indices
                    .filter { group(plan.cycle[it]) == g.id }
                    .map { starts[it] }
            filmGaps.add((at[1] - at[0]) * 2.0 / clock)
        }
        // The share of airings that start under the group's gap after its previous airing, outside saturated groups.
        var count = 0
        var under = 0
        for (g in plan.groups) {
            if (fairGapMs(g.units, plan.length, gapMs) != gapMs) continue
            val at =
                plan.cycle.indices
                    .filter { group(plan.cycle[it]) == g.id }
                    .map { starts[it] }
            for (i in 1 until at.size) {
                count++
                if (at[i] - at[i - 1] < gapMs) under++
            }
        }
        return Measure(tail, filmGaps, right, count, under, longest.toDouble() / MS_HOUR)
    }

    private fun all(
        library: Library,
        policy: CuratedPolicy,
    ): List<Pair<String, Measure>> =
        (1..CHANNELS).flatMap { number ->
            val channel = channel(library, number)
            (0L until PASSES).map { "${channel.name} p$it" to measure(channel, policy, it) }
        }

    private fun median(values: List<Double>) = values.sorted()[values.size / 2]

    private fun assertAcceptance(library: Library) {
        val six = all(library, CuratedPolicy.Passes)
        val seven = all(library, CuratedPolicy.PassesFair)
        // The synthetic library has the problem (else the test proves nothing): the version 6 walk leaves long tails.
        val tails6 = six.count { it.second.tailShare >= TAIL }
        assertTrue(tails6 >= 3, "$library: only $tails6 channel-passes of the version 6 walk have a ten percent tail")
        // No tail of ten percent or more (the channel that is mostly one series included: it is spread, not stacked).
        val tails7 = seven.filter { it.second.tailShare >= TAIL }
        assertTrue(tails7.isEmpty(), "$library: lone tails ${tails7.map { it.first to it.second.tailShare }}")
        for ((name, m) in seven) assertTrue(m.titlesRightCount, "$library: $name does not air every title `w` times")
        val gaps = seven.flatMap { it.second.filmGapShares }
        assertTrue(gaps.size >= 50, "$library: only ${gaps.size} weight-2 films")
        assertTrue(median(gaps) in 0.95..1.05, "$library: films are ${median(gaps)} of half a pass apart")
        assertTrue(gaps.min() > 0.25, "$library: two airings of a film ${gaps.min()} of half a pass apart")
        val gaps6 = six.flatMap { it.second.filmGapShares }
        assertTrue(median(gaps6) < 0.9, "$library: the version 6 walk gives ${median(gaps6)} (the test could not tell)")
        val airings = seven.sumOf { it.second.airings }
        val under = seven.sumOf { it.second.underGap }
        assertTrue(under * 1000 <= airings, "$library: $under of $airings airings start under the gap")
        val worst7 = seven.maxOf { it.second.longestRunHours }
        val worst6 = six.maxOf { it.second.longestRunHours }
        assertTrue(worst7 < worst6, "$library: the longest stretch of one group is $worst7 hours, was $worst6")
        println(
            "ACCEPTANCE $library: tails>=10% v6 ${six.count { it.second.tailShare >= TAIL }}/${six.size} " +
                "(${six.map {
                    it.first.substringBeforeLast(
                        ' ',
                    )
                }.toSet().size} ch) v7 ${seven.count {
                    it.second.tailShare >= TAIL
                }}, longest v6 ${worst6.toInt()}h v7 ${worst7.toInt()}h, " +
                "film gap median v6 ${median(gaps6)} v7 ${median(gaps)} min v7 ${gaps.min()}, " +
                "under-gap v6 ${six.sumOf { it.second.underGap } * 1000 / six.sumOf { it.second.airings }}/1000 " +
                "v7 ${under * 1000 / airings}/1000",
        )
    }

    @Test
    fun theSecondSeasonsLibraryHasNoLoneTailAndSpreadsEveryTitle() = assertAcceptance(Library.SecondSeasons)

    @Test
    fun theFullLibraryHasNoLoneTailAndSpreadsEveryTitle() = assertAcceptance(Library.Full)

    // A channel of one deep series and weight-2 films (the stand-in of the issue: a pass of about 380 hours, the series
    // at 142 runs): under version 6 the series plays alone at the end of the pass; under version 7 no day is above
    // about a third of the series.
    @Test
    fun aDeepSeriesAmongWeightTwoFilmsNeverTakesMoreThanAThirdOfADay() {
        val series = (1..DEEP_RUNS).map { episodeOf(1, it, 41) }
        val films = (1..FILMS).map { filmOf(it, 100) }
        val pool = series + films
        val weights = TitleWeights.of(films.associate { it.id to 2 })

        val seriesIds = series.map { it.id }.toSet()

        fun worstDay(policy: CuratedPolicy): Pair<Double, Long> {
            val settings = passSettings(aligned = false, policy = policy)
            val groups = GroupRules(noFilms(), weights)
            val plan = assertNotNull(CuratedPasses.of(settings, pool, CuratedPasses.ORIGIN, groups, TitleKeeps.NONE))
            assertTrue(plan.length in 370 * MS_HOUR..400 * MS_HOUR, "the pass is ${plan.length / MS_HOUR} hours")
            var worst = 0.0
            for (day in 0 until plan.periodEpochs) {
                val blocks = passDay(settings, pool, CuratedPasses.ORIGIN + day, weights).blocks
                val programs = blocks.filter { it.content is Program }
                val inSeries = programs.filter { (it.content as Program).itemId in seriesIds }
                val airtime = programs.sumOf { it.endMs - it.startMs }
                worst = maxOf(worst, inSeries.sumOf { it.endMs - it.startMs }.toDouble() / airtime)
            }
            return worst to plan.length / MS_HOUR
        }

        val (v6, hours) = worstDay(CuratedPolicy.Passes)
        val (v7, _) = worstDay(CuratedPolicy.PassesFair)
        println("STAND-IN pass ${hours}h: worst day share of the series v6 $v6 v7 $v7")
        assertTrue(v6 > 0.5, "the version 6 walk gave $v6: the stand-in does not show the problem")
        assertTrue(v7 <= MAX_DAY_SHARE, "version 7: a day is $v7 of the series (airtime)")
        assertEquals(series.size, series.map { it.id }.toSet().size)
    }

    private companion object {
        const val CHANNELS = 48
        const val PASSES = 3L
        const val TAIL = 0.10
        const val DOMINANT_CHANNEL = 7
        const val DEEP_PERCENT = 15
        const val DEEP_RUNS = 142
        const val FILMS = 86
        const val MAX_DAY_SHARE = 0.36
    }
}

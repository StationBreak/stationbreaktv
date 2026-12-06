// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.model.schedule.LeftoverPolicy
import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.model.schedule.ScheduleContent
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.SchedulerSettings
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** `layoutTail` and the tail cycle of a version 6 day (docs/rules-format.md, "Curated passes, version 6", Tails). */
class CuratedPassesTailTest {
    private fun pool(): List<ScheduleItem> {
        val series = (1..12).flatMap { s -> (1..25).map { episodeOf(s, it, 20 + (s * 3 + it) % 24) } }
        return series + (1..30).map { filmOf(it, 85 + (it * 7) % 40) }
    }

    private val weights =
        TitleWeights.of((1..3).associate { seriesIdOf(it) to 2 } + (1..6).associate { filmIdOf(it) to 3 })

    private fun planOf(
        settings: SchedulerSettings,
        n: Long,
    ) = assertNotNull(CuratedPasses.of(settings, pool(), n, GroupRules(noFilms(), weights), TitleKeeps.NONE))

    private fun tail(
        settings: SchedulerSettings,
        day: Day,
        from: Long,
        past: List<PastAiring> = emptyList(),
    ) = layoutTail(
        settings,
        day.pool,
        day.n,
        noFilms(),
        weights,
        from,
        past.map { it.item.id }.toSet(),
        past,
        TitleKeeps.NONE,
    )

    // What aired in [day] before [from], as the viewer saw it.
    private fun airedBefore(
        day: Day,
        from: Long,
    ): List<PastAiring> =
        day.blocks
            .filter { it.endMs <= from && it.content is ScheduleContent.Program }
            .map { block ->
                val id = (block.content as ScheduleContent.Program).itemId
                PastAiring(day.pool.first { it.id == id }, block.endMs)
            }

    private fun assertTailCovers(
        blocks: List<ScheduleBlock>,
        from: Long,
        end: Long,
        what: String,
    ) {
        assertEquals(from, blocks.first().startMs, what)
        assertEquals(end, blocks.last().endMs, what)
        for (i in 1 until blocks.size) assertEquals(blocks[i - 1].endMs, blocks[i].startMs, what)
        assertTrue(blocks.any { it.content is ScheduleContent.Program }, "$what has no programme")
    }

    @Test
    fun aTailFromTheStartOfTheDayIsTheDayBlockForBlock() {
        for (aligned in listOf(false, true)) {
            for (leftover in LeftoverPolicy.entries) {
                val settings = passSettings(aligned, leftover = leftover)
                for (n in SIM_START..SIM_START + 24) {
                    val day = passDay(settings, pool(), n, weights)
                    assertEquals(day.blocks, tail(settings, day, day.startMs), "aligned=$aligned $leftover day $n")
                }
            }
        }
    }

    // Every title weight 3: a series has copies, and fill members, on both sides of the start run.
    private val everyWeight3 =
        TitleWeights.of((1..6).associate { seriesIdOf(it) to 3 } + (1..8).associate { filmIdOf(it) to 3 })

    private fun straddlePool(): List<ScheduleItem> =
        (1..6).flatMap { s -> (1..20).map { episodeOf(s, it, 20 + (s * 3 + it) % 24) } } +
            (1..8).map { filmOf(it, 85 + it) }

    private fun assertTailFromStartIsTheDay(
        seed: ULong,
        n: Long,
    ) {
        val settings = passSettings(aligned = false, seed = Seed(seed), leftover = LeftoverPolicy.Spread)
        val day = passDay(settings, straddlePool(), n, everyWeight3)
        val none = emptySet<CanonicalId>()
        val tail =
            layoutTail(
                settings,
                day.pool,
                n,
                noFilms(),
                everyWeight3,
                day.startMs,
                none,
                emptyList(),
                TitleKeeps.NONE,
            )
        assertEquals(day.blocks, tail, "seed $seed day $n")
    }

    @Test
    fun aTailFromTheStartMatchesTheDayWhenAGroupsFillMembersStraddleTheStartRun() {
        // Found by search: before the day laid out over the cycle rotated to its start run, the fill ordered the
        // members of this series by their place in the unrotated cycle and the tail by their place in the rotated one.
        assertTailFromStartIsTheDay(18uL, 20_904L)
        for (seed in 1uL..25uL) for (n in SIM_START..SIM_START + 40) assertTailFromStartIsTheDay(seed, n)
    }

    @Test
    fun aTailFromMidDayCoversTheRestOfTheDayWithWhatHasNotAired() {
        for (aligned in listOf(false, true)) {
            for (leftover in LeftoverPolicy.entries) {
                val settings = passSettings(aligned, leftover = leftover)
                for (n in SIM_START..SIM_START + 9) {
                    val day = passDay(settings, pool(), n, weights)
                    for (hours in listOf(6, 12, 18)) {
                        val from = day.startMs + hours * MS_HOUR
                        val blocks = tail(settings, day, from, airedBefore(day, from))
                        assertTailCovers(blocks, from, day.endMs, "day $n +${hours}h")
                    }
                }
            }
        }
    }

    @Test
    fun aTailKeepsALaterWeightCopyOfATitleThatAired() {
        val settings = passSettings(aligned = false)
        val plan = planOf(settings, SIM_START)
        val film = filmOf(1, 85 + 7 % 40)

        fun copies(cycle: List<Run>) = cycle.count { run -> run.items.any { it.id == film.id } }
        assertEquals(3, copies(plan.cycle), "a weight 3 film is in the pass three times")
        val aired = setOf(film.id)
        // One airing used one copy; two copies stay. Without a count the title would be gone from the tail.
        val once = passTail(plan, aired, listOf(PastAiring(film, 1L)))
        assertEquals(2, copies(once))
        // The IDs alone count as one airing even when no airing could be resolved to an item.
        assertEquals(2, copies(passTail(plan, aired, emptyList())))
        // Two airings take two copies.
        assertEquals(1, copies(passTail(plan, aired, listOf(PastAiring(film, 1L), PastAiring(film, 2L)))))
        // Everything aired: the whole rotated cycle stays.
        val everyId = plan.cycle.flatMap { run -> run.items.map { it.id } }.toSet()
        val manyAirings = plan.cycle.flatMap { it.items }.map { PastAiring(it, 1L) }
        assertEquals(plan.cycle.size, passTail(plan, everyId, manyAirings).size)
    }

    @Test
    fun theTailIsTheCycleRotatedToTheDaysOwnStartRun() {
        val settings = passSettings(aligned = false)
        for (n in SIM_START..SIM_START + 12) {
            val plan = planOf(settings, n)
            val rotated = passTail(plan, emptySet(), emptyList())
            assertEquals(plan.cycle.size, rotated.size)
            assertEquals(plan.cycle[plan.startRun], rotated.first(), "day $n")
        }
    }

    /**
     * A capped series whose cap (674 min) is above what its window holds (26 episodes, 650 min). Without the keeps L is
     * 2880 min, two epochs, so P is 2; counting the cap Lr is 2904 min, so P is 3.
     */
    private fun cappedPool(): List<ScheduleItem> {
        val films = (1..24).map { filmOf(it, 90) } + filmOf(25, 70)
        return (1..400).map { episodeOf(1, it, 25) } + films
    }

    @Test
    fun aTailGivenTheKeepsMakesTheSameDayAsTheBuiltDay() {
        val keeps = TitleKeeps.of(mapOf(seriesIdOf(1) to 674 * MS_MINUTE))
        val settings = passSettings(aligned = false)
        val withKeeps = (0 until 30).map { assertNotNull(planOf(settings, SIM_START + it, keeps, keeps)) }
        assertEquals(setOf(3L), withKeeps.map { it.periodEpochs }.toSet())
        val without = (0 until 30).map { assertNotNull(planOf(settings, SIM_START + it, keeps, TitleKeeps.NONE)) }
        assertEquals(setOf(2L), without.map { it.periodEpochs }.toSet())
        var differsWithoutKeeps = 0
        for (n in SIM_START until SIM_START + 30) {
            val day = passDay(settings, cappedPool(), n, keeps = keeps)
            assertEquals(
                day.blocks,
                layoutTail(settings, day.pool, n, noFilms(), noWeights(), day.startMs, emptySet(), emptyList(), keeps),
                "day $n",
            )
            val bare =
                layoutTail(
                    settings,
                    day.pool,
                    n,
                    noFilms(),
                    noWeights(),
                    day.startMs,
                    emptySet(),
                    emptyList(),
                    TitleKeeps.NONE,
                )
            if (bare != day.blocks) differsWithoutKeeps++
        }
        assertTrue(differsWithoutKeeps > 0, "the keeps never mattered: the shape does not exercise them")
    }

    private fun planOf(
        settings: SchedulerSettings,
        n: Long,
        windowKeeps: TitleKeeps,
        passKeeps: TitleKeeps,
    ): CuratedPasses.Plan? {
        val dayPool = EpochPool.dayPool(EpochPool.build(settings, cappedPool(), n), n, windowKeeps)
        return CuratedPasses.of(settings, dayPool, n, noGroups(), passKeeps)
    }
}

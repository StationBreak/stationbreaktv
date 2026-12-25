// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.testing.SeededGen
import tv.stationbreak.core.testing.forAllCases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The format 6 walk shares the heap code of the fair walk (#1303), so its order is checked against the walk as it was
 * before ([oracleWalkGroups], copied from origin/main): the same runs in the same order, step by step, over many random
 * pools (fixed seeds), with gaps short and long enough that some steps are relaxed.
 */
class CuratedWalkOracleTest {
    private fun randomGroups(gen: SeededGen): List<WalkGroup> {
        val groupCount = 1 + gen.nextInt(40)
        var next = 1
        return (1..groupCount).map { g ->
            val runCount = 1 + gen.nextInt(if (gen.chance(20)) 60 else 8)
            val weight = 1 + gen.nextInt(3)
            val minutes = 15 + gen.nextInt(120)
            val runs =
                List(runCount) {
                    val item: ScheduleItem = filmOf(next++, minutes + gen.nextInt(20))
                    Run(listOf(item))
                }
            val rotated = ArrayList<Run>()
            repeat(weight) { rotated.addAll(runs) }
            WalkGroup(hexIdOf(0x100 + g, 0), gen.nextULong(), runs.flatMap { it.items }, weight, false, rotated)
        }
    }

    @Test
    fun theFormat6WalkGivesTheOrderOfTheWalkBeforeTheHeapsChanged() {
        var relaxedSteps = 0
        forAllCases("format 6 walk against its oracle", 0x0AC1Eu, cases = 300) { gen ->
            val groups = randomGroups(gen)
            val settings =
                testSettings(
                    OrderingMode.Curated,
                    alignToGrid = gen.chance(50),
                    repeatGapMs = (gen.nextInt(8) * 45L) * MS_MINUTE,
                )
            val now = ArrayList<WalkStep>()
            val before = ArrayList<WalkStep>()
            val got = walkGroups(groups, settings, now::add)
            val expected = oracleWalkGroups(groups, settings, before::add)
            assertEquals(expected, got)
            assertEquals(before.map { it.chosen to it.relaxed }, now.map { it.chosen to it.relaxed })
            relaxedSteps += now.count { it.relaxed }
        }
        assertTrue(relaxedSteps > 100, "only $relaxedSteps relaxed steps: the test would not tell the two walks apart")
    }
}

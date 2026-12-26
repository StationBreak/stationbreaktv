// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals

/** #781: what a studio exclusion does for an episode whose series is missing. */
class StudioExclusionTest {
    // Rules-format rule 3: below format 9 a studio exclusion does not fail closed. A missing series' studios cannot be
    // seen, so the episode's own studios decide.
    @Test
    fun aStudioExclusionUsesOwnStudiosOnlyWhenTheSeriesIsMissing() {
        val ghost = idOf(0x99)
        val items = listOf(episode(idOf(1), ghost), episode(idOf(2), ghost, studios = listOf("Studio A")))
        val rules = rules(listOf(Source.Library(LIB)), listOf(Source.Studio("Studio A")), null, formatVersion = 3)
        val pool = PoolEvaluator.evaluate(rules, snapshot(items = items))
        assertEquals(listOf(idOf(1)), pool.items.map { it.id })
        assertEquals(1, pool.counts.excluded)
    }

    // Format 9 (#781): the same exclusion drops an episode whose series is missing, whatever its own studios say; an
    // episode whose series is present is unchanged, and a studio source still does not fail closed.
    @Test
    fun aStudioExclusionAtFormat9DropsAnEpisodeWhoseSeriesIsMissing() {
        val ghost = idOf(0x99)
        val items = listOf(episode(idOf(1), ghost), episode(idOf(2), ghost, studios = listOf("Studio A")))
        val rules = rules(listOf(Source.Library(LIB)), listOf(Source.Studio("Studio A")), null, formatVersion = 9)
        val pool = PoolEvaluator.evaluate(rules, snapshot(items = items))
        assertEquals(emptyList(), pool.items.map { it.id })
        assertEquals(2, pool.counts.excluded)
    }

    @Test
    fun aStudioExclusionAtFormat9KeepsAnEpisodeWithNoSeriesId() {
        val items = listOf(episode(idOf(1), null))
        val rules = rules(listOf(Source.Library(LIB)), listOf(Source.Studio("Studio A")), null, formatVersion = 9)
        assertEquals(listOf(idOf(1)), PoolEvaluator.evaluate(rules, snapshot(items = items)).items.map { it.id })
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals

/** #781: what a studio exclusion does for an episode whose series is missing. */
class StudioExclusionTest {
    // Rules-format rule 3: a studio source or exclusion does not fail closed. A missing series' studios cannot be seen,
    // so the episode's own studios decide. Failing closed would change the days of every existing file, so it waits
    // for a new format version.
    @Test
    fun aStudioExclusionUsesOwnStudiosOnlyWhenTheSeriesIsMissing() {
        val ghost = idOf(0x99)
        val items = listOf(episode(idOf(1), ghost), episode(idOf(2), ghost, studios = listOf("Studio A")))
        val rules = rules(listOf(Source.Library(LIB)), listOf(Source.Studio("Studio A")), null, formatVersion = 3)
        val pool = PoolEvaluator.evaluate(rules, snapshot(items = items))
        assertEquals(listOf(idOf(1)), pool.items.map { it.id })
        assertEquals(1, pool.counts.excluded)
    }
}

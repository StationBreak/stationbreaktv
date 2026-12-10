// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.audit

import tv.stationbreak.core.engine.RatingMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** #1361: [CeilingOracle] reads no prefixed rating the engine does not read. */
class CeilingOracleAlignmentTest {
    // #1361: a `<code>-<age>` or `<code>-ALL` the engine does not read (DE-ALL, CA-12) is
    // unknown to the oracle too, and one it reads never ranks below the engine's level. Every two-letter code.
    @Test
    fun aCodeAgeOrAllTheEngineDoesNotReadHasNoRank() {
        val codes = ('A'..'Z').flatMap { a -> ('A'..'Z').map { b -> "$a$b" } }
        val labels = listOf("ALL") + (0..21).flatMap { listOf("$it", "$it+") }
        val leaks =
            codes.flatMap { c -> listOf("-", ":", "/").flatMap { sep -> labels.map { "$c$sep$it" } } }.filter { raw ->
                val oracle = CeilingOracle.rankOf(raw) ?: return@filter false
                val engine = RatingMap.levelOf(raw)
                engine == null || oracle < engine
            }
        assertEquals(emptyList(), leaks)
        for (raw in listOf("DE-ALL", "CA-12", "CA-6")) assertNull(CeilingOracle.rankOf(raw), raw)
    }
}

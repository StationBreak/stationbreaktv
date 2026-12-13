// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.audit

import tv.stationbreak.core.engine.RatingMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** #1361: [CeilingOracle] reads no prefixed rating the engine does not read. */
class CeilingOracleAlignmentTest {
    // #1361: a `<code>-<age>` or `<code>-ALL` the engine does not read (DE-ALL, CA-12) is unknown to the oracle too,
    // and one it reads never ranks below the engine's level. Every two-letter code and the country names the prefix
    // rule reads, any case, with the separators spaced or not, and the boards' own labels as well as ages.
    @Test
    fun aCodeAgeOrAllTheEngineDoesNotReadHasNoRank() {
        val codes = ('A'..'Z').flatMap { a -> ('A'..'Z').map { b -> "$a$b" } } + COUNTRY_NAMES + listOf("Germany", "uk")
        val labels = BOARD_LABELS + (0..21).flatMap { listOf("$it", "$it+") }
        val leaks =
            codes.flatMap { c -> SEPARATORS.flatMap { sep -> labels.map { "$c$sep$it" } } }.filter { raw ->
                val oracle = CeilingOracle.rankOf(raw) ?: return@filter false
                val engine = RatingMap.levelOf(raw)
                engine == null || oracle < engine
            }
        assertEquals(emptyList(), leaks)
        for (raw in listOf("DE-ALL", "CA-12", "CA-6", "CA - 12", "GERMANY-ALL", "FR-FSK 12", "GB-AB 12")) {
            assertNull(CeilingOracle.rankOf(raw), raw)
        }
        for (raw in listOf("FSK 12", "DE-FSK 12", "Germany:FSK12")) {
            assertEquals(FSK_12_RANK, CeilingOracle.rankOf(raw), raw)
        }
    }

    private companion object {
        const val FSK_12_RANK = 3
        val COUNTRY_NAMES =
            "UNITED KINGDOM|GREAT BRITAIN|GERMANY|DEUTSCHLAND|JAPAN|AUSTRALIA|SINGAPORE|FSK".split('|')

        // A tab or no-break space beside a separator too: the oracle must not read past one the engine does not.
        val SEPARATORS = listOf("-", ":", "/", " - ", " : ", " / ", " -", "- ", "-\t", "\t-", "-\u00A0", "\u00A0:")
        val BOARD_LABELS =
            (
                "ALL|All|U|G|PG|M|MA|R|12A|PG12|PG 12|R15|R-15|R15+|R 15+|MA15|MA15+|MA 15+|M18|R18|R18+|R 18+|R21|" +
                    "X18|X18+|X 18+|KEINE JUGENDFREIGABE|FSK 12|FSK12|AB 12"
            ).split('|')
    }
}

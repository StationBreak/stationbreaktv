// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.builder

import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.rules.BroadcastDay
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Ordering
import tv.stationbreak.core.rules.Source
import tv.stationbreak.core.rules.Timing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Rules format 6, curated passes (#1278): a writer never lowers a 6 file, every new channel and every copy is written
 * at 6 in every ordering mode, and an edit of a lower file stays below 6 (the move is the marker's, not the editor's).
 */
class DraftRulesV6Test {
    private val offset = 60
    private val timing = Timing(null, false, 24, null, null, null, BroadcastDay(offset, "06:00"))
    private val comedy = DraftSource.Genre("Comedy", "Comedy")

    private fun rules(
        version: Int,
        ordering: Ordering? = Ordering(OrderingMode.Curated),
    ) = ChannelRules(
        formatVersion = version,
        name = "Stored",
        seed = Seed(7uL),
        sources = listOf(Source.Genre("Comedy")),
        exclusions = null,
        maxRating = null,
        ordering = ordering,
        timing = timing,
        filler = null,
    )

    private fun fromRules(rules: ChannelRules) = DraftRules.fromRules(rules, null) { it.key }

    @Test
    fun savingAV6CustomChannelKeepsV6() {
        for (stored in listOf(rules(6), rules(6, ordering = null), rules(6, Ordering(OrderingMode.Chronological)))) {
            val draft = fromRules(stored)
            assertEquals(stored, DraftRules.toRules(draft, offset, RulesTarget.Edit(stored)))
            val renamed = DraftRules.toRules(draft.copy(name = "Renamed"), offset, RulesTarget.Edit(stored))
            assertEquals(6, renamed.formatVersion, "an edit never lowers 6")
        }
    }

    @Test
    fun aCopyOfAV6ChannelIsWrittenAtV6() {
        val stored = rules(6)
        val copy = fromRules(stored).copy(name = "Copy")
        val made = DraftRules.toRules(copy, offset, RulesTarget.NewChannel(stored))
        assertEquals(6, made.formatVersion)
    }

    @Test
    fun anEditOfALowerFileStaysBelowV6ButEveryNewChannelAndCopyIsV6() {
        for (version in 3..5) {
            val stored = rules(version)
            val draft = fromRules(stored)
            val edited = DraftRules.toRules(draft.copy(name = "Renamed"), offset, RulesTarget.Edit(stored))
            assertTrue(edited.formatVersion <= version, "an edit of a $version file")
            val copy = DraftRules.toRules(draft.copy(name = "Copy"), offset, RulesTarget.NewChannel(stored))
            assertEquals(6, copy.formatVersion, "a copy of a $version file")
        }
        for (order in PlayOrder.entries) {
            val fresh =
                ChannelDraft("New", listOf(comedy), emptyList(), DraftFilters(), order = order, tier = null, seed = Seed(9uL))
            assertEquals(6, DraftRules.toRules(fresh, offset, RulesTarget.NewChannel(null)).formatVersion, "$order")
        }
    }
}

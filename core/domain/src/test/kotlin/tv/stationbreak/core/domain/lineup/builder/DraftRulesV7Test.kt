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
 * Rules format 6 and 7 (#1278, #1303): a writer never lowers a 6 or a 7 file, every new channel and every copy is
 * written at 7 in every ordering mode, and an edit of a lower file stays below 7 (the move is the marker's, not the
 * editor's).
 */
class DraftRulesV7Test {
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
    fun savingAV7CustomChannelKeepsV7() {
        for (stored in listOf(rules(7), rules(7, ordering = null), rules(7, Ordering(OrderingMode.Chronological)))) {
            val draft = fromRules(stored)
            assertEquals(stored, DraftRules.toRules(draft, offset, RulesTarget.Edit(stored)))
            val renamed = DraftRules.toRules(draft.copy(name = "Renamed"), offset, RulesTarget.Edit(stored))
            assertEquals(7, renamed.formatVersion, "an edit never lowers 7")
        }
    }

    @Test
    fun aCopyOfAV6OrV7ChannelIsWrittenAtV7() {
        for (version in 6..7) {
            val stored = rules(version)
            val copy = fromRules(stored).copy(name = "Copy")
            val made = DraftRules.toRules(copy, offset, RulesTarget.NewChannel(stored))
            assertEquals(7, made.formatVersion, "from $version")
        }
    }

    @Test
    fun anEditOfALowerFileStaysBelowV7ButEveryNewChannelAndCopyIsV7() {
        for (version in 3..6) {
            val stored = rules(version)
            val draft = fromRules(stored)
            val edited = DraftRules.toRules(draft.copy(name = "Renamed"), offset, RulesTarget.Edit(stored))
            assertTrue(edited.formatVersion <= version, "an edit of a $version file")
            val copy = DraftRules.toRules(draft.copy(name = "Copy"), offset, RulesTarget.NewChannel(stored))
            assertEquals(7, copy.formatVersion, "a copy of a $version file")
        }
        for (order in PlayOrder.entries) {
            val fresh =
                ChannelDraft("New", listOf(comedy), emptyList(), DraftFilters(), order, tier = null, seed = Seed(9uL))
            assertEquals(7, DraftRules.toRules(fresh, offset, RulesTarget.NewChannel(null)).formatVersion, "$order")
        }
    }
}

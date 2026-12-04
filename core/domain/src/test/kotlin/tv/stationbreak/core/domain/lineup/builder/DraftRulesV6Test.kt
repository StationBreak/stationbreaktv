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
 * Rules format 6, curated passes (#1278, part 3): this build reads 6 and writes it back as 6 (a writer never
 * lowers it), and writes 6 for nothing else: a new channel, a copy of a lower file and an edit of one stay below 6.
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
    fun nothingIsWrittenAtV6FromALowerVersion() {
        for (version in 1..5) {
            val stored = rules(maxOf(version, 3))
            val draft = fromRules(stored.copy(formatVersion = maxOf(version, 3)))
            val edited = DraftRules.toRules(draft.copy(name = "Renamed"), offset, RulesTarget.Edit(stored))
            assertTrue(edited.formatVersion < 6, "an edit of a $version file")
            val copy = DraftRules.toRules(draft.copy(name = "Copy"), offset, RulesTarget.NewChannel(stored))
            assertTrue(copy.formatVersion < 6, "a copy of a $version file")
        }
        val fresh = ChannelDraft("New", listOf(comedy), emptyList(), DraftFilters(), tier = null, seed = Seed(9uL))
        assertEquals(5, DraftRules.toRules(fresh, offset, RulesTarget.NewChannel(null)).formatVersion, "a new channel")
    }
}

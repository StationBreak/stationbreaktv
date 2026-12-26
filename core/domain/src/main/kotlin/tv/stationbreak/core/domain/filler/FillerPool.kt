// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.engine.PoolEvaluator
import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filler
import tv.stationbreak.core.rules.FillerMode
import tv.stationbreak.core.rules.Source

/**
 * The filler a channel can air (ADR-0037, section 1): the items its `filler.source` names, resolved over [snapshot]
 * like any source, each with the [RatingTier] the engine gives it (ADR-0028), so [FillerPacker] can keep a channel's
 * band clean. Pure. Only what has no runtime or is gone is left out; the channel's ceiling and exclusions do not apply,
 * because a band, not a ceiling, decides what filler a channel may air ([FillerPacker.admits]).
 */
internal object FillerPool {
    /**
     * The candidates of [filler] on a channel whose rules are [rules], in the snapshot's order; empty when it has no
     * mode or no source (the channel's own bumper fills then).
     */
    fun of(
        rules: ChannelRules,
        filler: Filler,
        snapshot: RuleSnapshot,
    ): List<FillerItem> {
        val source = filler.source
        val scheduled = source != null && filler.mode != FillerMode.None
        return if (scheduled) resolve(rules, checkNotNull(source), snapshot) else emptyList()
    }

    private fun resolve(
        rules: ChannelRules,
        source: Source,
        snapshot: RuleSnapshot,
    ): List<FillerItem> {
        val sourced =
            rules.copy(
                sources = listOf(source),
                exclusions = null,
                maxRating = null,
                ordering = null,
                filler = null,
                filters = null,
            )
        val entries = snapshot.items.associateBy { it.item.id }
        return PoolEvaluator
            .evaluate(sourced, snapshot)
            .items
            .filter { it.deletedAtMs == null && it.runtimeMs > 0L }
            .mapNotNull { item ->
                val entry = entries[item.id] ?: return@mapNotNull null
                val series = item.seriesId?.let { snapshot.series[it] }
                FillerItem(item.id, item.runtimeMs, RatingTier.of(entry, series))
            }
    }
}

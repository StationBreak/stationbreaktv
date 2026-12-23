// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.schedule.ScheduleItem

/**
 * A household's hide list and placements laid over a library snapshot (#991). The household beats the server rating
 * and the engine's automatic placement (ADR-0028, ADR-0029: up-only is the engine's own population, not a parent's
 * list), except where the hard limit says no. Pure; the lineup reads every snapshot through [apply].
 *
 * Precedence, per item: an override on the item itself, else the one on its series. A hide on either removes the item;
 * so a hidden series takes its episodes, and a hidden episode only itself. A placement an episode has of its own
 * replaces its series'; a series' placement applies to the episodes that have none.
 *
 * Hard limit ([canPlace]): a title the engine rates R, NC-17 or TV-MA, or flags explicit, and one the household marked
 * explicit, cannot be put on Tots, Kids or Teens. Such a placement is ignored, as though it were not there, and the
 * title keeps its natural place (or, under a household explicit mark further up the chain, that mark). Every other
 * placement is allowed: Adults and Explicit are always, and so is a young band for an unrated title.
 */
object HouseholdOverrides {
    /**
     * [snapshot] with [overrides] (by item or series ID) applied: hidden items and hidden series are gone, and each
     * placed item carries its [RuleItem.placement]. The same snapshot when [overrides] is empty or touches nothing.
     */
    fun apply(
        snapshot: RuleSnapshot,
        overrides: Map<CanonicalId, TitleOverride>,
    ): RuleSnapshot {
        if (overrides.isEmpty()) return snapshot
        var changed = false
        val items = ArrayList<RuleItem>(snapshot.items.size)
        for (entry in snapshot.items) {
            val overlaid = overlay(entry, snapshot, overrides)
            if (overlaid !== entry) changed = true
            if (overlaid != null) items.add(overlaid)
        }
        val hiddenSeries = snapshot.series.keys.filter { overrides[it] == TitleOverride.Hide }
        return if (changed || hiddenSeries.isNotEmpty()) {
            snapshot.copy(items = items, series = snapshot.series - hiddenSeries.toSet())
        } else {
            snapshot
        }
    }

    /** [items] without those a hide in [overrides] removes (the item's own, or its series'). */
    fun visible(
        items: List<ScheduleItem>,
        overrides: Map<CanonicalId, TitleOverride>,
    ): List<ScheduleItem> =
        if (overrides.isEmpty()) {
            items
        } else {
            items.filterNot { item ->
                overrides[item.id] == TitleOverride.Hide ||
                    (item.seriesId != null && overrides[item.seriesId] == TitleOverride.Hide)
            }
        }

    /**
     * Whether the household may put [entry], of [series], on [placement]: false only for a young band and a title under
     * the hard limit (the engine's own, [RatingTier.hardLimited], or a household explicit mark on its series, which
     * [apply] reads from the same list).
     */
    fun canPlace(
        entry: RuleItem,
        series: RuleSeries?,
        placement: HouseholdPlacement,
        markedExplicit: Boolean = false,
    ): Boolean = !placement.young || !(markedExplicit || RatingTier.hardLimited(entry, series))

    // [entry] itself when the overrides leave it as it is, null when a hide removes it, else a copy with its placement.
    private fun overlay(
        entry: RuleItem,
        snapshot: RuleSnapshot,
        overrides: Map<CanonicalId, TitleOverride>,
    ): RuleItem? {
        val seriesId = entry.item.seriesId
        val own = overrides[entry.item.id]
        val inherited = if (seriesId == null) null else overrides[seriesId]
        return when {
            own == null && inherited == null -> {
                entry
            }

            own == TitleOverride.Hide || inherited == TitleOverride.Hide -> {
                null
            }

            else -> {
                val series = if (seriesId == null) null else snapshot.series[seriesId]
                val placement = placementOf(entry, series, own, inherited)
                if (placement == entry.placement) entry else entry.copy(placement = placement)
            }
        }
    }

    private fun placementOf(
        entry: RuleItem,
        series: RuleSeries?,
        own: TitleOverride?,
        inherited: TitleOverride?,
    ): HouseholdPlacement? {
        val ownPlacement = own.placement()
        val inheritedPlacement = inherited.placement()
        val marked = ownPlacement == HouseholdPlacement.Explicit || inheritedPlacement == HouseholdPlacement.Explicit
        return when {
            ownPlacement != null && canPlace(entry, series, ownPlacement, marked) -> ownPlacement
            inheritedPlacement != null && canPlace(entry, series, inheritedPlacement, marked) -> inheritedPlacement
            else -> null
        }
    }

    private fun TitleOverride?.placement(): HouseholdPlacement? = (this as? TitleOverride.Place)?.placement
}

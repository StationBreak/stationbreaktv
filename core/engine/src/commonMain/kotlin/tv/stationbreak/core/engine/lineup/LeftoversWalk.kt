// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.rules.RatingLadder

/**
 * One leftovers channel of the claim walk, as the evidence catch-up reads it (#1440): its [policy] and rating ceiling
 * [maxRating] (what `Leftovers.pool` is called with), and whether it [airs] (it is on, not hidden by the user). A
 * hidden channel stays a step: it claims what it would take, so nothing after it airs that.
 */
class LeftoversStep(
    val policy: PoolPolicy,
    val maxRating: String?,
    val airs: Boolean,
)

/**
 * The leftovers channels in claim order, and what is [withheld] from all of them (opt-in and hidden channels' pools):
 * what the evidence catch-up (`Curation`) asks before it releases a title from the 100+ channels, so a released title
 * always airs on a leftovers channel and never nowhere. An item airs on the first step that takes it (the same test as
 * `Leftovers.pool`, a strict catch-all's evidence test included) when that step [LeftoversStep.airs]; one that is
 * withheld, or that no step takes, or whose first step does not air, airs nowhere once released. Pass the steps in the
 * order the day build walks them, those that start on a later day left out.
 */
class LeftoversWalk(
    steps: List<LeftoversStep>,
    private val withheld: Set<CanonicalId>,
) {
    private class Probe(
        val step: LeftoversStep,
    ) {
        init {
            require(step.maxRating == null || step.maxRating in RatingLadder.names) { NOT_ON_LADDER }
        }

        val catchAll = CatchAll.of(step.policy, step.maxRating)
        val tally = Leftovers.Tally(step.policy, step.maxRating)

        fun takes(
            entry: RuleItem,
            series: RuleSeries?,
            kidEvidence: Boolean,
            teenEvidence: Boolean,
        ): Boolean {
            val strict = catchAll?.takeIf { it.strict }
            return tally.keeps(entry, series) && (strict == null || strict.accepts(kidEvidence, teenEvidence))
        }
    }

    private val probes = steps.map { Probe(it) }

    /** Whether the item [entry] of a title with this evidence airs on a leftovers channel once it is unclaimed. */
    internal fun airs(
        entry: RuleItem,
        series: RuleSeries?,
        kidEvidence: Boolean,
        teenEvidence: Boolean,
    ): Boolean {
        if (entry.item.id in withheld) return false
        val first = probes.firstOrNull { it.takes(entry, series, kidEvidence, teenEvidence) }
        return first?.step?.airs == true
    }

    companion object {
        private const val NOT_ON_LADDER = "The rating ceiling is not on the ladder"

        /** No leftovers channel at all: nothing airs once unclaimed, so the evidence catch-up releases nothing. */
        val NONE = LeftoversWalk(emptyList(), emptySet())
    }
}

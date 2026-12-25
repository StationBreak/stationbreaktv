// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.GrownUpHold
import tv.stationbreak.core.engine.KidHold
import tv.stationbreak.core.engine.Pool
import tv.stationbreak.core.engine.PoolCounts
import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.engine.lineup.curation.Titles
import tv.stationbreak.core.engine.lineup.curation.hasKidEvidence
import tv.stationbreak.core.engine.lineup.curation.hasTeenEvidence
import tv.stationbreak.core.engine.passesCeiling
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.rules.RatingLadder

/**
 * The catch-all leftovers channels of the young bands (#1440): Tots' 33, Kids' 66 and Teens' 99. An orphan item
 * reaches 66 or 99 only when its title has evidence of who it is for; with none it goes to Odds & Ends 199. 66 takes
 * kid evidence only (a Family-tier title with only teen evidence goes to 99); 99 takes kid or teen evidence.
 *
 * Strictness keys on the effective ceiling ([of]): a Teens' or Odds & Ends channel whose ceiling the user lowered to PG
 * is a strict Family catch-all, as 66 is, and one lowered to G (or any other policy) is none. 33 is never strict
 * ([strict] false): the kids tier is judged per item (a kid rating, `KidHold.isMadeForKids` on the item or its series),
 * while [accepts] reads the evidence of the whole title, which can differ (a kids genre on an episode only, the Adult
 * Swim rule, a Kids-tier title tagged adult animation). A strict 33 would send a Kids-tier item to a grown-up
 * catch-all that drops the Kids tier, so it airs on 33 rather than nowhere.
 */
enum class CatchAll(
    private val tiers: Set<RatingTier>,
    private val kidEvidenceOnly: Boolean,
    /** Whether the pool of this catch-all keeps only the items of a title with the evidence it asks for. */
    val strict: Boolean,
) {
    /** 33: the kids tier. */
    Tots(setOf(RatingTier.Kids), true, false),

    /** 66: the family tier. */
    Family(setOf(RatingTier.Family), true, true),

    /** 99: the family and teen tiers. */
    Teen(setOf(RatingTier.Family, RatingTier.Teen), false, true),
    ;

    /**
     * Whether this evidence is enough for the catch-all: kid evidence, or teen evidence where it is not kid-only. A
     * strict catch-all's pool applies it to every title; the evidence catch-up applies it to all three.
     */
    fun accepts(
        kidEvidence: Boolean,
        teenEvidence: Boolean,
    ): Boolean = kidEvidence || (!kidEvidenceOnly && teenEvidence)

    /** Whether a title with this evidence passes this catch-all's pool test: any title, unless it is [strict]. */
    fun admits(
        kidEvidence: Boolean,
        teenEvidence: Boolean,
    ): Boolean = !strict || accepts(kidEvidence, teenEvidence)

    companion object {
        /** The catch-all a leftovers channel under [policy] and [maxRating] is; null for Odds & Ends and the rest. */
        fun of(
            policy: PoolPolicy,
            maxRating: String?,
        ): CatchAll? =
            when (policy) {
                PoolPolicy.KidsOnly -> Tots
                PoolPolicy.Custom, PoolPolicy.GrownUp -> grownUpOf(GrownUpHold.tierLimit(maxRating))
                PoolPolicy.Open, PoolPolicy.ExplicitOnly -> null
            }

        private fun grownUpOf(limit: RatingTier): CatchAll? =
            when (limit) {
                RatingTier.Family -> Family
                RatingTier.Teen -> Teen
                else -> null
            }

        /** The catch-all that takes a title whose highest item tier is [tier], or null when none does (#1440). */
        fun destinationOf(
            tier: RatingTier,
            kidEvidence: Boolean,
            teenEvidence: Boolean,
        ): CatchAll? = entries.firstOrNull { tier in it.tiers && it.accepts(kidEvidence, teenEvidence) }
    }
}

/**
 * The pool of a leftovers channel: every snapshot item whose ID is not in `claimed`, under the rating ceiling exactly
 * as `PoolEvaluator` applies it. The caller decides what is claimed. Items are in snapshot order. Counts: nothing
 * matched by source, `blockedByCeiling` and `episodesWithUnknownSeries` as `PoolEvaluator` counts them,
 * `collectionsSynced` from the snapshot, no unresolved entries. Under `PoolPolicy.KidsOnly`, an unclaimed item that
 * is not in the kids tier (`KidHold.admits`) is dropped and counted in `heldOut`, and the kid ceiling replaces the
 * ladder; under `PoolPolicy.GrownUp` an unclaimed item in the kids tier is dropped and counted in `madeForKidsOut`;
 * both as `PoolEvaluator` does.
 *
 * Under `PoolPolicy.GrownUp`, and under `PoolPolicy.Custom` (here only the grown-up leftovers while no kids leftovers
 * channel is on: the kids-tier hold is lifted, the rest is not), a leftovers pool also drops (#1078, counted in
 * `blockedByCeiling`) every Explicit title, which only After Hours airs, every title with no metadata
 * (`GrownUpHold.hasNoMetadata`), which only a source that matches it can air, and every episode whose series the
 * snapshot lacks (`GrownUpHold.seriesMissing`); and under a young ceiling it keeps only
 * that band's tiers (`GrownUpHold.tierLimit`: Odds & Ends 66 the family tier, 99 family and teen). Under
 * `PoolPolicy.ExplicitOnly` it is a leftovers pool over the Explicit tier: anything else is `heldOut`.
 *
 * A strict catch-all channel ([CatchAll.of], [CatchAll.strict]: 66, 99) keeps, of what the policy and the ceiling
 * admit, only the items of a title with evidence of who it is for ([CatchAll.accepts]: kid or teen evidence from the
 * same `Titles.of` the curation reads), and counts the rest in `heldOut` (so an emptied one reads as
 * `HiddenReason.NoTitleSaysWhoItIsFor`). Odds & Ends takes them. Tots' 33 is not strict.
 */
object Leftovers {
    /**
     * Throws [IllegalArgumentException] when [maxRating] is not on the rating ladder, as `PoolEvaluator` does. [policy]
     * applies the app's narrowing (ADR-0019, ADR-0020).
     */
    fun pool(
        snapshot: RuleSnapshot,
        claimed: Set<CanonicalId>,
        maxRating: String?,
        policy: PoolPolicy,
    ): Pool {
        RatingLadder.requireCeiling(maxRating)
        val tally = Tally(policy, maxRating)
        val items = snapshot.items
        for (index in items.indices) {
            val entry = items[index]
            if (entry.item.id in claimed) continue
            val seriesId = entry.item.seriesId
            tally.visit(entry, if (seriesId == null) null else snapshot.series[seriesId])
        }
        val catchAll = CatchAll.of(policy, maxRating)
        val aired = if (catchAll == null || !catchAll.strict) tally.kept else evidenced(snapshot, tally.kept, catchAll)
        return Pool(
            items = aired,
            counts =
                PoolCounts(
                    matchedBySource = emptyList(),
                    excluded = 0,
                    blockedByCeiling = tally.blocked,
                    episodesWithUnknownSeries = tally.unknownSeries,
                    unresolvedSources = emptyList(),
                    unresolvedExclusions = emptyList(),
                    collectionsSynced = snapshot.collectionsSynced,
                    heldOut = tally.heldOut + (tally.kept.size - aired.size),
                    madeForKidsOut = tally.madeForKidsOut,
                ),
        )
    }

    // The items of [kept] whose title has the evidence [catchAll] asks for, in order (#1440).
    private fun evidenced(
        snapshot: RuleSnapshot,
        kept: List<ScheduleItem>,
        catchAll: CatchAll,
    ): List<ScheduleItem> {
        val titles = Titles.of(snapshot, kept)
        val admitted = HashMap<CanonicalId, Boolean>()
        return kept.filter { item ->
            admitted.getOrPut(item.groupId) {
                val title = titles.getValue(item.groupId)
                catchAll.admits(title.hasKidEvidence(), title.hasTeenEvidence())
            }
        }
    }

    // The counters of one pool: a plain class with no lambdas, as the evaluator's pass.
    internal class Tally(
        private val policy: PoolPolicy,
        private val maxRating: String?,
    ) {
        private val tierLimit = GrownUpHold.tierLimit(maxRating)
        val kept = ArrayList<ScheduleItem>()
        var blocked = 0
        var unknownSeries = 0
        var heldOut = 0
        var madeForKidsOut = 0

        /** Whether the pool keeps this one [entry] (before a catch-all's evidence test); the counts are not read. */
        fun keeps(
            entry: RuleItem,
            series: RuleSeries?,
        ): Boolean {
            kept.clear()
            visit(entry, series)
            return kept.isNotEmpty()
        }

        fun visit(
            entry: RuleItem,
            series: RuleSeries?,
        ) {
            when (policy) {
                PoolPolicy.Open -> {
                    admit(entry, series)
                }

                PoolPolicy.KidsOnly -> {
                    if (KidHold.admits(entry, series)) admit(entry, series) else heldOut++
                }

                PoolPolicy.Custom, PoolPolicy.GrownUp -> {
                    val tier = RatingTier.of(entry, series)
                    when {
                        tier == RatingTier.Kids && policy == PoolPolicy.GrownUp -> {
                            madeForKidsOut++
                        }

                        tier == RatingTier.Explicit ||
                            GrownUpHold.hasNoMetadata(entry, series) ||
                            GrownUpHold.seriesMissing(entry, series) -> {
                            blocked++
                        }

                        else -> {
                            admit(entry, series, tier)
                        }
                    }
                }

                PoolPolicy.ExplicitOnly -> {
                    if (RatingTier.of(entry, series) == RatingTier.Explicit) admit(entry, series) else heldOut++
                }
            }
        }

        // The ceiling, and for a grown-up leftovers pool, whose [tier] is given, the ceiling's tier limit.
        private fun admit(
            entry: RuleItem,
            series: RuleSeries?,
            tier: RatingTier? = null,
        ) {
            val item = entry.item
            if (item.kind == ScheduleItemKind.Episode && item.seriesId != null && series == null) unknownSeries++
            val passes =
                when (policy) {
                    PoolPolicy.KidsOnly -> {
                        KidHold.passesKidCeiling(entry, series, maxRating)
                    }

                    PoolPolicy.Open -> {
                        passesCeiling(entry, series, maxRating)
                    }

                    PoolPolicy.Custom, PoolPolicy.GrownUp, PoolPolicy.ExplicitOnly -> {
                        passesCeiling(entry, series, maxRating, approvedIsUnrated = true)
                    }
                }
            val fits = tier == null || GrownUpHold.admitsTier(entry, tier, tierLimit, policy == PoolPolicy.GrownUp)
            if (passes && fits) kept.add(item) else blocked++
        }
    }
}

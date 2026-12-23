// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries

/**
 * The grown-up hold (ADR-0020): the name of the version of its gate, and the gate itself. A grown-up pool drops an item
 * a kid channel could take ([dropsFromGrownUp]), so nothing airs nowhere because of the holds. The gate
 * is built from [KidHold.isMadeForKids] and [KidHold.passesKidCeiling], so it changes whenever either of them does:
 * `grown-up-hold-3` moves with `kid-hold-4` (the kid studio list matched by studio fold 2, ADR-0026), and
 * `grown-up-hold-4` moves with `kid-hold-5` (an episode of a rated series follows the series rating; ADR-0019 addendum
 * 2026-11-13). `grown-up-hold-5` moves with `kid-hold-6` (ADR-0028): it drops exactly the kids tier ([RatingTier]).
 * `grown-up-hold-6` moves with `kid-hold-7` (ADR-0029): the same gate, on a kids tier that the bump list narrows.
 * `grown-up-hold-7` moves with `kid-hold-8` (#1078, ADR-0028 addendum 2026-11-22): it also drops the Explicit tier,
 * which airs on After Hours alone; under a young ceiling it admits only that band's tiers ([tierLimit]); and a
 * grown-up leftovers pool drops a title with no metadata ([hasNoMetadata]).
 * `grown-up-hold-8` moves with `kid-hold-9` (#1088): the tidy of [NoiseTidy], and a blank rating, genre or tag (empty
 * or only white space, a tab or no-break space included) is none in [hasNoMetadata].
 * `grown-up-hold-9` (#1108) moves alone: kid-hold-9 stays. A custom channel under a young ceiling follows the tier
 * limit of its band ([tierLimit]), as a built-in channel of that band does (ADR-0028 addendum 2026-11-23).
 * `grown-up-hold-10` moves with `kid-hold-10` (#987): the same gate, on the tiers of the non-US rating table.
 * `grown-up-hold-11` moves with `kid-hold-11` (#1124): a grown-up or custom channel's rating ceiling reads the mapped
 * level of [RatingMap] (so `DE-12` or `AU-PG` can air under a ceiling it is within), and AU `R`, SG `R21`, KR `19` and
 * JP `19` and `20` are Explicit.
 * `grown-up-hold-12` moves with `kid-hold-12` (#1128): TH `19` and the spaced spellings of the adult-only labels are
 * Explicit too.
 * `grown-up-hold-13` moves with `kid-hold-13` (#987): the board ratings of [BoardRatings] map, the Explicit check reads
 * country names, and KR `19` and JP `19` and `20` are Adult again, not Explicit.
 * `grown-up-hold-14` moves with `kid-hold-14` (#1006): a minimum age of 17 is level 6, and a dash variant reads as the
 * plain spelling in the animated-family signal.
 * `grown-up-hold-15` moves with `kid-hold-15` (#1143): more spellings of the adult-only labels are Explicit.
 * `grown-up-hold-16` moves alone (kid-hold-15 stays): every app channel's ceiling, this hold's included, reads
 * [ceilingRatingOf]. An episode of a known rated series is placed by the series rating alone (ADR-0028 addendum
 * 2026-12-01). [PoolPolicy.Open] keeps rules-format rule 4.
 * `grown-up-hold-17` moves with `kid-hold-16` (#1391): bare adult-only names are level 7, and more spellings of the
 * adult-only labels are Explicit.
 * `grown-up-hold-18` moves with `kid-hold-17` (#1440): a TV-Y, TV-Y7 or TV-Y7-FV title with no other evidence is kids
 * tier, so a grown-up pool drops it ([dropsFromGrownUp]).
 */
object GrownUpHold {
    /** The name of this version of the grown-up gate. */
    const val VERSION_NAME = "grown-up-hold-18"

    /**
     * Whether a grown-up pool drops [entry]: it is in the kids tier ([KidHold.admits]), so some kid channel can take
     * it, or in the Explicit tier, which only After Hours airs. Everything else (family, teen and adult titles, made
     * for kids or not) is kept, and the rating ceiling of the grown-up channel applies to it. Pure: it reads the entry
     * and its [series] only.
     */
    fun dropsFromGrownUp(
        entry: RuleItem,
        series: RuleSeries?,
    ): Boolean = drops(RatingTier.of(entry, series))

    /** [dropsFromGrownUp] for a title whose tier is [tier]. */
    fun drops(tier: RatingTier): Boolean = tier == RatingTier.Kids || tier == RatingTier.Explicit

    /**
     * The highest tier a grown-up pool under the ceiling [maxRating] admits (#1078, as #576 specified for the young
     * bands): [RatingTier.Family] under a ceiling up to PG (the Family band and its Odds & Ends), [RatingTier.Teen]
     * up to TV-14 (the Teen band and its Odds & Ends), and [RatingTier.Adult] above that or with no ceiling.
     */
    fun tierLimit(maxRating: String?): RatingTier {
        val level = maxRating?.let(RatingMap::levelOf) ?: return RatingTier.Adult
        return when {
            level <= RatingTier.FAMILY_LEVEL -> RatingTier.Family
            level <= RatingTier.TEEN_LEVEL -> RatingTier.Teen
            else -> RatingTier.Adult
        }
    }

    /**
     * Whether a grown-up pool whose limit is [limit] takes [entry], of tier [tier] ([tierLimit]'s answer for the
     * channel). A title is in the pool's tiers up to [limit]; a title the household placed (#991) is on exactly the
     * band it was placed on, so one moved to Kids leaves the Teens channels it would otherwise share ([exact], for the
     * built-in channels; a custom channel keeps the tiers up to its limit).
     */
    fun admitsTier(
        entry: RuleItem,
        tier: RatingTier,
        limit: RatingTier,
        exact: Boolean,
    ): Boolean = tier <= limit && (!exact || entry.placement == null || tier == limit)

    /**
     * Whether [entry] is an episode whose series ID is set but whose series the snapshot lacks (#1078, fail up): the
     * series' explicit signals can't be read, so a grown-up pool with no ceiling and every grown-up leftovers pool drop
     * it. (Under a ceiling rule 4 already blocks it.)
     */
    fun seriesMissing(
        entry: RuleItem,
        series: RuleSeries?,
    ): Boolean = entry.item.seriesId != null && series == null

    /**
     * Whether [entry] has no metadata at all (#1078): no rating, no genre and no tag, on itself or its known [series].
     * A value that is null, empty or only white space (a tab, a no-break space...) counts as none (#1088). A grown-up
     * leftovers pool drops it; it can still air where a source matches it.
     */
    fun hasNoMetadata(
        entry: RuleItem,
        series: RuleSeries?,
    ): Boolean =
        bare(entry.officialRating, entry.genres, entry.tags) &&
            (series == null || bare(series.officialRating, series.genres, series.tags))

    private fun bare(
        rating: String?,
        genres: List<String>,
        tags: List<String>,
    ): Boolean = blank(rating) && genres.all(::blank) && tags.all(::blank)

    // Unlike `EpisodeRating.isAbsent` (U+0020 only) this reads a tab or no-break space as blank: the safe direction,
    // since a leftovers pool then only drops more. Do not make the two one function (ADR-0028 addendum 2).
    private fun blank(text: String?): Boolean = text == null || NoiseTidy.tidy(text).isEmpty()
}

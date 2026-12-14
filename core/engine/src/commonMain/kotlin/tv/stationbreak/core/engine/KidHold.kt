// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.studioKey2
import tv.stationbreak.core.rules.RatingLadder

/**
 * The kid hold (spec 18, "The kid hold"): what a held channel will air. A held channel airs only what is made for
 * children ([isMadeForKids]) and that passes a kid rating table ([passesKidCeiling]). It is pure: it reads the entry
 * and its series and nothing else. The lists below are frozen under [VERSION_NAME]; a change to
 * either is a new version name. `kid-hold-3` adds the animated-family signal ([isAnimatedFamily]; ADR-0019 addendum).
 * `kid-hold-4` matches [KID_STUDIOS] by studio fold 2 key ([studioKey2], ADR-0026) instead of studio fold 1, so a kid
 * studio spelled with a space, blank or invisible look-alike still counts; the lists are unchanged.
 * `kid-hold-5` is `kid-hold-4` plus the rule that the rating of a known, rated series decides for its episodes
 * ([EpisodeRating.decisive]; ADR-0019 addendum 2026-11-13).
 * `kid-hold-6` (ADR-0028, #576) puts every title in one of four tiers ([RatingTier]) and holds kid channels to the
 * kids tier ([admits]): a kid rating (level ALL or 7 on [RatingMap]) plus made-for-kids evidence, with no veto. A
 * children's rating is not evidence on its own; a kids tag is, next to a kid rating (`kid-hold-17`, #1440, adds the
 * young ratings TV-Y, TV-Y7 and TV-Y7-FV as evidence, with the adult animation veto).
 * `kid-hold-7` (ADR-0029) moves titles only up: a family title with a violence-heavy tag or the Horror genre is teen
 * ([RatingTier.FAMILY_VETO_TAGS], [RatingTier.FAMILY_VETO_GENRES]), and a series on the hand-kept bump list
 * ([KidBumpList]) is family, not kids. The kid-studio list is unchanged (TV Tokyo was never on it).
 * `kid-hold-8` (#1078, ADR-0028 addendum 2026-11-22) adds the [RatingTier.Explicit] tier above adult (explicit ratings,
 * genres and tags, [RatingMap.isExplicit]), three adult tags, and X, AO and Adults Only at level 7. What a kid channel
 * admits is unchanged: the kids tier only.
 * `kid-hold-9` (#1088) tidies input noise before matching: a dash variant or a doubled space in a rating
 * ([RatingMap.levelOf]), a tab or no-break space in a rating read for [RatingMap.isExplicit] (fail up), and odd
 * spaces and dash variants in the genres and tags of the tier lists ([NoiseTidy]). Results move only up, except a
 * rating that was unknown for its noise and now has its level.
 * `kid-hold-10` (#987) maps the non-US ratings of the Android TV ratings XML ([RatingMap], [AndroidTvRatingSystems]):
 * a rating that was unknown (adult) can now be kids, family or teen, at or above its age hint (AU PG is 10). A bare
 * age is Family at least (#1006), so a bare `6` is no longer kids. Unknown and unrated stay adult.
 * `kid-hold-11` (#1124) reads AU `R`, SG `R21`, KR `19` and JP `19` and `20` as level 7, Explicit (adult-only labels):
 * no kid channel admitted them before either. Grown-up and custom ceilings read the mapped level (`grown-up-hold-11`).
 * `kid-hold-12` (#1128) reads TH `19` as level 7 too, and a country code followed by a space (`SG R21`, `AU R`) as
 * Explicit for the Explicit tier ([RatingMap.isExplicit]). Stricter only: nothing that was Explicit stops being so.
 * `kid-hold-13` (#987) maps the BBFC, FSK, Eirin, Australian and Singapore ratings the XML lacks ([BoardRatings]), caps
 * a bare all-ages word (`U`, `ALL`, `GA`, `ATP`, `UNIVERSAL`) at Family like a bare age, reads the Explicit check with
 * the prefix rule of the map (so `United Kingdom:R18` and `Australia:X18+` are Explicit), and puts KR `19` and JP `19`
 * and `20` back in Adult (level 6). Some titles now rank younger; others no longer read Explicit.
 * `kid-hold-14` (#1006) reads a minimum age of 17 (`17`, `17+`, `DE-17`) as level 6 (Adult), not 5, and an en-dash or
 * other dash variant in `TV-Y`, `TV-G` and the like as the plain spelling in the animated-family signal ([NoiseTidy]).
 * A bare age stays Family at least. Some titles rank older (17), and an Animation and Family title rated with a
 * dash-variant spelling such as `TV–Y` (en dash) was Family and is Kids, as plain `TV-Y` is.
 * `kid-hold-15` (#1143) reads an adult-only label as Explicit after a country name and a space, after any prefix of
 * letters, or with a trailing parenthesis ([ExplicitLabels]): the Explicit check only, no level and no band changes.
 * `kid-hold-16` (#1391) reads a bare adult-only name (`R18`, `R18+`, `X18+`, `R-18`) as level 7, not unknown, and an
 * adult-only label as Explicit after a country code or local name, in a list on `,` or `;`, and with a descriptor.
 * Stricter only: an unknown that read adult now reads Explicit, which every hold already excluded.
 * `kid-hold-17` (#1440, ADR-0028 addendum 2026-12-13) reverses the "TV-Y alone" rule of `kid-hold-6`: a TV-Y, TV-Y7 or
 * TV-Y7-FV decisive rating is made-for-kids evidence on its own ([hasYoungRating]), unless the title is tagged adult
 * animation or the family veto holds on it (the Horror genre, a violence-heavy tag), so a TV-Y or TV-Y7 title with
 * no other evidence is kids, not family.
 */
object KidHold {
    /** The name of this version of the gate lists and the rating table. */
    const val VERSION_NAME = "kid-hold-17"

    /**
     * The genres that mean made for children, in their spellings. Family is not one of them. The starter catalog's
     * grown-up recipes exclude exactly these, so a change here also changes the catalog and needs a new
     * `StarterCatalog.VERSION` and frozen manifest. Since `kid-hold-6` the same spellings as tags are evidence too, but
     * only next to a kid rating ([RatingTier.isKidRated]): a TMDb "kids" keyword never counts alone.
     */
    val KIDS_GENRES: List<String> =
        listOf("Children", "Children's", "Children’s", "Childrens", "Kids", "Kid", "Preschool", "Pre-school")

    /**
     * The studios that mean made for children. The written rule: a children's network, channel block or label whose
     * published output is made for children; a studio with grown-up or general-family output (a big film studio's main
     * label, for example) is left off. Animation studios whose features are made for children and families also count
     * (owner decision 2026-10-28), except Studio Ghibli, which is left off on purpose. Also left off on purpose:
     * Nelvana, which also co-produces general-audience work, and a big film studio's live-action label (a DreamWorks
     * Pictures label, say).
     *
     * Matched by studio fold 2 key ([studioKey2]) against [RuleItem.foldedStudios2] and [RuleSeries.foldedStudios2],
     * so two entries that differ only by a space ("BabyTV", "Baby TV") share one key, which is harmless.
     */
    val KID_STUDIOS: List<String> =
        listOf(
            "Nickelodeon",
            "Nickelodeon Animation Studio",
            "Nickelodeon Productions",
            "Nickelodeon Movies",
            "Nick Jr.",
            "Nick Jr",
            "Nick Jr. Productions",
            "Nicktoons",
            "Noggin",
            "Disney Junior",
            "Disney Jr.",
            "Playhouse Disney",
            "Disney Channel",
            "Disney XD",
            "Toon Disney",
            "Cartoon Network",
            "Cartoon Network Studios",
            "Cartoonito",
            "Boomerang",
            "PBS Kids",
            "PBS KIDS",
            "Sesame Workshop",
            "Children's Television Workshop",
            "CBeebies",
            "CBBC",
            "BBC Children's",
            "Treehouse TV",
            "TVOKids",
            "ABC Kids",
            "Universal Kids",
            "Sprout",
            "BabyTV",
            "Baby TV",
            "Discovery Kids",
            "Qubo",
            "Kids' WB",
            "4Kids Entertainment",
            "HiT Entertainment",
            "Walt Disney Animation Studios",
            "Walt Disney Feature Animation",
            "Disney Television Animation",
            "Pixar",
            "Pixar Animation Studios",
            "DreamWorks Animation",
            "Illumination",
            "Illumination Entertainment",
            "Blue Sky Studios",
            "Sony Pictures Animation",
            "Aardman",
            "Aardman Animations",
            "Laika",
            "Hanna-Barbera",
            "Hanna-Barbera Productions",
            "Jim Henson Company",
            "The Jim Henson Company",
            "Rankin/Bass",
            "Rankin/Bass Productions",
            "WildBrain",
            "DHX Media",
        )

    /**
     * The kids choice that holds a channel to what [rating] held it to, never looser: the highest of
     * [CEILING_CHOICES] whose level is no higher than [rating]'s. No ceiling (null) is the top choice, and a rating
     * the map does not know has no level, which [passesKidCeiling] reads as the lowest.
     */
    fun kidsChoiceFor(rating: String?): String {
        val tier = if (rating == null) CEILING_CHOICES.lastIndex else kidRank(rating) ?: 0
        return CEILING_CHOICES[tier.coerceAtMost(CEILING_CHOICES.lastIndex)]
    }

    /**
     * The ceilings a kids channel can be given, lowest first, each on the level [kidRank] gives it. Under `kid-hold-6`
     * a kids channel airs at most level 7, so PG airs what TV-Y7 airs; it stays for stored channels and the builder
     * (which choices to offer is a UX call, ADR-0028).
     */
    val CEILING_CHOICES: List<String> = listOf("G", "TV-Y7", "PG")

    private const val KID_LEVEL = 1

    /** The tag (a TMDb keyword stored as a Jellyfin tag, folded) that vetoes all kid evidence of a title (#1440). */
    internal const val ADULT_ANIMATION_TAG = "adult animation"

    private val YOUNG_RATINGS = setOf("TV-Y", "TV-Y7", "TV-Y7-FV")

    private val genreSet = NameSet(KIDS_GENRES, IntArray(KIDS_GENRES.size))
    private val studioSet = NameSet(KID_STUDIOS.map(::studioKey2), IntArray(KID_STUDIOS.size))

    /** Whether a kid channel may take [entry]: it is in the kids tier ([RatingTier.of]). */
    fun admits(
        entry: RuleItem,
        series: RuleSeries?,
    ): Boolean = RatingTier.of(entry, series) == RatingTier.Kids

    /**
     * Whether [entry] is made for children (the evidence of the kids tier): one of its genres is in [KIDS_GENRES], or
     * one of its studios is in [KID_STUDIOS], and so, when [series] is not null, is one of the series'; or it is an
     * animated family title ([isAnimatedFamily]); or one of its or the series' tags is a [KIDS_GENRES] spelling and its
     * decisive rating is a kid one; or its decisive rating is TV-Y, TV-Y7 or TV-Y7-FV ([hasYoungRating]) and neither it
     * nor its series is tagged adult animation or has a family veto ([RatingTier.familyVeto]: the Horror genre or a
     * violence-heavy tag). A null [series] (a movie, an episode with no series, or one whose series the
     * snapshot lacks) contributes nothing, so such an episode matches on its own names only.
     */
    fun isMadeForKids(
        entry: RuleItem,
        series: RuleSeries?,
    ): Boolean =
        anyMatch(genreSet, entry.foldedGenres) ||
            anyMatch(studioSet, entry.foldedStudios2) ||
            (
                series != null &&
                    (
                        anyMatch(genreSet, series.foldedGenres) ||
                            anyMatch(studioSet, series.foldedStudios2)
                    )
            ) ||
            isAnimatedFamily(entry, series) ||
            (
                (anyMatch(genreSet, entry.foldedTags) || (series != null && anyMatch(genreSet, series.foldedTags))) &&
                    RatingTier.isKidRated(entry, series)
            ) ||
            (
                hasYoungRating(entry, series) &&
                    !anyAdultAnimationTag(entry.foldedTags, series?.foldedTags.orEmpty()) &&
                    !RatingTier.familyVeto(entry, series)
            )

    /**
     * Whether the decisive rating of [entry] ([ceilingRatingOf]: the series' for an episode of a rated series) is
     * TV-Y, TV-Y7 or TV-Y7-FV once normalised (#1440). G and TV-G, which share the ladder tier of TV-Y, are not.
     */
    internal fun hasYoungRating(
        entry: RuleItem,
        series: RuleSeries?,
    ): Boolean = isYoungRating(ceilingRatingOf(entry, series))

    /**
     * Whether [rating] is TV-Y, TV-Y7 or TV-Y7-FV once tidied as [RatingMap] tidies (a dash variant is `-`) and
     * normalised ([RatingLadder.normalise]; #1440).
     */
    internal fun isYoungRating(rating: String?): Boolean =
        rating?.let { RatingLadder.normalise(NoiseTidy.tidy(it, anySpace = false)) } in YOUNG_RATINGS

    /**
     * Whether any tag of the folded [tagLists] (the item's and its series') is [ADULT_ANIMATION_TAG] once tidied
     * ([NoiseTidy], as [RatingTier] tidies tags, #1088): a no-break space or a doubled space does not hide it. The tag
     * cancels every kid evidence of the title (#1440): conflicting metadata fails toward adult.
     */
    internal fun anyAdultAnimationTag(vararg tagLists: List<String>): Boolean =
        tagLists.any { tags -> tags.any { NoiseTidy.tidy(it) == ADULT_ANIMATION_TAG } }

    /**
     * Whether [series] is made for children on its own names and rating: a kids genre, a kid studio, the
     * animated-family signal on the series alone, or a kids tag next to a kid series rating. It has no young-rating
     * leg (TV-Y, TV-Y7, TV-Y7-FV as evidence, #1440) and no adult animation veto, intentionally: the curation tone of
     * a title (`Title.madeForKids`, spec 23) is unchanged by #1440. It is not a hold of its own.
     */
    fun isSeriesMadeForKids(series: RuleSeries): Boolean =
        anyMatch(genreSet, series.foldedGenres) ||
            anyMatch(studioSet, series.foldedStudios2) ||
            AnimatedFamilySignal.holdsForSeries(series) ||
            (anyMatch(genreSet, series.foldedTags) && (kidRank(series.officialRating) ?: Int.MAX_VALUE) <= KID_LEVEL)

    /**
     * The animated-family signal: the genres of [entry], together with those of its known [series], include both
     * Animation and Family, and the decisive rating ([EpisodeRating.decisive]) passes. When [series] is known and has a
     * rating (see [EpisodeRating.isAbsent]), that rating decides and the entry's own is ignored; a known series with no
     * rating leaves the entry's own to decide (the Farscape guard). A rating passes when absent; or after
     * the dash tidy of [NoiseTidy] (a dash variant is `-`, so `TV–Y` is `TV-Y`) and `RatingLadder.normalise` it is
     * `G`, `TV-G`, `TV-Y`, `TV-Y7`, `TV-Y7-FV` or `Approved`; or, ASCII upper-cased and
     * trimmed, it is `NR`, `NOT RATED` or `UNRATED`. Anything else, a PG or above, a name off the ladder, fails.
     * Tags never take part. A null [series] contributes nothing.
     */
    internal fun isAnimatedFamily(
        entry: RuleItem,
        series: RuleSeries?,
    ): Boolean = AnimatedFamilySignal.holds(entry, series)

    /**
     * The level of [rating] on the shared ladder ([RatingMap.levelOf]): 0 for `G`, `TV-G`, `TV-Y`; 1 for `TV-Y7`,
     * `TV-Y7-FV` or a bare age of 6 or 7; 2 for `PG`, `TV-PG`; and so on. Null is unrated or unknown: no rating, a
     * blank one, `Approved`, `NR`, or a name the map does not know.
     */
    fun kidRank(rating: String?): Int? = RatingMap.levelOf(rating)

    /**
     * Whether [entry]'s decisive rating ([RatingTier.decisiveLevel]) is within the kid ceiling [maxRating]: its level
     * capped at 7 (null is 7 too, and a ceiling with no level is the lowest, ALL). An episode of a known series is
     * judged on the series' rating when it has one (not absent, see [EpisodeRating.isAbsent]), and the episode's own
     * rating is ignored; when the series has no rating, the episode is judged on its own (the Farscape guard). The
     * same reading is [ceilingRatingOf], which every app channel's ceiling uses (`grown-up-hold-16`).
     * `RatingEligibility` (rules-format rule 4) keeps the per-episode check for [PoolPolicy.Open] only. A series ID
     * the snapshot lacks
     * fails; an episode with no series ID is checked on its own rating. A kid channel also needs [admits]; this
     * narrows it to the channel's ceiling.
     */
    fun passesKidCeiling(
        entry: RuleItem,
        series: RuleSeries?,
        maxRating: String?,
    ): Boolean {
        val ceiling = if (maxRating == null) KID_LEVEL else minOf(kidRank(maxRating) ?: 0, KID_LEVEL)
        val level = RatingTier.decisiveLevel(entry, series)
        return level != null && level <= ceiling
    }

    private fun anyMatch(
        set: NameSet,
        folded: List<String>,
    ): Boolean {
        for (index in folded.indices) {
            if (set.indicesOfFolded(folded[index]) != null) return true
        }
        return false
    }
}

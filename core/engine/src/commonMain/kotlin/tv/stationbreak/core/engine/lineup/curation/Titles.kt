// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.engine.KidHold
import tv.stationbreak.core.engine.RatingMap
import tv.stationbreak.core.engine.lineup.CurationTables
import tv.stationbreak.core.engine.lineup.NameMatcher
import tv.stationbreak.core.engine.lineup.TEEN_TAGS
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.foldNameAscii
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind

/** How a title is made: live action, animation, or anime. */
internal enum class TitleFormat { Live, Animation, Anime }

/**
 * One title the curation homes: a series (all its episodes together) or a film or series-less episode. Names are the
 * stored ones, genres and tags and studios as the server gave them (series first, then episodes, distinct).
 */
@Suppress("LongParameterList") // A plain carrier: one field per fact the curation reads.
internal class Title(
    val id: CanonicalId,
    val isSeries: Boolean,
    val genres: List<String>,
    val tags: List<String>,
    val studios: List<String>,
    val rating: String?,
    val format: TitleFormat,
    val madeForKids: Boolean,
    val adultAnimation: Boolean,
    /** Every rating of the title, its series' and each episode's, is an adult signal ([isAdultRating]). */
    val adultRated: Boolean = false,
    /** The folded name of a series, or of a film (`NameMatcher.fold`): what a title anchor reads (catalog 19). */
    val names: List<String> = emptyList(),
    /** Where the household put the title (#991), when it put every one of its items in the same place; else null. */
    val placement: HouseholdPlacement? = null,
)

private const val ADULT_RANK = 4

// RatingMap level of PG / TV-PG: the lowest rating at which an Adult Swim studio makes a title grown-up. Below it
// (TV-Y, TV-Y7, G) a title stays made for kids, because this app runs against any server and a kid show can credit
// that studio beside a kid one.
private const val ADULT_SWIM_MIN_RANK = 2

// RatingMap levels: 4 is TV-14, 2 is PG / TV-PG.
private const val KID_SIGNAL_MAX_RANK = 4
private const val KID_SIGNAL_ANIMATION_MAX_RANK = 2

// #1392: a rating's rank is its RatingMap level, as RatingTier reads it, so a country rating ranks as the holds rank
// it. Absent, unrated and unknown ratings rank above every level (fail up): such an episode decides an unrated
// series' rating, and a title so rated has no kid signal.
private val UNKNOWN_RANK = RatingMap.LEVELS.size

private fun rankOf(rating: String?): Int = RatingMap.levelOf(rating) ?: UNKNOWN_RANK

// #1440: a title tagged adult animation (KidHold.ADULT_ANIMATION_TAG, a TMDb keyword folded as tags are everywhere) is
// for grown-ups whatever its genres or rating. The veto cancels all kid evidence: the #1302 signal, the TV-Y rating
// trigger and made-for-kids rating evidence alike. Conflicting metadata fails toward adult.

/** Whether any tag of the title (its series' and its episodes' included) is `adult animation` once folded (#1440). */
internal fun Title.hasAdultAnimationTag(): Boolean = KidHold.anyAdultAnimationTag(tags.map(::foldNameAscii))

/**
 * Whether the title's rating (the series' for a series) is TV-Y, TV-Y7 or TV-Y7-FV once normalised (#1440): not G or
 * TV-G, which share their ladder tier. It sends a title to a young band (H4), unless the adult animation veto cancels
 * it.
 */
internal fun Title.hasKidRating(): Boolean = KidHold.isYoungRating(rating)

// #1302: a known rating at TV-14 / PG-13 or under, not anime, and a Kids or Children genre, Animation with Family,
// Animation at PG / TV-PG or lower, or Family on a film (a series with only Family does not count). Unrated never.
// #1440: and not tagged adult animation, whatever the rest says.
internal fun Title.hasKidSignal(genres: List<String>): Boolean {
    val rank = rankOf(rating)
    if (rank > KID_SIGNAL_MAX_RANK || format == TitleFormat.Anime || hasAdultAnimationTag()) return false
    val animation = "animation" in genres
    val family = "family" in genres
    return "kids" in genres ||
        "children" in genres ||
        (animation && (family || rank <= KID_SIGNAL_ANIMATION_MAX_RANK)) ||
        (family && !isSeries)
}

private val TEEN_TAG_SET: Set<String> = TEEN_TAGS.toSet()

/**
 * Kid evidence of a title (#1440): made for kids, the #1302 kid signal ([hasKidSignal], given as [kidSignal] when the
 * caller has it already) or a TV-Y, TV-Y7 or TV-Y7-FV rating ([hasKidRating]). A title tagged adult animation has none
 * of it: conflicting metadata fails toward adult. A title the household placed (#991) has kid evidence when it was
 * put on Tots or Kids, and teen evidence when put on Teens, whatever its tags say.
 */
internal fun Title.hasKidEvidence(kidSignal: Boolean = hasKidSignal(genres.map(::foldNameAscii))): Boolean =
    if (placement != null) {
        placement == HouseholdPlacement.Tots || placement == HouseholdPlacement.Kids
    } else {
        !hasAdultAnimationTag() && (madeForKids || kidSignal || hasKidRating())
    }

/** Teen evidence of a title (#1440): one of the exact [TEEN_TAGS] once folded. No studio or network counts. */
internal fun Title.hasTeenEvidence(): Boolean =
    if (placement != null) placement == HouseholdPlacement.Teens else tags.any { foldNameAscii(it) in TEEN_TAG_SET }

internal object Titles {
    /**
     * The titles of [items], by ID. A series' ID is its title's ID; a film and an episode with no series are their
     * own. An episode whose series the snapshot lacks is grouped by its series ID and judged on its own names. A
     * title's facts come from the snapshot, not from [items]: a series takes its own fields and those of every one of
     * its episodes in the snapshot, in snapshot order, so which items are passed, and in what order, changes no fact.
     * One pass over the snapshot groups the wanted titles' entries.
     */
    fun of(
        snapshot: RuleSnapshot,
        items: Collection<ScheduleItem>,
    ): Map<CanonicalId, Title> {
        val wanted = HashSet<CanonicalId>(items.size * 2)
        for (item in items) wanted.add(item.groupId)
        val groups = LinkedHashMap<CanonicalId, MutableList<RuleItem>>()
        for (entry in snapshot.items) {
            val group = entry.item.groupId
            if (group !in wanted) continue
            groups.getOrPut(group) { ArrayList() }.add(entry)
        }
        val titles = LinkedHashMap<CanonicalId, Title>(groups.size * 2)
        for ((id, entries) in groups) {
            val first = entries[0]
            val series = if (first.item.seriesId != null) snapshot.series[id] else null
            titles[id] = build(id, first.item.seriesId != null, series, entries)
        }
        return titles
    }

    private fun build(
        id: CanonicalId,
        isSeries: Boolean,
        series: RuleSeries?,
        entries: List<RuleItem>,
    ): Title {
        val genres = LinkedHashSet<String>()
        val tags = LinkedHashSet<String>()
        val studios = LinkedHashSet<String>()
        if (series != null) {
            genres.addAll(series.genres)
            tags.addAll(series.tags)
            studios.addAll(series.studios)
        }
        for (entry in entries) {
            genres.addAll(entry.genres)
            tags.addAll(entry.tags)
            studios.addAll(entry.studios)
        }
        val rating: String? = series?.officialRating ?: highestRating(entries)
        val folded = Folded(entries, series)
        val format = formatOf(folded)
        // Adult animation is a tone, not a hold: it reads the highest known level (series first), so an unrated
        // cartoon keeps its tone and a TV-MA episode still counts beside an unrated one.
        val adultLevel = highestKnownLevel(series, entries) >= ADULT_RANK
        val adult =
            format == TitleFormat.Animation &&
                (adultLevel || matchesAny(CurationTables.ADULT_ANIMATION_NETWORKS, folded.studios))
        return Title(
            id = id,
            isSeries = isSeries,
            genres = genres.toList(),
            tags = tags.toList(),
            studios = studios.toList(),
            rating = rating,
            format = format,
            madeForKids = !isAdultSwimGrownUp(folded, series, entries) && madeForKids(series, entries),
            adultAnimation = adult,
            adultRated = allAdultRated(series, entries),
            names = namesOf(series, entries),
            placement = entries.mapTo(HashSet()) { it.placement }.singleOrNull(),
        )
    }

    // The names a title anchor matches: a series' own, or each film's (an episode's own name is not the title's).
    private fun namesOf(
        series: RuleSeries?,
        entries: List<RuleItem>,
    ): List<String> {
        val raw =
            if (series != null) {
                listOfNotNull(series.name)
            } else {
                entries.filter { it.item.kind == ScheduleItemKind.Movie }.mapNotNull { it.name }
            }
        return raw.map(NameMatcher::fold)
    }

    // MED fix (#1154): the series' rating decides for the hold, but a kids' episode under a TV-14 series, or one TV-14
    // episode among TV-Y ones, must not enter an adult channel on the genre alone. So the title shows the signal only
    // when its series (if rated) and every episode that has a rating of its own is an adult signal, and an episode with
    // no rating has the series' to lean on. A film, or an episode with no rated series, must be rated itself.
    private fun allAdultRated(
        series: RuleSeries?,
        entries: List<RuleItem>,
    ): Boolean {
        val seriesRating = series?.officialRating?.takeIf { it.isNotBlank() }
        if (seriesRating != null && !isAdultRating(seriesRating)) return false
        return entries.all { e ->
            val own = e.officialRating?.takeIf { it.isNotBlank() }
            if (own != null) isAdultRating(own) else seriesRating != null
        }
    }

    // The highest-ranked episode rating (an unknown one ranks highest), ties by the smaller string, so neither the
    // order nor the subset of episodes decides it. Null when no episode has one.
    private fun highestRating(entries: List<RuleItem>): String? {
        var best: String? = null
        var bestRank = -1
        for (entry in entries) {
            val rating = entry.officialRating ?: continue
            val rank = rankOf(rating)
            val better = rank > bestRank || (rank == bestRank && rating < best.orEmpty())
            if (best == null || better) {
                best = rating
                bestRank = rank
            }
        }
        return best
    }

    // The series' known level, else the highest known level of its episodes; -1 when none is known.
    private fun highestKnownLevel(
        series: RuleSeries?,
        entries: List<RuleItem>,
    ): Int {
        if (series?.officialRating != null) return RatingMap.levelOf(series.officialRating) ?: -1
        var best = -1
        for (entry in entries) best = maxOf(best, RatingMap.levelOf(entry.officialRating) ?: -1)
        return best
    }

    // Catalog 39: a title credited to a kid studio and to Adult Swim, the series' or any episode's, is made for kids
    // in the studio sense and was refused entry to Cartoons After Dark (#1162). It is grown-up here when its rating is
    // known on RatingMap levels (a country rating too) and PG / TV-PG or higher; an unrated or kid-rated one stays
    // kid. Only the curation reads this: the kid hold and the grown-up hold are unchanged.
    private fun isAdultSwimGrownUp(
        folded: Folded,
        series: RuleSeries?,
        entries: List<RuleItem>,
    ): Boolean =
        highestKnownLevel(series, entries) >= ADULT_SWIM_MIN_RANK &&
            folded.studios.any { CurationTables.ADULT_SWIM.matches(it) }

    private fun madeForKids(
        series: RuleSeries?,
        entries: List<RuleItem>,
    ): Boolean {
        if (series != null) return KidHold.isSeriesMadeForKids(series)
        var found = false
        for (entry in entries) found = found || KidHold.isMadeForKids(entry, null)
        return found
    }

    private class Folded(
        entries: List<RuleItem>,
        series: RuleSeries?,
    ) {
        val genres = LinkedHashSet<String>()
        val tags = LinkedHashSet<String>()
        val studios = LinkedHashSet<String>()

        init {
            if (series != null) {
                genres.addAll(series.foldedGenres)
                tags.addAll(series.foldedTags)
                studios.addAll(series.foldedStudios)
            }
            for (entry in entries) {
                genres.addAll(entry.foldedGenres)
                tags.addAll(entry.foldedTags)
                studios.addAll(entry.foldedStudios)
            }
        }
    }

    private fun formatOf(f: Folded): TitleFormat {
        val animation = "animation" in f.genres
        return when {
            "anime" in f.genres || "anime" in f.tags -> TitleFormat.Anime
            animation && matchesAny(CurationTables.ANIME_STUDIOS, f.studios) -> TitleFormat.Anime
            animation -> TitleFormat.Animation
            else -> TitleFormat.Live
        }
    }

    private fun matchesAny(
        matchers: List<NameMatcher>,
        foldedNames: Collection<String>,
    ): Boolean {
        for (name in foldedNames) for (matcher in matchers) if (matcher.matches(name)) return true
        return false
    }
}

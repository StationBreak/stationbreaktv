// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.rules.RatingEligibility
import tv.stationbreak.core.rules.RatingLadder
import tv.stationbreak.core.rules.SeriesState

/**
 * Whether [entry] passes the rating ceiling [maxRating] (docs/rules-format.md, "Items and the pool", rule 4), where
 * [series] is the entry's series from the snapshot or null when it has none or the snapshot lacks it. A null ceiling
 * passes everything. Shared by `PoolEvaluator` and the leftovers pool so the two cannot drift.
 *
 * With [approvedIsUnrated] (every app channel but the rules-format reference [PoolPolicy.Open]), the ceiling reads
 * [ceilingRatingOf]: the series rating when the series is known and rated, otherwise the episode's own
 * (`grown-up-hold-16`, owner decision 2026-12-01). There is no second check of the episode's own rating. `Approved`
 * on that one rating has no rank and fails every ceiling, as `NR`, `Passed` and no rating do (`kid-hold-6`).
 *
 * That rating is read as the tier holds read it ([RatingMap.levelOf], `grown-up-hold-11`, #1124): a country rating
 * such as `DE-12` or `AU-PG` passes a ceiling its mapped level is within, and an unknown or unrated one fails every
 * ceiling (fail closed). The ceiling itself is a ladder name, and a US rating has the same level on the map as its
 * tier on the ladder. Without [approvedIsUnrated] ([PoolPolicy.Open], the rules-format reference) only the US ladder
 * reads, as `RatingEligibility` does, and an episode still needs both its own rating and its series' rating.
 */
internal fun passesCeiling(
    entry: RuleItem,
    series: RuleSeries?,
    maxRating: String?,
    approvedIsUnrated: Boolean = false,
): Boolean =
    when {
        maxRating != null && approvedIsUnrated && ratedApproved(entry, series) -> {
            false
        }

        maxRating == null -> {
            true
        }

        approvedIsUnrated -> {
            passesMappedCeiling(entry, series, maxRating)
        }

        entry.item.kind == ScheduleItemKind.Movie -> {
            RatingEligibility.isMovieEligible(entry.officialRating, maxRating)
        }

        else -> {
            val state =
                when {
                    entry.item.seriesId == null -> SeriesState.NoSeries
                    series == null -> SeriesState.Unknown
                    else -> SeriesState.Known(series.officialRating)
                }
            RatingEligibility.isEpisodeEligible(entry.officialRating, state, maxRating)
        }
    }

// The app ceiling, on the mapped level of [ceilingRatingOf]. One rating: a movie's own, an episode's series rating
// when the series is known and rated, otherwise the episode's own. A series id the snapshot lacks fails closed.
private fun passesMappedCeiling(
    entry: RuleItem,
    series: RuleSeries?,
    maxRating: String,
): Boolean {
    require(maxRating in RatingLadder.names) { "The rating ceiling is not on the ladder" }
    val ceiling = checkNotNull(RatingLadder.rankOf(maxRating))
    val rating = ceilingRatingOf(entry, series) ?: return false
    return RatingMap.levelOf(rating)?.let { it <= ceiling } == true
}

// Whether the one rating [ceilingRatingOf] reads is Approved. An episode rated Approved of a series that has some
// other rating is not: the series rating is the one that counts.
private fun ratedApproved(
    entry: RuleItem,
    series: RuleSeries?,
): Boolean = isApproved(ceilingRatingOf(entry, series))

private fun isApproved(rating: String?): Boolean = rating != null && RatingLadder.normalise(rating) == "Approved"

/**
 * The rating a ceiling reads for [entry] (ADR-0028 rule 4, extended to every app channel on 2026-12-01): a movie's
 * own, or an episode's own when it has no series id; for an episode of a known series, the series rating when it is
 * present ([EpisodeRating.isAbsent] is false), otherwise the episode's own. Null when the episode's series id is set
 * and the snapshot has no such series, so the ceiling fails closed. [RatingTier.decisiveLevel] reads this same value.
 *
 * A title the household placed ([RuleItem.placement], #991) reads as a rating typical of where it was put, so a title
 * moved down is not failed on the rating it came with, and one moved up is.
 */
internal fun ceilingRatingOf(
    entry: RuleItem,
    series: RuleSeries?,
): String? {
    entry.placement?.let { return it.standInRating() }
    val item = entry.item
    return when {
        item.kind == ScheduleItemKind.Movie || item.seriesId == null -> entry.officialRating
        series == null -> null
        else -> EpisodeRating.decisive(entry, series)
    }
}

// A representative rating of each placement: the top of its band's ladder, so a ceiling of that band passes it.
private fun HouseholdPlacement.standInRating(): String =
    when (this) {
        HouseholdPlacement.Tots -> "G"
        HouseholdPlacement.Kids -> "PG"
        HouseholdPlacement.Teens -> "PG-13"
        HouseholdPlacement.Adults -> "R"
        HouseholdPlacement.Explicit -> "NC-17"
    }

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

import tv.stationbreak.core.engine.lineup.Leftovers
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** A household's hide list and placements (#991): precedence, the channels they reach, and the hard limit. */
class HouseholdOverridesTest {
    private val show = idOf(0x50)
    private val pg = movie(idOf(1), rating = "PG", genres = listOf("Comedy"))
    private val pg13 = movie(idOf(2), rating = "PG-13", genres = listOf("Comedy"))
    private val unrated = movie(idOf(3), genres = listOf("Comedy"))
    private val episodes = (10..12).map { episode(idOf(it), show, rating = "PG") }
    private val policies =
        listOf(PoolPolicy.Open, PoolPolicy.Custom, PoolPolicy.KidsOnly, PoolPolicy.GrownUp, PoolPolicy.ExplicitOnly)
    private val episodeIds = episodes.map { it.item.id }
    private val library = snapshot(items = listOf(pg, pg13, unrated) + episodes, series = listOf(series(show, "PG")))

    private fun place(
        id: CanonicalId,
        placement: HouseholdPlacement,
    ) = id to TitleOverride.Place(placement)

    private fun applied(vararg overrides: Pair<CanonicalId, TitleOverride>): RuleSnapshot =
        HouseholdOverrides.apply(library, mapOf(*overrides))

    private fun placementsOf(snapshot: RuleSnapshot): Map<CanonicalId, HouseholdPlacement?> =
        snapshot.items.associate { it.item.id to it.placement }

    // A channel of one library, as the built-in channels of a band are: a ceiling and the policy of its band.
    private fun airs(
        snapshot: RuleSnapshot,
        policy: PoolPolicy,
        ceiling: String?,
    ): Set<CanonicalId> =
        PoolEvaluator
            .evaluate(rules(listOf(Source.Library(LIB)), maxRating = ceiling), snapshot, policy)
            .items
            .mapTo(HashSet()) { it.id }

    private fun tots(s: RuleSnapshot) = airs(s, PoolPolicy.KidsOnly, "G")

    private fun kids(s: RuleSnapshot) = airs(s, PoolPolicy.GrownUp, "PG")

    private fun teens(s: RuleSnapshot) = airs(s, PoolPolicy.GrownUp, "PG-13")

    private fun adults(s: RuleSnapshot) = airs(s, PoolPolicy.GrownUp, null)

    private fun afterHours(s: RuleSnapshot) = airs(s, PoolPolicy.ExplicitOnly, null)

    @Test
    fun noOverridesIsTheSameSnapshot() {
        assertSame(library, HouseholdOverrides.apply(library, emptyMap()))
        assertSame(library, applied(idOf(0x99) to TitleOverride.Hide))
    }

    @Test
    fun hidingASeriesHidesItAndItsEpisodesAndHidingAnEpisodeOnlyThatEpisode() {
        val series = applied(show to TitleOverride.Hide)
        assertEquals(setOf(idOf(1), idOf(2), idOf(3)), series.items.mapTo(HashSet()) { it.item.id })
        assertFalse(show in series.series)
        val one = applied(idOf(11) to TitleOverride.Hide)
        assertEquals(listOf(idOf(10), idOf(12)), one.items.map { it.item.id }.filter { it in episodeIds })
        assertTrue(show in one.series)
    }

    @Test
    fun aHideOverAnExplicitMarkHidesLikeAnyHide() {
        val series = applied(show to TitleOverride.HideMarkedExplicit)
        assertEquals(setOf(idOf(1), idOf(2), idOf(3)), series.items.mapTo(HashSet()) { it.item.id })
        assertFalse(show in series.series)
        val one = applied(idOf(11) to TitleOverride.HideMarkedExplicit)
        assertFalse(idOf(11) in one.items.map { it.item.id })
    }

    @Test
    fun aHiddenTitleAirsOnNoChannelUnderAnyCapOrPolicy() {
        val hidden = applied(idOf(1) to TitleOverride.Hide, show to TitleOverride.Hide)
        for (policy in policies) {
            for (ceiling in listOf(null, "G", "PG", "PG-13", "R")) {
                val pool = airs(hidden, policy, ceiling)
                assertFalse(idOf(1) in pool, "$policy $ceiling")
                assertTrue(pool.none { it in episodeIds }, "$policy $ceiling")
                val rest = Leftovers.pool(hidden, emptySet(), ceiling, policy).items.map { it.id }
                assertFalse(idOf(1) in rest, "leftovers $policy $ceiling")
                assertTrue(rest.none { it in episodeIds }, "leftovers $policy $ceiling")
            }
        }
    }

    @Test
    fun aSeriesPlacementReachesItsEpisodesAndAnEpisodesOwnWins() {
        val moved = applied(place(show, HouseholdPlacement.Adults), place(idOf(11), HouseholdPlacement.Teens))
        val placements = placementsOf(moved)
        assertEquals(HouseholdPlacement.Adults, placements[idOf(10)])
        assertEquals(HouseholdPlacement.Teens, placements[idOf(11)])
        assertEquals(HouseholdPlacement.Adults, placements[idOf(12)])
        assertNull(placements[idOf(1)])
    }

    @Test
    fun anEpisodePlacementDoesNotTouchItsSeriesOrSiblings() {
        val placements = placementsOf(applied(place(idOf(11), HouseholdPlacement.Adults)))
        assertEquals(HouseholdPlacement.Adults, placements[idOf(11)])
        assertNull(placements[idOf(10)])
        assertNull(placements[idOf(12)])
    }

    @Test
    fun aMovieMovedFromTeensToKidsIsInAKidsPoolAndNotATeensPool() {
        assertTrue(idOf(1) in teens(library), "a PG movie is on a Teens channel by itself")
        val moved = applied(place(idOf(1), HouseholdPlacement.Kids))
        assertTrue(idOf(1) in kids(moved))
        assertFalse(idOf(1) in teens(moved))
        assertFalse(idOf(1) in adults(moved))
        assertEquals(RatingTier.Family, RatingTier.of(moved.items.first { it.item.id == idOf(1) }, null))
    }

    @Test
    fun aTeenRatedMovieMovedToKidsPassesAKidsCeilingItsRatingWouldFail() {
        assertFalse(idOf(2) in kids(library))
        assertTrue(idOf(2) in kids(applied(place(idOf(2), HouseholdPlacement.Kids))))
    }

    @Test
    fun aShowMovedOffTeensIsNoLongerOnTeens() {
        val moved = applied(place(show, HouseholdPlacement.Adults))
        assertTrue(episodeIds.all { it in teens(library) })
        assertTrue(episodeIds.none { it in teens(moved) })
        assertTrue(episodeIds.all { it in adults(moved) })
    }

    // Odds & Ends 66 keeps only the titles with kid evidence; a parent's placement on Kids is that evidence.
    @Test
    fun aTitleMovedToKidsIsOnTheKidsCatchAllAndOneMovedAwayIsNot() {
        val kidsCatchAll = { s: RuleSnapshot ->
            Leftovers.pool(s, emptySet(), "PG", PoolPolicy.GrownUp).items.map { it.id }
        }
        assertFalse(idOf(1) in kidsCatchAll(library))
        assertTrue(idOf(1) in kidsCatchAll(applied(place(idOf(1), HouseholdPlacement.Kids))))
        assertFalse(idOf(1) in kidsCatchAll(applied(place(idOf(1), HouseholdPlacement.Adults))))
    }

    @Test
    fun aTitleMovedToTotsIsOnAKidsOnlyChannel() {
        val moved = applied(place(idOf(1), HouseholdPlacement.Tots))
        assertFalse(idOf(1) in tots(library))
        assertTrue(idOf(1) in tots(moved))
        assertFalse(idOf(1) in kids(moved))
    }

    @Test
    fun aTitleMovedToAdultsLeavesTheYoungBandsAndAnAdultChannelTakesIt() {
        val moved = applied(place(idOf(1), HouseholdPlacement.Adults))
        assertFalse(idOf(1) in kids(moved) || idOf(1) in teens(moved) || idOf(1) in tots(moved))
        assertTrue(idOf(1) in adults(moved))
    }

    @Test
    fun aMarkedExplicitTitleLandsOnAfterHoursAndNoOtherChannel() {
        val marked = applied(place(idOf(1), HouseholdPlacement.Explicit))
        assertTrue(idOf(1) in afterHours(marked))
        assertFalse(idOf(1) in adults(marked) || idOf(1) in teens(marked) || idOf(1) in kids(marked))
        // After Hours takes an Explicit title with no source of its own matching it.
        val elsewhere = rules(listOf(Source.Library(idOf(0xB0))))
        val pool = { s: RuleSnapshot ->
            PoolEvaluator.evaluate(elsewhere, s, PoolPolicy.ExplicitOnly).items.map { it.id }
        }
        assertEquals(listOf(idOf(1)), pool(marked))
        assertEquals(emptyList(), pool(library))
    }

    @Test
    fun aMarkedExplicitTitleCannotBeMovedBelowAdult() {
        val both = applied(place(show, HouseholdPlacement.Explicit), place(idOf(11), HouseholdPlacement.Teens))
        val placements = placementsOf(both)
        assertEquals(HouseholdPlacement.Explicit, placements[idOf(11)], "the series mark stands")
        assertEquals(HouseholdPlacement.Explicit, placements[idOf(10)])
        assertFalse(idOf(11) in teens(both))
    }

    @Test
    fun aMadeForKidsTitleMarkedExplicitStillReachesAfterHoursInThePoolAndInLeftovers() {
        val kidsTitle = movie(idOf(4), rating = "TV-Y", genres = listOf("Children", "Animation", "Family"))
        val base = snapshot(items = listOf(kidsTitle), series = emptyList())
        assertTrue(KidHold.isMadeForKids(kidsTitle, null), "the fixture is made for kids")
        assertFalse(idOf(4) in afterHours(base), "without the mark the kids hold keeps it off After Hours")
        val marked = HouseholdOverrides.apply(base, mapOf(place(idOf(4), HouseholdPlacement.Explicit)))
        assertTrue(idOf(4) in afterHours(marked))
        val rest = Leftovers.pool(marked, emptySet(), null, PoolPolicy.ExplicitOnly).items.map { it.id }
        assertEquals(listOf(idOf(4)), rest)
        assertFalse(idOf(4) in kids(marked) || idOf(4) in tots(marked))
    }

    @Test
    fun aYoungPlacementIsNotOnAfterHours() {
        val moved = applied(place(idOf(1), HouseholdPlacement.Kids), place(idOf(2), HouseholdPlacement.Tots))
        assertFalse(idOf(1) in afterHours(moved))
        assertFalse(idOf(2) in afterHours(moved))
    }

    @Test
    fun theHardLimitRefusesEveryYoungBandForTheTitlesItNames() {
        val rated = listOf("R", "NC-17", "TV-MA", "X")
        val items =
            rated.mapIndexed { i, r -> movie(idOf(0x100 + i), rating = r) } +
                movie(idOf(0x110), rating = "PG", tags = listOf("Nudity")) +
                movie(idOf(0x111), rating = "PG", tags = listOf("porn")) +
                movie(idOf(0x112), rating = "PG", genres = listOf("Erotica")) +
                movie(idOf(0x113), rating = "G", genres = listOf("Adult"))
        val snap = snapshot(items = items)
        for (band in listOf(HouseholdPlacement.Tots, HouseholdPlacement.Kids, HouseholdPlacement.Teens)) {
            val result = HouseholdOverrides.apply(snap, items.associate { it.item.id to TitleOverride.Place(band) })
            for (entry in result.items) {
                assertNull(entry.placement, "$band ${entry.officialRating} ${entry.tags} ${entry.genres}")
            }
            assertEquals(snap.items.map { RatingTier.of(it, null) }, result.items.map { RatingTier.of(it, null) })
        }
        val adultsList = items.associate { it.item.id to TitleOverride.Place(HouseholdPlacement.Adults) }
        val toAdults = HouseholdOverrides.apply(snap, adultsList)
        assertTrue(toAdults.items.all { it.placement == HouseholdPlacement.Adults })
    }

    @Test
    fun theHardLimitReadsTheSeriesRatingAndTheEpisodesOwnRating() {
        val hot = idOf(0x60)
        val adultShow = episode(idOf(0x61), hot)
        val adultEpisode = episode(idOf(0x62), show, rating = "TV-MA")
        val snap =
            snapshot(items = listOf(adultShow, adultEpisode), series = listOf(series(hot, "TV-MA"), series(show, "PG")))
        val result =
            HouseholdOverrides.apply(
                snap,
                mapOf(place(hot, HouseholdPlacement.Kids), place(show, HouseholdPlacement.Kids)),
            )
        assertTrue(result.items.all { it.placement == null })
    }

    @Test
    fun anUnratedOrUnknownTitleMayBeMovedYoung() {
        val moved = applied(place(idOf(3), HouseholdPlacement.Kids))
        assertEquals(HouseholdPlacement.Kids, placementsOf(moved)[idOf(3)])
        assertTrue(idOf(3) in kids(moved))
    }

    @Test
    fun canPlaceSaysWhatApplyDoes() {
        val rRated = movie(idOf(0x120), rating = "R")
        assertFalse(HouseholdOverrides.canPlace(rRated, null, HouseholdPlacement.Teens))
        assertTrue(HouseholdOverrides.canPlace(rRated, null, HouseholdPlacement.Adults))
        assertTrue(HouseholdOverrides.canPlace(rRated, null, HouseholdPlacement.Explicit))
        assertFalse(HouseholdOverrides.canPlace(pg, null, HouseholdPlacement.Kids, markedExplicit = true))
        assertTrue(HouseholdOverrides.canPlace(pg, null, HouseholdPlacement.Kids))
    }

    @Test
    fun theAutomaticTierIsUntouchedWithoutAPlacement() {
        for (entry in library.items) {
            val series = entry.item.seriesId?.let(library.series::get)
            assertEquals(RatingTier.natural(entry, series), RatingTier.of(entry, series))
        }
    }
}

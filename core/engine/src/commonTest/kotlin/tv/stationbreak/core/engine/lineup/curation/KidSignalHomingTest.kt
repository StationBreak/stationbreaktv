// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** #1302: after the planner pick, a title with a kid signal prefers a 1-99 home; the signal itself is tight. */
class KidSignalHomingTest {
    private val lib = Library()

    private fun film(
        rating: String?,
        vararg genres: String,
    ) = lib.film(genres = genres.toList(), rating = rating)

    private fun show(
        rating: String?,
        vararg genres: String,
    ) = lib.show(eps = 2, genres = genres.toList(), rating = rating)

    private fun signalOf(title: CanonicalId): Boolean {
        val snapshot = lib.snapshot()
        val any = channel("any", 150, listOf("Comedy"), lib.itemsOf(listOf(title)))
        val built = LaneBuilder(snapshot, listOf(any))
        return built.titles[built.titleIndex.getValue(title)].kidSignal
    }

    @Test
    fun aKidsOrChildrenGenreQualifiesUpToTv14() {
        assertTrue(signalOf(film("PG", "Kids")))
        assertTrue(signalOf(show("TV-14", "Children")))
        assertTrue(signalOf(film("PG-13", "Kids")))
    }

    @Test
    fun animationWithFamilyQualifiesAtAnyRatingUpToTv14() {
        assertTrue(signalOf(show("TV-Y", "Animation", "Family")))
        assertTrue(signalOf(film("PG-13", "Animation", "Family")))
    }

    @Test
    fun animationAloneNeedsPgOrLower() {
        assertTrue(signalOf(film("PG", "Animation")))
        assertTrue(signalOf(show("TV-PG", "Animation")))
        assertFalse(signalOf(film("PG-13", "Animation")))
        assertFalse(signalOf(show("TV-14", "Animation")))
    }

    @Test
    fun familyCountsOnAFilmButNotOnASeries() {
        assertTrue(signalOf(film("PG", "Family")))
        assertFalse(signalOf(show("TV-PG", "Family")))
    }

    @Test
    fun aRatingAboveTv14NeverQualifies() {
        assertFalse(signalOf(film("R", "Kids")))
        assertFalse(signalOf(show("TV-MA", "Animation", "Family")))
    }

    @Test
    fun unratedNeverQualifies() {
        assertFalse(signalOf(film(null, "Kids")))
        assertFalse(signalOf(film("Not Rated", "Animation", "Family")))
        assertFalse(signalOf(film("", "Family")))
    }

    @Test
    fun animeNeverQualifies() {
        assertFalse(signalOf(show("TV-14", "Anime", "Kids")))
        assertFalse(signalOf(show("TV-PG", "Animation", "Family", "Anime")))
    }

    @Test
    fun noKidGenreMeansNoSignalWhateverTheRating() {
        assertFalse(signalOf(show("TV-PG", "Comedy", "Drama")))
        assertFalse(signalOf(film("PG", "Comedy")))
    }

    // The adult channel fits better (two theme genres to one), so without the preference it is the home.
    private class Fit(
        lib: Library,
        title: CanonicalId,
    ) {
        val items = lib.itemsOf(listOf(title))
        val adult = channel("adult", 150, listOf("Comedy", "Fantasy"), items)
        val young = channel("young", 20, listOf("Comedy"), items, kid = true)
        val snapshot = lib.snapshot()
        val all = listOf(adult, young)
    }

    @Test
    fun afterThePickAKidSignalTitleHomesOnTheYoungChannel() {
        val title = film("PG", "Comedy", "Fantasy", "Family")
        val x = Fit(lib, title)
        assertEquals(x.adult.id, Curation.homing(x.snapshot, x.all).homes(null).homeOf(title))
        assertEquals(x.young.id, Curation.homes(x.snapshot, x.all).homeOf(title))
        assertEquals(x.young.id, Curation.curate(x.snapshot, x.all).homes.homeOf(title))
    }

    @Test
    fun aTitleWithoutTheSignalKeepsTheBestFit() {
        val title = show("TV-PG", "Comedy", "Fantasy")
        val x = Fit(lib, title)
        assertEquals(x.adult.id, Curation.homes(x.snapshot, x.all).homeOf(title))
    }

    @Test
    fun withNoYoungCandidateTheBestFitStands() {
        val title = film("PG", "Comedy", "Fantasy", "Family")
        val adult = channel("adult", 150, listOf("Comedy", "Fantasy"), lib.itemsOf(listOf(title)))
        val other = channel("other", 160, listOf("Comedy"), lib.itemsOf(listOf(title)))
        assertEquals(adult.id, Curation.homes(lib.snapshot(), listOf(adult, other)).homeOf(title))
    }

    @Test
    fun aFamilyOrTeenBandChannelIsAYoungHomeToo() {
        for (number in listOf(40, 70)) {
            val title = film("PG", "Comedy", "Fantasy", "Family")
            val items = lib.itemsOf(listOf(title))
            val adult = channel("adult-$number", 150, listOf("Comedy", "Fantasy"), items)
            val young = channel("young-$number", number, listOf("Comedy"), items)
            val homes = Curation.homes(lib.snapshot(), listOf(adult, young))
            assertEquals(young.id, homes.homeOf(title), "band of $number")
        }
    }

    @Test
    fun aTieInTheYoungPassGoesToTheLowerNumber() {
        val title = film("PG", "Comedy", "Fantasy", "Family")
        val items = lib.itemsOf(listOf(title))
        val adult = channel("adult", 150, listOf("Comedy", "Fantasy"), items)
        val high = channel("high", 70, listOf("Comedy"), items)
        val low = channel("low", 40, listOf("Comedy"), items)
        assertEquals(low.id, Curation.homes(lib.snapshot(), listOf(adult, high, low)).homeOf(title))
    }

    @Test
    fun theAnchorShareRuleStillBeatsTheYoungPreference() {
        val series = lib.show(eps = 20, genres = listOf("Comedy", "Kids"), rating = "TV-PG")
        val episodes = lib.itemsOf(listOf(series))
        val box = idOf(0x0F00)
        lib.collections += collection(box, episodes = setOf(episodes.first().id))
        // The young channel is anchored (its fit is far higher) but airs one episode in twenty: not a quarter.
        val young =
            channel("young", 40, listOf("Comedy"), episodes.take(1), anchors = listOf(Source.Collection(box)))
        val adult = channel("adult", 150, listOf("Comedy"), episodes)
        assertEquals(adult.id, Curation.homes(lib.snapshot(), listOf(young, adult)).homeOf(series))
    }

    @Test
    fun anUnratedOrOverCeilingTitleNeverGetsThePreference() {
        val unrated = film(null, "Comedy", "Fantasy", "Family")
        val overCeiling = film("R", "Comedy", "Fantasy", "Family")
        // The same shape with a PG title that has the signal: the young channel wins, so the guard is what holds the
        // other two back.
        val signal = film("PG", "Comedy", "Fantasy", "Family")
        val control = Fit(lib, signal)
        assertEquals(control.young.id, Curation.homes(control.snapshot, control.all).homeOf(signal), "PG control")
        for ((name, title) in listOf("unrated" to unrated, "R" to overCeiling)) {
            val x = Fit(lib, title)
            assertEquals(x.adult.id, Curation.homes(x.snapshot, x.all).homeOf(title), "$name title $title")
        }
    }
}

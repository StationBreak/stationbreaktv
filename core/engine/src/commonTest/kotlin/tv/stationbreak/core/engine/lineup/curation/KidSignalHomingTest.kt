// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.model.CanonicalId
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
}

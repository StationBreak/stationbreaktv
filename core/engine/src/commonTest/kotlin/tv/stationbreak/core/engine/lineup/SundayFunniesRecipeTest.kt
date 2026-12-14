// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.PoolEvaluator
import tv.stationbreak.core.engine.episode
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.engine.movie
import tv.stationbreak.core.engine.series
import tv.stationbreak.core.engine.snapshot
import tv.stationbreak.core.rules.FilterKind
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Sunday Funnies (88) at catalog 44 (#1439): animated comedy episodes up to TV-14, no Adult Swim. Invented titles. */
class SundayFunniesRecipeTest {
    private val recipe = checkNotNull(StarterCatalog.recipe("sunday-funnies"))

    private fun airs(
        genres: List<String> = listOf("Animation", "Comedy"),
        rating: String = "TV-14",
        tags: List<String> = emptyList(),
        studios: List<String> = emptyList(),
        asMovie: Boolean = false,
    ): Boolean {
        val item =
            if (asMovie) {
                movie(idOf(1), rating = rating, genres = genres, tags = tags, studios = studios)
            } else {
                episode(idOf(1), idOf(2), rating = rating, genres = genres, tags = tags, studios = studios)
            }
        val show = series(idOf(2), rating = rating, genres = genres, tags = tags, studios = studios)
        val library = snapshot(listOf(item), listOf(show))
        val rules = RecipeResolver.resolve(recipe, SERVER, 0, NO_NAMES, LibraryNames(library, NO_NAMES))
        return PoolEvaluator.evaluate(rules, library, KidStatus.policyOf(recipe)).items.isNotEmpty()
    }

    @Test
    fun theRecipeIsTheTeenChannelAtEightyEight() {
        assertEquals(88, recipe.number)
        assertEquals(Band.Teen, recipe.band)
        assertEquals("TV-14", recipe.maxRating)
        assertEquals(listOf<Source>(Source.Genre("Animation")), recipe.sources)
        assertEquals(FormatPromise.ShortSeries, recipe.theme?.format)
        assertEquals(FilterKind.Episode, recipe.filters?.kind)
        assertEquals(listOf("Comedy"), recipe.filters?.genres)
        assertTrue(Source.Studio("Adult Swim") in recipe.exclusions)
        assertFalse(recipe.optIn)
    }

    @Test
    fun theResolvedSourcesAreTheRecipeSourcesSoNoBudgetCutIsSilent() {
        val empty = LibraryNames(snapshot(emptyList(), emptyList()), NO_NAMES)
        val rules = RecipeResolver.resolve(recipe, SERVER, 0, NO_NAMES, empty)
        assertEquals(recipe.sources, rules.sources)
        assertTrue(RecipeResolver.fileBytes(rules) <= RecipeResolver.STARTER_RULES_BUDGET_BYTES)
    }

    @Test
    fun anAnimatedComedyEpisodeUpToTvFourteenEnters() {
        for (rating in listOf("TV-PG", "TV-14")) assertTrue(airs(rating = rating), rating)
    }

    @Test
    fun aTvMaTitleDoesNotEnter() {
        assertFalse(airs(rating = "TV-MA"))
    }

    @Test
    fun anAdultSwimTitleDoesNotEnterEvenAtTvFourteen() {
        assertFalse(airs(studios = listOf("Adult Swim")))
        assertFalse(airs(studios = listOf("adult swim")), "the studio fold ignores case")
        assertTrue(airs(studios = listOf("Some Other Network")))
    }

    @Test
    fun aKidsGenreOrAnimeTitleDoesNotEnter() {
        assertFalse(airs(genres = listOf("Animation", "Comedy", "Kids")))
        assertFalse(airs(genres = listOf("Animation", "Comedy", "Children")))
        assertFalse(airs(genres = listOf("Animation", "Comedy", "Anime")))
        assertFalse(airs(tags = listOf("anime")))
    }

    @Test
    fun aKidsTierTitleDoesNotEnter() {
        assertFalse(airs(rating = "TV-Y", genres = listOf("Animation", "Comedy", "Kids")))
        assertFalse(airs(rating = "G", genres = listOf("Animation", "Comedy", "Preschool")))
    }

    @Test
    fun animationWithoutComedyDoesNotEnter() {
        assertFalse(airs(genres = listOf("Animation", "Drama")))
        assertFalse(airs(genres = listOf("Animation")))
    }

    @Test
    fun comedyWithoutAnimationDoesNotEnter() {
        assertFalse(airs(genres = listOf("Comedy")))
    }

    @Test
    fun aMovieDoesNotEnter() {
        assertFalse(airs(asMovie = true))
    }
}

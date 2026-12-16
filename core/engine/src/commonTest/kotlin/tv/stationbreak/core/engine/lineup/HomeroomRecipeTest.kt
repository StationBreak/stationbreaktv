// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.PoolEvaluator
import tv.stationbreak.core.engine.episode
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.engine.movie
import tv.stationbreak.core.engine.series
import tv.stationbreak.core.engine.snapshot
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Homeroom (70) at catalog 43 (#1438): 23 exact teen tags, episodes only, no studio source. Invented titles. */
class HomeroomRecipeTest {
    private val recipe = checkNotNull(StarterCatalog.recipe("homeroom"))
    private val theme = checkNotNull(recipe.theme)

    private fun airs(
        genres: List<String>,
        tags: List<String>,
        studios: List<String> = emptyList(),
        asMovie: Boolean = false,
    ): Boolean {
        val item =
            if (asMovie) {
                movie(idOf(1), rating = "TV-14", genres = genres, tags = tags, studios = studios)
            } else {
                episode(idOf(1), idOf(2), rating = "TV-14", genres = genres, tags = tags, studios = studios)
            }
        val show = series(idOf(2), rating = "TV-14", genres = genres, tags = tags, studios = studios)
        val library = snapshot(listOf(item), listOf(show))
        val rules = RecipeResolver.resolve(recipe, SERVER, 0, NO_NAMES, LibraryNames(library, NO_NAMES))
        return PoolEvaluator.evaluate(rules, library, KidStatus.policyOf(recipe)).items.isNotEmpty()
    }

    @Test
    fun theSourcesAreTheTwentyThreeExactTeenTagsAndNothingElse() {
        assertEquals(23, HOMEROOM_TAGS.size)
        assertEquals(HOMEROOM_TAGS.distinct(), HOMEROOM_TAGS)
        assertTrue(TEEN_TAGS.containsAll(HOMEROOM_TAGS), "a subset of the 50 teen tags")
        assertEquals(HOMEROOM_TAGS.map { Source.Tag(it) }, recipe.sources)
        assertTrue(recipe.sources.none { it is Source.Studio }, "no studio or network source")
        assertEquals(emptyList(), theme.themeStudios)
        assertEquals(FormatPromise.ShortSeries, theme.format)
        assertEquals(70, recipe.number)
        assertEquals("TV-14", recipe.maxRating)
    }

    @Test
    fun theResolvedSourcesAreTheRecipeSourcesSoNoBudgetCutIsSilent() {
        val empty = LibraryNames(snapshot(emptyList(), emptyList()), NO_NAMES)
        val rules = RecipeResolver.resolve(recipe, SERVER, 0, NO_NAMES, empty)
        assertEquals(recipe.sources, rules.sources)
    }

    @Test
    fun aTeenEpisodeInAnAllowedGenreEnters() {
        for (genre in listOf("Drama", "Soap", "Reality", "Comedy")) {
            assertTrue(airs(listOf(genre), listOf("high school")), genre)
        }
        assertTrue(airs(listOf("Comedy"), listOf("coming of age")))
    }

    @Test
    fun aTagMustMatchExactlyNotAsAPrefix() {
        assertFalse(airs(listOf("Drama"), listOf("high school reunion")))
        assertFalse(airs(listOf("Drama"), listOf("teenage wasteland")))
    }

    @Test
    fun anMtvOnlyRealityTitleDoesNotEnter() {
        assertFalse(airs(listOf("Reality"), listOf("reality tv", "roommates"), studios = listOf("MTV")))
        assertFalse(airs(listOf("Reality"), emptyList(), studios = listOf("MTV")))
    }

    @Test
    fun animationAndDocumentaryAreExcluded() {
        assertFalse(airs(listOf("Animation", "Comedy"), listOf("high school")))
        assertFalse(airs(listOf("Documentary", "Drama"), listOf("teenager")))
    }

    @Test
    fun aTeenTitleInAnotherGenreDoesNotEnter() {
        assertFalse(airs(listOf("Horror"), listOf("teen drama")))
    }

    @Test
    fun onlyEpisodesEnter() {
        assertFalse(airs(listOf("Comedy"), listOf("high school"), asMovie = true))
    }
}

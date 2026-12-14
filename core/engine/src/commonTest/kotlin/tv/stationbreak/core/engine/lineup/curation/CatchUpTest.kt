// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.model.CanonicalId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * #1440 (c), evidence catch-up: a family-legal title with kid or teen evidence that airs only on 100+ channels leaves
 * them, so the catch-all leftovers can take it. A move, not a copy.
 */
class CatchUpTest {
    private val lib = Library()

    // One title per channel pool, so the grown-up channels can air it and nothing else decides.
    private fun grownUpHolding(titles: List<CanonicalId>): Map<CanonicalId, Boolean> {
        val items = lib.itemsOf(titles)
        val a = channel("a", 150, listOf("Comedy"), items)
        val b = channel("b", 160, listOf("Comedy"), items)
        val pools = Curation.curate(lib.snapshot(), listOf(a, b)).pools
        val aired = pools.values.flatMapTo(HashSet()) { pool -> pool.items.map { it.groupId } }
        val claimed = pools.values.flatMapTo(HashSet()) { pool -> pool.claimed.map { it.groupId } }
        assertEquals(aired, claimed, "what airs is what is claimed")
        return titles.associateWith { it in aired }
    }

    @Test
    fun aFamilyTierTitleWithKidEvidenceLeavesTheGrownUpChannels() {
        val title = lib.film(rating = "PG", genres = listOf("Comedy", "Family"))
        assertEquals(mapOf(title to false), grownUpHolding(listOf(title)))
    }

    @Test
    fun theKidsTierMovesToo() {
        val title = lib.film(rating = "G", genres = listOf("Comedy", "Kids"))
        assertEquals(mapOf(title to false), grownUpHolding(listOf(title)))
    }

    @Test
    fun aTeenTierTitleWithOnlyKidEvidenceMoves() {
        val title = lib.film(rating = "PG-13", genres = listOf("Comedy", "Kids"))
        assertEquals(mapOf(title to false), grownUpHolding(listOf(title)))
    }

    @Test
    fun aTeenTagIsEvidenceAndAFamilyOrTeenTierWithItMoves() {
        val teen = lib.film(rating = "PG-13", genres = listOf("Comedy"), tags = listOf("High School"))
        val family = lib.show(eps = 2, rating = "TV-PG", genres = listOf("Comedy"), tags = listOf("teenager"))
        assertEquals(mapOf(teen to false, family to false), grownUpHolding(listOf(teen, family)))
    }

    @Test
    fun aTitleWithNoEvidenceStays() {
        val title = lib.film(rating = "PG", genres = listOf("Comedy"))
        assertEquals(mapOf(title to true), grownUpHolding(listOf(title)))
    }

    @Test
    fun anAdultAnimationTagCancelsTheKidEvidence() {
        val title = lib.show(eps = 2, rating = "TV-Y", genres = listOf("Comedy"), tags = listOf("adult animation"))
        assertEquals(mapOf(title to true), grownUpHolding(listOf(title)))
    }

    @Test
    fun anAdultTitleStaysWhateverItsEvidence() {
        val tagged = lib.film(rating = "R", genres = listOf("Comedy"), tags = listOf("teenager"))
        val unrated = lib.film(rating = null, genres = listOf("Comedy", "Kids"), tags = listOf("teenager"))
        assertEquals(mapOf(tagged to true, unrated to true), grownUpHolding(listOf(tagged, unrated)))
    }

    @Test
    fun aSeriesWithOneAdultEpisodeStaysAsAWhole() {
        val show = lib.show(eps = 2, rating = "TV-PG", genres = listOf("Comedy", "Kids"))
        lib.addEpisode(show, genres = listOf("Comedy", "Kids"), rating = "TV-MA", tags = listOf("nudity"))
        assertEquals(mapOf(show to true), grownUpHolding(listOf(show)))
    }

    @Test
    fun aTitleThatAirsOnAYoungBandChannelIsNotMoved() {
        val title = lib.film(rating = "PG", genres = listOf("Comedy", "Family"))
        val items = lib.itemsOf(listOf(title))
        val young = channel("young", 40, listOf("Comedy"), items)
        val adult = channel("adult", 150, listOf("Comedy"), items)
        val pools = Curation.curate(lib.snapshot(), listOf(young, adult)).pools
        assertTrue(items.all { item -> pools.getValue(young.id).claimed.any { it.id == item.id } }, "still on 40")
    }

    @Test
    fun aKidChannelKeepsEveryCandidateSoItsTitlesStay() {
        val title = lib.film(rating = "G", genres = listOf("Comedy", "Kids"))
        val items = lib.itemsOf(listOf(title))
        val kid = channel("kid", 20, listOf("Comedy"), items, kid = true)
        val adult = channel("adult", 150, listOf("Comedy"), items)
        val pools = Curation.curate(lib.snapshot(), listOf(kid, adult)).pools
        assertEquals(items.map { it.id }, pools.getValue(kid.id).claimed.map { it.id })
    }

    @Test
    fun theHomeOfAMovedTitleIsStillTheOneTheHomingChose() {
        val title = lib.film(rating = "PG", genres = listOf("Comedy", "Family"))
        val a = channel("a", 150, listOf("Comedy"), lib.itemsOf(listOf(title)))
        val curated = Curation.curate(lib.snapshot(), listOf(a))
        assertEquals(a.id, curated.homes.homeOf(title))
        assertEquals(emptyList(), curated.pools.getValue(a.id).items)
    }
}

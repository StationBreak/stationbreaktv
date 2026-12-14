// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup.curation

import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.lineup.LeftoversStep
import tv.stationbreak.core.engine.lineup.LeftoversWalk
import tv.stationbreak.core.model.CanonicalId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * #1440 (c), evidence catch-up: a family-legal title with kid or teen evidence that airs only on 100+ channels leaves
 * them, so the catch-all leftovers can take it. A move, not a copy.
 */
class CatchUpTest {
    private val lib = Library()

    // Every leftovers channel of the shipped lineup that matters here: Odds & Ends 199 (open policy, no ceiling).
    private val oddsAndEnds = LeftoversStep(PoolPolicy.Open, null, airs = true)
    private val everythingAirs = LeftoversWalk(listOf(oddsAndEnds), emptySet())

    // One title per channel pool, so the grown-up channels can air it and nothing else decides.
    private fun grownUpHolding(titles: List<CanonicalId>): Map<CanonicalId, Boolean> {
        val items = lib.itemsOf(titles)
        val a = channel("a", 150, listOf("Comedy"), items)
        val b = channel("b", 160, listOf("Comedy"), items)
        val pools = Curation.curate(lib.snapshot(), listOf(a, b), everythingAirs).pools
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
        val pools = Curation.curate(lib.snapshot(), listOf(young, adult), everythingAirs).pools
        assertTrue(items.all { item -> pools.getValue(young.id).claimed.any { it.id == item.id } }, "still on 40")
    }

    @Test
    fun aKidChannelKeepsEveryCandidateSoItsTitlesStay() {
        val title = lib.film(rating = "G", genres = listOf("Comedy", "Kids"))
        val items = lib.itemsOf(listOf(title))
        val kid = channel("kid", 20, listOf("Comedy"), items, kid = true)
        val adult = channel("adult", 150, listOf("Comedy"), items)
        val pools = Curation.curate(lib.snapshot(), listOf(kid, adult), everythingAirs).pools
        assertEquals(items.map { it.id }, pools.getValue(kid.id).claimed.map { it.id })
    }

    @Test
    fun theHomeOfAMovedTitleIsStillTheOneTheHomingChose() {
        val title = lib.film(rating = "PG", genres = listOf("Comedy", "Family"))
        val a = channel("a", 150, listOf("Comedy"), lib.itemsOf(listOf(title)))
        val curated = Curation.curate(lib.snapshot(), listOf(a), everythingAirs)
        assertEquals(a.id, curated.homes.homeOf(title))
        assertEquals(emptyList(), curated.pools.getValue(a.id).items)
    }

    // A title with kid evidence on one 100+ channel, with [walk] for the leftovers: does it stay on the channel?
    private fun staysOn(
        walk: LeftoversWalk,
        title: CanonicalId = lib.film(rating = "PG", genres = listOf("Comedy", "Family")),
    ): Boolean {
        val a = channel("a", 150, listOf("Comedy"), lib.itemsOf(listOf(title)))
        val curated = Curation.curate(lib.snapshot(), listOf(a), walk)
        assertEquals(
            !curated.homes.isReleased(title),
            curated.pools
                .getValue(a.id)
                .items
                .isNotEmpty(),
        )
        return curated.pools
            .getValue(a.id)
            .items
            .isNotEmpty()
    }

    private fun walkOf(
        vararg steps: LeftoversStep,
        withheld: Set<CanonicalId> = emptySet(),
    ) = LeftoversWalk(steps.toList(), withheld)

    @Test
    fun aTitleInAWithheldPoolStays() {
        val title = lib.film(rating = "PG", genres = listOf("Comedy", "Family"))
        val withheld = lib.itemsOf(listOf(title)).mapTo(HashSet()) { it.id }
        assertTrue(staysOn(walkOf(oddsAndEnds, withheld = withheld), title), "a hidden or opt-in channel has it")
    }

    @Test
    fun aTitleStaysWhenTheLeftoversWouldNotAirIt() {
        val hiddenOdds = LeftoversStep(PoolPolicy.Open, null, airs = false)
        assertTrue(staysOn(walkOf(hiddenOdds)), "the first channel to take it is hidden")
        assertTrue(staysOn(LeftoversWalk.NONE), "no leftovers channel at all")
        val kidsOnly = LeftoversStep(PoolPolicy.KidsOnly, "TV-Y7", airs = true)
        assertTrue(staysOn(walkOf(kidsOnly)), "the only channel on takes the kids tier alone")
    }

    @Test
    fun aHiddenCatchAllTakesItBeforeALaterOneThatAirs() {
        val hiddenFamily = LeftoversStep(PoolPolicy.GrownUp, "PG", airs = false)
        assertTrue(staysOn(walkOf(hiddenFamily, oddsAndEnds)), "66 is hidden and takes it: it would air nowhere")
        val familyOn = LeftoversStep(PoolPolicy.GrownUp, "PG", airs = true)
        assertFalse(staysOn(walkOf(familyOn, oddsAndEnds)), "66 airs it")
    }

    @Test
    fun aStrictCatchAllThatDropsItLeavesItToTheNextOne() {
        val teenTagged = lib.film(rating = "PG", genres = listOf("Comedy"), tags = listOf("teenager"))
        val family = LeftoversStep(PoolPolicy.GrownUp, "PG", airs = false)
        // The hidden 66 asks for kid evidence and the title has teen evidence only: 99 airs it.
        val teen = LeftoversStep(PoolPolicy.GrownUp, "PG-13", airs = true)
        assertFalse(staysOn(walkOf(family, teen), teenTagged))
    }

    @Test
    fun aTitleWithAnItemNoLeftoversChannelTakesStays() {
        val show = lib.show(eps = 2, rating = "TV-PG", genres = listOf("Comedy", "Kids"))
        lib.addEpisode(show, genres = listOf("Comedy", "Kids"), rating = "TV-PG")
        val family = LeftoversStep(PoolPolicy.GrownUp, "PG", airs = true)
        assertFalse(staysOn(walkOf(family), show), "every item is Family tier: 66 takes them")
        val tots = LeftoversStep(PoolPolicy.KidsOnly, "TV-Y7", airs = true)
        assertTrue(staysOn(walkOf(tots), show), "33 takes none of them")
    }

    @Test
    fun theReleaseIsTheSameInAnyInputOrder() {
        val titles =
            List(6) { lib.film(rating = "PG", genres = listOf("Comedy", "Family")) } +
                List(3) { lib.film(rating = "PG", genres = listOf("Comedy")) }
        val items = lib.itemsOf(titles)
        val snapshot = lib.snapshot()
        val withheld = setOf(items[1].id, items[3].id)
        val walk = LeftoversWalk(listOf(oddsAndEnds), withheld)
        val channels = { order: Random ->
            listOf(
                channel("a", 150, listOf("Comedy"), items.shuffled(order)),
                channel("b", 160, listOf("Comedy"), items.shuffled(order)),
            ).shuffled(order)
        }
        val first = Curation.curate(snapshot, channels(Random(1)), walk)
        for (seed in 2..8) {
            val again = Curation.curate(snapshot, channels(Random(seed)), walk)
            assertEquals(first.pools, again.pools, "seed $seed")
            for (title in titles) assertEquals(first.homes.isReleased(title), again.homes.isReleased(title))
        }
        assertTrue(titles.any { first.homes.isReleased(it) } && titles.any { !first.homes.isReleased(it) })
    }

    @Test
    fun aReleasedTitleIsNotAirableOnALateOn100PlusChannelButIsOnAKidChannel() {
        val title = lib.film(rating = "PG", genres = listOf("Comedy", "Family"))
        val items = lib.itemsOf(listOf(title))
        val basis = channel("a", 150, listOf("Comedy"), items)
        val curated = Curation.curate(lib.snapshot(), listOf(basis), everythingAirs)
        assertTrue(curated.homes.isReleased(title))
        val lateGrownUp = channel("late", 170, listOf("Comedy"), items)
        assertEquals(emptyList(), Curation.lateOn(lib.snapshot(), lateGrownUp, curated.homes).items, "not a copy")
        val lateKid = channel("kid", 20, listOf("Comedy"), items, kid = true)
        assertEquals(items.map { it.id }, Curation.lateOn(lib.snapshot(), lateKid, curated.homes).items.map { it.id })
    }
}

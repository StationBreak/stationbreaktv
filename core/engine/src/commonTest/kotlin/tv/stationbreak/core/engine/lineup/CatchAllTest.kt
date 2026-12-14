// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.KidHold
import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.engine.movie
import tv.stationbreak.core.engine.snapshot
import tv.stationbreak.core.model.CanonicalId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** #1440 (b): an orphan reaches the catch-alls 33, 66 and 99 only with kid or teen evidence; else it is 199's. */
class CatchAllTest {
    private val plain = idOf(1)
    private val kidRated = idOf(2)
    private val kidSignal = idOf(3)
    private val teenTagged = idOf(4)
    private val vetoed = idOf(5)
    private val adultTeenTagged = idOf(6)
    private val familyTeenTagged = idOf(7)
    private val teenKidSignal = idOf(8)

    private val library =
        snapshot(
            items =
                listOf(
                    movie(plain, rating = "PG", genres = listOf("Comedy")),
                    movie(kidRated, rating = "TV-Y"),
                    movie(kidSignal, rating = "PG", genres = listOf("Comedy", "Family")),
                    movie(teenTagged, rating = "PG-13", tags = listOf("High School")),
                    movie(vetoed, rating = "TV-Y", tags = listOf("Adult Animation")),
                    movie(adultTeenTagged, rating = "R", tags = listOf("teenager")),
                    movie(familyTeenTagged, rating = "PG", tags = listOf("teenager")),
                    movie(teenKidSignal, rating = "PG-13", genres = listOf("Kids")),
                ),
        )

    private fun pool(
        ceiling: String?,
        policy: PoolPolicy = PoolPolicy.GrownUp,
    ): Set<CanonicalId> = Leftovers.pool(library, emptySet(), ceiling, policy).items.mapTo(HashSet()) { it.id }

    @Test
    fun theFamilyCatchAllTakesOnlyTitlesWithKidEvidence() {
        assertEquals(setOf(kidSignal), pool("PG"), "the kid signal, not the plain PG film")
    }

    // #1440 (d): a TV-Y title with no other evidence is Kids tier, so only Tots' 33 takes it, no grown-up catch-all.
    @Test
    fun aTitleWithOnlyAKidRatingIsOnTheTotsCatchAllOnly() {
        assertEquals(RatingTier.Kids, RatingTier.of(library.items.first { it.item.id == kidRated }, null))
        assertEquals(setOf(kidRated), pool("PG", PoolPolicy.KidsOnly))
        for (ceiling in listOf("PG", "TV-14", null)) assertTrue(kidRated !in pool(ceiling), "catch-all $ceiling")
    }

    // #1440: the Horror cap sends a B-only title to Teen, so no Tots (33 or below) pool or catch-all admits it.
    @Test
    fun aHorrorTitleWithOnlyAKidRatingIsOnNoTotsPoolAndLandsInTeen() {
        val horror = idOf(22)
        val horrorLibrary = snapshot(items = listOf(movie(horror, rating = "TV-Y", genres = listOf("Horror"))))
        val entry = horrorLibrary.items.single()
        assertEquals(RatingTier.Teen, RatingTier.of(entry, null))
        assertTrue(!KidHold.admits(entry, null))
        assertEquals(emptyList(), Leftovers.pool(horrorLibrary, emptySet(), "PG", PoolPolicy.KidsOnly).items)
    }

    @Test
    fun theTeenCatchAllTakesKidOrTeenEvidenceAtFamilyAndTeenTiers() {
        val expected = setOf(kidSignal, teenTagged, familyTeenTagged, teenKidSignal)
        assertEquals(expected, pool("TV-14"))
        assertEquals(expected + kidRated, pool("TV-14", PoolPolicy.Custom), "no kids leftovers: no Kids-tier drop")
    }

    @Test
    fun aFamilyTitleWithOnlyTeenEvidenceIsNotOnTheFamilyCatchAll() {
        assertTrue(familyTeenTagged !in pool("PG"))
        assertTrue(familyTeenTagged in pool("TV-14"))
    }

    @Test
    fun aTitleWithNoEvidenceGoesToOddsAndEnds() {
        for (ceiling in listOf("PG", "TV-14")) assertTrue(plain !in pool(ceiling), "catch-all $ceiling")
        assertTrue(plain in pool(null), "199 takes it")
        assertTrue(plain in pool(null, PoolPolicy.Custom), "199 with no kids leftovers on")
    }

    @Test
    fun anAdultAnimationTagCancelsAKidRatingForTheCatchAlls() {
        for (ceiling in listOf("PG", "TV-14")) assertTrue(vetoed !in pool(ceiling), "catch-all $ceiling")
        assertTrue(vetoed in pool(null), "199 takes it")
    }

    @Test
    fun anAdultTitleIsOnNoCatchAllWhateverItsTags() {
        for (ceiling in listOf("PG", "TV-14")) assertTrue(adultTeenTagged !in pool(ceiling))
        assertTrue(adultTeenTagged !in pool("PG", PoolPolicy.KidsOnly))
    }

    @Test
    fun theKidsCatchAllTakesTheKidsTierWithKidEvidence() {
        val kidsTier = idOf(20)
        val kidsLibrary =
            snapshot(items = listOf(movie(kidsTier, rating = "G", genres = listOf("Kids")), movie(plain, rating = "G")))
        val pool = Leftovers.pool(kidsLibrary, emptySet(), "PG", PoolPolicy.KidsOnly)
        assertEquals(listOf(kidsTier), pool.items.map { it.id })
    }

    // The Kids tier implies kid evidence (the hold), so Tots' 33 is not strict: a Kids-tier title tagged adult
    // animation has no kid evidence by the veto, is dropped by every grown-up channel (the kids tier), and airs on 33
    // or nowhere.
    @Test
    fun theTotsCatchAllIsNotStrictSoAKidsTierTitleTaggedAdultAnimationAirsThere() {
        val tagged = idOf(21)
        val kidsLibrary =
            snapshot(
                items =
                    listOf(movie(tagged, rating = "TV-Y", genres = listOf("Kids"), tags = listOf("Adult Animation"))),
            )
        assertEquals(RatingTier.Kids, RatingTier.of(kidsLibrary.items.single(), null))
        val tots = Leftovers.pool(kidsLibrary, emptySet(), "PG", PoolPolicy.KidsOnly)
        assertEquals(listOf(tagged), tots.items.map { it.id })
        assertTrue(!CatchAll.Tots.strict)
        assertTrue(CatchAll.Family.strict && CatchAll.Teen.strict)
        for (ceiling in listOf("PG", "TV-14", null)) {
            val grownUp = Leftovers.pool(kidsLibrary, emptySet(), ceiling, PoolPolicy.GrownUp)
            assertEquals(emptyList(), grownUp.items, "$ceiling")
        }
    }

    @Test
    fun aStrictCatchAllCountsWhatItDropsAsHeldOut() {
        val pool = Leftovers.pool(library, emptySet(), "PG", PoolPolicy.GrownUp)
        assertEquals(1, pool.items.size)
        assertEquals(3, pool.counts.heldOut, "the plain PG film, the vetoed one and the teen-tagged PG one")
        assertEquals(1, pool.counts.madeForKidsOut, "the TV-Y film is Kids tier")
    }

    @Test
    fun theCatchAllsAreTheCeilingedLeftoversChannels() {
        assertEquals(CatchAll.Tots, CatchAll.of(PoolPolicy.KidsOnly, "PG"))
        assertEquals(CatchAll.Family, CatchAll.of(PoolPolicy.GrownUp, "PG"))
        assertEquals(CatchAll.Family, CatchAll.of(PoolPolicy.Custom, "G"))
        assertEquals(CatchAll.Teen, CatchAll.of(PoolPolicy.GrownUp, "TV-14"))
        assertNull(CatchAll.of(PoolPolicy.GrownUp, null), "Odds & Ends 199")
        assertNull(CatchAll.of(PoolPolicy.Custom, "R"))
        assertNull(CatchAll.of(PoolPolicy.Open, "PG"))
        assertNull(CatchAll.of(PoolPolicy.ExplicitOnly, null))
    }

    // #1440 (c): the catch-up sends a title where the walk would take it.
    @Test
    fun aTitleMovesToTheCatchAllThatTakesItsTierAndEvidence() {
        assertEquals(CatchAll.Tots, CatchAll.destinationOf(RatingTier.Kids, kidEvidence = true, teenEvidence = false))
        assertEquals(CatchAll.Family, CatchAll.destinationOf(RatingTier.Family, true, false))
        assertEquals(CatchAll.Family, CatchAll.destinationOf(RatingTier.Family, true, true))
        assertEquals(CatchAll.Teen, CatchAll.destinationOf(RatingTier.Family, false, true))
        assertEquals(CatchAll.Teen, CatchAll.destinationOf(RatingTier.Teen, true, false), "66 takes only family")
        assertEquals(CatchAll.Teen, CatchAll.destinationOf(RatingTier.Teen, false, true))
        assertNull(CatchAll.destinationOf(RatingTier.Teen, false, false))
        assertNull(CatchAll.destinationOf(RatingTier.Kids, false, true), "no kid evidence, no 33")
        assertNull(CatchAll.destinationOf(RatingTier.Adult, true, true))
        assertNull(CatchAll.destinationOf(RatingTier.Explicit, true, true))
    }

    @Test
    fun theDestinationAgreesWithWhatTheCatchAllPoolsTake() {
        val tiers =
            mapOf(kidSignal to RatingTier.Family, teenTagged to RatingTier.Teen, teenKidSignal to RatingTier.Teen)
        val pools = mapOf(CatchAll.Family to pool("PG"), CatchAll.Teen to pool("TV-14"))
        for ((id, tier) in tiers) {
            val kid = id == kidSignal || id == teenKidSignal
            val destination = CatchAll.destinationOf(tier, kid, teenEvidence = id == teenTagged)
            val takenBy = pools.filterValues { id in it }.keys
            assertTrue(destination in takenBy, "title $id goes to $destination, the pools that take it are $takenBy")
        }
    }
}

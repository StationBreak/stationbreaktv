// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.engine.lineup.StarterCatalog
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The kids' rating ceiling at schedule time never comes from the stored lineup alone (spec 12, security): the catalog
 * and the Kids band's PG maximum win over what the file says.
 */
class LineupCeilingTest {
    private val library = CountingLibrary()
    private val store = RecordingStore()
    private val clock =
        object : Clock {
            override fun now(): Instant = NOON
        }
    private val service = LineupService(store, library, clock, { 0 }, {}, TestCatalog)
    private val source = BuiltInScheduleSource(service, library) { selectionOf(LIBRARIES) }

    private fun scheduledPool(
        lineup: Lineup,
        channel: LineupChannel,
    ): Set<CanonicalId> =
        runBlocking {
            store.inner.save(ACCOUNT, LineupCodec.encode(lineup))
            source
                .channelDays(ACCOUNT, LIBRARIES, NOON)
                .first { it.channel.id == channel.id }
                .pool
                .mapTo(HashSet()) { it.id }
        }

    private fun seedRatings() {
        library.seed(
            movie(1, "Animation", "Kids", rating = "G"),
            // kid-hold-6 (ADR-0028): a kid channel airs at most TV-Y7 whatever its ceiling, so "held to PG" now
            // admits up to TV-Y7; a PG kids film is family and never airs on a kid channel.
            movie(2, "Animation", "Kids", rating = "TV-Y7"),
            movie(5, "Animation", "Kids", rating = "PG"),
            movie(3, "Animation", "Kids", rating = "R"),
            movie(4, "Animation", "Kids", rating = "TV-MA"),
        )
    }

    // The same ratings on grown-up titles (no kids genre): a grown-up channel drops made-for-kids titles (ADR-0020).
    private fun seedGrownUpRatings() {
        library.seed(
            movie(1, "Drama", rating = "G"),
            movie(2, "Drama", rating = "PG"),
            movie(3, "Drama", rating = "R"),
            movie(4, "Drama", rating = "TV-MA"),
        )
    }

    private val dramas = rules("Dramas", Source.Genre("Drama"))

    private val toons = rules("Toons", Source.Genre("Animation"))

    private fun editedToons(maxRating: String?): LineupChannel {
        val rules = rules("Toons", Source.Genre("Animation"), maxRating = maxRating)
        val edited = ChannelSource.Starter("toons", edited = true, rules = rules)
        return channel(LineupIds.starter("toons").value, 10, ChannelState.On, edited)
    }

    @Test
    fun storedNullKidsLeftoversCeilingStillSchedulesAtPgOrBelow() {
        seedRatings()
        val kids = leftovers("kids-odds-and-ends", 99, maxRating = null)
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(kids), kids))
    }

    @Test
    fun theCatalogCeilingWinsOverAStoredHigherLeftoversCeiling() {
        seedRatings()
        val kids = leftovers("kids-odds-and-ends", 99, maxRating = "R")
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(kids), kids))
    }

    @Test
    fun aRetiredLeftoversKeyKeepsItsStoredCeiling() {
        seedGrownUpRatings()
        val retired = leftovers("grown-ups-retired", 150, maxRating = "R")
        assertEquals(setOf(id(1), id(2), id(3)), scheduledPool(lineupOf(retired), retired))
    }

    @Test
    fun aRetiredLeftoversKeyInTheKidsBandIsHeldToPg() {
        seedRatings()
        val retired = leftovers("kids-retired", 30, maxRating = null)
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(retired), retired))
    }

    @Test
    fun anUneditedKidsStarterStoredWithNoCeilingSchedulesAtTheRecipeCeiling() {
        seedRatings()
        val unedited = starter("toons", 10, ChannelState.On, toons)
        assertEquals(setOf(id(1)), scheduledPool(lineupOf(unedited), unedited), "the recipe's ceiling is G")
    }

    @Test
    fun anEditedKidsStarterStoredAbovePgSchedulesAtPg() {
        seedRatings()
        val edited = editedToons("R")
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(edited), edited))
    }

    @Test
    fun anEditedKidsStarterKeepsALowerStoredCeiling() {
        seedRatings()
        val edited = editedToons("G")
        assertEquals(setOf(id(1)), scheduledPool(lineupOf(edited), edited))
    }

    @Test
    fun anEditedKidsStarterWithNoStoredCeilingIsHeldToPg() {
        seedRatings()
        val edited = editedToons(null)
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(edited), edited))
    }

    @Test
    fun anyChannelNumberedInTheKidsBandIsHeldToPg() {
        seedRatings()
        val custom = channel("c1".padEnd(32, '0'), 20, ChannelState.On, ChannelSource.Custom(toons))
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(custom), custom))
    }

    @Test
    fun aGrownUpStarterOutsideTheKidsBandKeepsItsStoredRules() {
        seedGrownUpRatings()
        val grownUp = starter("laughs", 110, ChannelState.On, dramas)
        assertEquals(setOf(id(1), id(2), id(3), id(4)), scheduledPool(lineupOf(grownUp), grownUp))
    }

    @Test
    fun aRetiredKidsKeyRenumberedOutOfTheKidsBandIsHeldToPg() {
        seedRatings()
        val key = StarterCatalog.recipes.first { it.maxRating != null }.key
        val retired = starter(key, 150, ChannelState.On, toons)
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(retired), retired))
    }

    @Test
    fun aGrownUpKeyWithAGCeilingRenumberedOutOfTheKidsBandKeepsItsRecipeCeiling() {
        seedGrownUpRatings()
        val moved = starter("toons", 150, ChannelState.On, dramas)
        assertEquals(setOf(id(1)), scheduledPool(lineupOf(moved), moved), "the recipe's ceiling is G")
    }

    @Test
    fun kidsLeftoversRenumberedOutOfTheKidsBandKeepsItsCatalogCeiling() {
        seedRatings()
        val moved = leftovers("kids-odds-and-ends", 150, maxRating = null)
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(moved), moved))
    }

    // #1078: a built-in channel moved into the Family or Teen band follows that band's tiers; a custom one does not.
    private fun seedYoungAndGrownUp() {
        library.seed(
            movie(1, "Drama", rating = "G"),
            movie(2, "Drama", rating = "PG"),
            movie(3, "Drama", rating = "R"),
            movie(4, "Drama", rating = "TV-MA"),
            movie(5, "Drama", rating = "PG-13"),
            movie(6, "Drama", rating = "PG", tags = listOf("nudity")),
        )
    }

    @Test
    fun aGrownUpStarterMovedIntoTheFamilyBandAirsTheFamilyTierOnly() {
        seedYoungAndGrownUp()
        val moved = starter("laughs", 50, ChannelState.On, dramas)
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(moved), moved))
    }

    @Test
    fun aGrownUpStarterMovedIntoTheTeenBandAirsTheFamilyAndTeenTiers() {
        seedYoungAndGrownUp()
        val moved = starter("laughs", 80, ChannelState.On, dramas)
        assertEquals(setOf(id(1), id(2), id(5)), scheduledPool(lineupOf(moved), moved))
    }

    @Test
    fun theGrownUpLeftoversMovedIntoTheFamilyBandAirsTheFamilyTierWithKidEvidenceOnly() {
        // #1440: a catch-all takes a title only with evidence of who it is for; 1 and 2 are family films, 7 is plain.
        library.seed(
            movie(1, "Drama", "Family", rating = "PG"),
            movie(2, "Drama", "Family", rating = "PG"),
            movie(3, "Drama", rating = "R"),
            movie(4, "Drama", rating = "TV-MA"),
            movie(5, "Drama", rating = "PG-13"),
            movie(6, "Drama", rating = "PG", tags = listOf("nudity")),
            movie(7, "Drama", rating = "PG"),
        )
        val moved = leftovers("odds-and-ends", 60, maxRating = null)
        assertEquals(setOf(id(1), id(2)), scheduledPool(lineupOf(moved), moved))
    }

    @Test
    fun aCustomChannelAtFiftyKeepsNoHiddenFilters() {
        seedYoungAndGrownUp()
        val custom = channel("c2".padEnd(32, '0'), 50, ChannelState.On, ChannelSource.Custom(dramas))
        val all = setOf(id(1), id(2), id(3), id(4), id(5), id(6))
        assertEquals(all, scheduledPool(lineupOf(custom), custom))
    }
}

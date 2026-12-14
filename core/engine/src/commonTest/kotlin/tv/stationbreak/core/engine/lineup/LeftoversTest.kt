// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.KidHold
import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.episode
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.engine.movie
import tv.stationbreak.core.engine.series
import tv.stationbreak.core.engine.snapshot
import tv.stationbreak.core.model.ChannelId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The leftovers pool: the snapshot minus what is claimed, under the same rating ceiling as `PoolEvaluator`. */
class LeftoversTest {
    private val show = idOf(0x10)

    // A kid studio taken from the table, so the cases name no real studio (#1400).
    private val kidStudio = KidHold.KID_STUDIOS.first()

    // Fix round 2 (ADR-0028): with Kids' Odds & Ends off, the grown-up Odds & Ends lifts the grown-up hold only. Under
    // its ceiling an unclaimed Approved movie is still unrated and does not air.
    @Test
    fun theGrownUpLeftoversFallbackStillReadsApprovedAsUnratedUnderACeiling() {
        val source = ChannelSource.Leftovers("odds-and-ends", "G")
        val odds = LineupChannel(ChannelId("odds"), 199, null, null, ChannelState.On, source, 0L)
        val policy = KidStatus.policyAcrossDaysOf(odds, Lineup(SERVER, idOf(0xB0), 1, 0, true, listOf(odds)))
        val kids = listOf("Kids")
        val snap =
            snapshot(
                items =
                    listOf(
                        movie(idOf(1), rating = "Approved", genres = kids),
                        movie(idOf(2), rating = "G", genres = kids),
                    ),
            )
        for (ceiling in listOf("G", "PG")) {
            val pool = Leftovers.pool(snap, emptySet(), ceiling, policy)
            assertEquals(listOf(idOf(2)), pool.items.map { it.id }, ceiling)
        }
    }

    @Test
    fun loneSeriesAirsOnLeftovers() {
        val snap =
            snapshot(
                items = listOf(episode(idOf(1), show), episode(idOf(2), show)),
                series = listOf(series(show)),
            )
        val pool = Leftovers.pool(snap, emptySet(), null, policy = PoolPolicy.Open)
        assertEquals(listOf(idOf(1), idOf(2)), pool.items.map { it.id })
        assertEquals(emptyList(), pool.counts.matchedBySource)
    }

    @Test
    fun claimedItemsAreLeftOut() {
        val snap = snapshot(items = listOf(movie(idOf(1)), movie(idOf(2)), movie(idOf(3))))
        val pool = Leftovers.pool(snap, setOf(idOf(2)), null, policy = PoolPolicy.Open)
        assertEquals(listOf(idOf(1), idOf(3)), pool.items.map { it.id })
    }

    @Test
    fun nothingLeftGivesEmptyPool() {
        val snap = snapshot(items = listOf(movie(idOf(1)), movie(idOf(2))), collectionsSynced = false)
        val pool = Leftovers.pool(snap, setOf(idOf(1), idOf(2)), "PG", policy = PoolPolicy.Open)
        assertEquals(emptyList(), pool.items)
        assertEquals(0, pool.counts.blockedByCeiling)
        assertEquals(false, pool.counts.collectionsSynced)
    }

    @Test
    fun kidsLeftoversAppliesCeiling() {
        val snap =
            snapshot(
                items =
                    listOf(
                        movie(idOf(1), rating = null),
                        movie(idOf(2), rating = "R"),
                        movie(idOf(3), rating = "G"),
                    ),
            )
        val pool = Leftovers.pool(snap, emptySet(), "PG", policy = PoolPolicy.Open)
        assertEquals(listOf(idOf(3)), pool.items.map { it.id })
        assertEquals(2, pool.counts.blockedByCeiling)
    }

    @Test
    fun episodeOfUnknownSeriesBlockedUnderCeiling() {
        val snap = snapshot(items = listOf(episode(idOf(1), show, rating = "G")))
        val under = Leftovers.pool(snap, emptySet(), "PG", policy = PoolPolicy.Open)
        assertEquals(emptyList(), under.items)
        assertEquals(1, under.counts.blockedByCeiling)
        assertEquals(1, under.counts.episodesWithUnknownSeries)
        assertEquals(1, Leftovers.pool(snap, emptySet(), null, policy = PoolPolicy.Open).items.size)
    }

    @Test
    fun aCeilingOffTheLadderIsRefusedLikeThePoolEvaluator() {
        assertFailsWith<IllegalArgumentException> {
            Leftovers.pool(snapshot(), emptySet(), "XX", policy = PoolPolicy.Open)
        }
    }

    @Test
    fun aHeldLeftoversChannelDropsGrownUpItemsAndKeepsKidsItemsUnderTheCeiling() {
        val snap =
            snapshot(
                items =
                    listOf(
                        movie(idOf(1), rating = "G", genres = listOf("Kids")),
                        movie(idOf(2), rating = "G", genres = listOf("Drama")),
                        movie(idOf(3), rating = "TV-PG", genres = listOf("Kids")),
                        movie(idOf(4), rating = "G", genres = listOf("Kids")),
                    ),
            )
        val pool = Leftovers.pool(snap, setOf(idOf(4)), "PG", policy = PoolPolicy.KidsOnly)
        assertEquals(listOf(idOf(1)), pool.items.map { it.id })
        // kid-hold-6: a TV-PG kids film is family, not kids, so it is held out, not blocked.
        assertEquals(2, pool.counts.heldOut)
        assertEquals(0, pool.counts.blockedByCeiling)
        val unheld = Leftovers.pool(snap, setOf(idOf(4)), "PG", policy = PoolPolicy.Open)
        assertEquals(0, unheld.counts.heldOut)
        assertEquals(listOf(idOf(1), idOf(2), idOf(3)), unheld.items.map { it.id })
    }

    @Test
    fun aHeldLeftoversEpisodeOfAnUnknownSeriesIsHeldOutAndNotCountedUnknown() {
        val snap = snapshot(items = listOf(episode(idOf(1), show, rating = "G")))
        val pool = Leftovers.pool(snap, emptySet(), "PG", policy = PoolPolicy.KidsOnly)
        assertEquals(1, pool.counts.heldOut)
        assertEquals(0, pool.counts.episodesWithUnknownSeries)
        assertEquals(0, pool.counts.blockedByCeiling)
    }

    @Test
    fun aGrownUpLeftoversPolicyDropsChildrensRatedItemsAndCountsThemApart() {
        val snap =
            snapshot(
                items =
                    listOf(
                        movie(idOf(1), rating = "TV-Y", genres = listOf("Kids")),
                        movie(idOf(2), rating = "PG"),
                        movie(idOf(3), rating = null, genres = listOf("Drama")),
                    ),
            )
        val pool = Leftovers.pool(snap, emptySet(), null, policy = PoolPolicy.GrownUp)
        assertEquals(listOf(idOf(2), idOf(3)), pool.items.map { it.id })
        assertEquals(1, pool.counts.madeForKidsOut)
        assertEquals(0, pool.counts.heldOut)
    }

    @Test
    fun theGrownUpLeftoversDropsOnlyWhatAKidChannelCouldTake() {
        val snap =
            snapshot(
                items =
                    listOf(
                        movie(idOf(1), rating = "G", studios = listOf(kidStudio)),
                        movie(idOf(2), rating = "PG-13", genres = listOf("Kids")),
                        movie(idOf(3), rating = "G", genres = listOf("Animation", "Family")),
                        movie(idOf(4), rating = "PG", genres = listOf("Family", "Comedy")),
                        movie(idOf(5), rating = "R"),
                    ),
            )
        val pool = Leftovers.pool(snap, emptySet(), null, policy = PoolPolicy.GrownUp)
        assertEquals(listOf(idOf(2), idOf(4), idOf(5)), pool.items.map { it.id })
        assertEquals(2, pool.counts.madeForKidsOut)
    }

    @Test
    fun theGrownUpLeftoversKeepsUnratedAnimatedFamilyAndKidStudioTitlesNoKidChannelCanTake() {
        val animated = listOf("Animation", "Family")
        val snap =
            snapshot(
                items =
                    listOf(
                        movie(idOf(1), rating = null, genres = animated),
                        movie(idOf(2), rating = "NR", genres = animated),
                        movie(idOf(3), rating = "Not Rated", genres = animated),
                        movie(idOf(4), rating = "TV-PG", studios = listOf(kidStudio)),
                        episode(idOf(6), show, rating = "TV-14"),
                        movie(idOf(5), rating = "G", genres = animated),
                    ),
                series = listOf(series(show, rating = "TV-14", studios = listOf(kidStudio))),
            )
        val grownUp = Leftovers.pool(snap, emptySet(), null, policy = PoolPolicy.GrownUp)
        assertEquals(listOf(idOf(1), idOf(2), idOf(3), idOf(4), idOf(6)), grownUp.items.map { it.id })
        assertEquals(1, grownUp.counts.madeForKidsOut)
        val kids = Leftovers.pool(snap, emptySet(), "PG", policy = PoolPolicy.KidsOnly)
        assertEquals(listOf(idOf(5)), kids.items.map { it.id })
    }
}

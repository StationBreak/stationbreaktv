// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.LIB
import tv.stationbreak.core.engine.idOf
import tv.stationbreak.core.engine.series
import tv.stationbreak.core.engine.snapshot
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * #1246: a small library (76 films and 23 episodes of one series, every title invented) fills only a few recipes. The
 * first choice still finalises, with what qualifies and the Odds & Ends switched on, so first setup never ends on an
 * empty guide; a library that grows later is curated again at the boundary.
 */
class SmallLibraryFirstChoiceTest {
    private var next = 0x40000

    private fun film(
        name: String,
        year: Int,
        minutes: Int,
        rating: String,
        vararg genres: String,
    ): RuleItem = item(name, year, minutes, rating, genres.toList(), ScheduleItemKind.Movie, null)

    @Suppress("LongParameterList") // One field per argument, as the snapshot holds it.
    private fun item(
        name: String,
        year: Int,
        minutes: Int,
        rating: String,
        genres: List<String>,
        kind: ScheduleItemKind,
        seriesId: CanonicalId?,
    ): RuleItem =
        RuleItem(
            item =
                ScheduleItem(
                    id = idOf(next++),
                    kind = kind,
                    runtimeMs = minutes * MINUTE_MS,
                    createdAtMs = 0L,
                    deletedAtMs = null,
                    premiereDate = null,
                    productionYear = year,
                    seriesId = seriesId,
                    seasonNumber = seriesId?.let { 1 },
                    episodeNumber = null,
                ),
            libraryId = LIB,
            seasonId = null,
            officialRating = rating,
            genres = genres,
            tags = emptyList(),
            name = name,
        )

    private val show = idOf(0x3FFFF)

    // A year from 1970 to 2029, a decade a step, so no decade recipe fills from the newer films alone.
    private fun spread(n: Int): Int = 1970 + (n % 6) * 10 + n % 10

    // Invented titles throughout, of the shape of a public-domain demo server: mostly old films, few genres deep.
    private fun smallLibrary(extraAction: Int = 0): RuleSnapshot {
        val films =
            List(20) { film("Paper Lanterns ${it + 1}", 1931 + it % 18, 82, "Approved", "Drama") } +
                List(16) { film("Sunday Hat ${it + 1}", 1952 + it % 16, 88, "Approved", "Comedy") } +
                List(12) { film("Back Alley Ledger ${it + 1}", spread(it), 84, "R", "Crime") } +
                List(8) { film("Trench Lamp ${it + 1}", spread(it + 3), 96, "R", "War") } +
                List(10 + extraAction) { film("Iron Bridge ${it + 1}", spread(it + 1), 68, "PG-13", "Action") } +
                List(9) { film("Porch Swing ${it + 1}", spread(it + 2), 56, "PG-13", "Romance") } +
                film("The Wobbly Kite", 2011, 15, "G", "Comedy")
        val episodes =
            List(23) {
                item("Hollow Creek ${it + 1}", 1958, 25, "TV-G", listOf("Comedy"), ScheduleItemKind.Episode, show)
            }
        val hollowCreek = series(show, rating = "TV-G", genres = listOf("Comedy"))
        return snapshot(items = films + episodes, series = listOf(hollowCreek))
    }

    private val noon = DAY_MS * 400 + DAY_MS / 2
    private val boundary = nextDayStart(noon)

    private fun first(library: RuleSnapshot = smallLibrary()): Lineup =
        planOf(null, library, StarterCatalog, nowMs = noon, boundaryMs = boundary)

    private fun Lineup.onStarters(): List<LineupChannel> =
        channels.filter { it.state == ChannelState.On && it.source is ChannelSource.Starter }

    @Test
    fun theFirstChoiceOfASmallLibraryFinalisesWithChannelsOn() {
        val lineup = first()
        val starters = lineup.onStarters()
        assertTrue(lineup.finalised, "the first choice finalises (starters on: ${starters.size})")
        assertTrue(starters.size in 1 until PLENTY, "a few recipes qualify: ${starters.map { it.id.value }}")
        val leftovers = StarterCatalog.leftovers.map { it.key }.toSet()
        assertTrue(lineup.onKeys().containsAll(leftovers), "every Odds & Ends channel is on: ${lineup.onKeys()}")
    }

    @Test
    fun theBandsHoldOnASmallLibrary() {
        val lineup = first()
        for (channel in lineup.onStarters()) {
            val recipe = checkNotNull(StarterCatalog.recipes.firstOrNull { it.key == channel.starter.recipeKey })
            assertEquals(recipe.band, Band.of(checkNotNull(channel.number)), "${channel.id.value} is in its band")
        }
        assertEquals(199, lineup.channel("odds-and-ends").number, "the grown-up leftovers stay at 199")
    }

    @Test
    fun aSmallLibraryThatGrowsIsCuratedAgainFromTheBoundary() {
        val lineup = first()
        assertFalse(lineup.onKeys().contains("big-rumble"), "Big Rumble is a near miss at first")

        val grown =
            planOf(lineup, smallLibrary(extraAction = 20), StarterCatalog, nowMs = noon + 1, boundaryMs = boundary)
        val rumble = grown.channel("big-rumble")
        assertEquals(ChannelState.On, rumble.state, "the selection picks it once it fills")
        assertEquals(boundary, rumble.onSinceMs, "from the boundary, so today's schedule does not change")
    }

    @Test
    fun aLibraryWithNoItemsYetStillWaits() {
        val lineup = first(snapshot())
        assertFalse(lineup.finalised, "an empty snapshot is a library not synced yet")
        assertTrue(lineup.channels.none { it.state == ChannelState.On })
    }

    private companion object {
        const val MINUTE_MS = 60_000L

        // The old threshold: a library this small qualifies fewer recipes than this.
        const val PLENTY = 5
    }
}

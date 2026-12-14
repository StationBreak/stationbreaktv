// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.LeftoversRecipe
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.engine.lineup.StarterCatalogView
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private typealias Aired = Map<String, Set<CanonicalId>>

/**
 * #1440 (c) over the whole day build: a family-legal title with kid evidence that airs on 100+ channels only moves to
 * the catch-all, and only when the catch-all really airs it. A title a hidden or opt-in channel withholds, or one a
 * hidden catch-all would take, stays where it was: it never airs nowhere (as on main).
 */
class ReleasedTitlesDaysTest {
    private val noon = NOON.toEpochMilliseconds()

    // The test catalog with Kids' Odds & Ends 66 (a family catch-all, as shipped) and Odds & Ends 199 for leftovers.
    private val catalog =
        object : StarterCatalogView by TestCatalog {
            override val leftovers =
                listOf(
                    LeftoversRecipe("family-odds-and-ends", "Kids' Odds", "Kids' rest.", 66, "PG"),
                    LeftoversRecipe("odds-and-ends", "Odds", "The rest.", 199, null),
                )
        }
    private val days = LineupDays(catalog)
    private val family = id(1)
    private val plain = id(2)
    private val crime = id(3)
    private val familyOdds = LineupIds.leftovers("family-odds-and-ends").value
    private val odds = LineupIds.leftovers("odds-and-ends").value
    private val laughs = LineupIds.starter("laughs").value

    // A PG family comedy (kid evidence), a plain PG comedy (none) and a crime film that is no one's concern.
    private fun library(familyTags: List<String> = emptyList()): List<RuleItem> =
        listOf(
            movie(1, "Comedy", "Family", "Western", rating = "PG", tags = familyTags),
            movie(2, "Comedy", rating = "PG"),
            movie(3, "Crime", rating = "R"),
        )

    private fun lineup(
        familyOddsState: ChannelState = ChannelState.On,
        oddsState: ChannelState = ChannelState.On,
        westernsState: ChannelState? = null,
    ): Lineup {
        val channels =
            listOfNotNull(
                starter("laughs", 110, ChannelState.On, programmed("Laughs", Source.Genre("Comedy"))),
                starter("whodunit", 210, ChannelState.On, programmed("Whodunit", Source.Genre("Crime"))),
                westernsState?.let { starter("westerns", 220, it, programmed("Westerns", Source.Genre("Western"))) },
                leftovers("family-odds-and-ends", 66, "PG", familyOddsState),
                leftovers("odds-and-ends", 199, null, oddsState),
            )
        return lineupOf(*channels.toTypedArray())
    }

    private fun build(
        lineup: Lineup,
        items: List<RuleItem>,
    ): Aired {
        val scheduled = days.scheduled(lineup, noon, null)
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), items, emptyMap(), emptyMap(), collectionsSynced = true)
            }
        return days.days(lineup, scheduled, snapshots).associate { it.channel.id.value to it.ids() }
    }

    private fun Aired.airing(title: CanonicalId): Set<String> = filterValues { title in it }.keys

    @Test
    fun inThePlainCaseTheTitleMovesToTheCatchAllAndTheOthersStay() {
        val aired = build(lineup(), library())
        assertEquals(setOf(familyOdds), aired.airing(family), "a move, not a copy")
        assertEquals(setOf(laughs), aired.airing(plain), "no evidence: it stays")
    }

    @Test
    fun aTitleInAHiddenChannelsPoolStaysAndAirsSomewhere() {
        val aired = build(lineup(westernsState = ChannelState.UserHidden), library())
        assertEquals(setOf(laughs), aired.airing(family), "the hidden channel withholds it from every leftovers")
    }

    @Test
    fun aTitleInAnOptInRecipesPoolStaysAndAirsSomewhere() {
        val aired = build(lineup(), library(familyTags = listOf("late")))
        assertEquals(setOf(laughs), aired.airing(family), "after-hours (opt-in, tag late) withholds it")
    }

    @Test
    fun aHiddenCatchAllLeavesTheTitleWhereItWas() {
        val hidden = build(lineup(familyOddsState = ChannelState.UserHidden), library())
        assertEquals(setOf(laughs), hidden.airing(family), "the hidden 66 would take it first and air it nowhere")
        val bothHidden = build(lineup(ChannelState.UserHidden, ChannelState.UserHidden), library())
        assertEquals(setOf(laughs), bothHidden.airing(family))
    }

    @Test
    fun aCatchAllOnTheShelfFallsThroughToTheNextLeftoversThatAirsIt() {
        val aired = build(lineup(familyOddsState = ChannelState.Shelf), library())
        assertEquals(setOf(odds), aired.airing(family), "Odds & Ends takes it: it airs, once")
    }

    @Test
    fun noCatchAllOnAtAllLeavesTheTitleWhereItWas() {
        val aired = build(lineup(familyOddsState = ChannelState.Shelf, oddsState = ChannelState.UserHidden), library())
        assertEquals(setOf(laughs), aired.airing(family))
        assertFalse(aired.airing(plain).isEmpty())
        assertTrue(aired.getValue(laughs).isNotEmpty())
    }

    @Test
    fun aRepairNeverCopiesAReleasedTitleBackOntoItsHundredsChannel() {
        val lineup = lineup()
        val scheduled = days.scheduled(lineup, noon, null)
        val s = scheduled.single { it.channel.id.value == laughs }
        val snapshot =
            RuleSnapshot(s.cutoffMs, setOf(LIBRARY_ID), library(), emptyMap(), emptyMap(), collectionsSynced = true)
        val built = days.days(lineup, scheduled, mapOf(s.cutoffMs to snapshot))
        val item = built.single { it.channel.id.value == familyOdds }.pool.single { it.groupId == family }
        val homes = checkNotNull(days.homesFor(lineup, s, snapshot))
        assertTrue(homes.isReleased(family), "the catch-up released it")

        val none = emptySet<CanonicalId>()
        val pool = days.tailPoolOf(s, emptyList(), none, listOf(item), homes, none, none)

        assertEquals(emptyList(), pool, "released: not repaired onto its home")
    }
}

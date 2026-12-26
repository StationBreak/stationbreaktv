// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.EditOutcome
import tv.stationbreak.core.engine.lineup.LeftoversRecipe
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.LineupEdit
import tv.stationbreak.core.engine.lineup.LineupEdits
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.engine.lineup.StarterCatalogView
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private typealias Aired = Map<String, Set<CanonicalId>>

/**
 * #1440 (c) over the whole day build: a family-legal title with kid evidence that airs on 100+ channels only moves to
 * the catch-all, and only when the catch-all really airs it. A title a hidden or opt-in channel withholds, or one a
 * hidden catch-all would take, stays where it was: it never airs nowhere (as on main).
 */
class ReleasedTitlesDaysTest {
    private val noon = NOON.toEpochMilliseconds()
    private val hourMs = 3_600_000L

    // The test catalog with Kids' Odds & Ends 66 (a family catch-all, as shipped) and Odds & Ends 199 for leftovers.
    private val catalog =
        object : StarterCatalogView by TestCatalog {
            override val leftovers =
                listOf(
                    LeftoversRecipe("family-odds-and-ends", "Kids' Odds", "Kids' rest.", 66, "PG"),
                    LeftoversRecipe("teen-odds-and-ends", "Teens' Odds", "Teens' rest.", 99, "TV-14"),
                    LeftoversRecipe("odds-and-ends", "Odds", "The rest.", 199, null),
                )
        }
    private val days = LineupDays(catalog, fillersOn = { true })
    private val family = id(1)
    private val plain = id(2)
    private val familyOdds = LineupIds.leftovers("family-odds-and-ends").value
    private val odds = LineupIds.leftovers("odds-and-ends").value
    private val teenOdds = LineupIds.leftovers("teen-odds-and-ends").value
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

    // A viewer who moves a built-in channel into a young band lowers its ceiling (the band's: Family PG, Teen TV-14),
    // whatever its recipe says: a Teens' or Odds & Ends channel at 34-66 is a strict Family catch-all.
    private fun LineupChannel.movedTo(number: Int) = copy(numberOverride = number)

    private val family66 = leftovers("family-odds-and-ends", 66, "PG")
    private val odds199 = leftovers("odds-and-ends", 199, null)

    private val laughsChannel = starter("laughs", 110, ChannelState.On, programmed("Laughs", Source.Genre("Comedy")))

    // A PG-13 comedy with a teen tag (teen tier, teen evidence only), and a PG one (family tier, teen evidence only).
    private val teenTierTeenTag = id(4)
    private val familyTierTeenTag = id(5)

    private fun teenLibrary(): List<RuleItem> =
        library() +
            listOf(
                movie(4, "Comedy", rating = "PG-13", tags = listOf("teenager")),
                movie(5, "Comedy", rating = "PG", tags = listOf("teenager")),
            )

    @Test
    fun aUserLoweredOddsAndEndsCeilingMakesItAStrictFamilyCatchAllThatClaimsBeforeThe66() {
        val unmoved =
            build(
                lineupOf(laughsChannel, family66, odds199),
                teenLibrary(),
            )
        assertEquals(setOf(familyOdds), unmoved.airing(family), "the 66 takes the kid evidence")
        assertEquals(setOf(odds), unmoved.airing(teenTierTeenTag), "the 66 drops a teen tier title: Odds takes it")

        val lowered = build(lineupOf(laughsChannel, family66, odds199.movedTo(60)), teenLibrary())
        assertEquals(setOf(odds), lowered.airing(family), "ceilinged, numbered first: the lowered Odds claims it")
        assertEquals(setOf(laughs), lowered.airing(teenTierTeenTag), "no strict Family catch-all takes it: it stays")
    }

    @Test
    fun aUserLoweredTeensCeilingTakesKidEvidenceOnlyAndTheTeenTagGoesToTheNextTakerOrStays() {
        val teen = leftovers("teen-odds-and-ends", 99, "TV-14")
        val shipped = build(lineupOf(laughsChannel, family66, teen), teenLibrary())
        assertEquals(setOf(teenOdds), shipped.airing(familyTierTeenTag), "the 99 takes a teen tag the 66 does not")
        assertEquals(setOf(teenOdds), shipped.airing(teenTierTeenTag))

        val lowered = lineupOf(laughsChannel, family66, teen.movedTo(50))
        val stays = build(lowered, teenLibrary()).airing(familyTierTeenTag)
        assertEquals(setOf(laughs), stays, "nobody takes it: it stays")
        val withOdds = lineupOf(laughsChannel, family66, teen.movedTo(50), odds199)
        assertEquals(setOf(odds), build(withOdds, teenLibrary()).airing(familyTierTeenTag), "Odds takes it")
        assertEquals(setOf(teenOdds), build(lowered, teenLibrary()).airing(family), "kid evidence: the 50 claims first")
    }

    @Test
    fun aCatchAllThatStartsLaterIsNoStepToday() {
        val dayEndMs = NOON.toEpochMilliseconds() + 18 * hourMs
        val laterOn = family66.copy(onSinceMs = dayEndMs)
        val later = build(lineupOf(laughsChannel, laterOn, odds199), library())
        assertEquals(setOf(odds), later.airing(family), "the 66 starts at the boundary: Odds takes it today")

        val sinceNoon = laterOn.copy(onSinceMs = NOON.toEpochMilliseconds())
        val started = build(lineupOf(laughsChannel, sinceNoon, odds199), library())
        assertEquals(setOf(familyOdds), started.airing(family), "switched on in the middle of the day: it airs today")
    }

    @Test
    fun aCustomChannelThatClaimsATitleKeepsItOffTheCatchAll() {
        val mine = ChannelSource.Custom(rules("Mine", Source.Genre("Family")))
        val custom = channel("custom-1", 600, ChannelState.On, mine)
        val aired = build(lineupOf(laughsChannel, custom, family66), library())
        assertEquals(setOf("custom-1"), aired.airing(family))
    }

    @Test
    fun aHundredsChannelSwitchedOnMidDayDoesNotAirAReleasedTitleAsAGuest() {
        val westerns = starter("westerns", 220, ChannelState.Shelf, programmed("Westerns", Source.Genre("Western")))
        val items = library() + movie(7, "Western", rating = "R")
        val shelved = lineupOf(laughsChannel, westerns, family66)
        // The viewer switches the westerns on in the middle of the day: it is no member of the day's frozen basis.
        val switched = LineupEdits.apply(shelved, LineupEdit.SwitchOn(westerns.id), noon, noon + 18 * hourMs, catalog)
        val lineup = assertIs<EditOutcome.Applied>(switched).lineup
        val aired = build(lineup, items)
        assertEquals(setOf(familyOdds), aired.airing(family), "released: not a guest of the western channel either")
        assertEquals(setOf(LineupIds.starter("westerns").value), aired.airing(id(7)), "its own title airs there")
    }

    @Test
    fun theAdmittedBuildGivesTheHomesAFreshCurationOfTheSameSnapshotGives() {
        val lineup = lineup()
        val scheduled = days.scheduled(lineup, noon, null)
        val snapshot =
            RuleSnapshot(noon, setOf(LIBRARY_ID), library(), emptyMap(), emptyMap(), collectionsSynced = true)
        val snapshots = mapOf(scheduled.first().cutoffMs to snapshot)
        val admitted = days.admitted(lineup, scheduled, snapshots, snapshots, setOf(ItemId(LIBRARY_ID.value)))

        val curated = scheduled.filter { it.curation != null }
        assertTrue(curated.isNotEmpty(), "the fixture has curated days")
        for (s in curated) {
            val homes = checkNotNull(admitted.homes(s))
            val fresh = checkNotNull(days.homesFor(lineup, s, snapshot))
            for (title in listOf(family, plain, id(3))) {
                assertEquals(fresh.homeOf(title), homes.homeOf(title), "home of $title on ${s.channel.id}")
                assertEquals(fresh.isReleased(title), homes.isReleased(title), "released $title on ${s.channel.id}")
            }
            assertSame(homes, admitted.homes(s), "curated once: the same answer the second time")
        }
        scheduled.filter { it.curation == null }.forEach { assertNull(admitted.homes(it)) }
    }

    @Test
    fun anUnreleasedTitleIsStillRepairedOntoItsHomeChannel() {
        val lineup = lineup()
        val scheduled = days.scheduled(lineup, noon, null)
        val s = scheduled.single { it.channel.id.value == laughs }
        val snapshot =
            RuleSnapshot(s.cutoffMs, setOf(LIBRARY_ID), library(), emptyMap(), emptyMap(), collectionsSynced = true)
        val built = days.days(lineup, scheduled, mapOf(s.cutoffMs to snapshot))
        val item = built.single { it.channel.id.value == laughs }.pool.single { it.groupId == plain }
        val homes = checkNotNull(days.homesFor(lineup, s, snapshot))
        assertFalse(homes.isReleased(plain), "no evidence: it was not released")
        assertEquals(s.channel.id, homes.homeOf(plain))

        val none = emptySet<CanonicalId>()
        val pool = days.tailPoolOf(s, emptyList(), none, listOf(item), homes, none, none)

        assertEquals(listOf(item), pool, "not released: repaired onto its home")
    }

    // The day's input is what lets a built day be kept: it must move with everything the catch-up reads.
    @Test
    fun aCuratedDaysInputMovesWithTheLeftoversTheCatchUpReads() {
        fun laughsInput(lineup: Lineup) =
            days.dayInputsOf(lineup, days.scheduled(lineup, noon, null), noon, null).getValue(laughsChannel.id)

        val base = laughsInput(lineupOf(laughsChannel, family66, odds199))
        assertEquals(base, laughsInput(lineupOf(laughsChannel, family66, odds199)), "the same lineup: the same input")

        val dayEndMs = NOON.toEpochMilliseconds() + 18 * hourMs
        val changes =
            mapOf(
                "the 66 hidden" to listOf(family66.copy(state = ChannelState.UserHidden), odds199),
                "the 66 starting at the boundary" to listOf(family66.copy(onSinceMs = dayEndMs), odds199),
                "the 66 on the shelf" to listOf(family66.copy(state = ChannelState.Shelf), odds199),
                "Odds & Ends lowered to the Family band" to listOf(family66, odds199.movedTo(60)),
                "Odds & Ends hidden" to listOf(family66, odds199.copy(state = ChannelState.UserHidden)),
            )
        for ((change, channels) in changes) {
            assertNotEquals(base, laughsInput(lineupOf(laughsChannel, *channels.toTypedArray())), change)
        }
    }

    // #1444: a strict catch-all emptied by its evidence test has its own reason; only the label differs, never the day.
    private fun dayOfChannel(
        lineup: Lineup,
        items: List<RuleItem>,
        channel: String,
    ): ChannelDay {
        val scheduled = days.scheduled(lineup, noon, null)
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), items, emptyMap(), emptyMap(), collectionsSynced = true)
            }
        return days.days(lineup, scheduled, snapshots).single { it.channel.id.value == channel }
    }

    // One PG documentary with no kid or teen evidence, which no starter claims.
    private val noEvidence = listOf(movie(7, "Documentary", rating = "PG"))

    @Test
    fun anEmptiedStrictCatchAllIsHiddenAsNoTitleSaysWhoItIsFor_andNothingAirsOnIt() {
        val teen = leftovers("teen-odds-and-ends", 99, "TV-14")
        val strict =
            mapOf(
                familyOdds to lineupOf(laughsChannel, family66),
                teenOdds to lineupOf(laughsChannel, teen),
                odds to lineupOf(laughsChannel, odds199.movedTo(60)),
            )
        for ((channel, lineup) in strict) {
            val day = dayOfChannel(lineup, noEvidence, channel)
            assertEquals(HiddenReason.NoTitleSaysWhoItIsFor, day.hidden, channel)
            assertEquals(emptySet(), day.ids(), "$channel airs nothing, as before")
        }
    }

    @Test
    fun aCatchAllThatIsNotStrictStillAirsTheTitleWithNoEvidence() {
        val day = dayOfChannel(lineupOf(laughsChannel, family66, odds199), noEvidence, odds)
        assertNull(day.hidden)
        assertEquals(setOf(id(7)), day.ids(), "Odds & Ends takes it, with the 66 as it was")
    }
}

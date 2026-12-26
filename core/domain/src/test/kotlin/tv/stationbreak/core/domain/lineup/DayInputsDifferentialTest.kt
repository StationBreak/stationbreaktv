// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.serialization.json.JsonPrimitive
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.CurationBasis
import tv.stationbreak.core.engine.lineup.EditOutcome
import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupEdit
import tv.stationbreak.core.engine.lineup.LineupEdits
import tv.stationbreak.core.engine.lineup.LineupIds
import tv.stationbreak.core.engine.lineup.ShelfReason
import tv.stationbreak.core.engine.lineup.StarterCatalogView
import tv.stationbreak.core.engine.lineup.ViewerChoice
import tv.stationbreak.core.engine.lineup.curation.Curation
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.RuleCollection
import tv.stationbreak.core.model.RuleSnapshot
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.rules.ChannelRules
import tv.stationbreak.core.rules.Filters
import tv.stationbreak.core.rules.Ordering
import tv.stationbreak.core.rules.OrderingCaps
import tv.stationbreak.core.rules.Source
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * The days' key is complete (spec 21): any two lineups that every edit can reach and whose [LineupDays.inputsOf] are
 * equal give the same day for every channel: the same pool, empty reason, settings and ceiling. The key is a list kept
 * by hand; this is what catches a lineup read the build gained and the key did not.
 */
class DayInputsDifferentialTest {
    private val days = LineupDays(TestCatalog, fillersOn = { true })

    // Beside the filling library, items the holds and ceilings tell apart: animation not made for kids, a kids'
    // title on a children's rating, and grown-up ratings the kids' ceiling blocks.
    private val boxSet = id(900)
    private val boxSetFilms = (810..812).map { movie(it, "Drama", rating = "G") }

    private val items =
        fillingLibrary() +
            listOf(
                movie(800, "Animation", rating = "PG"),
                movie(801, "Comedy", rating = "G"),
                movie(802, "Animation", rating = "G"),
                movie(803, "Animation", "Kids", rating = "TV-Y"),
                movie(804, "Animation", "Kids", rating = "PG-13"),
            ) + boxSetFilms

    private fun custom(
        id: String,
        number: Int?,
        state: ChannelState,
        vararg sources: Source,
    ) = channel(id, number, state, ChannelSource.Custom(rules(id, *sources)))

    // Rules of version 2: a rotation with caps and a collection source, and a channel with filters.
    private fun v2(
        id: String,
        ordering: Ordering?,
        filters: Filters?,
        vararg sources: Source,
    ) = ChannelRules(
        2,
        id,
        Seed(id.hashCode().toULong()),
        sources.toList(),
        null,
        null,
        ordering,
        timing(),
        null,
        filters,
    )

    private val years = Filters(null, 1990, 2010, null, null, null)

    private fun rotation(
        id: String,
        number: Int?,
        state: ChannelState,
        caps: OrderingCaps?,
        filters: Filters?,
    ) = channel(
        id,
        number,
        state,
        ChannelSource.Custom(v2(id, Ordering(OrderingMode.Rotation, caps), filters, Source.Collection(boxSet))),
    )

    // Version 2 channels: plain, capped and filtered rotations (one in the Kids band, one hidden, one on the shelf).
    private val v2Fixture =
        lineupOf(
            rotation("custom-1", 600, ChannelState.On, null, null),
            rotation("custom-2", 610, ChannelState.On, OrderingCaps(series = 2, film = 2), null),
            rotation("custom-3", 620, ChannelState.On, null, years),
            rotation("custom-4", 50, ChannelState.On, OrderingCaps(series = null, film = 3), years),
            rotation("custom-5", 630, ChannelState.UserHidden, OrderingCaps(series = 1, film = 1), null),
            rotation("custom-6", null, ChannelState.Shelf, null, null),
            leftovers("kids-odds-and-ends", 99, "PG"),
            leftovers("odds-and-ends", 199, null),
        )

    private val programmedToons = programmed("Toons", Source.Genre("Animation")).copy(maxRating = "G")
    private val programmedWhodunit = programmed("Whodunit", Source.Genre("Crime"), Source.Genre("Comedy"))

    private val fixtures: List<Lineup> =
        listOf(
            lineupOf(
                starter("toons", 10, ChannelState.On, rules("Toons", Source.Genre("Animation"), maxRating = "G")),
                starter("laughs", 110, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))),
                starter("whodunit", 210, ChannelState.On, rules("Whodunit", Source.Genre("Crime"))),
                starter("frights", 310, ChannelState.UserHidden, rules("Frights", Source.Genre("Horror"))),
                starter("westerns", 220, ChannelState.Shelf, rules("Westerns", Source.Genre("Western"))),
                starter("after-hours", 590, ChannelState.Shelf, rules("After Hours", Source.Tag("late"))),
                leftovers("kids-odds-and-ends", 99, "PG"),
                leftovers("odds-and-ends", 199, null),
                // A retired leftovers key: a second open leftovers channel, so the claim order turns on the numbers.
                leftovers("retired-odds", 299, null),
            ),
            lineupOf(
                starter("toons", 10, ChannelState.On, rules("Toons", Source.Genre("Animation"), maxRating = "G")),
                custom("custom-1", 50, ChannelState.On, Source.Genre("Animation")),
                custom("custom-2", 600, ChannelState.On, Source.Genre("Comedy"), Source.Genre("Animation")),
                custom("custom-3", 610, ChannelState.UserHidden, Source.Genre("Science Fiction")),
                custom("custom-4", null, ChannelState.Shelf, Source.Genre("Crime")),
                leftovers("kids-odds-and-ends", 99, "PG"),
                leftovers("odds-and-ends", 199, null, ChannelState.UserHidden),
            ),
            v2Fixture,
            // Programmed starters (spec 23): their days are curated together, so an edit of one can move another.
            lineupOf(
                starter("toons", 10, ChannelState.On, programmedToons),
                starter("laughs", 110, ChannelState.On, programmed("Laughs", Source.Genre("Comedy"))),
                starter("whodunit", 210, ChannelState.On, programmedWhodunit),
                starter("westerns", 220, ChannelState.Shelf, programmed("Westerns", Source.Genre("Western"))),
                starter("frights", 310, ChannelState.UserHidden, programmed("Frights", Source.Genre("Horror"))),
                leftovers("kids-odds-and-ends", 99, "PG"),
                leftovers("odds-and-ends", 199, null),
            ),
        )

    private val numbers = listOf(5, 50, 98, 99, 100, 120, 150, 199, 210, 250, 600, 999)

    // One of each kind of edit, listed by hand. [expand] is a `when` with no `else`, so a new kind fails to compile
    // there until its edits are written; it must also be added here, or the key check never tries it.
    private val kinds: List<LineupEdit> =
        listOf(
            LineupEdit.UseMyCollections(true),
            LineupEdit.AcknowledgeMoved,
            LineupEdit.SwitchOn(ChannelId("kind")),
            LineupEdit.SwitchOff(ChannelId("kind")),
            LineupEdit.SetNumber(ChannelId("kind"), 1),
            LineupEdit.ClearNumber(ChannelId("kind")),
            LineupEdit.AddCustom(ChannelId("kind"), rules("kind", Source.Genre("Comedy")), null, null, null),
            LineupEdit.ReplaceCustom(ChannelId("kind"), rules("kind", Source.Genre("Comedy")), null, null, null),
            LineupEdit.Reseed(ChannelId("kind"), Seed(1UL)),
            LineupEdit.RemoveCustom(ChannelId("kind")),
        )

    /** Every edit of every kind, for every channel, that the lineup lets through. */
    private fun editsOf(lineup: Lineup): List<LineupEdit> = kinds.flatMap { expand(lineup, it) }

    private fun expand(
        lineup: Lineup,
        kind: LineupEdit,
    ): List<LineupEdit> {
        val holders = lineup.channels.mapNotNull { it.number?.let { n -> n to it.id } }
        val own = lineup.channels.filter { it.source is ChannelSource.Custom }
        return when (kind) {
            is LineupEdit.UseMyCollections -> {
                listOf(true, false).map { LineupEdit.UseMyCollections(it) }
            }

            is LineupEdit.AcknowledgeMoved -> {
                listOf(kind)
            }

            is LineupEdit.SwitchOn -> {
                lineup.channels.map { LineupEdit.SwitchOn(it.id, confirmedOptIn = true) }
            }

            is LineupEdit.SwitchOff -> {
                lineup.channels.map { LineupEdit.SwitchOff(it.id) }
            }

            is LineupEdit.SetNumber -> {
                lineup.channels.flatMap { channel ->
                    numbers.map { LineupEdit.SetNumber(channel.id, it) } +
                        holders.filter { it.second != channel.id }.map { (n, holder) ->
                            LineupEdit.SetNumber(channel.id, n, swapWith = holder)
                        }
                }
            }

            is LineupEdit.ClearNumber -> {
                lineup.channels.flatMap { channel ->
                    listOf(LineupEdit.ClearNumber(channel.id)) +
                        holders.filter { it.second != channel.id }.map { (_, holder) ->
                            LineupEdit.ClearNumber(channel.id, swapWith = holder)
                        }
                }
            }

            is LineupEdit.AddCustom -> {
                own.take(1).flatMap { channel ->
                    val rules = (channel.source as ChannelSource.Custom).rules
                    listOf(null, 650).map { LineupEdit.AddCustom(ChannelId("added"), rules, it, null, null) }
                }
            }

            is LineupEdit.ReplaceCustom -> {
                own.flatMap { channel ->
                    val rules = (channel.source as ChannelSource.Custom).rules
                    numbers.map { LineupEdit.ReplaceCustom(channel.id, rules, it, null, null) }
                }
            }

            is LineupEdit.Reseed -> {
                own.map { LineupEdit.Reseed(it.id, Seed(99UL)) }
            }

            is LineupEdit.RemoveCustom -> {
                own.map { LineupEdit.RemoveCustom(it.id) }
            }
        }
    }

    private fun applied(
        lineup: Lineup,
        edit: LineupEdit,
    ): Lineup? {
        val now = NOON.toEpochMilliseconds()
        val outcome = LineupEdits.apply(lineup, edit, now, now + 86_400_000L, TestCatalog)
        return (outcome as? EditOutcome.Applied)?.lineup
    }

    private fun reachable(): List<Lineup> {
        val out = ArrayList<Lineup>()
        for (fixture in fixtures) {
            out += fixture
            // Each edit once.
            for (edit in editsOf(fixture)) {
                val once = applied(fixture, edit) ?: continue
                out += once
            }
            // A few generated sequences.
            val random = Random(fixture.channels.size)
            repeat(SEQUENCES) {
                var lineup = fixture
                repeat(STEPS) {
                    val edits = editsOf(lineup)
                    lineup = applied(lineup, edits[random.nextInt(edits.size)]) ?: lineup
                    out += lineup
                }
            }
        }
        return out
    }

    private val collections =
        boxSetFilms.map { it.item.id }.toSet().let { films ->
            mapOf(boxSet to RuleCollection(boxSet, films, emptySet(), emptySet(), emptySet()))
        }

    private fun describe(lineup: Lineup): Map<String, String> {
        val at = NOON.toEpochMilliseconds()
        val scheduled = days.scheduled(lineup, at, null)
        val snapshots =
            scheduled.map { it.cutoffMs }.distinct().associateWith {
                RuleSnapshot(it, setOf(LIBRARY_ID), items, emptyMap(), collections, collectionsSynced = true)
            }
        return days.days(lineup, scheduled, snapshots).associate { day ->
            day.channel.id.value to
                "pool=${day.pool.map { it.id.value }} hidden=${day.hidden} settings=${day.settings} " +
                "n=${day.n} ceiling=${day.ceilingRank} films=${day.films.entries} weights=${day.weights.entries}"
        }
    }

    @Test
    fun lineupsWithTheSameInputsHaveTheSameDays() {
        val mapped = describe(v2Fixture).values.any { "films=[(" in it }
        assertTrue(mapped, "a day of the fixtures has a map to compare")
        val groups = reachable().groupBy { days.inputsOf(it, null) }
        var compared = 0
        for ((_, lineups) in groups) {
            val distinct = lineups.distinct()
            if (distinct.size < 2) continue
            val first = describe(distinct.first())
            for (other in distinct.drop(1)) {
                assertEquals(first, describe(other), "same inputs, other days:\n${distinct.first()}\n$other")
                compared++
            }
        }
        assertTrue(compared >= MIN_COMPARED, "only $compared pairs shared inputs: the test would prove little")
        assertTrue(groups.size >= MIN_GROUPS, "only ${groups.size} distinct inputs: the edits change too little")
    }

    private fun digest(lineup: Lineup) = days.inputsOf(lineup, null)

    @Test
    fun householdBasisLeavesAtAndPreviousRulesChangeTheDigest() {
        val lineup = fixtures.first()
        val base = digest(lineup)
        assertNotEquals(base, digest(lineup.copy(useMyCollections = !lineup.useMyCollections)), "household")
        assertNotEquals(base, days.inputsOf(lineup, null, 5_000L), "move marker")
        val basis = lineup.copy(curationBasis = CurationBasis(5_000L, setOf(LineupIds.starter("laughs")), true))
        assertNotEquals(base, digest(basis), "basis")
        assertNotEquals(digest(basis), digest(lineup.copy(curationBasis = CurationBasis(6_000L, emptySet(), true))))
        val id = LineupIds.starter("laughs")
        val leaving =
            lineup.copy(channels = lineup.channels.map { if (it.id == id) it.copy(leavesAtMs = 9_000L) else it })
        assertNotEquals(base, digest(leaving), "leavesAt")
        val previous =
            lineup.copy(
                channels =
                    lineup.channels.map {
                        val source = it.source
                        if (it.id == id && source is ChannelSource.Starter) {
                            it.copy(source = source.withPrevious(rules("Old", Source.Genre("Crime")), 9_000L))
                        } else {
                            it
                        }
                    },
            )
        assertNotEquals(base, digest(previous), "previous rules")
    }

    @Test
    fun catalogAndCurationVersionsAreInTheDigest() {
        val lineup = fixtures.last()
        val inputs = days.inputsJsonOf(lineup, null)
        assertEquals(JsonPrimitive(TestCatalog.version), inputs["catalog"])
        assertEquals(JsonPrimitive(Curation.VERSION_NAME), inputs["curation"])
        val newer =
            object : StarterCatalogView by TestCatalog {
                override val version: Int = TestCatalog.version + 1
            }
        assertNotEquals(digest(lineup), LineupDays(newer, fillersOn = { true }).inputsOf(lineup, null))
        assertTrue(describe(lineup).values.any { "weights=[(" in it }, "a curated day has weights to compare")
    }

    // The mark is not a day input: no day depends on it (it changes no on-set by itself), so neither Touched nor Added
    // discards built days.
    @Test
    fun viewerChoiceAndShelfReasonDoNot() {
        val lineup = fixtures.first()
        val id = LineupIds.starter("westerns")
        for (choice in listOf(ViewerChoice.Touched, ViewerChoice.Added)) {
            val marked =
                lineup.copy(
                    channels =
                        lineup.channels.map {
                            if (it.id == id) it.copy(viewerChoice = choice, shelfReason = ShelfReason.TooThin) else it
                        },
                )
            assertEquals(digest(lineup), digest(marked), "$choice")
        }
        assertEquals(digest(lineup), digest(lineup.copy(viewerChoicesKnown = false)))
    }

    private companion object {
        const val SEQUENCES = 8
        const val STEPS = 6
        const val MIN_COMPARED = 20
        const val MIN_GROUPS = 10
    }
}

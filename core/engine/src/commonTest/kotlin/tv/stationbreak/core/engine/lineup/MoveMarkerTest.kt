// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** The move marker (ADR-0034): custom channels and edited starters move to format 6 for days after it. */
class MoveMarkerTest {
    private val base = TestCatalog(listOf("alpha", "bravo").mapIndexed { i, k -> recipeOf(k, 110 + i * 10) })
    private val planned: Lineup = planOf(null, libraryOf(base.recipes.associate { it.key to QUALIFYING_ITEMS }), base)

    // Days start at 06:00 at offset 0.
    private val hour = 3_600_000L
    private val firstStart = 16 * hour
    private val nextDayStart = 30 * hour

    private fun atVersion(version: Int) =
        planned
            .channel("alpha")
            .starter.rules
            .copy(formatVersion = version)

    private fun custom(version: Int): Lineup =
        planned.withChannel("alpha") { alpha -> alpha.copy(source = ChannelSource.Custom(atVersion(version))) }

    private fun Lineup.version() = (channel("alpha").source as ChannelSource.Custom).rules.formatVersion

    @Test
    fun aCustomChannelHoldsItsFileUntilTheNextDayStart() {
        val lineup = custom(5)
        assertSame(lineup, lineup.rolled(firstStart, firstStart), "first start mid-day: still v5")
        assertSame(lineup, lineup.rolled(nextDayStart - 1, firstStart), "a restart before the boundary: still v5")
        assertEquals(7, lineup.rolled(nextDayStart, firstStart).version(), "at the boundary")
        val nextAfternoon = nextDayStart + 20 * hour
        assertEquals(7, lineup.rolled(nextAfternoon, firstStart).version(), "off across it, first start next afternoon")
    }

    // ADR-0035: a channel the build before this one moved to 6 airs as 6 through the day of the first start of this
    // build, and as 7 from the next day start: the walk of a pass changes the whole day, so it never changes
    // mid-programme.
    @Test
    fun aVersion6ChannelAirsAsSixUntilTheNextDayStartAfterTheMarker() {
        val lineup = custom(6)
        assertSame(lineup, lineup.rolled(firstStart, firstStart), "first start mid-day: still v6")
        assertSame(lineup, lineup.rolled(nextDayStart - 1, firstStart), "a restart before the boundary: still v6")
        assertEquals(7, lineup.rolled(nextDayStart, firstStart).version(), "at the boundary")
        val rules = atVersion(6)
        assertEquals(6, movedFor(firstStart, rules, firstStart).formatVersion)
        assertEquals(7, movedFor(firstStart, rules, nextDayStart).formatVersion)
    }

    @Test
    fun theDayThatStartsAtTheMarkerKeepsItsVersion() {
        val lineup = custom(5)
        assertSame(lineup, lineup.rolled(30 * hour, 30 * hour))
    }

    @Test
    fun theDayFunctionIsPureInTheMarkerAndTheDay() {
        val lineup = custom(5)
        val rules = atVersion(5)
        val source = lineup.channel("alpha").source
        assertEquals(5, movedFor(firstStart, rules, 6 * hour).formatVersion)
        assertEquals(5, movedFor(firstStart, rules, firstStart).formatVersion)
        assertEquals(7, movedFor(firstStart, rules, nextDayStart).formatVersion)
        assertEquals(5, movedFor(null, rules, nextDayStart).formatVersion, "no marker")
        assertEquals(7, rulesAt(firstStart, source, nextDayStart)!!.formatVersion)
        assertEquals(5, rulesAt(firstStart, source, 6 * hour)!!.formatVersion)
    }

    @Test
    fun everyVersionFrom1To6MovesOnceAndSecondRollChangesNothing() {
        for (version in 1..6) {
            val rolled = custom(version).rolled(nextDayStart, firstStart)
            assertEquals(7, rolled.version(), "from $version")
            assertSame(rolled, rolled.rolled(nextDayStart, firstStart))
        }
    }

    @Test
    fun aFileThatFailsTheMoveTestStaysPut() {
        val dormant =
            atVersion(1).copy(
                extras =
                    kotlinx.serialization.json.JsonObject(
                        mapOf("filters" to kotlinx.serialization.json.JsonNull),
                    ),
            )
        val lineup = planned.withChannel("alpha") { it.copy(source = ChannelSource.Custom(dormant)) }
        assertSame(lineup, lineup.rolled(nextDayStart, firstStart))
        assertEquals(1, movedFor(firstStart, dormant, nextDayStart).formatVersion)
    }

    @Test
    fun anEditedStarterMovesItsRulesAndLeavesPreviousRulesAlone() {
        val old = atVersion(4)
        val starter =
            ChannelSource.Starter(
                "alpha",
                true,
                atVersion(5).copy(sources = listOf(Source.Genre("x"))),
                old,
                nextDayStart + 24 * hour,
            )
        val lineup = planned.withChannel("alpha") { it.copy(source = starter) }
        val moved = lineup.rolled(nextDayStart, firstStart).channel("alpha").starter
        assertEquals(7, moved.rules.formatVersion)
        assertSame(old, moved.previousRules)
    }

    @Test
    fun anUneditedStarterIsNeverMovedByTheMarker() {
        val lineup = planned.withChannel("alpha") { it.copy(source = it.starter.copy(rules = atVersion(5))) }
        assertSame(lineup, lineup.rolled(nextDayStart, firstStart))
        assertNull(lineup.channel("alpha").starter.previousRules)
    }

    @Test
    fun aKeeperAt5KeepsItsV5DayAfterTheCatalogBump() {
        val v5 = planned.withChannel("alpha") { it.copy(source = it.starter.copy(rules = atVersion(5))) }
        val noon = 12 * hour
        val library = libraryOf(base.recipes.associate { it.key to QUALIFYING_ITEMS })
        val bumped = TestCatalog(base.recipes, version = 2)
        val next =
            planOf(v5, library, bumped, nowMs = noon, boundaryMs = nextDayStart)
        val starter = next.channel("alpha").starter
        assertEquals(5, starter.rulesFor(noon).formatVersion, "today is as it was")
        assertEquals(7, starter.rulesFor(nextDayStart).formatVersion, "from the boundary")
    }
}

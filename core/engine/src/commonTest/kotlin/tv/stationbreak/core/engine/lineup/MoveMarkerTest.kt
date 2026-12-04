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
        planned
            .withChannel("alpha") { it.copy(source = ChannelSource.Custom(atVersion(version))) }
            .copy(moveMarkerMs = firstStart)

    private fun Lineup.version() = (channel("alpha").source as ChannelSource.Custom).rules.formatVersion

    @Test
    fun aCustomChannelHoldsItsFileUntilTheNextDayStart() {
        val lineup = custom(5)
        assertSame(lineup, lineup.rolled(firstStart), "first start mid-day: still v5")
        assertSame(lineup, lineup.rolled(nextDayStart - 1), "a restart before the boundary: still v5")
        assertEquals(6, lineup.rolled(nextDayStart).version(), "at the boundary")
        assertEquals(6, lineup.rolled(nextDayStart + 20 * hour).version(), "off across it, first start next afternoon")
    }

    @Test
    fun theDayThatStartsAtTheMarkerKeepsItsVersion() {
        val lineup = custom(5).copy(moveMarkerMs = 6 * hour + 24 * hour)
        assertSame(lineup, lineup.rolled(30 * hour))
    }

    @Test
    fun theDayFunctionIsPureInTheMarkerAndTheDay() {
        val lineup = custom(5)
        val rules = atVersion(5)
        assertEquals(5, lineup.movedFor(rules, 6 * hour).formatVersion)
        assertEquals(5, lineup.movedFor(rules, firstStart).formatVersion)
        assertEquals(6, lineup.movedFor(rules, nextDayStart).formatVersion)
        assertEquals(5, lineup.copy(moveMarkerMs = null).movedFor(rules, nextDayStart).formatVersion, "no marker")
        assertEquals(6, lineup.rulesAt(lineup.channel("alpha").source, nextDayStart)!!.formatVersion)
        assertEquals(5, lineup.rulesAt(lineup.channel("alpha").source, 6 * hour)!!.formatVersion)
    }

    @Test
    fun everyVersionFrom1To5MovesOnceAndSecondRollChangesNothing() {
        for (version in 1..5) {
            val rolled = custom(version).rolled(nextDayStart)
            assertEquals(6, rolled.version(), "from $version")
            assertSame(rolled, rolled.rolled(nextDayStart))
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
        val lineup =
            planned
                .withChannel("alpha") { it.copy(source = ChannelSource.Custom(dormant)) }
                .copy(moveMarkerMs = firstStart)
        assertSame(lineup, lineup.rolled(nextDayStart))
        assertEquals(1, lineup.movedFor(dormant, nextDayStart).formatVersion)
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
        val lineup = planned.withChannel("alpha") { it.copy(source = starter) }.copy(moveMarkerMs = firstStart)
        val moved = lineup.rolled(nextDayStart).channel("alpha").starter
        assertEquals(6, moved.rules.formatVersion)
        assertSame(old, moved.previousRules)
    }

    @Test
    fun anUneditedStarterIsNeverMovedByTheMarker() {
        val lineup =
            planned
                .withChannel(
                    "alpha",
                ) { it.copy(source = it.starter.copy(rules = atVersion(5))) }
                .copy(moveMarkerMs = firstStart)
        assertSame(lineup, lineup.rolled(nextDayStart))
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
        assertEquals(6, starter.rulesFor(nextDayStart).formatVersion, "from the boundary")
    }
}

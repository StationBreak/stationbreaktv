// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The move test and the one-time move to format 7 (docs/adr/0035-curated-fair-walk-format-7.md, "What moves"). */
class FormatSevenMoveTest {
    private fun at(
        version: Int,
        mode: String,
    ) = minimalRules()
        .with("formatVersion", JsonPrimitive(version))
        .with("ordering", obj("mode" to JsonPrimitive(mode)))

    private fun rules(file: JsonObject) = readOk(file.text())

    // The ordering modes each version knows.
    private val modes =
        mapOf(
            "shuffle" to 1,
            "chronological" to 1,
            "rotation" to 2,
            "inOrder" to 2,
            "curated" to 3,
        )

    @Test
    fun everyModeAtEveryVersionMovesToSevenOnce() {
        for ((mode, from) in modes) {
            for (version in from..6) {
                val before = rules(at(version, mode))
                assertTrue(FormatSevenMove.passes(before), "$mode at $version")
                val moved = before.atFormat7
                assertEquals(7, moved.formatVersion, "$mode at $version")
                assertEquals(before.copy(formatVersion = 7), moved, "nothing but the version changes")
                assertSame(moved, moved.atFormat7, "a second move changes nothing")
                assertFalse(FormatSevenMove.passes(moved), "a 7 file is not a candidate")
            }
        }
    }

    @Test
    fun theMoveIsWorkedOutOncePerInstance() {
        val rules = rules(at(5, "curated"))
        assertSame(rules.atFormat7, rules.atFormat7, "no second write and read of the rules")
        val stays = rules(minimalRules().with("filters", obj("genres" to array(JsonPrimitive("Drama")))))
        assertSame(stays, stays.atFormat7)
    }

    @Test
    fun aFileWithNoOrderingMovesToo() {
        assertEquals(7, rules(minimalRules()).atFormat7.formatVersion)
    }

    @Test
    fun aVersion7FileIsLeftAlone() {
        val seven = rules(at(7, "curated"))
        assertSame(seven, seven.atFormat7)
    }

    @Test
    fun aV1FileWithDormantFiltersStaysAt1() {
        val genres = obj("genres" to array(JsonPrimitive("Drama")))
        staysPut(minimalRules().with("filters", genres), 1)
    }

    @Test
    fun aV1FileWithADormantCapsAndATwelveHourEpochStaysAt1() =
        staysPut(
            minimalRules()
                .with("ordering", obj("mode" to JsonPrimitive("shuffle"), "caps" to obj("series" to JsonPrimitive(2))))
                .with(
                    "timing",
                    obj(
                        "epochHours" to JsonPrimitive(12),
                        "broadcastDay" to obj("utcOffsetMinutes" to JsonPrimitive(0)),
                    ),
                ),
            1,
        )

    @Test
    fun aV2FileWithADormantInvalidPairUpStaysAt2() =
        staysPut(
            minimalRules()
                .with("formatVersion", JsonPrimitive(2))
                .with(
                    "ordering",
                    obj("mode" to JsonPrimitive("rotation"), "pairUpToMinutes" to JsonPrimitive(-5)),
                ),
            2,
        )

    @Test
    fun aV2FileWithARepeatGapExtraStaysAt2() =
        staysPut(
            minimalRules()
                .with("formatVersion", JsonPrimitive(2))
                .with(
                    "ordering",
                    obj("mode" to JsonPrimitive("inOrder"), "repeatGapMinutes" to JsonPrimitive(90)),
                ),
            2,
        )

    @Test
    fun aV1FileWithATopLevelFiltersExtraStaysAt1() =
        staysPut(minimalRules().with("filters", obj("tags" to array(JsonPrimitive("Tag A")))), 1)

    @Test
    fun anUnknownFieldNobodyKnowsDoesNotStopTheMove() {
        val before = rules(at(5, "shuffle").with("futureField", JsonPrimitive(1)))
        assertEquals(7, before.atFormat7.formatVersion)
        assertEquals(setOf("futureField"), before.atFormat7.extras.keys)
    }

    // A file that fails the test keeps its version, and the test is a plain function: no exception, no decode.
    private fun staysPut(
        file: JsonObject,
        version: Int,
    ) {
        val before = rules(file)
        assertEquals(version, before.formatVersion)
        assertFalse(FormatSevenMove.passes(before))
        assertSame(before, before.atFormat7)
        assertEquals(RulesWriter.write(before), RulesWriter.write(before.atFormat7), "byte for byte")
    }

    @Test
    fun aMoveGivesTheBehavioursOfFormats4To6() {
        val studio = source("studio", "name" to JsonPrimitive("Studio A"))
        val three = rules(minimalRules().with("formatVersion", JsonPrimitive(3)).with("exclusions", array(studio)))
        assertFalse(three.matchesStudiosByFold2)
        assertFalse(three.spreadsDayEnd)
        val moved = three.atFormat7
        assertTrue(moved.matchesStudiosByFold2, "a file at 3 picks up studio fold 2")
        assertTrue(moved.spreadsDayEnd)
        val four = rules(at(4, "shuffle"))
        assertFalse(four.spreadsDayEnd)
        assertTrue(four.atFormat7.spreadsDayEnd, "a file at 4 picks up the spread end")
        val two = rules(at(2, "rotation"))
        val moved2 = two.atFormat7
        assertTrue(moved2.spreadsDayEnd && moved2.matchesStudiosByFold2, "a file at 2: both")
    }
}

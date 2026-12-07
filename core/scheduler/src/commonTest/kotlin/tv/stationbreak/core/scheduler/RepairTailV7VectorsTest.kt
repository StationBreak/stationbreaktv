// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import kotlinx.serialization.json.jsonPrimitive
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.scheduler.vectors.DayCases
import tv.stationbreak.core.scheduler.vectors.DayCases.block
import tv.stationbreak.core.scheduler.vectors.DayCases.filmMap
import tv.stationbreak.core.scheduler.vectors.DayCases.item
import tv.stationbreak.core.scheduler.vectors.DayCases.keeps
import tv.stationbreak.core.scheduler.vectors.DayCases.settings
import tv.stationbreak.core.scheduler.vectors.DayCases.weights
import tv.stationbreak.core.scheduler.vectors.RepairTailV7VectorFile
import tv.stationbreak.core.scheduler.vectors.VectorJson
import tv.stationbreak.core.scheduler.vectors.VectorJson.array
import tv.stationbreak.core.scheduler.vectors.VectorJson.obj
import tv.stationbreak.core.scheduler.vectors.VectorJson.objects
import tv.stationbreak.core.scheduler.vectors.VectorJson.string
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `docs/rules-format/vectors/repair-tail-v7.json` against `layoutTail`: the rest of a version 7 day (the fair walk,
 * ADR-0035) from a moment, with what aired before it left out by count (docs/rules-format.md, "Curated passes,
 * version 6", Tails). A case is never changed to suit the code.
 */
class RepairTailV7VectorsTest {
    private val all = VectorJson.parse(RepairTailV7VectorFile.text).array("cases").objects()

    @Test
    fun theFileHasTheCasesTheFormatAsks() {
        assertEquals(all.size, all.map { it.string("name") }.toSet().size, "case names are unique")
        assertTrue(
            all.all {
                it
                    .obj("settings")
                    .getValue("formatVersion")
                    .jsonPrimitive.content == "7"
            },
            "every case says 7",
        )
        assertTrue(all.any { it.getValue("sameAsDay").jsonPrimitive.content == "true" }, "a tail from the day start")
        assertTrue(all.any { it.array("pastAirings").isNotEmpty() }, "a mid-day tail")
        val timings =
            all.map {
                it
                    .obj("settings")
                    .obj("timing")
                    .getValue("alignToGrid")
                    .jsonPrimitive.content
            }
        assertTrue("true" in timings && "false" in timings, "both grid modes")
    }

    @Test
    fun everyTailAgreesWithTheReference() {
        val failures = ArrayList<String>()
        for (case in all) {
            val name = case.string("name")
            val raw = case.obj("settings")
            val s = raw.settings()
            val pool = case.array("pool").objects().map { it.item() }
            val n = case.string("n").toLong()
            val films = raw.filmMap()
            val weights = raw.weights()
            val keeps = raw.keeps()
            val from = case.string("fromMs").toLong()
            val aired = case.array("aired").map { DayCases.canonical(it.jsonPrimitive.content) }.toSet()
            val byId = pool.associateBy { it.id }
            val past =
                case.array("pastAirings").objects().map {
                    PastAiring(byId.getValue(CanonicalId.parse(it.string("itemId"))), it.string("endMs").toLong())
                }
            val expected = case.array("blocks").objects().map { it.block() }
            val tail = layoutTail(s, pool, n, films, weights, from, aired, past, keeps)
            if (tail != expected) failures.add("[$name] blocks: reference $expected, Kotlin $tail")
            if (case.getValue("sameAsDay").jsonPrimitive.content == "true") {
                val day = buildWindowedDay(s, pool, n, films, weights, keeps)
                if (day.blocks != expected) failures.add("[$name] a tail from the day start is not the day")
            }
        }
        val report = "${failures.size} disagreements with the reference:\n" + failures.joinToString("\n")
        assertTrue(failures.isEmpty(), report)
    }
}

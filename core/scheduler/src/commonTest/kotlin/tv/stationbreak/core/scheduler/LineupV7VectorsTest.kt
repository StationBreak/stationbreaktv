// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.model.ordering.fnv1a64
import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.SchedulerSettings
import tv.stationbreak.core.scheduler.vectors.DayCases
import tv.stationbreak.core.scheduler.vectors.DayCases.filmMap
import tv.stationbreak.core.scheduler.vectors.DayCases.item
import tv.stationbreak.core.scheduler.vectors.DayCases.keeps
import tv.stationbreak.core.scheduler.vectors.DayCases.settings
import tv.stationbreak.core.scheduler.vectors.DayCases.weights
import tv.stationbreak.core.scheduler.vectors.LineupV7VectorFile
import tv.stationbreak.core.scheduler.vectors.VectorJson
import tv.stationbreak.core.scheduler.vectors.VectorJson.array
import tv.stationbreak.core.scheduler.vectors.VectorJson.obj
import tv.stationbreak.core.scheduler.vectors.VectorJson.objects
import tv.stationbreak.core.scheduler.vectors.VectorJson.string
import tv.stationbreak.core.scheduler.vectors.VectorJson.u64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * `docs/rules-format/vectors/lineup-v7.json` against `buildDay` and `Day.whatsOn`: whole days of rules format
 * version 7, the fair walk, worked out by `scripts/rules-format/curated_passes_vectors.py` from
 * docs/rules-format.md. A case is never changed to suit the code; a disagreement is reported with the case's name.
 */
class LineupV7VectorsTest {
    private val file = VectorJson.parse(LineupV7VectorFile.text)
    private val all = file.array("cases").objects()
    private val names = all.map { it.string("name") }

    @Test
    fun theCaseNamesAreUniqueAndEveryCaseIsADayOfAFileThatSaysSeven() {
        assertEquals(all.size, names.toSet().size, "case names are unique")
        assertTrue(all.none { it["inputError"] != null }, "the input errors are listed apart")
        assertTrue(
            all.all {
                it
                    .obj("settings")
                    .getValue("formatVersion")
                    .jsonPrimitive.content == "7"
            },
        )
    }

    @Test
    fun theFileCoversWhatTheFormatAsks() {
        val plans = all.map { it.obj("plan") }

        fun passes(c: JsonObject) = c.getValue("passes").jsonPrimitive.content == "true"
        assertTrue(plans.any { !passes(it) } && plans.any { passes(it) }, "both sides of the 1.5-epoch threshold")
        assertTrue(plans.filter { passes(it) }.any { it.string("k").toLong() < 0 }, "a negative k")
        assertTrue(plans.filter { passes(it) }.any { it.string("k") == "0" }, "the origin")
        val passing = plans.filter { passes(it) }
        assertTrue(passing.any { it.string("pass").toLong() > 0 && it.string("day") == "0" }, "a pass boundary")
        assertTrue(passing.any { it.string("rung").toLong() > it.string("length").toLong() }, "a capped rung")
        assertTrue(all.any { "keeps" in it.obj("settings") }, "a capped series")
        val timings = all.map { it.obj("settings").obj("timing") }
        assertTrue(timings.any { it.getValue("alignToGrid").jsonPrimitive.content == "true" }, "aligned")
        assertTrue(timings.any { it.getValue("alignToGrid").jsonPrimitive.content == "false" }, "off the grid")
        assertTrue(timings.any { it.getValue("epochHours").jsonPrimitive.content == "1" }, "a short epoch")
        val blocks = all.flatMap { it.array("blocks").objects() }
        assertTrue(blocks.any { it["break"]?.jsonPrimitive?.content == "true" }, "break blocks")
        assertTrue(blocks.any { it["slate"]?.jsonPrimitive?.content == "true" }, "slates")
    }

    @Test
    fun everyCaseAgreesWithTheReference() {
        DayCases.assertEveryCaseAgrees(all)
    }

    @Test
    fun everyDayTilesItsEpoch() {
        DayCases.assertEveryDayTilesItsEpoch(all)
    }

    @Test
    fun everyCaseHasThePassGeometryOfTheReference() {
        val failures = all.flatMap { geometryFailuresOf(it) }
        assertTrue(failures.isEmpty(), "${failures.size} disagreements:\n" + failures.joinToString("\n"))
    }

    private fun geometryFailuresOf(case: JsonObject): List<String> {
        val raw = case.obj("settings")
        val s = raw.settings()
        val n = case.string("n").toLong()
        val keeps = raw.keeps()
        val items = case.array("items").objects().map { it.item() }
        val pool = EpochPool.dayPool(EpochPool.build(s, items, n), n, keeps)
        val plan = CuratedPasses.of(s, pool, n, GroupRules(raw.filmMap(), raw.weights()), keeps)
        val expected = case.obj("plan")
        val name = case.string("name")
        val passes = expected.getValue("passes").jsonPrimitive.content == "true"
        return when {
            !passes && plan == null -> emptyList()
            !passes -> listOf("[$name] 1.5 epochs or less: no passes")
            plan == null -> listOf("[$name] expected passes")
            else -> planFailures(name, s, n, expected, plan)
        }
    }

    private fun planFailures(
        name: String,
        s: SchedulerSettings,
        n: Long,
        expected: JsonObject,
        plan: CuratedPasses.Plan,
    ): List<String> {
        val failures = ArrayList<String>()

        fun expect(
            what: String,
            reference: Any?,
            actual: Any?,
        ) {
            if (reference != actual) failures.add("[$name] $what: reference $reference, Kotlin $actual")
        }
        val k = n - CuratedPasses.ORIGIN
        expect("length", expected.string("length").toLong(), plan.length)
        expect("rung", expected.string("rung").toLong(), plan.rung)
        expect("periodEpochs", expected.string("periodEpochs").toLong(), plan.periodEpochs)
        expect("k", expected.string("k").toLong(), k)
        expect("pass", expected.string("pass").toLong(), plan.pass)
        expect("day", expected.string("day").toLong(), k.mod(plan.periodEpochs))
        expect("pos", expected.string("pos").toLong(), plan.pos)
        expect(
            "startRun",
            expected
                .getValue("startRun")
                .jsonPrimitive.content
                .toInt(),
            plan.startRun,
        )
        val passSeed = Epochs.seedN(Seed(s.seed.value xor CuratedPasses.TAG), plan.pass)
        expect("passSeed", u64(expected.getValue("passSeed")), passSeed)
        return failures
    }

    @Test
    fun theLadderGivesThePeriodOfEveryRung() {
        val rows = file.array("ladder").objects()
        assertTrue(rows.size > 100, "${rows.size} rows")
        for (row in rows) {
            val rung = row.string("rungMs").toLong()
            val epoch = row.string("epochMs").toLong()
            assertEquals(row.string("periodEpochs").toLong(), CuratedPasses.period(rung, epoch), "rung $rung of $epoch")
        }
        assertTrue(rows.map { it.string("periodEpochs").toLong() }.toSet().size > 20, "many different periods")
    }

    @Test
    fun theTagAndTheOriginAreTheFormats() {
        val tag = file.obj("tag")
        assertEquals("stationbreak.curated.pass.v6", tag.string("string"))
        assertEquals(u64(tag.getValue("fnv1a64")), fnv1a64(tag.string("string").encodeToByteArray()))
        assertEquals(u64(tag.getValue("fnv1a64")), CuratedPasses.TAG)
        assertEquals(
            20_760L,
            file
                .getValue("origin")
                .jsonPrimitive.content
                .toLong(),
        )
        assertEquals(
            CuratedPasses.ORIGIN,
            file
                .getValue("origin")
                .jsonPrimitive.content
                .toLong(),
        )
    }

    // A list of the given size whose items cannot be read: the limit is on the list as given, before any item is read.
    private class Unreadable(
        override val size: Int,
    ) : AbstractList<ScheduleItem>() {
        override fun get(index: Int): ScheduleItem = error("an item was read")
    }

    @Test
    fun aCuratedDayOf2ToThe24ItemsOrMoreIsAnInputError() {
        val errors = file.array("inputErrors").objects()
        assertTrue(errors.size >= 2)
        for (error in errors) {
            val count =
                error
                    .getValue("itemCount")
                    .jsonPrimitive.content
                    .toInt()
            val thrown =
                assertFailsWith<IllegalArgumentException>(error.string("name")) {
                    val fair = passSettings(aligned = false, policy = CuratedPolicy.PassesFair)
                    buildDay(fair, Unreadable(count), SIM_START, noFilms(), noWeights())
                }
            assertNotNull(thrown.message)
        }
    }

    @Test
    fun theCompareVectorsAreExactAbove2ToThe63() {
        val rows = file.array("compare").objects()
        // 2^64 has 20 digits, so a 21-digit product is above it (and so above 2^63): no 64-bit compare is exact.
        assertTrue(rows.any { it.string("aTimesV").length >= 21 }, "a product above 2^64")
        for (row in rows) {
            val operands = listOf("a", "u", "b", "v").map { row.string(it).toLong() }
            val (a, u, b) = operands
            val v = operands[3]
            val sign =
                row
                    .getValue("sign")
                    .jsonPrimitive.content
                    .toInt()
            assertEquals(sign, compareFractions(a, u, b, v).coerceIn(-1, 1), row.string("name"))
            assertEquals(-sign, compareFractions(b, v, a, u).coerceIn(-1, 1), "${row.string("name")}, swapped")
        }
    }
}

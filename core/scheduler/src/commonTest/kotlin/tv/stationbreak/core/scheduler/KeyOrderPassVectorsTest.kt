// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.model.ordering.mulHigh
import tv.stationbreak.core.model.schedule.CuratedPolicy
import tv.stationbreak.core.model.schedule.TitleKeeps
import tv.stationbreak.core.model.schedule.TitleWeights
import tv.stationbreak.core.scheduler.vectors.DayCases.canonical
import tv.stationbreak.core.scheduler.vectors.DayCases.films
import tv.stationbreak.core.scheduler.vectors.DayCases.keyOrderItem
import tv.stationbreak.core.scheduler.vectors.VectorJson
import tv.stationbreak.core.scheduler.vectors.VectorJson.array
import tv.stationbreak.core.scheduler.vectors.VectorJson.obj
import tv.stationbreak.core.scheduler.vectors.VectorJson.objects
import tv.stationbreak.core.scheduler.vectors.VectorJson.string
import tv.stationbreak.core.scheduler.vectors.VectorJson.u64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The passes of `curated` against a `key-order` vector file (`key-order-v6.json` or `key-order-v7.json`), which
 * `curated_passes_vectors.py` computed from the format text: `mulHigh`, then for each case the pass seed and geometry,
 * every group's key, runs (formed without the seed), rotation start and repeated run list, the cycle and every step of
 * the walk, read through the walk's test seam. For the fair walk of version 7 also each group's jitter, turns and
 * effective gap. A vector is never changed to suit the code.
 */
abstract class KeyOrderPassVectorsTest {
    /** The vector file's text. */
    protected abstract val text: String

    /** The policy the file's cases are laid out under. */
    protected abstract val policy: CuratedPolicy

    private val fair get() = policy == CuratedPolicy.PassesFair
    private val file by lazy { VectorJson.parse(text) }
    private val vectors by lazy { file.array("vectors").objects() }

    private fun JsonObject.runsOf(name: String): List<List<String>> =
        array(name).map { run -> run.jsonArray.map { it.jsonPrimitive.content } }

    @Test
    fun mulHighIsTheHighHalfOfTheExactProduct() {
        val pairs = file.array("mulHigh").objects()
        assertTrue(pairs.size >= 10)
        for (pair in pairs) {
            val a = u64(pair.getValue("a"))
            val b = u64(pair.getValue("b"))
            assertEquals(u64(pair.getValue("high")), mulHigh(a, b), "mulHigh($a, $b)")
        }
        // The doc's check values.
        assertEquals(0xFFFFFFFFFFFFFFFEuL, mulHigh(ULong.MAX_VALUE, ULong.MAX_VALUE))
        assertEquals(1uL, mulHigh(0x8000000000000000uL, 2uL))
        assertEquals(0uL, mulHigh(ULong.MAX_VALUE, 1uL))
    }

    @Test
    fun theFileHasTheCasesTheFormatAsks() {
        assertTrue(vectors.size >= 4, "${vectors.size} cases")
        assertEquals(vectors.size, vectors.map { it.string("name") }.toSet().size, "case names are unique")
        val groups = vectors.flatMap { it.array("groups").objects() }
        assertTrue(
            groups.any {
                it
                    .getValue("weight")
                    .jsonPrimitive.content
                    .toInt() == 3
            },
            "a weight 3",
        )
        assertTrue(
            groups.any {
                it
                    .getValue("weight")
                    .jsonPrimitive.content
                    .toInt() == 2
            },
            "a weight 2",
        )
        assertTrue(
            groups.any {
                it
                    .getValue("runCount")
                    .jsonPrimitive.content
                    .toInt() == 1
            },
            "a group of one run",
        )
        assertTrue(groups.any { it.string("kind") == "franchise" }, "a franchise")
        assertTrue(groups.any { it.string("start") != "0" }, "a rotation that moves")
        if (fair) assertFairCasesCoverTheRelaxedStep()
    }

    // A walk that takes the relaxed group from its wake order (smallest last + gap) instead of the smallest last must
    // fail a vector: one case has a relaxed step where the two differ, with a saturated and an unsaturated group.
    private fun assertFairCasesCoverTheRelaxedStep() {
        val covering =
            vectors.filter { case ->
                val gap = case.string("repeatGapMs")
                val gaps = case.array("groups").objects().map { it.string("gapMs") }
                val differs =
                    case.array("walk").objects().any {
                        it
                            .getValue("relaxed")
                            .jsonPrimitive.content
                            .toBoolean() &&
                            it.string("wakeFirst") != it.string("chosen")
                    }
                differs && gaps.any { it != gap } && gaps.any { it == gap }
            }
        assertTrue(covering.isNotEmpty(), "no case has a relaxed step where last and last + gap disagree")
    }

    @Test
    fun everyCaseAgreesWithTheReference() {
        val failures = vectors.flatMap { failuresOf(it) }
        val report = "${failures.size} disagreements with the reference:\n" + failures.joinToString("\n")
        assertTrue(failures.isEmpty(), report)
    }

    @Suppress("LongMethod", "CyclomaticComplexMethod") // One check per column of the vector.
    private fun failuresOf(case: JsonObject): List<String> {
        val name = case.string("name")
        val failures = mutableListOf<String>()

        fun expect(
            what: String,
            expected: Any?,
            actual: Any?,
        ) {
            if (expected != actual) failures.add("[$name] $what: reference $expected, Kotlin $actual")
        }
        val seed = u64(case.getValue("seed"))
        val n = case.string("n").toLong()
        val settings =
            testSettings(
                OrderingMode.Curated,
                seed = Seed(seed),
                alignToGrid = case.string("alignToGrid").toBoolean(),
                gridMinutes = case.string("gridMinutes").toInt(),
                epochHours = case.string("epochHours").toInt(),
                repeatGapMs = case.string("repeatGapMs").toLong(),
                pairUpToMs = case.string("pairUpToMs").toLong(),
                curatedPolicy = policy,
            )
        val pool = case.array("items").objects().map { it.keyOrderItem() }
        val weights =
            TitleWeights.of(
                case.obj("weights").entries.associate { (id, w) -> canonical(id) to w.jsonPrimitive.content.toInt() },
            )
        val keeps =
            TitleKeeps.of(
                case.obj("keeps").entries.associate { (id, c) -> canonical(id) to c.jsonPrimitive.content.toLong() },
            )
        val rules = GroupRules(case.obj("franchises").films(), weights)
        val steps = ArrayList<WalkStep>()
        val plan = CuratedPasses.of(settings, pool, n, rules, keeps, steps::add)
        if (plan == null) return listOf("[$name] expected passes")
        val geometry = case.obj("pass")
        expect("k", geometry.string("k").toLong(), n - CuratedPasses.ORIGIN)
        expect("p", geometry.string("p").toLong(), plan.pass)
        expect("day", geometry.string("day").toLong(), (n - CuratedPasses.ORIGIN).mod(plan.periodEpochs))
        expect("P", geometry.string("periodEpochs").toLong(), plan.periodEpochs)
        expect("L", geometry.string("length").toLong(), plan.length)
        expect("Lr", geometry.string("rung").toLong(), plan.rung)
        expect("pos", geometry.string("pos").toLong(), plan.pos)
        expect(
            "startRun",
            geometry
                .getValue("startRun")
                .jsonPrimitive.content
                .toInt(),
            plan.startRun,
        )
        val passSeed = Epochs.seedN(Seed(seed xor CuratedPasses.TAG), plan.pass)
        expect("passSeed", u64(geometry.getValue("passSeed")), passSeed)
        val members = membersOf(pool, rules)
        val expectedGroups = case.array("groups").objects()
        expect("group IDs", expectedGroups.map { it.string("groupId") }, members.keys.map { it.value }.sorted())
        val built = plan.groups.associateBy { it.id.value }
        for (group in expectedGroups) {
            val id = CanonicalId.parse(group.string("groupId"))
            val items = members.getValue(id)
            val kind = rules.kind(items.first())
            sortGroup(items, kind)
            val runs = formRuns(items, kind == GroupKind.Series, settings.curated!!.pairUpToMs)
            val walkGroup = built.getValue(id.value)
            val key = Orderings.shuffleKey(passSeed, id)
            expect("key of $id", u64(group.getValue("key")), key)
            expect("key of $id in the walk", key, walkGroup.key)
            expect(
                "kind of $id",
                group.string("kind"),
                if (kind ==
                    GroupKind.Series
                ) {
                    "series"
                } else if (kind == GroupKind.Collection) {
                    "franchise"
                } else {
                    "single"
                },
            )
            expect(
                "weight of $id",
                group
                    .getValue("weight")
                    .jsonPrimitive.content
                    .toInt(),
                walkGroup.weight,
            )
            expect(
                "runCount of $id",
                group
                    .getValue("runCount")
                    .jsonPrimitive.content
                    .toInt(),
                runs.size,
            )
            expect("runs of $id", group.runsOf("runs"), runs.map { run -> run.items.map { it.id.value } })
            expect("start of $id", group.string("start").toInt(), mulHigh(key, runs.size.toULong()).toInt())
            val rotated = group.runsOf("rotated")
            val repeated = checkNotNull(walkGroup.fixed).map { run -> run.items.map { it.id.value } }
            expect("rotated runs of $id", rotated, repeated)
            expect("copies of $id", walkGroup.weight, rotated.size / runs.size)
            if (fair) {
                expect("jitter of $id", group.string("jitter").toLong(), (key % 5_400_000uL).toLong())
                expect(
                    "units of $id",
                    group
                        .getValue("units")
                        .jsonPrimitive.content
                        .toInt(),
                    walkGroup.units,
                )
                val gap = fairGapMs(walkGroup.units, plan.length, settings.curated!!.repeatGapMs)
                expect("gap of $id", group.string("gapMs").toLong(), gap)
            }
        }
        expect("cycle", case.runsOf("cycle"), plan.cycle.map { run -> run.items.map { it.id.value } })
        val walk = case.array("walk").objects()
        expect("walk length", walk.size, steps.size)
        for ((at, pair) in walk.zip(steps).withIndex()) {
            val (expected, actual) = pair
            val label = "walk step $at"
            expect("$label, clock", expected.string("clock").toLong(), actual.clock)
            val ready = expected.array("ready").map { it.jsonPrimitive.content }
            expect("$label, ready", ready, actual.ready.map { it.value }.sorted())
            expect(
                "$label, relaxed",
                expected
                    .getValue("relaxed")
                    .jsonPrimitive.content
                    .toBoolean(),
                actual.relaxed,
            )
            expect("$label, chosen", expected.string("chosen"), actual.chosen.value)
            expect("$label, run", expected.array("run").map { it.jsonPrimitive.content }, actual.run.map { it.value })
            expect("$label, slot", expected.string("slot").toLong(), actual.slotMs)
            expect("$label, pass before", expected.string("passBefore").toLong(), actual.passBefore)
            expect("$label, pass after", expected.string("passAfter").toLong(), actual.passAfter)
        }
        return failures
    }
}

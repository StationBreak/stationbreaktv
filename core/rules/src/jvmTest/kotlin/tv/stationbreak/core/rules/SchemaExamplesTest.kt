// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import com.networknt.schema.InputFormat
import com.networknt.schema.Schema
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

// The published schema and the published examples must agree (spec 07, task 1.0): every example validates, every file
// in examples/invalid/ is rejected. Each invalid file is its own test case, named after the file.
class SchemaExamplesTest {
    private val schema: Schema by lazy {
        assertTrue(RulesFormatFiles.schemaFile.isFile, "missing ${RulesFormatFiles.schemaFile}")
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaFile.readText())
    }

    private val schemaV2: Schema by lazy {
        assertTrue(RulesFormatFiles.schemaV2File.isFile, "missing ${RulesFormatFiles.schemaV2File}")
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaV2File.readText())
    }

    private val schemaV3: Schema by lazy {
        assertTrue(RulesFormatFiles.schemaV3File.isFile, "missing ${RulesFormatFiles.schemaV3File}")
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaV3File.readText())
    }

    private val schemaV4: Schema by lazy {
        assertTrue(RulesFormatFiles.schemaV4File.isFile, "missing ${RulesFormatFiles.schemaV4File}")
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaV4File.readText())
    }

    private val schemaV5: Schema by lazy {
        assertTrue(RulesFormatFiles.schemaV5File.isFile, "missing ${RulesFormatFiles.schemaV5File}")
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaV5File.readText())
    }

    private val schemaV6: Schema by lazy {
        assertTrue(RulesFormatFiles.schemaV6File.isFile, "missing ${RulesFormatFiles.schemaV6File}")
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaV6File.readText())
    }

    private val schemaV7: Schema by lazy {
        assertTrue(RulesFormatFiles.schemaV7File.isFile, "missing ${RulesFormatFiles.schemaV7File}")
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaV7File.readText())
    }

    private fun errors(text: String) = schema.validate(text, InputFormat.JSON)

    // Version 6 has the fields of version 5: every earlier example validates, and every version 3 example also
    // validates when it says 6 (and reads); the version 5 schema rejects 6, and version 7 is rejected by the version 6
    // schema.
    @Test
    fun theV6SchemaTakesEveryEarlierExampleAndTheV3OnesAt6() {
        val earlier = RulesFormatFiles.valid + RulesFormatFiles.validV2 + RulesFormatFiles.validV3
        val failures =
            earlier.mapNotNull { (name, text) ->
                schemaV6.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
        for ((name, text) in RulesFormatFiles.validV3) {
            val v6 = JsonObject(Json.parseToJsonElement(text).jsonObject + ("formatVersion" to JsonPrimitive(6)))
            assertTrue(schemaV6.validate(v6.toString(), InputFormat.JSON).isEmpty(), "$name at 6")
            assertTrue(schemaV5.validate(v6.toString(), InputFormat.JSON).isNotEmpty(), "$name at 6, v5 schema")
            val v7 = JsonObject(v6 + ("formatVersion" to JsonPrimitive(7)))
            assertTrue(schemaV6.validate(v7.toString(), InputFormat.JSON).isNotEmpty(), "$name at 7")
            assertTrue(RulesReader.read(v6.toString()) is RulesResult.Ok, "$name at 6 reads")
            assertTrue(RulesReader.read(v7.toString()) is RulesResult.Ok, "$name at 7 reads")
        }
        val text = RulesFormatFiles.invalid.getValue("v3-feature-in-v2.json")
        assertTrue(schemaV6.validate(text, InputFormat.JSON).isNotEmpty(), "a studio source in a v2 file")
    }

    // Version 7 has the fields of version 6: every earlier example validates, and every version 3 example also
    // validates when it says 7 (and reads); the version 6 schema rejects 7, and version 8 is rejected by the version 7
    // schema and needs an update.
    @Test
    fun theV7SchemaTakesEveryEarlierExampleAndTheV3OnesAt7() {
        val earlier = RulesFormatFiles.valid + RulesFormatFiles.validV2 + RulesFormatFiles.validV3
        val failures =
            earlier.mapNotNull { (name, text) ->
                schemaV7.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
        for ((name, text) in RulesFormatFiles.validV3) {
            val v7 = JsonObject(Json.parseToJsonElement(text).jsonObject + ("formatVersion" to JsonPrimitive(7)))
            assertTrue(schemaV7.validate(v7.toString(), InputFormat.JSON).isEmpty(), "$name at 7")
            assertTrue(schemaV6.validate(v7.toString(), InputFormat.JSON).isNotEmpty(), "$name at 7, v6 schema")
            val v8 = JsonObject(v7 + ("formatVersion" to JsonPrimitive(8)))
            assertTrue(schemaV7.validate(v8.toString(), InputFormat.JSON).isNotEmpty(), "$name at 8")
            assertEquals(
                RulesResult.UpdateRequired(10),
                RulesReader.read(JsonObject(v7 + ("formatVersion" to JsonPrimitive(10))).toString()),
                "$name at 10",
            )
        }
        val text = RulesFormatFiles.invalid.getValue("v3-feature-in-v2.json")
        assertTrue(schemaV7.validate(text, InputFormat.JSON).isNotEmpty(), "a studio source in a v2 file")
    }

    // Version 5 has the fields of version 4: every earlier example validates, and every version 3 example also
    // validates when it says 5; version 6 does not, the version 4 schema rejects 5, and a version 3 feature in a file
    // that says 2 is still rejected.
    @Test
    fun theV5SchemaTakesEveryEarlierExampleAndTheV3OnesAt5() {
        val earlier = RulesFormatFiles.valid + RulesFormatFiles.validV2 + RulesFormatFiles.validV3
        val failures =
            earlier.mapNotNull { (name, text) ->
                schemaV5.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
        for ((name, text) in RulesFormatFiles.validV3) {
            val v5 = JsonObject(Json.parseToJsonElement(text).jsonObject + ("formatVersion" to JsonPrimitive(5)))
            assertTrue(schemaV5.validate(v5.toString(), InputFormat.JSON).isEmpty(), "$name at 5")
            assertTrue(schemaV4.validate(v5.toString(), InputFormat.JSON).isNotEmpty(), "$name at 5, v4 schema")
            val v6 = JsonObject(v5 + ("formatVersion" to JsonPrimitive(6)))
            assertTrue(schemaV5.validate(v6.toString(), InputFormat.JSON).isNotEmpty(), "$name at 6")
            assertTrue(RulesReader.read(v5.toString()) is RulesResult.Ok, "$name at 5 reads")
        }
        val text = RulesFormatFiles.invalid.getValue("v3-feature-in-v2.json")
        assertTrue(schemaV5.validate(text, InputFormat.JSON).isNotEmpty(), "a studio source in a v2 file")
    }

    // Version 4 (ADR-0026) has the fields of version 3: every earlier example validates, and every version 3 example
    // also validates when it says 4; version 5 does not, nor a version 3 feature in a file that says 2.
    @Test
    fun theV4SchemaTakesEveryEarlierExampleAndTheV3OnesAt4() {
        val earlier = RulesFormatFiles.valid + RulesFormatFiles.validV2 + RulesFormatFiles.validV3
        val failures =
            earlier.mapNotNull { (name, text) ->
                schemaV4.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
        for ((name, text) in RulesFormatFiles.validV3) {
            val v4 = JsonObject(Json.parseToJsonElement(text).jsonObject + ("formatVersion" to JsonPrimitive(4)))
            assertTrue(schemaV4.validate(v4.toString(), InputFormat.JSON).isEmpty(), "$name at 4")
            assertTrue(schemaV3.validate(v4.toString(), InputFormat.JSON).isNotEmpty(), "$name at 4, v3 schema")
            val v5 = JsonObject(v4 + ("formatVersion" to JsonPrimitive(5)))
            assertTrue(schemaV4.validate(v5.toString(), InputFormat.JSON).isNotEmpty(), "$name at 5")
            assertTrue(RulesReader.read(v4.toString()) is RulesResult.Ok, "$name at 4 reads")
        }
        val text = RulesFormatFiles.invalid.getValue("v3-feature-in-v2.json")
        assertTrue(schemaV4.validate(text, InputFormat.JSON).isNotEmpty(), "a studio source in a v2 file")
    }

    @Test
    fun everyV2ExampleValidatesAgainstTheV2Schema() {
        assertTrue(RulesFormatFiles.validV2.isNotEmpty(), "no files in examples/v2/")
        val failures =
            RulesFormatFiles.validV2.mapNotNull { (name, text) ->
                schemaV2.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
    }

    @Test
    fun everyV1ExampleAlsoValidatesAgainstTheV2Schema() {
        val failures =
            RulesFormatFiles.valid.mapNotNull { (name, text) ->
                schemaV2.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
    }

    @Test
    fun everyV2InvalidExampleFailsTheV2SchemaOrTheReader() {
        val examples = RulesFormatFiles.validV2.keys
        assertTrue(examples.isNotEmpty())
        assertEquals(v2InvalidFiles.toSortedSet(), RulesFormatFiles.invalidV2.keys.toSortedSet())
        for ((name, text) in RulesFormatFiles.invalidV2) {
            // The schema checks shapes; the cross-field rules are the reader's (docs/rules-format.md, "Files").
            if (name !in readerOnly) {
                assertTrue(schemaV2.validate(text, InputFormat.JSON).isNotEmpty(), "$name should fail the v2 schema")
            }
            val result = RulesReader.read(text)
            if (name in unsupportedFiles) {
                assertTrue(result is RulesResult.Unsupported, "$name: $result")
            } else {
                assertTrue(result is RulesResult.Invalid, "$name: $result")
            }
        }
    }

    @Test
    fun everyV3ExampleValidatesAgainstTheV3Schema() {
        assertTrue(RulesFormatFiles.validV3.isNotEmpty(), "no files in examples/v3/")
        val failures =
            RulesFormatFiles.validV3.mapNotNull { (name, text) ->
                schemaV3.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
    }

    @Test
    fun everyV1AndV2ExampleAlsoValidatesAgainstTheV3Schema() {
        val failures =
            (RulesFormatFiles.valid + RulesFormatFiles.validV2).mapNotNull { (name, text) ->
                schemaV3.validate(text, InputFormat.JSON).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
    }

    @Test
    fun aVersion3FeatureInAVersion2FileFailsTheV3SchemaAndTheReader() {
        val text = RulesFormatFiles.invalid.getValue("v3-feature-in-v2.json")
        assertTrue(schemaV3.validate(text, InputFormat.JSON).isNotEmpty(), "the v3 schema must reject it")
        assertTrue(RulesReader.read(text) is RulesResult.Unsupported, "the reader must call it unsupported")
    }

    @Test
    fun theV3SchemaRejectsVersion3FeaturesInEarlierFilesAndBadValues() {
        val v3 = Json.parseToJsonElement(RulesFormatFiles.validV3.getValue("curated-tuned.json")).jsonObject

        fun withVersion(v: Int) = JsonObject(v3 + ("formatVersion" to JsonPrimitive(v))).toString()

        assertTrue(schemaV3.validate(withVersion(3), InputFormat.JSON).isEmpty())
        assertTrue(schemaV3.validate(withVersion(2), InputFormat.JSON).isNotEmpty(), "studio source in a v2 file")
        assertTrue(schemaV3.validate(withVersion(1), InputFormat.JSON).isNotEmpty(), "studio source in a v1 file")
        val curated = Json.parseToJsonElement(RulesFormatFiles.validV3.getValue("curated.json")).jsonObject
        val curatedInV2 = JsonObject(curated + ("formatVersion" to JsonPrimitive(2))).toString()
        assertTrue(schemaV3.validate(curatedInV2, InputFormat.JSON).isNotEmpty(), "curated in a v2 file")
        val ordering = JsonObject(mapOf("mode" to JsonPrimitive("curated"), "repeatGapMinutes" to JsonPrimitive(1441)))
        val badGap = JsonObject(v3 + ("ordering" to ordering)).toString()
        assertTrue(schemaV3.validate(badGap, InputFormat.JSON).isNotEmpty())
        val pair = JsonObject(mapOf("mode" to JsonPrimitive("curated"), "pairUpToMinutes" to JsonPrimitive(0)))
        assertTrue(schemaV3.validate(JsonObject(v3 + ("ordering" to pair)).toString(), InputFormat.JSON).isNotEmpty())
    }

    @Test
    fun theV3SchemaStaysOpen() {
        val full = Json.parseToJsonElement(RulesFormatFiles.validV3.getValue("runtime-per-kind.json")).jsonObject
        val filters = full.getValue("filters").jsonObject
        val runtime = filters.getValue("runtime").jsonObject
        val episode = JsonObject(runtime.getValue("episode").jsonObject + ("futureField" to JsonPrimitive(true)))
        val newRuntime = JsonObject(runtime + ("episode" to episode))
        val opened = JsonObject(full + ("filters" to JsonObject(filters + ("runtime" to newRuntime))))
        assertTrue(schemaV3.validate(opened.toString(), InputFormat.JSON).isEmpty())
        assertTrue("https://json-schema.org/draft/2020-12/schema" in RulesFormatFiles.schemaV3File.readText())
    }

    @Test
    fun theV2SchemaStaysOpen() {
        // Behavioural: a valid v2 file keeps validating with an unknown field at every level that has its own object.
        val full = Json.parseToJsonElement(RulesFormatFiles.validV2.getValue("full.json")).jsonObject
        val extra = "futureField" to JsonPrimitive(true)

        fun JsonObject.plus(
            key: String,
            change: (JsonObject) -> JsonObject,
        ) = JsonObject(this + (key to change(getValue(key).jsonObject)))

        fun JsonObject.add() = JsonObject(this + extra)
        val opened =
            listOf(
                full.add(),
                full.plus("ordering") { o -> o.plus("caps") { it.add() } },
                full.plus("filters") { it.add() },
                full.plus("filters") { f -> f.plus("years") { it.add() } },
                full.plus("filters") { f -> f.plus("runtime") { it.add() } },
            )
        for ((i, doc) in opened.withIndex()) {
            assertTrue(schemaV2.validate(doc.toString(), InputFormat.JSON).isEmpty(), "case $i should still validate")
        }
        assertTrue("https://json-schema.org/draft/2020-12/schema" in RulesFormatFiles.schemaV2File.readText())
    }

    @Test
    fun everyValidExampleValidates() {
        val examples = RulesFormatFiles.valid
        assertTrue(examples.isNotEmpty(), "no files in examples/")
        val failures =
            examples.mapNotNull { (name, text) ->
                errors(text).takeIf { it.isNotEmpty() }?.let { name to it }
            }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { (n, e) -> "$n: $e" })
    }

    @Test
    fun schemaDeclaresTheRightDialectAndStaysOpen() {
        assertTrue(RulesFormatFiles.schemaFile.isFile, "missing ${RulesFormatFiles.schemaFile}")
        val text = RulesFormatFiles.schemaFile.readText()
        assertTrue("https://json-schema.org/draft/2020-12/schema" in text)
        assertTrue("additionalProperties" !in text, "objects must stay open to extra fields")
        assertTrue("unevaluatedProperties" !in text, "objects must stay open to extra fields")
    }

    @Test
    fun everyInvalidFileHasATestCase() {
        assertEquals(invalidCases.toSortedSet(), RulesFormatFiles.invalid.keys.toSortedSet())
    }

    private fun rejects(name: String) {
        val text = RulesFormatFiles.invalid[name] ?: fail("missing examples/invalid/$name")
        assertTrue(errors(text).isNotEmpty(), "$name should be rejected by the schema")
    }

    @Test fun wrongType() = rejects("wrong-type.json")

    @Test fun missingFormatVersion() = rejects("missing-format-version.json")

    @Test fun formatVersionZero() = rejects("format-version-zero.json")

    @Test fun missingSeed() = rejects("missing-seed.json")

    @Test fun seedWithLeadingZeros() = rejects("seed-leading-zeros.json")

    @Test fun seedNegative() = rejects("seed-negative.json")

    @Test fun seedIsANumber() = rejects("seed-not-a-string.json")

    @Test fun hyphenatedId() = rejects("hyphenated-id.json")

    @Test fun upperCaseId() = rejects("uppercase-id.json")

    @Test fun ceilingNotOnTheLadder() = rejects("ceiling-off-ladder.json")

    @Test fun unknownSourceKind() = rejects("unknown-source-kind.json")

    @Test fun noSources() = rejects("no-sources.json")

    @Test fun betweenEveryNWithoutN() = rejects("filler-between-every-n-missing-n.json")

    @Test fun missingTiming() = rejects("missing-timing.json")

    @Test fun missingUtcOffset() = rejects("missing-utc-offset.json")

    @Test fun offsetNotAMultipleOf15() = rejects("offset-not-multiple-of-15.json")

    @Test fun offsetOutOfRange() = rejects("offset-out-of-range.json")

    @Test fun epochHoursNotOnTheList() = rejects("epoch-hours-5.json")

    @Test fun startNotOnTheHalfHour() = rejects("start-not-on-grid.json")

    @Test fun graceHoursAboveFortyEight() = rejects("grace-hours-49.json")

    @Test fun minRuntimeSecondsZero() = rejects("min-runtime-seconds-0.json")

    @Test fun gridMinutesOffTheList() = rejects("grid-minutes-45.json")

    @Test fun hourlyGridWithAHalfHourStart() = rejects("grid-60-start-half-hour.json")

    @Test fun blockLengthZero() = rejects("block-length-0.json")

    @Test fun blockLengthOver100() = rejects("block-length-101.json")

    @Test fun nullMaxRating() = rejects("max-rating-null.json")

    @Test fun alignToGridAsAString() = rejects("align-to-grid-string.json")

    @Test fun upperCaseOrderingMode() = rejects("ordering-mode-upper-case.json")

    @Test fun upperCaseFillerMode() = rejects("filler-mode-kebab-case.json")

    @Test fun aVersion3FeatureInAVersion2File() = rejects("v3-feature-in-v2.json")

    @Test fun nameOf101CodePoints() = rejects("name-101-code-points.json")

    @Test
    fun nameOf100AstralCodePointsIsValid() {
        val text = RulesFormatFiles.valid.getValue("name-100-code-points.json")
        assertTrue(errors(text).isEmpty())
    }

    private companion object {
        val unsupportedFiles =
            setOf(
                "v1-file-rotation.json",
                "v1-file-in-order.json",
                "v1-file-item-source.json",
                "filters-kind-season.json",
            )
        val readerOnly =
            setOf("caps-short-epoch.json", "filters-years-reversed.json", "filters-runtime-min-over-max.json")
        val v2InvalidFiles =
            listOf(
                "caps-zero.json",
                "caps-eleven.json",
                "caps-short-epoch.json",
                "filters-years-reversed.json",
                "filters-runtime-min-over-max.json",
                "filters-empty-genres.json",
                "item-source-upper-case-id.json",
                "v1-file-rotation.json",
                "v1-file-in-order.json",
                "v1-file-item-source.json",
                "filters-kind-season.json",
            )
        val invalidCases =
            listOf(
                "wrong-type.json",
                "missing-format-version.json",
                "format-version-zero.json",
                "missing-seed.json",
                "seed-leading-zeros.json",
                "seed-negative.json",
                "seed-not-a-string.json",
                "hyphenated-id.json",
                "uppercase-id.json",
                "ceiling-off-ladder.json",
                "unknown-source-kind.json",
                "no-sources.json",
                "filler-between-every-n-missing-n.json",
                "missing-timing.json",
                "missing-utc-offset.json",
                "offset-not-multiple-of-15.json",
                "offset-out-of-range.json",
                "epoch-hours-5.json",
                "start-not-on-grid.json",
                "grace-hours-49.json",
                "min-runtime-seconds-0.json",
                "grid-minutes-45.json",
                "grid-60-start-half-hour.json",
                "ordering-mode-upper-case.json",
                "filler-mode-kebab-case.json",
                "name-101-code-points.json",
                "block-length-0.json",
                "block-length-101.json",
                "max-rating-null.json",
                "align-to-grid-string.json",
                "v3-feature-in-v2.json",
            )
    }
}

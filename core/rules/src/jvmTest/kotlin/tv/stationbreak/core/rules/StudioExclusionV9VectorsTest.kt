// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import com.networknt.schema.InputFormat
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The studio exclusion vectors of format version 9 (#781): `docs/rules-format/vectors/studio-exclusion-v9.json`,
// read by the reader, the writer and the version 9 schema alike.
class StudioExclusionV9VectorsTest {
    private val cases: JsonArray =
        Json
            .parseToJsonElement(File(RulesFormatFiles.dir, "vectors/studio-exclusion-v9.json").readText())
            .jsonObject
            .getValue("cases")
            .jsonArray

    private val schemaV9 =
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(RulesFormatFiles.schemaV9File.readText())

    @Test
    fun theReaderReturnsWhatEveryVectorSays() {
        for (case in cases.map { it.jsonObject }) {
            val name = case.getValue("name").jsonPrimitive.content
            val result = RulesReader.read(case.getValue("file").toString())
            when (val expected = case.getValue("result").jsonPrimitive.content) {
                "ok" -> {
                    val rules = (result as RulesResult.Ok).rules
                    val written = case["writeVersion"]?.jsonPrimitive?.content?.toInt()
                    assertEquals(written, rules.writeVersion, "$name: write version")
                }

                "unsupported" -> {
                    assertTrue(result is RulesResult.Unsupported, "$name: $result")
                }

                "invalid" -> {
                    assertTrue(result is RulesResult.Invalid, "$name: $result")
                }

                "updateRequired" -> {
                    assertEquals(RulesResult.UpdateRequired(10), result, name)
                }

                else -> {
                    error("unknown result $expected in $name")
                }
            }
        }
    }

    @Test
    fun aWrittenFileReadsBack() {
        for (case in cases.map { it.jsonObject }.filter { it.getValue("result").jsonPrimitive.content == "ok" }) {
            val rules = (RulesReader.read(case.getValue("file").toString()) as RulesResult.Ok).rules
            val back = RulesReader.read(RulesWriter.write(rules))
            assertEquals(RulesResult.Ok(rules), back, case.getValue("name").jsonPrimitive.content)
        }
    }

    @Test
    fun theVersionNineSchemaTakesTheSameFiles() {
        for (case in cases.map { it.jsonObject }) {
            val file = case.getValue("file") as JsonObject
            val version =
                file
                    .getValue("formatVersion")
                    .jsonPrimitive.content
                    .toInt()
            val valid = schemaV9.validate(file.toString(), InputFormat.JSON).isEmpty()
            val name = case.getValue("name").jsonPrimitive.content
            when {
                version == 10 -> assertTrue(!valid, name)
                case.getValue("result").jsonPrimitive.content == "invalid" -> assertTrue(!valid, name)
                else -> assertTrue(valid, name)
            }
        }
    }
}

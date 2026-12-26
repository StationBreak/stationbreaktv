// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import com.networknt.schema.InputFormat
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// docs/rules-format.md must cover every topic an outside developer needs (spec 07, task 1.0), and its full examples
// must be valid.
class RulesFormatDocTest {
    private val doc: String by lazy {
        assertTrue(RulesFormatFiles.docFile.isFile, "missing ${RulesFormatFiles.docFile}")
        RulesFormatFiles.docFile.readText()
    }

    private val headings: List<String> by lazy {
        doc.lines().filter { it.startsWith("## ") }.map { it.removePrefix("## ").lowercase() }
    }

    @Test
    fun hasASectionForEachRequiredTopic() {
        val missing = topics.filter { topic -> headings.none { topic in it } }
        assertTrue(missing.isEmpty(), "no section heading mentions: $missing")
    }

    @Test
    fun theTimingTableHasRowsForGraceAndGrid() {
        val rows = doc.lines().filter { it.startsWith("| `graceHours` |") || it.startsWith("| `gridMinutes` |") }
        assertEquals(2, rows.size, "one Timing table row each for graceHours and gridMinutes: $rows")
        val grace = rows.single { "graceHours" in it }
        val grid = rows.single { "gridMinutes" in it }
        assertTrue("`6`" in grace && "0 to 48" in grace, "graceHours: default 6, 0 to 48")
        assertTrue("`30`" in grid && "15, 30 or 60" in grid, "gridMinutes: default 30")
    }

    @Test
    fun theAlignToGridRowStatesTheDefaultTheCodeUses() {
        val row = doc.lines().single { it.startsWith("| `alignToGrid` |") }
        val default = row.split("|")[2].trim()
        val unset = Timing(null, null, null, null, null, null, BroadcastDay(0, null))
        assertEquals("`${unset.effectiveAlignToGrid}`", default, "alignToGrid: documented default: $row")
    }

    @Test
    fun theTimingTableHasARowForTheMinimumRuntime() {
        val rows = doc.lines().filter { it.startsWith("| `minRuntimeSeconds` |") }
        assertEquals(1, rows.size, "one Timing table row for minRuntimeSeconds: $rows")
        assertTrue("`60`" in rows.single() && "1 to 3600" in rows.single(), "minRuntimeSeconds: default 60, 1 to 3600")
    }

    @Test
    fun theGridIsDescribedByGridMinutesNotByHalfHours() {
        val align = doc.lines().single { it.startsWith("| `alignToGrid` |") }
        assertTrue(":00 and :30" !in align && "half-hour" !in align, "alignToGrid row names a fixed grid: $align")
        assertTrue("gridMinutes" in align, "alignToGrid row points at gridMinutes: $align")
        assertTrue("The \"grid\" for `alignToGrid` is the :00 and :30 marks" !in doc, "the grid sentence is stale")
        assertTrue("with 60 it must be :00" in doc, "start says how it relates to gridMinutes")
    }

    @Test
    fun statesTheRatingLadder() {
        for (row in ladderRows) assertTrue(row in doc, "ladder row missing: $row")
    }

    @Test
    fun theLadderTableInTheDocumentIsTheOneInCode() {
        val start = doc.lines().indexOfFirst { it.startsWith("| Rank | Ratings |") }
        assertTrue(start >= 0, "no ladder table")
        val rows = doc.lines().drop(start + 2).takeWhile { it.startsWith("| ") }
        val fromCode = RatingLadder.tiers.mapIndexed { rank, names -> "| $rank | ${names.joinToString(", ")} |" }
        assertEquals(fromCode, rows)
    }

    @Test
    fun theNormalisationRuleIsNoLongerMarkedProvisional() {
        assertTrue("Provisional" !in doc, "the rating rule was checked against Jellyfin (task 3.5)")
        assertTrue("TV-PG-" in doc && "TV-14-" in doc && "TV-MA-" in doc, "the descriptor rule names the three tiers")
    }

    @Test
    fun statesTheAutoSeedByteLayout() {
        for (needle in listOf("splitmix64(fnv1a64(", "0x00", "`library`", "`genre`", "`collection`")) {
            assertTrue(needle in doc, "auto-seed layout is missing: $needle")
        }
    }

    @Test
    fun statesThePrimitiveConstants() {
        val constants =
            listOf(
                "0x9E3779B97F4A7C15",
                "0xBF58476D1CE4E5B9",
                "0x94D049BB133111EB",
                "0xcbf29ce484222325",
                "0x100000001b3",
            )
        for (c in constants) {
            assertTrue(c in doc, "constant missing: $c")
        }
    }

    @Test
    fun hasTheScopeSectionsAndBanner() {
        val banner =
            "> Version 1 — final (2026-10-16), amended once on 2026-10-19 (see Changes to version 1). " +
                "Version 2 — final (2026-11-02): it adds features to version 1 and leaves version 1 unchanged " +
                "(see Format version). Version 3 (2026-11-03): it adds features to version 2 and leaves versions 1 " +
                "and 2 unchanged. Version 4 (2026-11-13): it adds no field and changes only how a studio name " +
                "matches (studio fold 2, see Studio names). Version 5 (2026-11-13): it adds no field, keeps studio " +
                "fold 2, and spreads the end of the day as breaks (see The spread end of the day). Version 6 " +
                "(2026-12-04, ADR-0034): it adds no field, keeps everything version 5 does, and changes how a " +
                "`curated` channel with a pool of more than 1.5 epochs plays (see Curated passes, version 6). " +
                "Version 7 (2026-12-06, ADR-0035): it adds no field, keeps everything version 6 does, and changes " +
                "only the walk that orders a curated pass (see The fair walk, version 7). " +
                "Version 8 (2026-12-25, ADR-0037): it adds no field, keeps everything version 7 does, and " +
                "schedules the filler modes (see Filler). " +
                "Version 9 (2026-12-26, #781): it adds no field, keeps everything version 8 does, and makes a studio " +
                "exclusion fail closed (see Items and the pool, rule 3). " +
                "Any later change that alters a lineup needs `formatVersion` 10."
        assertTrue(banner in doc.lines(), "the final banner is missing")
        assertTrue("### Changes to version 1 (2026-10-19)" in doc.lines(), "the amendment section is missing")
        assertTrue(doc.lines().none { it.startsWith("> Draft") }, "a Draft banner remains")
        assertTrue("**Version 2 is final**" in doc, "the Format version text does not say version 2 is final")
        assertTrue("**Version 2 is a Draft**" !in doc, "the Format version text still calls version 2 a Draft")
        assertTrue(
            "A later change that alters a lineup needs `formatVersion` 10." in doc,
            "the version 10 rule must apply now that version 9 is defined",
        )
        assertTrue(
            "A later change that alters a lineup needs `formatVersion` 5." !in doc,
            "the version 5 rule is stale now that version 5 is defined",
        )
        for (h in listOf("items and the pool", "building the schedule", "verify your client", "glossary")) {
            assertTrue(headings.any { h in it }, "no section heading mentions: $h")
        }
        assertTrue("will be published with F1.1" !in doc)
    }

    @Test
    fun noNoteSaysTheVectorsWillBePublishedLater() {
        assertTrue("will be published with F1.1" !in doc, "a stale 'will be published with F1.1' note")
    }

    @Test
    fun theVectorsListNamesExactlyTheFilesInTheVectorsFolder() {
        // The list is one bullet for version 1 and one more for each later version, each starting the same way.
        val lines = doc.lines()
        val starts = lines.indices.filter { lines[it].startsWith("- `docs/rules-format/vectors/`") }
        assertTrue(starts.isNotEmpty(), "no vectors bullet under Files")
        val bullet =
            starts.joinToString(" ") { start ->
                lines.drop(start).takeWhile { it.isNotBlank() }.joinToString(" ")
            }
        val listed = Regex("`([a-z0-9-]+\\.json)`").findAll(bullet).map { it.groupValues[1] }.toSet()
        val onDisk =
            RulesFormatFiles.dir
                .resolve("vectors")
                .listFiles { f -> f.isFile && f.name.endsWith(".json") }
                .orEmpty()
                .map { it.name }
                .toSet()
        assertEquals(onDisk, listed, "the Files list and docs/rules-format/vectors/ must agree")
        assertTrue("lineup.json" in listed, "the lineup vectors are part of the contract")
    }

    @Test
    fun statesTheReaderAndWriterRules() {
        for (
        needle in
        listOf(
            "A writer that creates or edits rules must write the lowest `formatVersion` whose features they use.",
            "code points",
            "standard (non-daylight-saving) offset",
            "RFC 2119",
            "RFC 8174",
            "unsupported",
            "unpaired surrogate",
        )
        ) {
            assertTrue(needle in doc, "missing statement: $needle")
        }
        assertTrue("RANDOM_IN_ORDER" !in doc && "SHUFFLE" !in doc, "ordering modes are lowerCamel")
        assertTrue("`between-every-N`" !in doc && "`pad-to-grid`" !in doc, "filler modes are lowerCamel")
        assertTrue("Bounded integers" !in doc, "bounded integers belong to F1.1")
    }

    @Test
    fun mentionsEveryExampleFile() {
        val files = RulesFormatFiles.valid.keys
        assertTrue(files.isNotEmpty(), "no files in examples/")
        val missing = files.filter { "examples/$it" !in doc }
        assertTrue(missing.isEmpty(), "examples not mentioned in the document: $missing")
    }

    @Test
    fun everyCompleteJsonExampleInTheDocumentValidates() {
        val schema =
            SchemaRegistry
                .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(RulesFormatFiles.schemaFile.readText())
        val blocks =
            Regex("```json\\n(.*?)```", RegexOption.DOT_MATCHES_ALL)
                .findAll(doc)
                .map { it.groupValues[1] }
                .filter { "\"formatVersion\"" in it }
                .toList()
        assertTrue(blocks.isNotEmpty(), "no complete JSON examples in the document")
        for (b in blocks) assertTrue(schema.validate(b, InputFormat.JSON).isEmpty(), "invalid example in document:\n$b")
    }

    @Test
    fun theDocNamesEveryVersion2Feature() {
        val needles = listOf("rotation", "inOrder", "\"type\": \"item\"", "filters", "caps", "minMinutes", "maxMinutes")
        for (needle in needles) {
            assertTrue(needle in doc, "version 2 feature missing from the document: $needle")
        }
    }

    @Test
    fun theDocStatesTheCapDefaultsAndRange() {
        val line =
            doc.lines().firstOrNull { "caps" in it && "`3`" in it && "`1`" in it && "1 to 10" in it }
        assertTrue(line != null, "no line holds the caps defaults 3 and 1 and the range 1 to 10")
    }

    @Test
    fun theDocSaysCapsNeedAFullDayEpoch() {
        val flat = doc.replace(Regex("\\s+"), " ")
        assertTrue(
            "caps in force" in flat && "`timing.epochHours` below 24 is invalid" in flat,
            "the document must say a file with caps and an epochHours below 24 is invalid",
        )
    }

    @Test
    fun theVerifyListRejectsVersionEight() {
        val start = doc.lines().indexOfFirst { it.startsWith("## Verify your client") }
        assertTrue(start >= 0, "no Verify your client section")
        val section =
            doc
                .lines()
                .drop(start + 1)
                .takeWhile { !it.startsWith("## ") }
                .joinToString("\n")
        assertTrue("`formatVersion` 10 is not scheduled" in section, "item 9 must reject version 10")
        assertTrue("`formatVersion` 9 is not scheduled" !in section, "item 9 still rejects version 9")
        assertTrue("`formatVersion` 5 is not scheduled" !in section, "item 9 still rejects version 5")
    }

    @Test
    fun theDocNamesFormatVersionThree() {
        val needles =
            listOf(
                "This document defines versions `1`, `2`, `3`, `4`, `5`, `6`, `7`, `8` and `9`",
                "\"type\": \"studio\"",
                "`curated`",
                "`repeatGapMinutes`",
                "`pairUpToMinutes`",
                "`notGenres`",
                "`studios`",
                "`tags`",
                "`episode`",
                "`movie`",
                "keeps",
                "floorMod(n * k, s)",
                "studio fold",
                "180",
                "35",
            )
        for (needle in needles) assertTrue(needle in doc, "version 3 feature missing from the document: $needle")
        assertTrue(headings.any { "curated" in it } || doc.lines().any { it == "### `curated`" }, "no curated section")
    }

    // ADR-0026: the Studio fold 2 subsection, the empty-key rule, the gate and the version 4 schema.
    @Test
    fun theDocDescribesFormatVersionFour() {
        val flat = doc.replace(Regex("\\s+"), " ")
        assertTrue(doc.lines().any { it == "### Studio fold 2" }, "no Studio fold 2 subsection")
        for (needle in listOf(
            "**Version 4**",
            "**The empty-key rule.**",
            "**Writing version 4.**",
            "is **never** written back as 3",
            "channel-rules.v4.schema.json",
            "docs/adr/0026-studio-fold-2.md",
        )) {
            assertTrue(needle in flat, "missing: $needle")
        }
    }

    // The spread end of the day: its section, the break block, the constants and the version 5 schema.
    @Test
    fun theDocDescribesFormatVersionFive() {
        val flat = doc.replace(Regex("\\s+"), " ")
        assertTrue(doc.lines().any { it == "### The spread end of the day (version 5)" }, "no spread end section")
        for (needle in listOf(
            "**Version 5**",
            "- **Break**:",
            "BREAK_SPACING_MS = 9000000",
            "MIN_CARD_MS = 60000",
            "MAX_FIT_CANDIDATES = 64",
            "a break is never next to another break",
            "On a grid day a slate never directly precedes the closing break.",
            "Versions 1 to 4 never give a break.",
            "channel-rules.v5.schema.json",
            "lineup-v5.json",
        )) {
            assertTrue(needle in flat, "missing: $needle")
        }
    }

    // Curated passes: the section, the constants, the status, the schema and the vector files of version 6.
    @Test
    fun theDocDescribesFormatVersionSix() {
        val flat = doc.replace(Regex("\\s+"), " ")
        assertTrue(doc.lines().any { it == "### Curated passes, version 6" }, "no curated passes section")
        for (needle in listOf(
            "**Version 6**",
            "`ORIGIN = 20760`",
            "stationbreak.curated.pass.v6",
            "`mulHigh(a, b)`",
            "channel-rules.v6.schema.json",
            "lineup-v6.json",
            "key-order-v6.json",
            "repair-tail-v6.json",
            "frozen from the first build that reads it",
            "the member's 0-based position in the rotated list the day lays out (index 0 = the start run)",
            "a weight copy of an ID that is in Best counts as in Best",
        )) {
            assertTrue(needle in flat, "missing: $needle")
        }
        assertTrue("No released build reads it yet" !in flat, "version 6 is read by this build")
    }

    // The fair walk: the section, the rules, the status, the schema and the vector file of version 7.
    @Test
    fun theDocDescribesFormatVersionSeven() {
        val flat = doc.replace(Regex("\\s+"), " ")
        assertTrue(doc.lines().any { it == "### The fair walk, version 7" }, "no fair walk section")
        for (needle in listOf(
            "**Version 7**",
            "tab(g, j) = (j * JIT + jit(g)) / u(g)",
            "`4 * u(g) * G > 3 * L`",
            "gap(g) = floorDiv(3 * L, 5 * u(g))",
            "channel-rules.v7.schema.json",
            "key-order-v7.json",
            "lineup-v7.json",
            "repair-tail-v7.json",
            "above `u = 2^20` a port must compare the products in 128 bits",
            "frozen from the first build that reads it",
            "the group that aired **longest ago**",
        )) {
            assertTrue(needle in flat, "missing: $needle")
        }
    }

    @Test
    fun theDocDescribesFormatVersionEight() {
        val flat = doc.replace(Regex("\\s+"), " ")
        for (needle in listOf(
            "**Version 8**",
            "schedules the filler modes",
            "channel-rules.v8.schema.json",
            "filler-v8.json",
            "`filler.source` may be left out",
            "frozen from the first build that reads it",
        )) {
            assertTrue(needle in flat, "missing: $needle")
        }
    }

    @Test
    fun theDocDescribesFormatVersionNine() {
        val flat = doc.replace(Regex("\\s+"), " ")
        for (needle in listOf(
            "**Version 9**",
            "`studio` exclusion fails closed",
            "channel-rules.v9.schema.json",
            "studio-exclusion-v9.json",
            "in a file that says 1 to 8 it uses the episode's own studios only",
        )) {
            assertTrue(needle in flat, "missing: $needle")
        }
    }

    @Test
    fun theDocStatesTheCuratedDefaultsAndRanges() {
        val flat = doc.replace(Regex("\\s+"), " ")
        assertTrue("`repeatGapMinutes` (0 to 1440, default `180`)" in flat, "repeatGapMinutes: range and default")
        assertTrue("`pairUpToMinutes` (1 to 1440, default `35`)" in flat, "pairUpToMinutes: range and default")
        assertTrue("restarts at the start of each day" in flat, "the repeat gap restarts each day")
    }

    @Test
    fun everyVersion3ExampleIsMentionedInTheDocument() {
        val files = RulesFormatFiles.validV3.keys
        assertTrue(files.isNotEmpty(), "no files in examples/v3/")
        val missing = files.filter { "examples/v3/$it" !in doc }
        assertTrue(missing.isEmpty(), "version 3 examples not mentioned in the document: $missing")
        assertTrue("examples/invalid/v3-feature-in-v2.json" in doc, "the invalid version 3 example is not mentioned")
        assertTrue("channel-rules.v3.schema.json" in doc, "the version 3 schema is not mentioned")
    }

    @Test
    fun theDocHasASectionForFilters() {
        assertTrue(headings.any { "filters" in it }, "no section heading mentions: filters")
    }

    private companion object {
        val topics =
            listOf(
                "version",
                "sources",
                "exclusions",
                "ordering",
                "timing",
                "filler",
                "seed",
                "rating",
                "item id",
                "string matching",
                "unknown",
            )
        val ladderRows =
            listOf(
                "| 0 | TV-Y, TV-G, G, Approved |",
                "| 1 | TV-Y7, TV-Y7-FV |",
                "| 2 | TV-PG, PG |",
                "| 3 | PG-13 |",
                "| 4 | TV-14 |",
                "| 5 | R |",
                "| 6 | TV-MA, NC-17 |",
                "| 7 | TV-X, TV-AO |",
            )
    }
}

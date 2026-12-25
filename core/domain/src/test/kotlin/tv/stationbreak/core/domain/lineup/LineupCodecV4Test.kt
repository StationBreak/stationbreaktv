// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import tv.stationbreak.core.domain.lineup.repair.HALF_HOUR_MS
import tv.stationbreak.core.domain.lineup.repair.KeptBlock
import tv.stationbreak.core.domain.lineup.repair.KeptContent
import tv.stationbreak.core.domain.lineup.repair.NOW_MS
import tv.stationbreak.core.domain.lineup.repair.TodayRepairs
import tv.stationbreak.core.domain.lineup.repair.everyKeptContent
import tv.stationbreak.core.domain.lineup.repair.fixOf
import tv.stationbreak.core.domain.lineup.repair.repairOf
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LineupCodecV4Test {
    private val lineup =
        lineupOf(
            starter("laughs", 1, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))),
            leftovers("odds-and-ends", 199, null),
        )
    private val meta = RefreshMeta(4L, 5L, listOf("lib-a"), 6L)

    private val repairs =
        TodayRepairs(
            selection =
                listOf(
                    repairOf(n = 1L, seq = 4L),
                    repairOf(channel = "leftovers:odds-and-ends", n = 2L, seq = 5L, hidden = HiddenReason.NoMatches),
                ),
            fixes = listOf(fixOf(seq = 4L), fixOf(n = 2L, blockStartMs = NOW_MS + 4 * HALF_HOUR_MS, gone = 91)),
            lastSeq = 9L,
        )

    private fun tree(bytes: ByteArray): JsonObject = Json.parseToJsonElement(bytes.decodeToString()).jsonObject

    private fun loaded(bytes: ByteArray) = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes))

    private fun withRepairs(
        bytes: ByteArray,
        version: Int?,
        edit: (JsonObject) -> JsonElement,
    ): ByteArray {
        val root = tree(bytes)
        val changed = if (version == null) root else JsonObject(root + ("version" to JsonPrimitive(version)))
        val repairsNow = checkNotNull(root["repairs"]).jsonObject
        return Json
            .encodeToString(JsonElement.serializer(), JsonObject(changed + ("repairs" to edit(repairsNow))))
            .encodeToByteArray()
    }

    @Test
    fun v4RoundTrip_keepsRepairsExactly() {
        val bytes = LineupCodec.encode(lineup, meta, repairs)
        assertEquals(4, (tree(bytes)["version"] as JsonPrimitive).content.toInt())
        assertEquals(LineupCodec.Decoded.Loaded(lineup, meta, repairs, fileVersion = 4), LineupCodec.decode(bytes))
        // And again: what was read writes back to the same bytes.
        val again = loaded(bytes)
        assertTrue(bytes.contentEquals(LineupCodec.encode(again.lineup, again.meta, again.repairs)))
    }

    @Test
    fun anUnknownTailHiddenName_readsAsNone_andTheFileStaysReadable() {
        val bytes = LineupCodec.encode(lineup, meta, repairs)
        val newer =
            withRepairs(bytes, version = null) { r ->
                val selection =
                    (checkNotNull(r["selection"]) as kotlinx.serialization.json.JsonArray).map { entry ->
                        val fields = entry.jsonObject
                        val newer = "hidden" to JsonPrimitive("AReasonFromANewerApp")
                        if ("hidden" in fields) JsonObject(fields + newer) else fields
                    }
                JsonObject(r + ("selection" to kotlinx.serialization.json.JsonArray(selection)))
            }

        val read = loaded(newer)

        assertEquals(listOf(null, null), read.repairs.selection.map { it.tailHidden })
        assertEquals(repairs.selection.map { it.copy(tailHidden = null) }, read.repairs.selection)
        assertEquals(repairs.fixes, read.repairs.fixes)
    }

    @Test
    fun v4Encoding_isCompact_blocksAreIntegerArrays() {
        val bytes = LineupCodec.encode(lineup, meta, TodayRepairs(selection = listOf(repairOf())))
        val first = checkNotNull(tree(bytes)["repairs"]).jsonObject
        val text = first.toString()
        assertTrue("[0," in text, "blocks are [startDelta, length, idIndex, mediaStart]: $text")
        assertFalse("startMs" in text, "no long field names per block")
    }

    @Test
    fun noRepairs_writesVersion3() {
        val plain = LineupCodec.encode(lineup, meta)
        assertEquals(3, (tree(plain)["version"] as JsonPrimitive).content.toInt())
        assertFalse("repairs" in tree(plain))
        assertTrue(plain.contentEquals(LineupCodec.encode(lineup, meta, TodayRepairs.NONE)))
        assertEquals(LineupCodec.Decoded.Loaded(lineup, meta, fileVersion = 3), LineupCodec.decode(plain))
    }

    @Test
    fun repairsKeyInV3File_isUnreadable() {
        val v4 = LineupCodec.encode(lineup, meta, repairs)
        for (version in listOf(1, 2, 3)) {
            val older = withRepairs(v4, version) { it }
            assertEquals(LineupCodec.Decoded.Unreadable, LineupCodec.decode(older), "v$version")
        }
    }

    @Test
    fun aVersion5File_isNewer() {
        val v4 = LineupCodec.encode(lineup, meta, repairs)
        val root = tree(v4)
        val newer = LineupCodec.VERSION + 1
        val file = JsonObject(root + ("version" to JsonPrimitive(newer)))
        val bytes = Json.encodeToString(JsonElement.serializer(), file)
        assertEquals(LineupCodec.Decoded.NewerVersion(newer), LineupCodec.decode(bytes.encodeToByteArray()))
    }

    // A record that does not read loads the lineup with none: never a reason to set the lineup aside.
    private fun assertRecordUnreadable(bytes: ByteArray) {
        val read = loaded(bytes)
        assertEquals(lineup, read.lineup)
        assertEquals(meta, read.meta)
        assertEquals(TodayRepairs.NONE, read.repairs)
        assertTrue(read.repairsUnreadable)
    }

    @Test
    fun anUnknownKeyOrBadShapeInRepairs_loadsTheLineupWithNoRecord() {
        val v4 = LineupCodec.encode(lineup, meta, repairs)
        val bad =
            listOf<(JsonObject) -> JsonElement>(
                { JsonObject(it + ("surprise" to JsonPrimitive(1))) },
                { JsonPrimitive("nope") },
                { JsonObject(it + ("selection" to JsonPrimitive(1))) },
                { JsonObject(it + ("selection" to it.getValue("selection").let { s -> JsonObject(mapOf("x" to s)) })) },
            )
        for (edit in bad) assertRecordUnreadable(withRepairs(v4, null, edit))
        assertFalse(loaded(v4).repairsUnreadable, "the control reads")
    }

    @Test
    fun twoSelectionRepairsOfOneChannelDayWithOneSeq_loadsTheLineupWithNoRecord() {
        val twice = repairs.copy(selection = listOf(repairOf(n = 1L, seq = 4L), repairOf(n = 1L, seq = 4L)))
        assertRecordUnreadable(LineupCodec.encode(lineup, meta, twice))
    }

    @Test
    fun threeSelectionRepairsOfOneChannelDay_loadsTheLineupWithNoRecord() {
        val three = (4L..6L).map { repairOf(n = 1L, seq = it) }
        assertRecordUnreadable(LineupCodec.encode(lineup, meta, repairs.copy(selection = three)))
    }

    @Test
    fun aFixKeepsTheSeqOfTheRepairItPatches() {
        val read = loaded(LineupCodec.encode(lineup, meta, repairs)).repairs
        assertEquals(listOf(4L, 0L), read.fixes.map { it.seq })
    }

    @Test
    fun twoSelectionRepairsOfOneChannelDay_ofTwoSeqs_roundTrip() {
        // The shown one and a later one whose selection is being saved.
        val both = repairs.copy(selection = listOf(repairOf(n = 1L, seq = 4L), repairOf(n = 1L, seq = 5L)))
        assertEquals(both, loaded(LineupCodec.encode(lineup, meta, both)).repairs)
    }

    @Test
    fun aMissingRequiredKey_loadsTheLineupWithNoRecord() {
        val v4 = LineupCodec.encode(lineup, meta, repairs)

        fun withoutInFirst(
            list: String,
            key: String,
        ): (JsonObject) -> JsonElement =
            { r ->
                val entries = (checkNotNull(r[list]) as kotlinx.serialization.json.JsonArray).toMutableList()
                entries[0] = JsonObject(entries[0].jsonObject - key)
                JsonObject(r + (list to kotlinx.serialization.json.JsonArray(entries)))
            }
        for (key in listOf("seq", "from", "b", "ch", "ids")) {
            assertRecordUnreadable(withRepairs(v4, null, withoutInFirst("selection", key)))
        }
        for (key in listOf("gone", "p", "blockStart", "seq")) {
            assertRecordUnreadable(withRepairs(v4, null, withoutInFirst("fixes", key)))
        }
    }

    @Test
    fun aBlockNamingAnIdOutsideTheTable_loadsTheLineupWithNoRecord() {
        val text = LineupCodec.encode(lineup, meta, TodayRepairs(selection = listOf(repairOf()))).decodeToString()
        // The first block is [0, length, 0, mediaStart]: point it at index 99.
        val broken = text.replaceFirst(Regex("""\[0,(\d+),0,"""), "[0,\$1,99,")
        assertTrue(broken != text)
        assertRecordUnreadable(broken.encodeToByteArray())
    }

    @Test
    fun aV4FileWithEmptyRepairsObject_loadsAsNone() {
        val v4 = LineupCodec.encode(lineup, meta, repairs)
        val bytes = withRepairs(v4, null) { JsonObject(emptyMap()) }
        val read = loaded(bytes)
        assertEquals(TodayRepairs.NONE, read.repairs)
        assertEquals(4, read.fileVersion)
    }

    // A new HiddenReason value is a schema change of the stored repairs: bump LineupCodec.VERSION and update this test.
    // The one exception is a label that the repairer records under an old name (`NoTitleSaysWhoItIsFor` is recorded as
    // `NothingMadeForKids`, #1444), so it never reaches the file.
    @Test
    fun theHiddenReasonsArePinnedToTheFileVersion() {
        assertEquals(
            listOf(
                "CollectionsNotSynced",
                "HouseholdCollectionsOff",
                "LibraryNotChosen",
                "NoMatches",
                "NothingMadeForKids",
                "ChildrensRatingsOnly",
                "AllExcluded",
                "AllFilteredOut",
                "AllBlockedByCeiling",
                "EmptyToday",
                "NoTitleSaysWhoItIsFor",
            ),
            HiddenReason.entries.map { it.name },
            GUARD,
        )
        assertEquals(9, LineupCodec.VERSION, GUARD)
    }

    @Test
    fun aNullRepairsKeyInAnOlderFile_isUnreadable() {
        val v3 = LineupCodec.encode(lineup, meta)
        val root = tree(v3)
        for (version in listOf(1, 2, 3)) {
            val text =
                Json.encodeToString(
                    JsonElement.serializer(),
                    JsonObject(root + ("version" to JsonPrimitive(version)) + ("repairs" to JsonNull)),
                )
            assertEquals(LineupCodec.Decoded.Unreadable, LineupCodec.decode(text.encodeToByteArray()), "v$version")
        }
    }

    @Test
    fun anIdRepeatedInATable_loadsTheLineupWithNoRecord_butAnUnusedOneIsFine() {
        val text = LineupCodec.encode(lineup, meta, TodayRepairs(selection = listOf(repairOf()))).decodeToString()
        val ids = Regex(""""ids":\["([0-9a-f]+)"""").find(text)!!.groupValues[1]
        val repeated = text.replaceFirst(""""ids":["$ids"""", """"ids":["$ids","$ids"""")
        assertRecordUnreadable(repeated.encodeToByteArray())
        val unused = text.replaceFirst(""""ids":["$ids"""", """"ids":["$ids","${"f".repeat(32)}"""")
        assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(unused.encodeToByteArray()))
    }

    private fun roundTrips(
        record: TodayRepairs,
        version: Int = 4,
    ) {
        val bytes = LineupCodec.encode(lineup, meta, record)
        assertEquals(LineupCodec.Decoded.Loaded(lineup, meta, record, fileVersion = version), LineupCodec.decode(bytes))
    }

    @Test
    fun gapsBetweenBlocks_roundTrip() {
        val base = repairOf()
        val gappy = base.blocks.mapIndexed { i, b -> b.copy(startMs = b.startMs + i, endMs = b.endMs + i + 1) }
        roundTrips(TodayRepairs(selection = listOf(base.copy(blocks = gappy))))
        val fix = fixOf()
        val pieces = fix.pieces.mapIndexed { i, b -> b.copy(startMs = b.startMs + 5 * i, endMs = b.endMs + 5 * i) }
        roundTrips(TodayRepairs(fixes = listOf(fix.copy(pieces = pieces))))
    }

    @Test
    fun emptyLists_roundTrip() {
        val bare = repairOf().copy(libraries = emptySet(), blocks = emptyList(), pinLibrary = null)
        roundTrips(TodayRepairs(selection = listOf(bare), fixes = listOf(fixOf().copy(pieces = emptyList()))))
    }

    @Test
    fun veryLargeTimes_roundTrip() {
        val big = (1L shl 52) - 1_000_000L
        val block = KeptBlock(big, big + HALF_HOUR_MS, KeptContent.Program(id(7), big / 2))
        val repair =
            repairOf().copy(
                dayEndMs = big + HALF_HOUR_MS,
                atMs = big,
                keptFromMs = big,
                pinEndMs = big + HALF_HOUR_MS,
                seq = Long.MAX_VALUE,
                blocks = listOf(block),
            )
        val fix = fixOf().copy(dayEndMs = big + HALF_HOUR_MS, blockStartMs = big, blockEndMs = big + HALF_HOUR_MS)
        roundTrips(TodayRepairs(listOf(repair), listOf(fix.copy(pieces = listOf(block))), lastSeq = Long.MAX_VALUE))
    }

    // A repair with a station break in its tail, and a fix whose last piece is a break.
    private fun withABreak(): TodayRepairs {
        val base = repairOf(seq = 4L)
        val blocks =
            base.blocks.mapIndexed { i, b ->
                if (i == 2) b.copy(content = KeptContent.Break) else b
            }
        val fix = fixOf(seq = 4L)
        val pieces = fix.pieces.dropLast(1) + fix.pieces.last().copy(content = KeptContent.Break)
        return TodayRepairs(selection = listOf(base.copy(blocks = blocks)), fixes = listOf(fix.copy(pieces = pieces)))
    }

    @Test
    fun aBreakBlockRoundTripsThroughTheRepairsCodec() {
        val record = withABreak()
        roundTrips(record, version = 9)
        val rows = tree(LineupCodec.encode(lineup, meta, record))["repairs"]!!.jsonObject.toString()
        assertTrue("-2,0]" in rows, "a break is the index -2 with the media start a slate writes: $rows")
    }

    @Test
    fun everyKeptContentKindRoundTripsThroughTheRepairsCodec() {
        val kinds = everyKeptContent()
        assertEquals(
            KeptContent::class.java.permittedSubclasses.toSet(),
            kinds.map { it.javaClass }.toSet(),
            "every kind of kept content is in everyKeptContent(), so this round trip covers it",
        )
        val start = NOW_MS
        val blocks = kinds.mapIndexed { i, c -> KeptBlock(start + i * HALF_HOUR_MS, start + (i + 1) * HALF_HOUR_MS, c) }
        val end = start + kinds.size * HALF_HOUR_MS
        val repair = repairOf().copy(keptFromMs = start, blocks = blocks, dayEndMs = end)
        val fix = fixOf().copy(blockStartMs = start, blockEndMs = end, pieces = blocks)
        val read =
            loaded(
                LineupCodec.encode(lineup, meta, TodayRepairs(selection = listOf(repair), fixes = listOf(fix))),
            )
        assertFalse(read.repairsUnreadable)
        assertEquals(
            blocks,
            read.repairs.selection
                .single()
                .blocks,
        )
        assertEquals(
            blocks,
            read.repairs.fixes
                .single()
                .pieces,
        )
    }

    @Test
    fun aSlateOrBreakRowWithAMediaStart_loadsTheLineupWithNoRecord() {
        val text = LineupCodec.encode(lineup, meta, withABreak()).decodeToString()
        assertTrue(",-1,0]" in text && ",-2,0]" in text)
        assertRecordUnreadable(text.replaceFirst(",-1,0]", ",-1,5]").encodeToByteArray())
        assertRecordUnreadable(text.replaceFirst(",-2,0]", ",-2,5]").encodeToByteArray())
    }

    @Test
    fun aLineupWithABreakInItsRepairsIsVersion9() {
        val bytes = LineupCodec.encode(lineup, meta, withABreak())
        assertEquals(9, (tree(bytes)["version"] as JsonPrimitive).content.toInt())
        assertEquals(9, loaded(bytes).fileVersion)
        assertFalse(loaded(bytes).repairsUnreadable)
    }

    @Test
    fun anExistingV4FileWithRepairsStillLoads() {
        // Written by the build before the break kind, with this test's lineup, meta and repairs: its bytes are frozen.
        val file = checkNotNull(javaClass.getResourceAsStream("/lineup/lineup-v4-repairs.json")).readBytes()
        assertEquals(LineupCodec.Decoded.Loaded(lineup, meta, repairs, fileVersion = 4), LineupCodec.decode(file))
        val read = loaded(file)
        assertTrue(file.contentEquals(LineupCodec.encode(read.lineup, read.meta, read.repairs)), "writes back as is")
    }

    @Test
    fun anUnknownBlockIndexBelowTheBreak_loadsTheLineupWithNoRecord() {
        val text = LineupCodec.encode(lineup, meta, repairs).decodeToString()
        assertRecordUnreadable(text.replaceFirst(",-1,0]", ",-3,0]").encodeToByteArray())
    }

    private companion object {
        const val GUARD = "A new HiddenReason value is a schema change: bump LineupCodec.VERSION and update this test"
    }
}

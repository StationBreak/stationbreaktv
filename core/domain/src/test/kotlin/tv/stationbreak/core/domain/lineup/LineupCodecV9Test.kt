// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import tv.stationbreak.core.domain.lineup.repair.HALF_HOUR_MS
import tv.stationbreak.core.domain.lineup.repair.KeptBlock
import tv.stationbreak.core.domain.lineup.repair.KeptContent
import tv.stationbreak.core.domain.lineup.repair.NOW_MS
import tv.stationbreak.core.domain.lineup.repair.TodayRepairs
import tv.stationbreak.core.domain.lineup.repair.fixOf
import tv.stationbreak.core.domain.lineup.repair.repairOf
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Lineup file version 9 (#1638): a station-break row or a household fix in the repair record. */
class LineupCodecV9Test {
    private val lineup = lineupOf(starter("laughs", 1, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))))
    private val meta = RefreshMeta(4L, 5L, listOf("lib-a"), 6L)

    private val plainRepair = repairOf(n = 1L, seq = 4L)
    private val breakRepair =
        plainRepair.copy(
            blocks = plainRepair.blocks.dropLast(1) + plainRepair.blocks.last().copy(content = KeptContent.Break),
        )
    private val lost = fixOf(seq = 4L)
    private val household =
        fixOf(n = 2L, blockStartMs = NOW_MS + 4 * HALF_HOUR_MS, gone = 91, seq = 4L, household = true)

    private val plain = TodayRepairs(selection = listOf(plainRepair), fixes = listOf(lost))
    private val withBreak = TodayRepairs(selection = listOf(breakRepair), fixes = listOf(lost))
    private val withHousehold = TodayRepairs(selection = listOf(plainRepair), fixes = listOf(lost, household))

    private fun versionOf(bytes: ByteArray): Int {
        val root = Json.parseToJsonElement(bytes.decodeToString()).jsonObject
        return (root.getValue("version") as JsonPrimitive).content.toInt()
    }

    private fun withVersion(
        bytes: ByteArray,
        version: Int,
    ): ByteArray {
        val root = Json.parseToJsonElement(bytes.decodeToString()).jsonObject
        return JsonObject(root + ("version" to JsonPrimitive(version))).toString().encodeToByteArray()
    }

    private fun loaded(bytes: ByteArray) = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes))

    @Test
    fun version9IsTheNewest() {
        assertEquals(9, LineupCodec.VERSION)
        assertEquals(LineupCodec.REPAIR_FIXES_VERSION, LineupCodec.VERSION)
    }

    @Test
    fun aRecordOfProgrammesSlatesAndLostFixesIsStillVersion4() {
        assertEquals(4, versionOf(LineupCodec.encode(lineup, meta, plain)))
        assertEquals(3, versionOf(LineupCodec.encode(lineup, meta)))
    }

    @Test
    fun aBreakRowWritesVersion9AndRoundTrips() {
        val bytes = LineupCodec.encode(lineup, meta, withBreak)
        assertEquals(9, versionOf(bytes))
        assertTrue(bytes.decodeToString().contains(",-2,0]"), "the -2 row is in the file")
        val read = loaded(bytes)
        assertEquals(withBreak, read.repairs)
        assertEquals(9, read.fileVersion)
    }

    @Test
    fun aBreakInAFixPieceWritesVersion9() {
        val piece = KeptBlock(NOW_MS, NOW_MS + HALF_HOUR_MS, KeptContent.Break)
        val record = TodayRepairs(fixes = listOf(lost.copy(pieces = listOf(piece))))
        assertEquals(9, versionOf(LineupCodec.encode(lineup, meta, record)))
    }

    @Test
    fun aHouseholdFixWritesVersion9AndRoundTrips() {
        val bytes = LineupCodec.encode(lineup, meta, withHousehold)
        assertEquals(9, versionOf(bytes))
        val read = loaded(bytes)
        assertEquals(withHousehold, read.repairs)
        assertEquals(9, read.fileVersion)
    }

    // What shipped builds wrote: the same record, under version 4 to 8. It must read, and read the same.
    @Test
    fun aFileSavedAt4To8WithABreakRowOrAHouseholdKeyStillLoadsUnchanged() {
        for ((record, name) in listOf(withBreak to "break", withHousehold to "household")) {
            for (version in 4..8) {
                val old = withVersion(LineupCodec.encode(lineup, meta, record), version)
                val read = loaded(old)
                assertEquals(record, read.repairs, "$name at $version")
                assertEquals(false, read.repairsUnreadable, "$name at $version")
                assertEquals(version, read.fileVersion, "$name at $version")
                assertEquals(9, versionOf(LineupCodec.encode(read.lineup, read.meta, read.repairs)), "re-saved")
            }
        }
    }

    @Test
    fun aVersion9FileWithNeitherStillReads() {
        val read = loaded(withVersion(LineupCodec.encode(lineup, meta, plain), 9))
        assertEquals(plain, read.repairs)
        assertEquals(9, read.fileVersion)
    }

    @Test
    fun version10IsNewer() {
        val bytes = withVersion(LineupCodec.encode(lineup, meta, withBreak), 10)
        assertEquals(LineupCodec.Decoded.NewerVersion(10), LineupCodec.decode(bytes))
    }
}

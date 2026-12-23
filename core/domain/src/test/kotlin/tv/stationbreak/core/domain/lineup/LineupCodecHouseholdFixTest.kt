// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import tv.stationbreak.core.domain.lineup.repair.HALF_HOUR_MS
import tv.stationbreak.core.domain.lineup.repair.NOW_MS
import tv.stationbreak.core.domain.lineup.repair.TodayRepairs
import tv.stationbreak.core.domain.lineup.repair.fixOf
import tv.stationbreak.core.domain.lineup.repair.repairOf
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The optional `household` key of a fix (#1628): written only when true, and an old record reads as a lost fix. */
class LineupCodecHouseholdFixTest {
    private val lineup = lineupOf(starter("laughs", 1, ChannelState.On, rules("Laughs", Source.Genre("Comedy"))))
    private val meta = RefreshMeta(4L, 5L, listOf("lib-a"), 6L)
    private val lost = fixOf(seq = 4L)
    private val household =
        fixOf(n = 2L, blockStartMs = NOW_MS + 4 * HALF_HOUR_MS, gone = 91, seq = 4L, household = true)
    private val withHousehold =
        TodayRepairs(selection = listOf(repairOf(n = 1L, seq = 4L)), fixes = listOf(lost, household))

    private fun fixesOf(bytes: ByteArray) =
        Json
            .parseToJsonElement(bytes.decodeToString())
            .jsonObject
            .getValue("repairs")
            .jsonObject
            .getValue("fixes")
            .jsonArray
            .map { it.jsonObject }

    private fun loaded(bytes: ByteArray) = assertIs<LineupCodec.Decoded.Loaded>(LineupCodec.decode(bytes))

    @Test
    fun theFlagRoundTrips_andIsWrittenOnlyOnAHouseholdFix() {
        val bytes = LineupCodec.encode(lineup, meta, withHousehold)
        val (first, second) = fixesOf(bytes)
        assertFalse("household" in first, "a lost fix writes no key")
        assertEquals(JsonPrimitive(true), second["household"])
        val read = loaded(bytes)
        assertEquals(withHousehold, read.repairs)
        assertEquals(listOf(false, true), read.repairs.fixes.map { it.household })
        assertTrue(bytes.contentEquals(LineupCodec.encode(read.lineup, read.meta, read.repairs)), "writes back as is")
    }

    @Test
    fun aRecordWithNoHouseholdFix_isByteForByteWhatItWas() {
        val plain = TodayRepairs(selection = listOf(repairOf(n = 1L, seq = 4L)), fixes = listOf(lost))
        assertFalse(LineupCodec.encode(lineup, meta, plain).decodeToString().contains("household"))
    }

    @Test
    fun aFileWrittenBeforeTheKey_loadsItsFixesAsLostFixes() {
        val old = checkNotNull(javaClass.getResourceAsStream("/lineup/lineup-v4-repairs.json")).readBytes()
        val read = loaded(old)
        assertFalse(read.repairsUnreadable)
        assertTrue(read.repairs.fixes.isNotEmpty() && read.repairs.fixes.none { it.household })
    }

    @Test
    fun aBadHouseholdValue_loadsTheLineupWithNoRecord() {
        val bytes = LineupCodec.encode(lineup, meta, withHousehold)
        val root = Json.parseToJsonElement(bytes.decodeToString()).jsonObject
        for (bad in listOf<JsonElement>(JsonPrimitive(false), JsonPrimitive("true"), JsonPrimitive(1))) {
            val repairs = root.getValue("repairs").jsonObject
            val fixes = repairs.getValue("fixes").jsonArray
            val edited = fixes.map { JsonObject(it.jsonObject + ("household" to bad)) }
            val newRepairs = JsonObject(repairs + ("fixes" to JsonArray(edited)))
            val changed = JsonObject(root + ("repairs" to newRepairs))
            val read = loaded(Json.encodeToString(JsonElement.serializer(), changed).encodeToByteArray())
            assertTrue(read.repairsUnreadable, "household=$bad")
            assertEquals(TodayRepairs.NONE, read.repairs)
        }
    }
}

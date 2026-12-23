// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Numeric IDs (Emby, Plex) must reach the lineup as canonical IDs and go back to the server as the same numbers. */
class NumericIdsTest {
    @Test
    fun aNumberBecomesACanonicalIdAndComesBack() {
        for (wire in listOf("0", "1", "147", "9999999", Long.MAX_VALUE.toString())) {
            val id = NumericIds.fromWire(wire)
            assertNotNull(CanonicalId.parseCanonicalOrNull(id.value), "$wire is $id")
            assertEquals(wire, NumericIds.toWire(id))
        }
        assertEquals("00000000000000000000000000000093", NumericIds.fromWire("147").value)
    }

    @Test
    fun differentNumbersGiveDifferentIds() {
        val ids = (1L..500L).map { NumericIds.fromWire(it.toString()) }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun anIdThatIsNotAPlainNumberIsPassedThrough() {
        val guid = "3c8a1f0e5d2b4a6c9e7f1a2b3c4d5e6f"
        for (wire in listOf(guid, "movie1", "007", "-5", "12a", "9223372036854775808", "99999999999999999999")) {
            assertEquals(wire, NumericIds.fromWire(wire).value, wire)
            assertEquals(wire, NumericIds.toWire(ItemId(wire)), wire)
        }
    }

    @Test
    fun aCanonicalIdOfAnotherServerKindIsLeftAlone() {
        val jellyfinStyle = "0123456789abcdef0123456789abcdef"
        assertEquals(jellyfinStyle, NumericIds.toWire(ItemId(jellyfinStyle)))
        // Sixteen zeros then a value past Long.MAX is no number the adapter made.
        val tooBig = "0000000000000000ffffffffffffffff"
        assertEquals(tooBig, NumericIds.toWire(ItemId(tooBig)))
    }
}

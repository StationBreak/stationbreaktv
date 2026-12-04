// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model.ordering

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MulHighTest {
    private val max = 0xFFFFFFFFFFFFFFFFuL

    @Test
    fun theCheckValuesOfTheSpec() {
        assertEquals(0xFFFFFFFFFFFFFFFEuL, mulHigh(max, max))
        assertEquals(1uL, mulHigh(0x8000000000000000uL, 2uL))
        assertEquals(0uL, mulHigh(max, 1uL))
    }

    @Test
    fun smallAndZeroOperands() {
        assertEquals(0uL, mulHigh(0uL, max))
        assertEquals(0uL, mulHigh(12345uL, 6789uL))
        assertEquals(1uL, mulHigh(1uL shl 32, 1uL shl 32))
        assertEquals(0x7FFFFFFFFFFFFFFFuL, mulHigh(max, 0x8000000000000000uL))
    }

    @Test
    fun aProportionalStartIsAlwaysBelowTheCount() {
        var key = 1uL
        for (count in listOf(1uL, 2uL, 3uL, 64uL, 1000uL, 16_777_215uL)) {
            repeat(2000) {
                key = splitmix64(key)
                assertTrue(mulHigh(key, count) < count, "key $key count $count")
            }
            assertTrue(mulHigh(max, count) < count)
        }
    }
}

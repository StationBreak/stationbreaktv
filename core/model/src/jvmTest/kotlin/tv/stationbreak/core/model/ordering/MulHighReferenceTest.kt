// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model.ordering

import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals

class MulHighReferenceTest {
    private fun big(x: ULong) = BigInteger(x.toString())

    @Test
    fun matchesTheExactProductOnRandomPairs() {
        var state = 42uL
        repeat(20_000) {
            state = splitmix64(state)
            val a = state
            state = splitmix64(state)
            val b = state
            val expected = (big(a) * big(b)).shiftRight(64)
            assertEquals(expected.toString(), mulHigh(a, b).toString(), "a=$a b=$b")
        }
    }

    @Test
    fun matchesOnTheEdgesOfTheRange() {
        val edges =
            listOf(
                0uL,
                1uL,
                2uL,
                0xFFFFFFFFuL,
                0x100000000uL,
                0x7FFFFFFFFFFFFFFFuL,
                0x8000000000000000uL,
                ULong.MAX_VALUE,
            )
        for (a in edges) {
            for (b in edges) {
                assertEquals((big(a) * big(b)).shiftRight(64).toString(), mulHigh(a, b).toString(), "a=$a b=$b")
            }
        }
    }
}

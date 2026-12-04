// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.scheduler

import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals

class CuratedPassTagTest {
    // FNV-1a 64 as the spec writes it, on BigInteger so no wrap-around or sign is shared with the code under test.
    private fun fnv(text: String): BigInteger {
        val mod = BigInteger.ONE.shiftLeft(64)
        val prime = BigInteger("100000001b3", 16)
        var h = BigInteger("cbf29ce484222325", 16)
        for (b in text.toByteArray(Charsets.US_ASCII)) {
            h = h.xor(BigInteger.valueOf(b.toLong())).multiply(prime).mod(mod)
        }
        return h
    }

    @Test
    fun theTagIsFnv1a64OfTheSpecString() {
        assertEquals(fnv("stationbreak.curated.pass.v6").toString(), CuratedPasses.TAG.toString())
    }
}

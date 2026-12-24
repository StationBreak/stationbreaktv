// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlin.test.Test
import kotlin.test.assertEquals

class Rfc3986Test {
    @Test
    fun unreservedCharactersAreLeftAlone() {
        val unreserved = "ABCXYZabcxyz0123456789-._~"
        assertEquals(unreserved, Rfc3986.encode(unreserved))
    }

    @Test
    fun spacesQuotesAndSeparatorsAreEncoded() {
        assertEquals("a%20b%22%2C%20Token%3D%22x%2By%25", Rfc3986.encode("a b\", Token=\"x+y%"))
    }

    @Test
    fun controlCharactersAreEncoded() {
        assertEquals("%00%09%0D%0A%7F", Rfc3986.encode("\u0000\t\r\n\u007F"))
    }

    @Test
    fun multiByteCharactersAreEncodedByUtf8Byte() {
        assertEquals("%C3%A9%E2%82%AC%F0%9F%93%BA", Rfc3986.encode("\u00E9\u20AC\uD83D\uDCFA"))
    }
}

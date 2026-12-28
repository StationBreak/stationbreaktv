// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import org.junit.Assert.assertEquals
import org.junit.Test

/** The spellings the live read binds for a film name, so a device's `lower()` finds it either way (#651). */
class NameTermsTest {
    @Test
    fun anAsciiNameIsOneTerm() {
        assertEquals(listOf("film night"), nameTermsOf("film night"))
    }

    @Test
    fun anAccentedCapitalGivesBothTheAsciiFoldAndTheFullLowerCase() {
        // `foldNameAscii("Été Indien")` leaves the accented capital; a TV's SQLite lower() turns it into "é".
        assertEquals(listOf("Été indien", "été indien"), nameTermsOf("Été indien"))
    }

    @Test
    fun theFullLowerCaseDoesNotFollowTheLocale() {
        // Turkish dotted capital I: Locale.ROOT, never the device's locale.
        assertEquals(listOf("İstanbul", "i̇stanbul"), nameTermsOf("İstanbul"))
    }
}

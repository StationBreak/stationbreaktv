// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.ondemand

import kotlin.test.Test
import kotlin.test.assertEquals

class RecentSearchListTest {
    @Test
    fun theNewestComesFirstAndASearchInAnyCaseMovesUpInsteadOfRepeating() {
        val kept = RecentSearchList.with(listOf("blue", "Red"), "RED")
        assertEquals(listOf("RED", "blue"), kept)
    }

    @Test
    fun onlySixAreKept() {
        val kept = (1..9).fold(emptyList<String>()) { list, n -> RecentSearchList.with(list, "q$n") }
        assertEquals(listOf("q9", "q8", "q7", "q6", "q5", "q4"), kept)
    }

    @Test
    fun aBlankSearchIsNotKeptAndTextIsCleaned() {
        assertEquals(listOf("a"), RecentSearchList.with(listOf("a"), "   "))
        assertEquals("a b", RecentSearchList.clean("  a \n\t b\u0000 "))
        assertEquals(RecentSearchList.MAX_LENGTH, RecentSearchList.clean("x".repeat(500)).length)
    }
}

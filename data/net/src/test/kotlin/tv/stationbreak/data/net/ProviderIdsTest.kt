// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlin.test.Test
import kotlin.test.assertEquals

class ProviderIdsTest {
    @Test
    fun keysAreLowerCasedAndAnEntryThatFailsEitherTestIsDroppedNotRepaired() {
        val raw =
            listOf(
                "IMDB" to "tt0111161",
                "bad key" to "1",
                "k" to "a b",
                "k2" to "a;b",
                "k3" to "a=b",
                "k4" to "é",
                "k5" to "",
                "k6" to "x".repeat(65),
                "x".repeat(33) to "1",
                "ok" to "x".repeat(64),
            )

        assertEquals(mapOf("imdb" to "tt0111161", "ok" to "x".repeat(64)), cleanProviderIds(raw))
    }

    @Test
    fun keysThatDifferOnlyInCaseKeepTheValueOfTheOneThatSortsFirst() {
        assertEquals(mapOf("tmdb" to "1"), cleanProviderIds(listOf("tmdb" to "2", "TMDB" to "1")))
    }

    @Test
    fun atMostEightAreKeptAndImdbTmdbTvdbComeFirstThenKeyOrder() {
        val others = ('a'..'j').map { "$it" to "1" }
        val kept = cleanProviderIds(others + listOf("tvdb" to "3", "imdb" to "1", "tmdb" to "2"))

        assertEquals(8, kept.size)
        assertEquals(listOf("a", "b", "c", "d", "e", "imdb", "tmdb", "tvdb"), kept.keys.toList())
    }

    @Test
    fun theSameInputAlwaysGivesTheSameMap() {
        val raw = listOf("b" to "2", "a" to "1", "c" to "3")

        assertEquals(cleanProviderIds(raw), cleanProviderIds(raw.reversed()))
        assertEquals(emptyMap(), cleanProviderIds(emptyList()))
    }
}

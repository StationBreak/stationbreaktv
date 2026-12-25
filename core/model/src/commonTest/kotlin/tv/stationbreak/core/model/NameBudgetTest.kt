// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class NameBudgetTest {
    @Test
    fun theBudgetNumbersAreTheDocumentedOnes() {
        assertEquals(16, STUDIOS_MAX)
        assertEquals(64, GENRES_MAX)
        assertEquals(256, TAGS_MAX)
        assertEquals(256, NAME_MAX_LENGTH)
    }

    @Test
    fun keepsOrderAndSpellingUntouched() {
        val names = listOf("Anime", " spaced  name ", "", "  ", "Zed\u00C9")
        assertEquals(names, boundedNames(names, TAGS_MAX))
    }

    @Test
    fun dropsAnOverLongNameInsteadOfCuttingIt() {
        val fits = "a".repeat(NAME_MAX_LENGTH)
        val result = boundedNames(listOf("first", "b".repeat(NAME_MAX_LENGTH + 1), fits, "last"), 10)
        assertEquals(listOf("first", fits, "last"), result)
    }

    @Test
    fun stopsAtTheCapKeepingTheFirstNames() {
        val result = boundedNames((1..1000).map { "t$it" }, GENRES_MAX)
        assertEquals((1..GENRES_MAX).map { "t$it" }, result)
    }

    @Test
    fun droppedNamesDoNotCountAgainstTheCap() {
        val long = "x".repeat(NAME_MAX_LENGTH + 1)
        assertEquals(listOf("a", "b"), boundedNames(listOf(long, "a", null, long, "b", "c"), 2))
    }

    @Test
    fun nullEntriesAreDropped() {
        assertEquals(listOf("a", "b"), boundedNames(listOf(null, "a", null, "b"), 10))
    }

    @Test
    fun emptyAndNullInputGiveAnEmptyList() {
        assertEquals(emptyList(), boundedNames(null, 10))
        assertEquals(emptyList(), boundedNames(emptyList(), 10))
    }
}

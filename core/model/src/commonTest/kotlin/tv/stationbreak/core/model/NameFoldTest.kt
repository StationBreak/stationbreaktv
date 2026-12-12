// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class NameFoldTest {
    @Test
    fun foldsOnlyAsciiCapitals() {
        assertEquals("abc-xyz 09", foldNameAscii("ABC-XYZ 09"))
        assertEquals("\u00C9\u0130\u212A", foldNameAscii("\u00C9\u0130\u212A"))
    }

    private fun chars(vararg codes: Int) = codes.joinToString("") { Char(it).toString() }

    @Test
    fun aStudioNameLosesControlsFormatCharactersAndLoneSurrogatesAndTrims() {
        assertEquals("Lantern", cleanStudioName("Lan" + chars(0x202E, 0x200B, 7, 0x85, 0xFEFF, 0xD800) + "tern"))
        assertEquals("Lantern", cleanStudioName(" " + chars(0x200B) + "Lantern" + chars(0xDC00) + " "))
        assertEquals("", cleanStudioName(chars(0x202E, 0x200B, 0x2066, 0xFEFF)))
    }

    // The newer entries of the fixed table: a platform with older Unicode data must strip them too.
    @Test
    fun aStudioNameLosesTheNewerFormatCharactersFromTheFixedTable() {
        val supplementary = charArrayOf(Char(0xD80D), Char(0xDC30)).concatToString()
        assertEquals("ab", cleanStudioName("a" + chars(0x0890, 0x08E2, 0x180E) + "b"))
        assertEquals("ab", cleanStudioName("a" + supplementary + "b"))
        assertEquals("a" + chars(0x2065) + "b", cleanStudioName("a" + chars(0x2065) + "b"))
    }

    @Test
    fun aStudioNameIsTrimmedOfSpacesNoBreakSpacesAndIdeographicSpacesAtTheEndsOnly() {
        val padded = chars(0xA0, 0x20, 0x3000) + "A" + chars(0xA0) + "B" + chars(0xA0)
        assertEquals("A" + chars(0xA0) + "B", cleanStudioName(padded))
        assertEquals("", cleanStudioName(chars(0xA0, 0x3000, 9)))
    }

    @Test
    fun aStudioNameIsTrimmedOfEveryUnicodeSpaceSeparatorAtTheEnds() {
        assertEquals("Lantern", cleanStudioName(chars(0x2003) + "Lantern" + chars(0x2003)))
        assertEquals(cleanStudioName("Lantern"), cleanStudioName(chars(0x2003, 0x2009) + "Lantern" + chars(0x200A)))
        assertEquals("Lantern", cleanStudioName(chars(0x202F, 0x1680) + "Lantern" + chars(0x1680, 0x202F, 0x205F)))
        val zs = intArrayOf(0x20, 0xA0, 0x1680, 0x202F, 0x205F, 0x3000) + (0x2000..0x200A).toList().toIntArray()
        for (code in zs) {
            assertEquals("A", cleanStudioName(chars(code) + "A" + chars(code)), "U+" + code.toString(16))
            assertEquals("", cleanStudioName(chars(code, code)), "U+" + code.toString(16))
        }
    }

    @Test
    fun aStudioNameOfOnlySpaceSeparatorsIsBlankAndDropped() {
        assertEquals("", cleanStudioName(chars(0x2003, 0x2003)))
        assertEquals(listOf("lantern"), foldStudioNames(listOf(chars(0x2003), "Lantern", chars(0x202F, 0x1680))))
    }

    @Test
    fun aSpaceSeparatorInTheMiddleOfAStudioNameIsKept() {
        val inside = "A" + chars(0x2003, 0x202F, 0x1680, 0xA0) + "B"
        assertEquals(inside, cleanStudioName(chars(0x2003) + inside + chars(0x2003)))
    }

    @Test
    fun aStudioNameKeepsJoinersAndMapsLineAndTabCharactersToASpace() {
        assertEquals("A" + chars(0x200D, 0x200C) + "B", cleanStudioName("A" + chars(0x200D, 0x200C) + "B"))
        assertEquals("A B  C", cleanStudioName("A" + chars(9) + "B" + chars(13, 10) + "C"))
        assertEquals("A  B", cleanStudioName("A" + chars(0x2029, 0x2028) + "B"))
    }

    @Test
    fun aStudioNameKeepsAWellFormedSurrogatePairAndIsIdempotent() {
        val pair = "x" + chars(0xD83C, 0xDFAC) + "y"
        assertEquals(pair, cleanStudioName(pair))
        val once = cleanStudioName(" A" + chars(0x200B, 9) + "B ")
        assertEquals(once, cleanStudioName(once))
    }

    @Test
    fun aTextWithNoCapitalIsReturnedAsItIs() {
        val text = "comedy"
        assertSame(text, foldNameAscii(text))
    }

    @Test
    fun foldedNamesKeepOrderAndTheListWhenNothingChanges() {
        assertEquals(listOf("comedy", "sci-fi", "x"), foldNames(listOf("comedy", "Sci-Fi", "X")))
        val plain = listOf("a", "b")
        assertSame(plain, foldNames(plain))
        assertEquals(emptyList(), foldNames(emptyList()))
    }

    @Test
    fun distinctByFoldKeepsTheFirstSpellingInStringOrderOfEachGroup() {
        val names = listOf("action", "Drama", "ACTION", "Action", "", "drama", "Caf\u00E9", "caf\u00E9")
        assertEquals(listOf("ACTION", "Caf\u00E9", "Drama"), distinctByFold(names))
        assertEquals(distinctByFold(names), distinctByFold(names.reversed()))
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import org.junit.Assert.assertEquals
import org.junit.Test

/** What a screen reader says of a row (#1659): a title ending in a full stop is not followed by a second one. */
class SpokenSentencesTest {
    @Test
    fun aTitleEndingInAStopIsNotDoubled() {
        assertEquals("Sherlock Jr. Hide. 1 of 3", spokenSentences(listOf("Sherlock Jr.", "Hide", "1 of 3")))
    }

    @Test
    fun otherPartsAreJoinedAsBefore() {
        assertEquals("Nosferatu. Hide. 2 of 3", spokenSentences(listOf("Nosferatu", "Hide", "2 of 3")))
    }

    @Test
    fun anEllipsisKeepsItsOtherStops() {
        assertEquals("Wait... Hide", spokenSentences(listOf("Wait...", "Hide")))
    }

    @Test
    fun aBlankPartIsLeftOut() {
        assertEquals("Hide. 1 of 3", spokenSentences(listOf("", "Hide", "  ", "1 of 3")))
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.model.CanonicalId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The titles a viewer played (#95): kept as one canonical ID per line and read back as the same set. */
class PlayedIdsTest {
    private val one = CanonicalId.parse("0123456789abcdef0123456789abcdef")
    private val two = CanonicalId.parse("fedcba9876543210fedcba9876543210")

    @Test
    fun theTextReadsBackTheSameSetInOneOrder() {
        val played = PlayedIds.of(listOf(two, one, two))

        assertEquals("${one.value}\n${two.value}", played.text())
        assertEquals(played, PlayedIds.parse(played.text()))
        assertEquals(2, played.size)
        assertTrue(one in played)
        assertFalse(CanonicalId.parse("00000000000000000000000000000000") in played)
    }

    @Test
    fun aLineThatIsNotAnIdIsSkippedAndNothingIsNone() {
        assertEquals(PlayedIds.NONE, PlayedIds.parse(""))
        assertEquals(PlayedIds.of(listOf(one)), PlayedIds.parse("nope\n  ${one.value}  \n12345"))
        assertEquals(PlayedIds.NONE, PlayedIds.of(emptyList()))
    }

    @Test
    fun theStringShowsACountAndNoId() {
        assertEquals("PlayedIds(size=2)", PlayedIds.of(listOf(one, two)).toString())
    }
}

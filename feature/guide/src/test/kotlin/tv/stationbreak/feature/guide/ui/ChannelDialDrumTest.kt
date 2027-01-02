// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.feature.guide.GUIDE_VISIBLE_ROWS
import tv.stationbreak.feature.guide.firstVisibleRowFor
import tv.stationbreak.feature.guide.windowRow

/** What the drum shows at each slot (#2004): which row's number, and how faded and squashed it is (SPEC Q20). */
class ChannelDialDrumTest {
    private val count = 316

    @Test
    fun theLabelsAroundTheFocusAreTheNeighbouringRowsAtTheFirstMiddleAndLastChannel() {
        for (focused in listOf(0, 150, count - 1)) {
            val first = firstVisibleRowFor(focused, GUIDE_VISIBLE_ROWS, count)
            val rows = (0 until GUIDE_VISIBLE_ROWS).map { windowRow(first, it, count) }
            val middle = GUIDE_VISIBLE_ROWS / 2
            assertEquals(focused, rows[middle])
            for (offset in -middle..middle) assertEquals((focused + offset).mod(count), rows[middle + offset])
        }
    }

    @Test
    fun theDrumWrapsFromTheLastChannelToTheFirst() {
        val first = firstVisibleRowFor(count - 1, GUIDE_VISIBLE_ROWS, count)
        assertEquals(count - 2, windowRow(first, 1, count))
        assertEquals(0, windowRow(first, 3, count))
        assertEquals(1, windowRow(first, 4, count))
    }

    @Test
    fun theNumbersFadeAndSquashBySlotAsTheSpecSays() {
        val pitch = 42f
        val expected = listOf(Triple(0, 1.00f, 1.00f), Triple(1, 0.80f, 0.85f), Triple(2, 0.64f, 0.80f))
        for ((slots, scaleY, alpha) in expected) {
            for (sign in listOf(-1, 1)) {
                val look = drumLook(y = 100f + sign * slots * pitch, middle = 100f, pitch = pitch, fade = 1f)
                assertEquals(scaleY, look.scaleY, TOLERANCE)
                assertEquals(alpha, look.alpha, TOLERANCE)
            }
        }
    }

    @Test
    fun aNumberBetweenSlotsTakesAValueBetweenTheirs() {
        val look = drumLook(y = 100f + 1.5f * 42f, middle = 100f, pitch = 42f, fade = 1f)
        assertTrue(look.scaleY < 0.80f && look.scaleY > 0.64f)
        assertTrue(look.alpha < 0.85f && look.alpha > 0.80f)
    }

    private companion object {
        const val TOLERANCE = 1e-4f
    }
}

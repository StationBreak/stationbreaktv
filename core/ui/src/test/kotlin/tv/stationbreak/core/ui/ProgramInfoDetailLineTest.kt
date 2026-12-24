// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The info panel's one detail line (#432): the genres are last and capped, so the line never cuts the runtime. */
class ProgramInfoDetailLineTest {
    @Test
    fun theRuntimeComesBeforeALongGenreList() {
        val line = detailLineOf(1999, listOf("Action", "Adventure", "Comedy", "Crime"), "104 min")

        assertEquals("1999 · 104 min · Action, Adventure", line)
    }

    @Test
    fun whateverIsMissingIsLeftOut() {
        assertEquals("104 min", detailLineOf(null, emptyList(), "104 min"))
        assertEquals("1999 · Drama", detailLineOf(1999, listOf(" ", "Drama"), null))
    }

    @Test
    fun nothingToSayIsNull() {
        assertNull(detailLineOf(null, listOf(""), null))
    }
}

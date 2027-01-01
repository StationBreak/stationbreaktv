// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SlateFlowTest {
    private val top = 100.0
    private val bottom = 900.0

    @Test
    fun `the title sits above the blocks with no overlap for one or two status lines`() {
        for (status in 1..2) {
            val flow = slateFlow(2, status, true, top, bottom)
            val title = requireNotNull(flow.title)
            assertTrue(title < flow.blocksTop)
            assertTrue(flow.bottom <= bottom - 48.0)
            assertTrue(flow.top >= top)
        }
    }

    @Test
    fun `the block is centred on the opening`() {
        val flow = slateFlow(1, 1, true, top, bottom)
        assertEquals((top + bottom) / 2, (flow.top + flow.bottom) / 2, 0.001)
    }

    @Test
    fun `a second status line pushes the title down by one line and no more`() {
        val one = slateFlow(2, 1, true, top, bottom)
        val two = slateFlow(2, 2, true, top, bottom)
        assertEquals(FLOW_STATUS_STEP, (two.title!! - two.status) - (one.title!! - one.status), 0.001)
    }

    @Test
    fun `the title is dropped first when the column would end too low`() {
        val flow = slateFlow(2, 2, true, 0.0, 420.0)
        assertNull(flow.title)
    }
}

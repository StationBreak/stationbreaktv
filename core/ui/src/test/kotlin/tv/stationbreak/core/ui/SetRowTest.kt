// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test

class SetRowTest {
    @Test
    fun aRowLabelIs600AtRestAnd800WhenFocused() {
        assertEquals(FontWeight(600), setRowWeight(focused = false))
        assertEquals(FontWeight(800), setRowWeight(focused = true))
    }

    @Test
    fun theRowMeasuresAreTheSpecs() {
        assertEquals(7f, SetRow.Radius.value, 0f)
        assertEquals(5f, SetRow.PipSize.value, 0f)
        assertEquals(4f, SetRow.PipGap.value, 0f)
    }
}

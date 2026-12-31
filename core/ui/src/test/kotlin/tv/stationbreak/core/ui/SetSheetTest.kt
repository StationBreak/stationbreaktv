// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The settings panel measures of SPEC §3.8: 460 dp at Edge, text inset at the safe edge, one width on every page. */
class SetSheetTest {
    private val screen = DpSize(960.dp, 540.dp)

    @Test
    fun theSheetIs446DpFromTheSafeEdgeSoEdgeMakes460() {
        assertEquals(446f, SetSheet.Width.value, 0f)
        val edge = ScreenLayout.safeArea(screen, ScreenFit.Edge)
        assertEquals(460.4f, edge.left.value + SetSheet.Width.value, 0.1f)
    }

    @Test
    fun underSafeTheTextInsetStartsAtTheSafeLeftEdge() {
        val safe = ScreenLayout.safeArea(screen, ScreenFit.Safe)
        assertEquals(48f, safe.left.value, 0f)
        val ground = sheetGround(screen, safe, innerPadding = 16.dp, onRight = false)
        assertEquals(safe.left, ground.outer)
        assertEquals(27f, ground.top.value, 0f)
    }

    @Test
    fun theDimmedGuideBehindIsDarkerThanTheLegacyScrim() {
        assertTrue(SetSheet.SCRIM_ALPHA > SHEET_SCRIM_ALPHA)
    }
}

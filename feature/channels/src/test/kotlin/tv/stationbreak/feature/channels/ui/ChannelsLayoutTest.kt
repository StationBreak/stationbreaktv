// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.ui.ScreenLayout

/** The Channels screen's room at 960x540: the actions panel's bound (the properties sheet's is core:ui's). */
class ChannelsLayoutTest {
    private val screen = DpSize(960.dp, 540.dp)
    private val safe = ScreenLayout.safeArea(screen)

    @Test
    fun `the actions panel stops at the bottom of the safe area`() {
        val hole = ScreenLayout.pictureRect(screen)
        val top = hole.bottom + 16.dp
        // Hole: the guide tube's opening, 185.5 dp tall from 33 dp down: bottom 218.5, so the panel starts at 234.5.
        assertEquals(234.5f, top.value, 0.01f)
        assertEquals(278.5f, panelMaxHeight(top, safe.bottom).value, 0.01f)
    }

    @Test
    fun `a panel that starts below the safe area has no height`() {
        assertEquals(0.dp, panelMaxHeight(520.dp, 513.dp))
    }
}

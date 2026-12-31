// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SetLookTest {
    @Test
    fun theSetsColoursTakeTheGuideRolesTheyStandFor() {
        val look = setLook(SetColors.Night, GuideColors.Dark)
        assertEquals(SetColors.Night.panel, look.card)
        assertEquals(SetColors.Night.focusFill, look.focusFill)
        assertEquals(SetColors.Night.jadeProgress, look.progressFill)
        assertEquals(SetColors.Night.seam, look.line)
    }

    @Test
    fun amberIsNeverAGuideRole_soOnlyTheSetsFocusDrawsIt() {
        val look = setLook(SetColors.Night, GuideColors.Dark)
        assertNotEquals(SetColors.Night.focusAmber, look.accent)
        assertNotEquals(SetColors.Night.focusAmber, look.textPrimary)
        assertNotEquals(SetColors.Night.focusAmber, look.progressFill)
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Back that closes the quick-settings panel (#451): it can reach the app as the window gets its focus back, and
 * must not open the guide. Time is virtual: each event carries its own millisecond.
 */
class BackAfterWindowRegainedTest {
    private val held = HeldKeys()
    private val opened = mutableListOf<Long>()

    private fun back(
        type: KeyEventType,
        atMs: Long,
    ) = handleLiveKey(type, Key.Back, OverlayUp.None, held, guide = { if (it) opened += atMs }, atMs = atMs) {}

    @Test
    fun aBackPressedAndReleasedRightAfterTheFocusCameBackOpensNothing() {
        held.window.regained(1_000)
        assertTrue(back(KeyEventType.KeyDown, 1_050))
        assertTrue(back(KeyEventType.KeyUp, 1_120))
        assertEquals(emptyList<Long>(), opened)
    }

    @Test
    fun aReleaseAloneRightAfterTheFocusCameBackOpensNothingAndIsConsumed() {
        held.window.regained(1_000)
        assertTrue(back(KeyEventType.KeyUp, 1_040))
        assertEquals(emptyList<Long>(), opened)
    }

    @Test
    fun aBackAfterTheGraceOpensTheGuideAsBefore() {
        held.window.regained(1_000)
        assertTrue(back(KeyEventType.KeyDown, 1_000 + WINDOW_REGAIN_GRACE_MS + 1))
        assertTrue(back(KeyEventType.KeyUp, 1_400))
        assertEquals(listOf(1_400L), opened)
    }

    @Test
    fun withNoFocusChangeSeenABackOpensTheGuide() {
        assertTrue(back(KeyEventType.KeyDown, 10))
        assertTrue(back(KeyEventType.KeyUp, 90))
        assertEquals(listOf(90L), opened)
    }

    @Test
    fun aBackBeforeTheFocusCameBackIsNotTheOneThatClosedTheOtherWindow() {
        held.window.regained(1_000)
        assertFalse(held.window.justRegained(900))
        assertFalse(held.window.justRegained(null))
    }

    @Test
    fun theBackAfterTheIgnoredOneIsAnOrdinaryBack() {
        held.window.regained(1_000)
        back(KeyEventType.KeyDown, 1_050)
        back(KeyEventType.KeyUp, 1_100)
        back(KeyEventType.KeyDown, 1_500)
        back(KeyEventType.KeyUp, 1_560)
        assertEquals(listOf(1_560L), opened)
    }
}

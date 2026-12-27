// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.ui.ScreenFit

/** The question on leaving Settings after a change that waits for the next schedule (#1852). */
class RefreshTodayQuestionTest {
    private val pro = SettingsValues(pro = true)

    private fun SettingsPanel.press(
        key: Key,
        type: KeyEventType = KeyEventType.KeyDown,
    ): SettingsStep = checkNotNull(settingsStep(this, pro, key, type, 0)) { "$key was not kept" }

    // The panel after the viewer chose Station IDs on the Filler screen, as the sheet's own keys do it.
    private fun filled(): SettingsPanel {
        val opened = checkNotNull(SettingsPanel(SettingsRow.Filler).press(Key.DirectionCenter).panel)
        val down = checkNotNull(opened.press(Key.DirectionDown).panel)
        val step = down.press(Key.DirectionCenter)
        assertTrue(step.filler != null)
        // The viewer backs out of the Filler screen to the Playback rows.
        return checkNotNull(checkNotNull(step.panel).press(Key.Back, KeyEventType.KeyUp).panel)
    }

    private fun SettingsPanel.onHubBack(): SettingsStep {
        val onHub = copy(hub = SettingsGroup.Playback)
        return onHub.press(Key.Back, KeyEventType.KeyUp)
    }

    @Test
    fun aFillerChangeMarksTheVisit_andOtherSettingsDoNot() {
        assertTrue(filled().scheduleDirty)
        val theme = SettingsPanel(SettingsRow.Appearance).press(Key.DirectionRight)
        assertFalse(checkNotNull(theme.panel).scheduleDirty)
        val fit = SettingsPanel(SettingsRow.ScreenFit).press(Key.DirectionRight)
        assertEquals(ScreenFit.Edge, fit.fit)
        assertFalse(checkNotNull(fit.panel).scheduleDirty)
    }

    @Test
    fun leavingAfterAScheduleChange_asksOnce_onRefreshNow() {
        val step = filled().onHubBack()

        assertEquals(FamilyQuestion(FamilyAsk.RefreshToday), step.panel?.question)
        assertEquals(FamilyChoice.RefreshNow, step.panel?.question?.choice)
        assertFalse(step.refreshToday)
    }

    @Test
    fun leavingWithNoScheduleChange_closesTheSheetAtOnce() {
        val step = SettingsPanel(SettingsRow.Appearance).onHubBack()

        assertNull(step.panel)
        assertFalse(step.refreshToday)
    }

    @Test
    fun refreshNowClosesTheSheetAndAsksForTheRebuild() {
        val asking = checkNotNull(filled().onHubBack().panel)

        val step = asking.press(Key.DirectionCenter)

        assertNull(step.panel)
        assertTrue(step.refreshToday)
    }

    @Test
    fun waitUntilSixClosesTheSheetWithNoRebuild() {
        val asking = checkNotNull(filled().onHubBack().panel)
        val waiting = checkNotNull(asking.press(Key.DirectionDown).panel)
        assertEquals(FamilyChoice.Wait, waiting.question?.choice)

        val step = waiting.press(Key.DirectionCenter)

        assertNull(step.panel)
        assertFalse(step.refreshToday)
    }

    @Test
    fun backOnTheQuestionIsWaitUntilSix() {
        val asking = checkNotNull(filled().onHubBack().panel)

        val step = asking.press(Key.Back, KeyEventType.KeyUp)

        assertNull(step.panel)
        assertFalse(step.refreshToday)
    }
}

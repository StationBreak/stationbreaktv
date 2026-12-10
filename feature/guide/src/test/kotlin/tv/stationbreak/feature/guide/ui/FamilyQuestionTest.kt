// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.feature.guide.PinSubmit

/** The question before Remove PIN and Turn off Family Mode (#1296): its keys, and what each answer goes on to. */
class FamilyQuestionTest {
    private val withPin = SettingsValues(kidsPinSet = true, kidsOn = true)
    private val noPin = SettingsValues(kidsOn = false)

    private fun SettingsPanel.press(
        key: Key,
        values: SettingsValues = withPin,
    ): SettingsStep = checkNotNull(settingsStep(this, values, key, KeyEventType.KeyDown, 0)) { "$key was not kept" }

    private val digitKeys = mapOf('1' to Key.One, '2' to Key.Two, '3' to Key.Three, '4' to Key.Four)

    private fun asking(ask: FamilyAsk) = SettingsPanel(SettingsRow.RemovePin, question = FamilyQuestion(ask))

    @Test
    fun okOnTheRowsOpensTheirQuestions_onTheSafeAnswer() {
        val remove = SettingsPanel(SettingsRow.RemovePin).press(Key.DirectionCenter)
        assertEquals(FamilyQuestion(FamilyAsk.RemovePin), remove.panel?.question)
        val off = SettingsPanel(SettingsRow.TurnOffFamily).press(Key.DirectionCenter)
        assertEquals(FamilyQuestion(FamilyAsk.TurnOff), off.panel?.question)
        assertEquals(FamilyChoice.Stay, off.panel?.question?.choice)
    }

    @Test
    fun theKeysMoveBetweenAnswers_stopAtTheEnds_andBackIsTheSafeAnswer() {
        var panel = asking(FamilyAsk.TurnOff)
        panel = checkNotNull(panel.press(Key.DirectionUp).panel)
        assertEquals(0, panel.question?.focus)
        repeat(4) { panel = checkNotNull(panel.press(Key.DirectionDown).panel) }
        assertEquals(FamilyChoice.TurnOffClear, panel.question?.choice)
        val back = checkNotNull(settingsStep(panel, withPin, Key.Back, KeyEventType.KeyUp, 0))
        assertNull(back.panel?.question)
        assertEquals(SettingsRow.RemovePin, back.panel?.row)
        assertNull(settingsStep(panel, withPin, Key.MediaPlay, KeyEventType.KeyDown, 0))
    }

    @Test
    fun stayingAsksForNothing() {
        val step = asking(FamilyAsk.RemovePin).press(Key.DirectionCenter)
        assertNull(step.panel?.question)
        assertNull(step.panel?.pin)
        assertNull(step.pinSubmit)
    }

    @Test
    fun removingAsksForThePin_andTurningOffAsksForItWithTheChoiceKept() {
        val remove = checkNotNull(asking(FamilyAsk.RemovePin).press(Key.DirectionDown).panel).press(Key.DirectionCenter)
        assertEquals(PinEntry.start(PinPurpose.RemovePin), remove.panel?.pin)
        assertNull(remove.panel?.question)
        val keep = checkNotNull(asking(FamilyAsk.TurnOff).press(Key.DirectionDown).panel).press(Key.DirectionCenter)
        assertEquals(PinEntry.start(PinPurpose.ExitKeep), keep.panel?.pin)
        val clear =
            checkNotNull(
                checkNotNull(asking(FamilyAsk.TurnOff).press(Key.DirectionDown).panel).press(Key.DirectionDown).panel,
            ).press(Key.DirectionCenter)
        assertEquals(PinEntry.start(PinPurpose.ExitClear), clear.panel?.pin)
    }

    @Test
    fun theTypedPinGoesToTheLockWithTheChoice() {
        for ((purpose, digits) in listOf(PinPurpose.RemovePin to "1234", PinPurpose.ExitKeep to "1234")) {
            var step = SettingsStep(SettingsPanel(pin = PinEntry.start(purpose)))
            for (d in digits) step = checkNotNull(step.panel).press(digitKeys.getValue(d))
            val ask = checkNotNull(step.pinSubmit)
            assertTrue(ask.toString(), ask is PinSubmit.RemovePin || ask is PinSubmit.TurnOffFamily)
            assertEquals(true, step.panel?.pin?.busy)
        }
        val clear = PinEntry.start(PinPurpose.ExitClear).currentAsk("1234") as PinSubmit.TurnOffFamily
        assertEquals(true, clear.clearSettings)
        assertEquals("1234", clear.pin)
    }

    @Test
    fun withNoPinSet_turningOffIsAskedForAtOnce_withNoPad() {
        val down = checkNotNull(asking(FamilyAsk.TurnOff).press(Key.DirectionDown, noPin).panel)
        val keep = down.press(Key.DirectionCenter, noPin)
        val ask = keep.pinSubmit as PinSubmit.TurnOffFamily
        assertNull(ask.pin)
        assertEquals(false, ask.clearSettings)
        assertNull(keep.panel?.pin)
        val clear = checkNotNull(down.press(Key.DirectionDown, noPin).panel).press(Key.DirectionCenter, noPin)
        assertEquals(true, (clear.pinSubmit as PinSubmit.TurnOffFamily).clearSettings)
    }

    @Test
    fun aWrongPinKeepsThePadOpen_withTheSameJob() {
        val padded = SettingsPanel(pin = PinEntry.start(PinPurpose.ExitClear).copy(busy = true))
        val again =
            padded.pinAnswered(
                tv.stationbreak.core.domain.kids.PinResult
                    .Wrong(triesLeft = 2),
            )
        assertEquals(PinPurpose.ExitClear, again.pin?.purpose)
        assertEquals(PinNotice.Wrong(2), again.pin?.notice)
        assertNull(padded.pinAnswered(tv.stationbreak.core.domain.kids.PinResult.Ok).pin)
    }
}

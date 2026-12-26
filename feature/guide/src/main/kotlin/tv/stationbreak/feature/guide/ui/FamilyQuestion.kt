// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.core.ui.remoteKeyToAct
import tv.stationbreak.feature.guide.PinSubmit

// The question before Remove PIN or Turn off Family Mode (#1296): its state and its keys, drawn by
// GuideFamilyQuestion.kt. The answer comes before the PIN pad, so no PIN is held while the question shows.

/** An answer of the question: [Stay] is the safe one (Keep PIN, Cancel), the focus's first and what Back does. */
internal enum class FamilyChoice { Stay, Remove, TurnOff, TurnOffClear, RefreshNow, Wait }

/** The test tag of an answer of the question. */
internal fun FamilyChoice.tag(): String = "guide:familyQuestion:choice:${name.lowercase()}"

/** What is asked: whether to remove the PIN, or how to turn Family Mode off for good. */
internal enum class FamilyAsk(
    val choices: List<FamilyChoice>,
) {
    RemovePin(listOf(FamilyChoice.Stay, FamilyChoice.Remove)),
    TurnOff(listOf(FamilyChoice.Stay, FamilyChoice.TurnOff, FamilyChoice.TurnOffClear)),

    /** Asked on leaving Settings after a change that waits for the next schedule (#1852): not about Family Mode. */
    RefreshToday(listOf(FamilyChoice.RefreshNow, FamilyChoice.Wait)),
}

/** The question [ask] with the choice at [focus] under the D-pad, which starts on the safe answer. */
internal data class FamilyQuestion(
    val ask: FamilyAsk,
    val focus: Int = 0,
) {
    val choice: FamilyChoice get() = ask.choices[focus]

    fun moved(by: Int): FamilyQuestion = copy(focus = (focus + by).coerceIn(0, ask.choices.lastIndex))
}

/**
 * A key while the question is open on [question]: Up and Down move between the answers (and stop at the ends), OK
 * chooses and Back is the safe answer, back to the sheet. Null for a key that is not the sheet's (the media keys,
 * Menu).
 */
internal fun SettingsPanel.questionKey(
    question: FamilyQuestion,
    values: SettingsValues,
    key: Key,
    type: KeyEventType,
    repeatCount: Int,
): SettingsStep? {
    if (remoteKeyOf(key) == null) return null
    return when (remoteKeyToAct(key, type, repeatCount)) {
        RemoteKey.Back -> {
            SettingsStep(if (question.ask == FamilyAsk.RefreshToday) null else copy(question = null))
        }

        RemoteKey.Up -> {
            SettingsStep(copy(question = question.moved(-1)))
        }

        RemoteKey.Down -> {
            SettingsStep(copy(question = question.moved(1)))
        }

        RemoteKey.Select -> {
            // Refresh now closes the sheet and asks for the rebuild; Wait until 6 AM only closes it (#1852).
            if (question.ask == FamilyAsk.RefreshToday) {
                SettingsStep(null, refreshToday = question.choice == FamilyChoice.RefreshNow)
            } else {
                answered(question.choice, values)
            }
        }

        else -> {
            SettingsStep(this)
        }
    }
}

// An answer: staying closes the question; the others go on to the PIN pad with a PIN set, or are asked for at once.
private fun SettingsPanel.answered(
    choice: FamilyChoice,
    values: SettingsValues,
): SettingsStep {
    val closed = copy(question = null)
    val purpose =
        when (choice) {
            FamilyChoice.Stay -> null
            FamilyChoice.Remove -> PinPurpose.RemovePin
            FamilyChoice.TurnOff -> PinPurpose.ExitKeep
            FamilyChoice.TurnOffClear -> PinPurpose.ExitClear
            FamilyChoice.RefreshNow, FamilyChoice.Wait -> null
        }
    return when {
        purpose == null || (choice == FamilyChoice.Remove && !values.kidsPinSet) -> SettingsStep(closed)
        values.kidsPinSet -> SettingsStep(closed.copy(pin = PinEntry.start(purpose)))
        else -> SettingsStep(closed, pinSubmit = PinSubmit.TurnOffFamily(null, choice == FamilyChoice.TurnOffClear))
    }
}

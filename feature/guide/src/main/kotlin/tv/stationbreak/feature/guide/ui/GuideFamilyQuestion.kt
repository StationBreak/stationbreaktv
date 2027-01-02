// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetKeyHintRow
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.SettingsSheet
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.guide.R
import tv.stationbreak.core.ui.R as UiR

private val RowMinHeight = 34.dp
private val SectionGap = 12.dp

/**
 * The question before Remove PIN or Turn off Family Mode (#1296), over the Settings sheet in its place as the PIN pad
 * is: a Set sheet with its title, what will happen, and the answers as rows, the safe one first and under the
 * D-pad. The focus is [question]'s, not Compose's. A screen reader hears the sheet's root, one live region: the
 * title, what will happen and the answer under the D-pad.
 */
@Composable
internal fun GuideFamilyQuestion(
    question: FamilyQuestion,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSetColors.current
    val title = stringResource(titleOf(question.ask))
    val text = stringResource(textOf(question.ask))
    val focused = stringResource(wordsOf(question.ask, question.choice))
    SettingsSheet(
        SetSheet.Width,
        modifier
            .testTag(GuideTags.FAMILY_QUESTION)
            .semantics {
                contentDescription = "$title. $text. $focused"
                liveRegion = LiveRegionMode.Polite
            },
        scrim = false,
    ) {
        SetSheetHeader(
            title = title,
            breadcrumb = breadcrumbOf(R.string.guide_settings_group_kids),
            titleModifier = Modifier.testTag(GuideTags.FAMILY_QUESTION_TITLE),
        )
        Spacer(Modifier.height(SectionGap))
        Text(
            text = text,
            modifier =
                Modifier
                    .padding(horizontal = SheetMeasures.RowTextPadding)
                    .testTag(GuideTags.FAMILY_QUESTION_TEXT)
                    .clearAndSetSemantics {},
            style = setUi(TypeScale.Min, FontWeight.Medium),
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(SectionGap))
        Column(Modifier.fillMaxWidth()) {
            question.ask.choices.forEachIndexed { i, choice ->
                Choice(stringResource(wordsOf(question.ask, choice)), choice, focused = i == question.focus)
            }
        }
        Spacer(Modifier.weight(1f))
        SetKeyHintRow(
            hint(),
            Modifier.padding(start = SheetMeasures.RowTextPadding).testTag(GuideTags.FAMILY_QUESTION_HINT),
        )
    }
}

// One answer: a row, read as a button, with the guide family's drawn ring when it is under the D-pad.
@Composable
private fun Choice(
    label: String,
    choice: FamilyChoice,
    focused: Boolean,
) {
    Text(
        text = label,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .testTag(choice.tag())
                .clearAndSetSemantics {
                    contentDescription = label
                    role = Role.Button
                    selected = focused
                }.setRowFocus(focused)
                .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding),
        style = setUi(TypeScale.Min, setRowWeight(focused)),
        color = LocalSetColors.current.textPrimary,
    )
}

// What the keys do: OK chooses the answer under the D-pad, Back is the safe answer.
@Composable
private fun hint(): List<KeyHintPair> =
    listOf(
        KeyHintPair(
            stringResource(UiR.string.hint_key_ok),
            stringResource(R.string.guide_hint_choose),
            round = true,
        ),
        KeyHintPair(stringResource(UiR.string.hint_key_back), stringResource(R.string.guide_hint_pin_cancel)),
    )

@StringRes
private fun titleOf(ask: FamilyAsk): Int =
    when (ask) {
        FamilyAsk.RemovePin -> R.string.guide_question_remove_title
        FamilyAsk.TurnOff -> R.string.guide_question_off_title
        FamilyAsk.RefreshToday -> R.string.guide_question_refresh_title
    }

@StringRes
private fun textOf(ask: FamilyAsk): Int =
    when (ask) {
        FamilyAsk.RemovePin -> R.string.guide_question_remove_text
        FamilyAsk.TurnOff -> R.string.guide_question_off_text
        FamilyAsk.RefreshToday -> R.string.guide_question_refresh_text
    }

@StringRes
private fun wordsOf(
    ask: FamilyAsk,
    choice: FamilyChoice,
): Int =
    when (choice) {
        FamilyChoice.Stay -> {
            if (ask == FamilyAsk.RemovePin) R.string.guide_question_keep_pin else R.string.guide_hint_pin_cancel
        }

        FamilyChoice.Remove -> {
            R.string.guide_settings_remove_pin
        }

        FamilyChoice.TurnOff -> {
            R.string.guide_question_off_keep
        }

        FamilyChoice.TurnOffClear -> {
            R.string.guide_question_off_clear
        }

        FamilyChoice.RefreshNow -> {
            R.string.guide_question_refresh_now
        }

        FamilyChoice.Wait -> {
            R.string.guide_question_refresh_wait
        }
    }

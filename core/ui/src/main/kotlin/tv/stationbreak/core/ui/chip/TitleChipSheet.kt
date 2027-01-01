// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.SetKeyHintRow
import tv.stationbreak.core.ui.SetProChip
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.SettingsSheet
import tv.stationbreak.core.ui.SheetLook
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi

/**
 * The household title chip's sheet (#991), drawn on the left edge over whatever shows: the title's name, which of an
 * episode or its series to change, what can be done (hide, unhide, move to a band, mark explicit, put back), the
 * Family Mode PIN when one is set, and what was done, with an undo. The keys are its own while it shows: it takes the
 * focus and every key a remote has (D-pad, OK, Back, the number keys), all through `remoteKeyToAct`, and the screen
 * under it must leave them alone. [onDone] is called once, when the viewer is finished; [onSeePro] when a Pro row of
 * a free viewer is chosen (the sheet stays, and the host shows its purchase screen over it).
 *
 * A screen reader hears the sheet's root, one live region: the title, where the viewer is, the row under the D-pad and
 * its place among the rows, never a digit of the PIN. D-pad focus is the sheet's own state, drawn as the Set row's
 * amber outline.
 */
@Suppress("LongMethod") // One sheet: its keys, its answers and its steps.
@Composable
fun TitleChipSheet(
    port: TitleChipPort,
    subject: ChipSubject,
    onDone: () -> Unit,
    onSeePro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by remember(subject) { mutableStateOf(ChipSheet()) }
    val finish by rememberUpdatedState(onDone)
    val seePro by rememberUpdatedState(onSeePro)
    val scope = rememberCoroutineScope()
    LaunchedEffect(subject) { sheet = sheet.opened(port.offer(subject)) }
    // A lockout on the PIN ends by itself: the pad takes PINs again then.
    val lockout = sheet.notice as? ChipNotice.PinLocked
    LaunchedEffect(lockout) {
        if (lockout != null) {
            delay(lockout.remainingMillis)
            sheet = sheet.unlocked()
        }
    }

    fun run(turn: ChipTurn) {
        sheet = turn.sheet
        when (val effect = turn.effect) {
            is ChipEffect.Apply -> {
                scope.launch {
                    val reply = port.apply(subject, effect.scope, effect.action, effect.pin)
                    sheet = sheet.answered(effect.action, reply)
                }
            }

            ChipEffect.SeePro -> {
                seePro()
            }

            ChipEffect.Close -> {
                finish()
            }

            null -> {
                return
            }
        }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    val spoken = spokenSheet(sheet, subject)
    SettingsSheet(
        SetSheet.Width,
        modifier
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                sheetKey(event, { run(sheet.digit(it)) }, { run(sheet.deleted()) }, { run(sheet.press(it)) })
            }.focusable()
            .testTag(ChipTags.SHEET)
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        SheetBody(sheet, subject)
    }
}

@Composable
private fun ColumnScope.SheetBody(
    sheet: ChipSheet,
    subject: ChipSubject,
) {
    val colors = LocalSetColors.current
    SetSheetHeader(
        title = sheet.headingName(subject) ?: stringResource(R.string.chip_title_fallback),
        breadcrumb = stringResource(R.string.chip_header).uppercase(LocalConfiguration.current.locales[0]),
        titleModifier = Modifier.testTag(ChipTags.TITLE),
    )
    sheetLine(sheet)?.let { line ->
        Text(
            text = line,
            modifier = Modifier.padding(start = SheetMeasures.RowTextPadding, top = SheetMeasures.RowTextPadding),
            style = setUi(TypeScale.Min, FontWeight.Medium),
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    Notice(sheet.notice)
    when (val step = sheet.step) {
        ChipStep.Loading -> Plain(R.string.chip_loading)
        ChipStep.Nothing -> Plain(R.string.chip_nothing)
        is ChipStep.Scopes -> Rows(scopeLabels(sheet), step.focus)
        is ChipStep.Menu -> Rows(menuLabels(sheet), step.focus)
        is ChipStep.Bands -> Rows(bandLabels(sheet), step.focus)
        is ChipStep.Pin -> PinStep(step.digits, step.key, SheetLook.Set)
        is ChipStep.Done -> DoneStep(step)
    }
    Spacer(Modifier.weight(1f))
    SetKeyHintRow(hints(sheet.step), Modifier.padding(start = SheetMeasures.RowTextPadding))
}

@Composable
private fun Plain(text: Int) {
    Text(
        text = stringResource(text),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding),
        style = setUi(SheetMeasures.BodySize, FontWeight.Medium),
        color = LocalSetColors.current.textPrimary,
    )
}

@Composable
private fun Rows(
    rows: List<RowText>,
    focus: Int,
) {
    val colors = LocalSetColors.current
    val proName = stringResource(R.string.chip_row_pro)
    val pro = proName.uppercase(LocalConfiguration.current.locales[0])
    rows.forEachIndexed { i, row ->
        val focused = i == focus
        val position = stringResource(R.string.chip_row_position, i + 1, rows.size)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = SET_ROW_HEIGHT)
                .setRowFocus(focused)
                .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding)
                .testTag(ChipTags.row(i))
                .clearAndSetSemantics {
                    contentDescription =
                        spokenSentences(listOfNotNull(row.label, row.sub, proName.takeIf { row.pro }, position))
                    role = Role.Button
                    selected = focused
                },
            horizontalArrangement = Arrangement.spacedBy(SheetMeasures.RowTextPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = row.label,
                    style = setUi(TypeScale.Min, setRowWeight(focused)),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                row.sub?.let {
                    Text(
                        text = it,
                        style = setUi(TypeScale.Min, FontWeight.Medium),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (row.pro) SetProChip(pro)
            if (row.opens) {
                Text(
                    text = stringResource(R.string.chip_row_chevron),
                    style = setUi(SheetMeasures.TitleSize, FontWeight.Medium),
                    color = if (focused) colors.focusAmber else colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(SheetMeasures.RowGap))
    }
}

private val SET_ROW_HEIGHT = 46.dp

@Composable
private fun DoneStep(step: ChipStep.Done) {
    val colors = LocalSetColors.current
    Text(
        text = doneText(step.action),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding),
        style = setUi(SheetMeasures.BodySize, FontWeight.SemiBold),
        color = colors.textPrimary,
    )
    Text(
        text = stringResource(doneNote(step.action)),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding),
        style = setUi(TypeScale.Min, FontWeight.Medium),
        color = colors.textSecondary,
    )
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    val rows =
        buildList {
            if (step.undoable) add(RowText(stringResource(R.string.chip_done_undo)))
            add(RowText(stringResource(R.string.chip_done_close)))
        }
    Rows(rows, step.focus)
}

// What the last answer said, in a room of its own so the rows do not jump when it comes and goes.
@Composable
private fun Notice(notice: ChipNotice?) {
    val text = notice?.let { noticeText(it) } ?: return
    Text(
        text = text,
        modifier =
            Modifier
                .padding(horizontal = SheetMeasures.RowTextPadding)
                .padding(bottom = SheetMeasures.RowGap)
                .testTag(ChipTags.NOTICE)
                .semantics { liveRegion = LiveRegionMode.Polite },
        style = setUi(TypeScale.Min, FontWeight.Medium),
        color = LocalSetColors.current.textPrimary,
    )
}

/**
 * The chip as the stream info panel draws it (#991): one line, in the focus fill, since OK is the only thing the panel
 * can do and it acts on this. Says what the household has done to the title (or [chipMarkText]'s nothing, as "Hide or
 * move this title") and that OK opens the choices. It holds no Compose focus: the host's key handler opens
 * [TitleChipSheet].
 */
@Composable
fun TitleChipButton(
    mark: ChipMark?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGuideColors.current
    val label = chipMarkText(mark) ?: stringResource(R.string.chip_button_normal)
    val action = stringResource(R.string.chip_button_action)
    Box(
        modifier
            .heightIn(min = SheetMeasures.RowMinHeight)
            .background(colors.focusFill)
            .padding(horizontal = SheetMeasures.InnerPadding, vertical = SheetMeasures.RowVerticalPadding)
            .testTag(ChipTags.BUTTON)
            .clearAndSetSemantics {
                contentDescription = "$label. $action"
                role = Role.Button
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(SheetMeasures.InnerPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = guideText(SheetMeasures.BodySize, FontWeight.Medium),
                color = colors.focusText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = action,
                style = guideText(SheetMeasures.CaptionSize, FontWeight.Normal),
                color = colors.focusTextSecondary,
                maxLines = 1,
            )
        }
    }
}

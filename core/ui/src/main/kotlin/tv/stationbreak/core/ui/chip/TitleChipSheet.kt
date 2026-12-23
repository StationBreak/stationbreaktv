// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.KeyHintRow
import tv.stationbreak.core.ui.LeftSheet
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.LocalPanelColors
import tv.stationbreak.core.ui.PIN_LENGTH
import tv.stationbreak.core.ui.PinDots
import tv.stationbreak.core.ui.PinPad
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.digitOf
import tv.stationbreak.core.ui.guideProse
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.panelFocus
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.core.ui.remoteKeyToAct
import kotlin.math.ceil

private const val MILLIS_PER_MINUTE = 60_000.0
private const val MILLIS_PER_SECOND = 1_000.0

/**
 * The household title chip's sheet (#991), drawn on the left edge over whatever shows: the title's name, which of an
 * episode or its series to change, what can be done (hide, unhide, move to a band, mark explicit, put back), the
 * Family Mode PIN when one is set, and what was done, with an undo. The keys are its own while it shows: it takes the
 * focus and every key a remote has (D-pad, OK, Back, the number keys), all through `remoteKeyToAct`, and the screen
 * under it must leave them alone. [onDone] is called once, when the viewer is finished; [onSeePro] when a Pro row of
 * a free viewer is chosen (the sheet stays, and the host shows its purchase screen over it).
 *
 * A screen reader hears the sheet's root, one live region: the title, where the viewer is, the row under the D-pad and
 * its place among the rows, never a digit of the PIN. D-pad focus is the sheet's own state, drawn as a ring.
 */
@Suppress("LongMethod") // One sheet: its keys, its answers and its steps.
@Composable
fun TitleChipSheet(
    port: TitleChipPort,
    subject: ChipSubject,
    onDone: () -> Unit,
    onSeePro: () -> Unit,
    modifier: Modifier = Modifier,
    scrim: Boolean = true,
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
    LeftSheet(
        SheetMeasures.Width,
        modifier
            .focusRequester(focus)
            .onPreviewKeyEvent { event -> chipKey(event, sheet, ::run) }
            .focusable()
            .testTag(ChipTags.SHEET)
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
        scrim = scrim,
    ) {
        SheetBody(sheet, subject)
    }
}

// Consumes every key the sheet owns, in both its down and its up, so nothing under it acts on a stray half of a press.
private fun chipKey(
    event: KeyEvent,
    sheet: ChipSheet,
    run: (ChipTurn) -> Unit,
): Boolean {
    val key = event.key
    val type = event.type
    val repeat = event.nativeKeyEvent.repeatCount
    val once = type == KeyEventType.KeyDown && repeat == 0
    val typed = digitOf(key)
    return when {
        typed != null -> {
            if (once) run(sheet.digit(typed))
            true
        }

        key == Key.Delete || key == Key.Backspace -> {
            if (once) run(sheet.deleted())
            true
        }

        remoteKeyOf(key) == null -> {
            false
        }

        else -> {
            remoteKeyToAct(key, type, repeat)?.let { run(sheet.press(it)) }
            true
        }
    }
}

@Composable
private fun ColumnScope.SheetBody(
    sheet: ChipSheet,
    subject: ChipSubject,
) {
    val colors = LocalPanelColors.current
    Text(
        text = subject.title.ifBlank { stringResource(R.string.chip_title_fallback) },
        modifier =
            Modifier
                .padding(horizontal = SheetMeasures.RowTextPadding)
                .testTag(ChipTags.TITLE)
                .semantics { heading() },
        style = guideText(SheetMeasures.TitleSize, FontWeight.SemiBold),
        color = colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    sheetLine(sheet)?.let { line ->
        Text(
            text = line,
            modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding),
            style = guideProse(SheetMeasures.CaptionSize, FontWeight.Normal),
            color = colors.secondary,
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
        is ChipStep.Pin -> PinStep(step)
        is ChipStep.Done -> DoneStep(step)
    }
    Spacer(Modifier.weight(1f))
    KeyHintRow(hints(sheet.step), Modifier.padding(start = SheetMeasures.RowTextPadding))
}

@Composable
private fun Plain(text: Int) {
    Text(
        text = stringResource(text),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding),
        style = guideProse(SheetMeasures.BodySize, FontWeight.Medium),
        color = LocalPanelColors.current.text,
    )
}

/** One row of the sheet: its [label] on the left, [trail] on the right (a chevron, or the Pro flag). */
private data class RowText(
    val label: String,
    val trail: String? = null,
)

@Composable
private fun Rows(
    rows: List<RowText>,
    focus: Int,
) {
    val colors = LocalPanelColors.current
    rows.forEachIndexed { i, row ->
        val focused = i == focus
        val position = stringResource(R.string.chip_row_position, i + 1, rows.size)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = SheetMeasures.RowMinHeight)
                .panelFocus(focused)
                .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding)
                .testTag(ChipTags.row(i))
                .clearAndSetSemantics {
                    contentDescription = listOfNotNull(row.label, row.trail, position).joinToString(". ")
                    role = Role.Button
                    selected = focused
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.label,
                style = guideText(SheetMeasures.BodySize, FontWeight.Medium),
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            row.trail?.let {
                Text(
                    text = it,
                    style = guideText(SheetMeasures.CaptionSize, FontWeight.Normal),
                    color = colors.secondary,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(SheetMeasures.RowGap))
    }
}

@Composable
private fun PinStep(step: ChipStep.Pin) {
    val colors = LocalPanelColors.current
    Text(
        text = stringResource(R.string.chip_pin_prompt),
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        style = guideProse(SheetMeasures.BodySize, FontWeight.Medium),
        color = colors.text,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    PinDots(step.digits.length, Modifier.testTag(ChipTags.PIN_DOTS))
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    PinPad(
        focus = step.key,
        withForgot = false,
        label = { key -> key.digit?.toString() ?: stringResource(R.string.chip_pin_delete) },
        tagOf = { key -> ChipTags.pinKey(key.name) },
    )
}

@Composable
private fun DoneStep(step: ChipStep.Done) {
    val colors = LocalPanelColors.current
    Text(
        text = doneText(step.action),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding),
        style = guideProse(SheetMeasures.BodySize, FontWeight.Medium),
        color = colors.text,
    )
    Text(
        text = stringResource(R.string.chip_done_note),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding),
        style = guideProse(SheetMeasures.CaptionSize, FontWeight.Normal),
        color = colors.secondary,
    )
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    val rows =
        buildList {
            if (step.undoable) add(RowText(stringResource(R.string.chip_done_undo)))
            add(RowText(stringResource(R.string.chip_done_close)))
        }
    Rows(rows, step.focus)
}

@Composable
private fun doneText(action: ChipDo): String =
    when (action) {
        ChipDo.Hide -> stringResource(R.string.chip_done_hidden)
        ChipDo.Unhide -> stringResource(R.string.chip_done_unhidden)
        ChipDo.Restore -> stringResource(R.string.chip_done_restored)
        ChipDo.MarkExplicit -> stringResource(R.string.chip_done_explicit)
        is ChipDo.MoveTo -> stringResource(R.string.chip_done_moved, stringResource(bandName(action.band)))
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
        style = guideProse(SheetMeasures.CaptionSize, FontWeight.Medium),
        color = LocalPanelColors.current.text,
    )
}

@Composable
private fun noticeText(notice: ChipNotice): String {
    val resources = LocalContext.current.resources
    return when (notice) {
        ChipNotice.Refused -> {
            stringResource(R.string.chip_notice_refused)
        }

        ChipNotice.Unavailable -> {
            stringResource(R.string.chip_notice_unavailable)
        }

        ChipNotice.ProRequired -> {
            stringResource(R.string.chip_notice_pro)
        }

        is ChipNotice.PinWrong -> {
            resources.getQuantityString(R.plurals.chip_pin_wrong, notice.triesLeft, notice.triesLeft)
        }

        is ChipNotice.PinLocked -> {
            if (notice.remainingMillis < MILLIS_PER_MINUTE) {
                val seconds = ceil(notice.remainingMillis / MILLIS_PER_SECOND).toInt().coerceAtLeast(1)
                resources.getQuantityString(R.plurals.chip_pin_locked_seconds, seconds, seconds)
            } else {
                val minutes = ceil(notice.remainingMillis / MILLIS_PER_MINUTE).toInt()
                resources.getQuantityString(R.plurals.chip_pin_locked, minutes, minutes)
            }
        }
    }
}

// The line under the title: which of an episode or its series is being changed, and what has been done to it.
@Composable
private fun sheetLine(sheet: ChipSheet): String? {
    val offer = sheet.offer ?: return null
    val step = sheet.step
    if (step is ChipStep.Scopes) return stringResource(R.string.chip_scope_prompt)
    if (step is ChipStep.Bands) return stringResource(R.string.chip_bands_prompt)
    if (step !is ChipStep.Menu && step !is ChipStep.Done) return null
    val scope = if (offer.scopes.size > 1) stringResource(scopeName(sheet.scope)) else null
    val state = chipMarkText(sheet.menu?.let { ChipMark(it.state, it.placedOn) })
    return listOfNotNull(scope, state).joinToString(" · ").ifEmpty { null }
}

private fun scopeName(scope: ChipScope): Int {
    val series = scope == ChipScope.Series
    return if (series) R.string.chip_scope_series else R.string.chip_scope_item
}

@Composable
private fun scopeLabels(sheet: ChipSheet): List<RowText> =
    sheet.offer
        ?.scopes
        .orEmpty()
        .map { RowText(stringResource(scopeName(it))) }

@Composable
private fun menuLabels(sheet: ChipSheet): List<RowText> {
    val pro = stringResource(R.string.chip_row_pro)
    val chevron = stringResource(R.string.chip_row_chevron)
    return sheet.menu?.rows.orEmpty().map { row ->
        when (row) {
            ChipRow.Hide -> RowText(stringResource(R.string.chip_row_hide))
            ChipRow.Unhide -> RowText(stringResource(R.string.chip_row_unhide))
            ChipRow.Restore -> RowText(stringResource(R.string.chip_row_restore))
            ChipRow.MoveToBand -> RowText(stringResource(R.string.chip_row_move), chevron)
            ChipRow.MarkExplicit -> RowText(stringResource(R.string.chip_row_explicit))
            ChipRow.MoveToBandPro -> RowText(stringResource(R.string.chip_row_move), pro)
            ChipRow.MarkExplicitPro -> RowText(stringResource(R.string.chip_row_explicit), pro)
        }
    }
}

@Composable
private fun bandLabels(sheet: ChipSheet): List<RowText> =
    sheet.menu
        ?.bands
        .orEmpty()
        .map { RowText(stringResource(bandName(it))) }

@Composable
private fun hints(step: ChipStep): List<KeyHintPair> {
    val ok = stringResource(R.string.hint_key_ok)
    val back = stringResource(R.string.hint_key_back)
    return when (step) {
        is ChipStep.Pin -> {
            listOf(
                KeyHintPair(ok, stringResource(R.string.chip_hint_type), round = true),
                KeyHintPair(back, stringResource(R.string.chip_hint_cancel)),
            )
        }

        is ChipStep.Bands -> {
            listOf(
                KeyHintPair(ok, stringResource(R.string.hint_choose), round = true),
                KeyHintPair(back, stringResource(R.string.chip_hint_cancel)),
            )
        }

        else -> {
            listOf(
                KeyHintPair(ok, stringResource(R.string.hint_choose), round = true),
                KeyHintPair(back, stringResource(R.string.hint_close)),
            )
        }
    }
}

// What a screen reader says of the whole sheet: the title, where the viewer is, the row under the D-pad and the notice.
@Composable
private fun spokenSheet(
    sheet: ChipSheet,
    subject: ChipSubject,
): String {
    val title = subject.title.ifBlank { stringResource(R.string.chip_title_fallback) }
    val line = sheetLine(sheet)
    val rows =
        when (val step = sheet.step) {
            is ChipStep.Scopes -> scopeLabels(sheet).getOrNull(step.focus)?.label
            is ChipStep.Menu -> menuLabels(sheet).getOrNull(step.focus)?.label
            is ChipStep.Bands -> bandLabels(sheet).getOrNull(step.focus)?.label
            is ChipStep.Pin -> stringResource(R.string.chip_pin_prompt)
            is ChipStep.Done -> doneText(step.action)
            ChipStep.Loading -> stringResource(R.string.chip_loading)
            ChipStep.Nothing -> stringResource(R.string.chip_nothing)
        }
    val pin = sheet.step as? ChipStep.Pin
    val entered = pin?.let { stringResource(R.string.chip_pin_entered, it.digits.length, PIN_LENGTH) }
    val padKey = pin?.key?.let { key -> key.digit?.toString() ?: stringResource(R.string.chip_pin_delete) }
    val notice = sheet.notice?.let { noticeText(it) }
    return listOfNotNull(title, line, notice, rows.takeIf { padKey == null }, padKey, entered).joinToString(". ")
}

/**
 * The chip as the stream info panel draws it (#991): one line, in the focus fill, since OK is the only thing the panel
 * can do and it acts on this. Says what the household has done to the title (or [chipMarkText]'s nothing, as "Change
 * this title") and that OK changes it. It holds no Compose focus: the host's key handler opens [TitleChipSheet].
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

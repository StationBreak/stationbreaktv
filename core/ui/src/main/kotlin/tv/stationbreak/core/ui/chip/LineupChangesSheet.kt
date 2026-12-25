// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.stationbreak.core.ui.KeyHintRow
import tv.stationbreak.core.ui.LeftSheet
import tv.stationbreak.core.ui.LocalPanelColors
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.guideProse
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.panelFocus

/**
 * The Lineup changes screen (#991), drawn on the left edge over whatever shows: every title this household has hidden,
 * moved to a band or marked explicit, each with what was done and an Undo, and the Family Mode PIN when one is set and
 * no grace window runs. It takes the focus and every key a remote has, all through `remoteKeyToAct`, and the screen
 * under it must leave them alone. [onDone] is called once, when the viewer is finished.
 *
 * The list scrolls with the D-pad: the focus is the screen's own state, drawn as a ring, and the list follows it, so a
 * long list is composed a window at a time. A screen reader hears the sheet's root, one live region: the title, the
 * notice and the row under the D-pad with its place among the rows, never a digit of the PIN.
 */
@Composable
fun LineupChangesSheet(
    port: LineupChangesPort,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheet by remember { mutableStateOf(ChangesSheet()) }
    val finish by rememberUpdatedState(onDone)
    val scope = rememberCoroutineScope()
    LaunchedEffect(port) { sheet = sheet.loaded(port.list()) }
    LaunchedEffect(port) { port.rebuild.collect { sheet = sheet.copy(rebuild = it) } }
    // A lockout on the PIN ends by itself: the pad takes PINs again then.
    val lockout = (sheet.notice as? ChangesNotice.Said)?.notice as? ChipNotice.PinLocked
    LaunchedEffect(lockout) {
        if (lockout != null) {
            delay(lockout.remainingMillis)
            sheet = sheet.unlocked()
        }
    }

    fun run(turn: ChangesTurn) {
        sheet = turn.sheet
        when (val effect = turn.effect) {
            is ChangesEffect.Undo -> {
                scope.launch {
                    val reply = port.undo(effect.row, effect.pin)
                    val answered = sheet.answered(effect.row, reply)
                    run(answered)
                }
            }

            is ChangesEffect.Rebuild -> {
                scope.launch { run(sheet.rebuilt(port.rebuild(effect.pin))) }
            }

            ChangesEffect.Reload -> {
                scope.launch { sheet = sheet.loaded(port.list()) }
            }

            ChangesEffect.Close -> {
                finish()
            }

            null -> {
                return
            }
        }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    val spoken = changesSpoken(sheet)
    LeftSheet(
        SheetMeasures.Width,
        modifier
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                sheetKey(event, { run(sheet.digit(it)) }, { run(sheet.deleted()) }, { run(sheet.press(it)) })
            }.focusable()
            .testTag(ChangesTags.SHEET)
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        ChangesBody(sheet)
    }
}

@Composable
private fun EmptyStep(rebuild: RebuildState) {
    RebuildAction(rebuild, focused = true)
    Caption(R.string.changes_empty, ChangesTags.EMPTY, body = true)
}

@Composable
private fun ColumnScope.RowsStep(
    sheet: ChangesSheet,
    step: ChangesStep.Rows,
) {
    RebuildAction(sheet.rebuild, focused = step.focus == REBUILD)
    ChangeRows(sheet.list?.rows.orEmpty(), step.focus, Modifier.weight(1f))
}

@Composable
private fun ColumnScope.ChangesBody(sheet: ChangesSheet) {
    val colors = LocalPanelColors.current
    Text(
        text = stringResource(R.string.changes_title),
        modifier =
            Modifier
                .padding(horizontal = SheetMeasures.RowTextPadding)
                .testTag(ChangesTags.TITLE)
                .semantics { heading() },
        style = guideText(SheetMeasures.TitleSize, FontWeight.SemiBold),
        color = colors.text,
        maxLines = 1,
    )
    if (sheet.list?.fromPro == true) Caption(R.string.changes_from_pro, ChangesTags.FROM_PRO)
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    sheet.notice?.let { Notice(it) }
    when (val step = sheet.step) {
        ChangesStep.Loading -> Caption(R.string.chip_loading, ChangesTags.EMPTY, body = true)
        ChangesStep.Nothing -> Caption(R.string.changes_nothing, ChangesTags.EMPTY, body = true)
        ChangesStep.Empty -> EmptyStep(sheet.rebuild)
        is ChangesStep.Rows -> RowsStep(sheet, step)
        is ChangesStep.Pin -> PinStep(step.digits, step.key)
    }
    // The list takes the room itself; the other steps leave it empty above the hints.
    if (sheet.step !is ChangesStep.Rows) Spacer(Modifier.weight(1f))
    KeyHintRow(
        changesHints(sheet),
        Modifier.padding(start = SheetMeasures.RowTextPadding).testTag(ChangesTags.HINTS),
    )
}

@Composable
private fun Caption(
    text: Int,
    tag: String,
    body: Boolean = false,
) {
    Text(
        text = stringResource(text),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding).testTag(tag),
        style =
            if (body) {
                guideProse(SheetMeasures.BodySize, FontWeight.Medium)
            } else {
                guideProse(SheetMeasures.CaptionSize, FontWeight.Normal)
            },
        color = if (body) LocalPanelColors.current.text else LocalPanelColors.current.secondary,
    )
}

// What the last answer said, in a line of its own that is a live region, so an answer is said once.
@Composable
private fun Notice(notice: ChangesNotice) {
    Text(
        text = changesNoticeText(notice),
        modifier =
            Modifier
                .padding(horizontal = SheetMeasures.RowTextPadding)
                .padding(bottom = SheetMeasures.RowGap)
                .testTag(ChangesTags.NOTICE)
                .semantics { liveRegion = LiveRegionMode.Polite },
        style = guideProse(SheetMeasures.CaptionSize, FontWeight.Medium),
        color = LocalPanelColors.current.text,
    )
}

@Composable
private fun ChangeRows(
    rows: List<ChangeRow>,
    focus: Int,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState()
    LaunchedEffect(focus, rows.size) { state.keepInView(focus) }
    LazyColumn(modifier.fillMaxWidth(), state, verticalArrangement = Arrangement.spacedBy(SheetMeasures.RowGap)) {
        itemsIndexed(rows, key = { _, row -> row.id }) { i, row -> ChangeLine(row, i, rows.size, focused = i == focus) }
    }
}

// Scrolls only when the focused row is out of view or cut off at an edge, so a move inside the window does not jump.
private suspend fun LazyListState.keepInView(index: Int) {
    val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    val fits = info != null && info.offset >= 0 && info.offset + info.size <= layoutInfo.viewportEndOffset
    if (!fits) scrollToItem((index - 1).coerceAtLeast(0))
}

@Composable
private fun ChangeLine(
    row: ChangeRow,
    index: Int,
    count: Int,
    focused: Boolean,
) {
    val colors = LocalPanelColors.current
    val spoken = changeSpoken(row, index, count)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SheetMeasures.RowMinHeight)
            .panelFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding)
            .testTag(ChangesTags.row(index))
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                selected = focused
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = changeName(row),
                modifier = Modifier.testTag(ChangesTags.name(index)),
                style = guideText(SheetMeasures.BodySize, FontWeight.Medium),
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = changeCaption(row),
                style = guideProse(SheetMeasures.CaptionSize, FontWeight.Normal),
                color = colors.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            changeWhere(row).forEachIndexed { line, text ->
                Text(
                    text = text,
                    modifier = Modifier.testTag(ChangesTags.where(index, line)),
                    style = guideProse(SheetMeasures.CaptionSize, FontWeight.Normal),
                    color = colors.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = stringResource(R.string.changes_undo),
            modifier = Modifier.padding(start = SheetMeasures.RowTextPadding).testTag(ChangesTags.undo(index)),
            style = guideText(SheetMeasures.CaptionSize, FontWeight.Medium),
            color = colors.secondary,
            maxLines = 1,
        )
    }
}

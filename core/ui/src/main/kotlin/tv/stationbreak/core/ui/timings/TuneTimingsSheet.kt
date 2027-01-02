// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.SetKeyHintRow
import tv.stationbreak.core.ui.SetSheet
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.SettingsSheet
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.chip.remoteSheetKey
import tv.stationbreak.core.ui.setFigures
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi

/**
 * The Tune timings screen (#553), drawn on the left edge over whatever shows: the recent channel changes of live TV,
 * the newest first, each with how it ended, how long it took and how the picture came, under one line that says how
 * many are kept and the typical and slowest time. Read-only and numbers only: nothing in it names a title, a channel
 * or a server, and nothing leaves the TV. It takes the focus and every key a remote has, through `remoteKeyToAct`
 * (Up and Down move down the list, Back closes), and the screen under it must leave them alone. [onDone] is called
 * once, when the viewer is finished. The list is read once, when the screen opens.
 */
@Composable
fun TuneTimingsSheet(
    port: TuneTimingsPort,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val flips = remember(port) { newestFirst(port.recent()) }
    val summary = remember(flips) { summarize(flips) }
    var focus by remember { mutableIntStateOf(0) }
    val finish by rememberUpdatedState(onDone)
    val requester = remember { FocusRequester() }
    LaunchedEffect(requester) { requester.requestFocus() }
    val title = stringResource(R.string.tune_title)
    val here =
        flips.getOrNull(focus)?.let { tuneSpoken(it, focus, flips.size) } ?: stringResource(R.string.tune_empty)
    val counted = if (flips.isEmpty()) null else tuneSummaryText(summary)
    val spoken = listOfNotNull(title, counted, here).joinToString(". ")
    SettingsSheet(
        SetSheet.Width,
        modifier
            .focusRequester(requester)
            .onPreviewKeyEvent { event ->
                remoteSheetKey(event) { key ->
                    val step = tuneStep(focus, flips.size, key)
                    focus = step.focus
                    if (step.close) finish()
                }
            }.focusable()
            .testTag(TuneTimingsTags.SHEET)
            .semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        TuneBody(flips, summary, focus)
    }
}

@Composable
private fun ColumnScope.TuneBody(
    flips: List<FlipTiming>,
    summary: TuneSummary,
    focus: Int,
) {
    val colors = LocalSetColors.current
    SetSheetHeader(
        title = stringResource(R.string.tune_title),
        breadcrumb = stringResource(R.string.tune_breadcrumb).uppercase(LocalConfiguration.current.locales[0]),
        titleModifier = Modifier.testTag(TuneTimingsTags.TITLE),
    )
    Text(
        text = stringResource(R.string.tune_note),
        modifier =
            Modifier
                .padding(start = SheetMeasures.RowTextPadding, top = SheetMeasures.RowTextPadding)
                .testTag(TuneTimingsTags.NOTE),
        style = setUi(TypeScale.SubLine, FontWeight.Medium),
        color = colors.textSecondary,
    )
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    if (flips.isEmpty()) {
        Text(
            text = stringResource(R.string.tune_empty),
            modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding).testTag(TuneTimingsTags.EMPTY),
            style = setUi(TypeScale.Min, FontWeight.Medium),
            color = colors.textPrimary,
        )
    } else {
        Text(
            text = tuneSummaryText(summary),
            modifier =
                Modifier
                    .padding(horizontal = SheetMeasures.RowTextPadding)
                    .padding(bottom = SheetMeasures.RowGap)
                    .testTag(TuneTimingsTags.SUMMARY),
            style = setUi(TypeScale.Min, FontWeight.Medium),
            color = colors.textPrimary,
        )
        TuneRows(flips, focus, Modifier.weight(1f, fill = false))
    }
    Spacer(Modifier.weight(1f))
    SetKeyHintRow(
        listOf(KeyHintPair(stringResource(R.string.hint_key_back), stringResource(R.string.hint_close))),
        Modifier.padding(start = SheetMeasures.RowTextPadding),
    )
}

@Composable
private fun TuneRows(
    flips: List<FlipTiming>,
    focus: Int,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState()
    LaunchedEffect(focus, flips.size) { state.keepInView(focus) }
    LazyColumn(modifier.fillMaxWidth(), state, verticalArrangement = Arrangement.spacedBy(SheetMeasures.RowGap)) {
        itemsIndexed(flips) { i, flip -> TuneLine(flip, i, flips.size, focused = i == focus) }
    }
}

// Scrolls only when the focused row is out of view or cut off at an edge, so a move inside the window does not jump.
private suspend fun LazyListState.keepInView(index: Int) {
    val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    val fits = info != null && info.offset >= 0 && info.offset + info.size <= layoutInfo.viewportEndOffset
    if (!fits) scrollToItem((index - 1).coerceAtLeast(0))
}

@Composable
private fun TuneLine(
    flip: FlipTiming,
    index: Int,
    count: Int,
    focused: Boolean,
) {
    val colors = LocalSetColors.current
    val lines = tuneLines(flip)
    val spoken = tuneSpoken(flip, index, count)
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SheetMeasures.RowMinHeight)
            .testTag(TuneTimingsTags.row(index))
            .clearAndSetSemantics {
                contentDescription = spoken
                selected = focused
            }.setRowFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding),
    ) {
        Text(
            text = lines.headline,
            style = setFigures(TypeScale.Min, setRowWeight(focused)),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        lines.detail?.let {
            Text(
                text = it,
                style = setUi(TypeScale.SubLine, FontWeight.Medium),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

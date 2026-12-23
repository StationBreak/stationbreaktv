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
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.KeyHintRow
import tv.stationbreak.core.ui.LeftSheet
import tv.stationbreak.core.ui.LocalPanelColors
import tv.stationbreak.core.ui.R
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.guideProse
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.panelFocus
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.core.ui.remoteKeyToAct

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
    LeftSheet(
        SheetMeasures.Width,
        modifier
            .focusRequester(requester)
            .onPreviewKeyEvent { event ->
                tuneKey(event) { key ->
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

// Consumes every key a remote has, in both its down and its up, so nothing under the sheet acts on half a press.
private fun tuneKey(
    event: KeyEvent,
    onPress: (RemoteKey) -> Unit,
): Boolean {
    if (remoteKeyOf(event.key) == null) return false
    remoteKeyToAct(event.key, event.type, event.nativeKeyEvent.repeatCount)?.let(onPress)
    return true
}

@Composable
private fun ColumnScope.TuneBody(
    flips: List<FlipTiming>,
    summary: TuneSummary,
    focus: Int,
) {
    val colors = LocalPanelColors.current
    Text(
        text = stringResource(R.string.tune_title),
        modifier =
            Modifier
                .padding(horizontal = SheetMeasures.RowTextPadding)
                .testTag(TuneTimingsTags.TITLE)
                .semantics { heading() },
        style = guideText(SheetMeasures.TitleSize, FontWeight.SemiBold),
        color = colors.text,
        maxLines = 1,
    )
    Text(
        text = stringResource(R.string.tune_note),
        modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding).testTag(TuneTimingsTags.NOTE),
        style = guideProse(SheetMeasures.CaptionSize, FontWeight.Normal),
        color = colors.secondary,
    )
    Spacer(Modifier.height(SheetMeasures.InnerPadding))
    if (flips.isEmpty()) {
        Text(
            text = stringResource(R.string.tune_empty),
            modifier = Modifier.padding(horizontal = SheetMeasures.RowTextPadding).testTag(TuneTimingsTags.EMPTY),
            style = guideProse(SheetMeasures.BodySize, FontWeight.Medium),
            color = colors.text,
        )
    } else {
        Text(
            text = tuneSummaryText(summary),
            modifier =
                Modifier
                    .padding(horizontal = SheetMeasures.RowTextPadding)
                    .padding(bottom = SheetMeasures.RowGap)
                    .testTag(TuneTimingsTags.SUMMARY),
            style = guideProse(SheetMeasures.CaptionSize, FontWeight.Medium),
            color = colors.text,
        )
        TuneRows(flips, focus, Modifier.weight(1f, fill = false))
    }
    Spacer(Modifier.weight(1f))
    KeyHintRow(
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
    val colors = LocalPanelColors.current
    val lines = tuneLines(flip)
    val spoken = tuneSpoken(flip, index, count)
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SheetMeasures.RowMinHeight)
            .panelFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding)
            .testTag(TuneTimingsTags.row(index))
            .clearAndSetSemantics {
                contentDescription = spoken
                selected = focused
            },
    ) {
        Text(
            text = lines.headline,
            style = guideText(SheetMeasures.BodySize, FontWeight.Medium),
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        lines.detail?.let {
            Text(
                text = it,
                style = guideProse(SheetMeasures.CaptionSize, FontWeight.Normal),
                color = colors.secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import tv.stationbreak.core.playback.StreamFacts
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.setButtonBorder
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setTitle
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.live.PickerKind
import tv.stationbreak.feature.live.PickerRow
import tv.stationbreak.feature.live.R
import tv.stationbreak.feature.live.TrackSelection
import tv.stationbreak.feature.live.pickerRows

internal val PickerWidth = 340.dp
private val RowHeight = 40.dp
private const val MAX_ROWS = 7
private val PickerMaxHeight = (RowHeight + 2.dp) * MAX_ROWS
private val RowTextSize = TypeScale.LegacyMin
private val HintSize = TypeScale.Min
private val DotSize = 5.dp
private const val HEADER_SP = 16

private fun chipName(kind: PickerKind) =
    when (kind) {
        PickerKind.Audio -> R.string.live_chip_audio
        PickerKind.Subtitles -> R.string.live_chip_subtitles
        PickerKind.Version -> R.string.live_chip_version
    }

/**
 * Where the picker's left edge goes: at its chip's left edge, but never so far right that the picker ends past
 * [safeRight], nor left of [safeLeft] (all in dp from the screen's left edge). A chip near the right end of the row
 * would otherwise push the picker off the screen.
 */
internal fun pickerLeft(
    chipLeft: Dp,
    safeLeft: Dp,
    safeRight: Dp,
    width: Dp = PickerWidth,
): Dp = chipLeft.coerceAtMost(safeRight - width).coerceAtLeast(safeLeft)

/**
 * The picker a chip opens (design doc B2.4): the rows of [kind] for the playing [facts], in the guide's chrome, over
 * the banner. Focus starts on the playing row; Up and Down move within it and stop at its ends, so they never reach the
 * banner's buttons below (and the keys never flip the channel while it is open: `LiveKeys` leaves them to focus). OK
 * calls [onChoose] with the row's selection. Back is the screen's (`LiveCommand.DismissOverlay`), which closes it.
 */
@OptIn(ExperimentalComposeUiApi::class) // FocusProperties.exit: the picker keeps focus to itself.
@Composable
internal fun TrackPicker(
    kind: PickerKind,
    facts: StreamFacts,
    onChoose: (TrackSelection) -> Unit,
    names: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val colors = LocalGuideColors.current
    val set = LocalSetColors.current
    val resources = LocalContext.current.resources
    val copy = remember(resources) { StreamCopy.from(resources) }
    val rows = remember(facts, kind) { pickerRows(facts, kind) }
    val texts = remember(rows, copy, names) { StreamLabels.pickerTexts(rows, copy, names = names) }
    val start = rows.indexOfFirst { it.playing }.coerceAtLeast(0)
    val list = rememberLazyListState(initialFirstVisibleItemIndex = start)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // When every row pauses the picture, that is said once, as a heading, not on each row.
    val allPause = rows.size > 1 && rows.all { it.restarts }
    Column(
        modifier
            .width(PickerWidth)
            .chromeSurface(colors, fill = LocalSetColors.current.panelRaised, alpha = 1f)
            .padding(6.dp)
            // Up and Down stop at the ends: the buttons under the picker are not part of it.
            .focusProperties { exit = { FocusRequester.Cancel } }
            .testTag(LiveTags.PICKER),
    ) {
        Text(
            text = stringResource(chipName(kind)),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).testTag(LiveTags.PICKER_HEADER),
            style = setTitle(HEADER_SP.sp, FontWeight.Bold),
            color = set.textPrimary,
            maxLines = 1,
        )
        if (allPause) {
            Text(
                text = copy.restarts,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag(LiveTags.PICKER_HEADING),
                style = setUi(HintSize, FontWeight.Medium),
                color = set.textSecondary,
                maxLines = 1,
            )
        }
        LazyColumn(
            Modifier.heightIn(max = PickerMaxHeight),
            state = list,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(rows) { index, row ->
                val mine = if (index == start) Modifier.focusRequester(focus) else Modifier
                val tag = mine.testTag(LiveTags.PICKER_ROW + index)
                PickerRowButton(row, texts[index], copy, !allPause, { onChoose(row.selection) }, tag)
            }
        }
    }
}

/**
 * One row: its text, and on the right "brief pause" when choosing it re-tunes and [showPause] (the picker says it
 * once in a heading when every row does). One merged semantics node, which always says it.
 */
@Suppress("LongParameterList") // The row, its text, the copy, whether it says the pause, and what it does.
@Composable
private fun PickerRowButton(
    row: PickerRow,
    text: String,
    copy: StreamCopy,
    showPause: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = LocalSetColors.current
    var focused by remember { mutableStateOf(false) }
    val description =
        buildString {
            append(text)
            if (row.playing) append(", ").append(copy.playing)
            if (row.restarts) append(", ").append(copy.restarts)
        }
    Button(
        onClick = onClick,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = RowHeight)
                .onFocusChanged { focused = it.isFocused }
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    selected = row.playing
                },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        shape = ButtonDefaults.shape(ChromeShape),
        colors = pickerRowColors(),
        border = setButtonBorder(),
        scale = ButtonDefaults.scale(focusedScale = 1f),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // The playing row's dot (the mock's), with its room on every row so the texts line up. On the focused
            // row the accent is the fill, so the dot takes the text colour: playing and focused differ by more.
            Box(
                Modifier
                    .size(DotSize)
                    .background(if (focused) colors.focusAmber else colors.jadeHighlight, CircleShape)
                    .alpha(if (row.playing) 1f else 0f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = setUi(RowTextSize, if (row.playing) FontWeight.Bold else setRowWeight(focused)),
                // Two lines, so the suffix that tells twin rows apart is never the part that is cut off.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.restarts && showPause) {
                Spacer(Modifier.width(12.dp))
                Text(
                    text = copy.restarts,
                    style = setUi(HintSize, FontWeight.Medium),
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A picker row rests on the panel and takes the set's focus fill; its amber outline is [setButtonBorder]. */
@Composable
private fun pickerRowColors(): ButtonColors {
    val colors = LocalSetColors.current
    return ButtonDefaults.colors(
        containerColor = Color.Transparent,
        contentColor = colors.textPrimary,
        focusedContainerColor = colors.focusFill,
        focusedContentColor = colors.textPrimary,
        pressedContainerColor = colors.focusFill,
        pressedContentColor = colors.textPrimary,
    )
}

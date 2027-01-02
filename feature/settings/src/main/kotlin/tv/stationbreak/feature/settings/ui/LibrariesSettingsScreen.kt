// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.settings.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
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
import tv.stationbreak.core.ui.keepVisible
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.settings.LibrariesPhase
import tv.stationbreak.feature.settings.LibrariesSettingsState
import tv.stationbreak.feature.settings.LibraryRow
import tv.stationbreak.feature.settings.Notice
import tv.stationbreak.feature.settings.R
import tv.stationbreak.core.ui.R as UiR

private val TickSize = 20.dp

// The check mark, as fractions of the box inside its padding: down from the left, then up to the top right.
private val CheckStroke = 2.dp
private const val CHECK_START_Y = 0.55f
private const val CHECK_CORNER_X = 0.38f
private const val CHECK_CORNER_Y = 0.9f
private const val CHECK_END_Y = 0.1f

/**
 * The Libraries screen (spec 26, Q25): a Settings sheet in the Set look over the dimmed guide, the way the other pages
 * are: the header under Library, a line saying what happened or why nothing can be changed, and one row per library
 * with a tick. The focus is drawn from [LibrariesSettingsState.focus], not Compose's focus search.
 */
@Composable
internal fun LibrariesSettingsScreen(
    state: LibrariesSettingsState,
    modifier: Modifier = Modifier,
) {
    SettingsSheet(
        SetSheet.Width,
        modifier.fillMaxSize().testTag(SettingsTags.LIBRARIES).announcingFocus(state),
        scrim = false,
    ) {
        Header(state)
        LibraryList(state, Modifier.weight(1f))
        SetKeyHintRow(
            listOf(
                KeyHintPair(
                    stringResource(UiR.string.hint_key_ok),
                    stringResource(R.string.settings_libraries_hint_change),
                    round = true,
                ),
                KeyHintPair(
                    stringResource(UiR.string.hint_key_back),
                    stringResource(R.string.settings_libraries_hint_back),
                ),
            ),
            Modifier.padding(start = SheetMeasures.RowTextPadding),
        )
    }
}

@Composable
private fun Header(state: LibrariesSettingsState) {
    val locale = LocalConfiguration.current.locales[0]
    SetSheetHeader(
        title = stringResource(R.string.settings_libraries_title),
        breadcrumb = stringResource(R.string.settings_libraries_breadcrumb).uppercase(locale),
        titleModifier = Modifier.testTag(SettingsTags.TITLE),
    )
    Column(Modifier.padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowGap)) {
        // Which server this TV uses: where a viewer looks for it, and on the sign-out question too.
        state.serverName?.let { SignedInLine(it, SettingsTags.LIBRARIES_SIGNED_IN) }
        when (state.phase) {
            LibrariesPhase.Loading -> {
                NoteLine(stringResource(R.string.settings_libraries_loading), SettingsTags.LOADING)
            }

            is LibrariesPhase.Unavailable -> {
                NoteLine(stringResource(R.string.settings_libraries_unavailable), SettingsTags.UNAVAILABLE)
            }

            LibrariesPhase.Listed -> {
                Unit
            }
        }
        state.notice?.let { NoteLine(stringResource(noticeText(it)), SettingsTags.NOTICE) }
    }
}

private fun noticeText(notice: Notice): Int =
    when (notice) {
        Notice.LastLibrary -> R.string.settings_libraries_last_library
        Notice.Saved -> R.string.settings_libraries_saved
        Notice.Failed -> R.string.settings_libraries_failed
        Notice.NotListed -> R.string.settings_libraries_not_listed
    }

@Composable
private fun NoteLine(
    text: String,
    tag: String,
) {
    Text(
        text,
        Modifier.testTag(tag).semantics { liveRegion = LiveRegionMode.Polite },
        style = setUi(TypeScale.Min, FontWeight.Medium),
        color = LocalSetColors.current.textSecondary,
    )
}

@Composable
private fun LibraryList(
    state: LibrariesSettingsState,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState()
    val focus = state.focus
    val rowCount = state.rows.size
    // Not only when the focus moves: the header gaining a line (Saved.) shrinks the viewport, and the focused row's own
    // status line (Adding...) grows it, and either can push the focused row past the bottom edge. The flow's key is
    // whether the focused row is clipped now, so it runs again whenever that turns true, with no allocation per frame.
    LaunchedEffect(list, focus, rowCount) {
        if (rowCount == 0) return@LaunchedEffect
        snapshotFlow { list.isOutOfView(focus) }.collect { if (it) list.keepVisible(focus) }
    }
    LazyColumn(
        modifier.fillMaxWidth().testTag(SettingsTags.LIST),
        state = list,
        verticalArrangement = Arrangement.spacedBy(SheetMeasures.RowGap),
    ) {
        items(state.rows.size, key = { state.rows[it].id.value }) { i ->
            LibraryLine(state.rows[i], focused = i == focus)
        }
    }
}

// Whether row [index] is not wholly inside the viewport (laid out clipped, or not laid out at all).
private fun LazyListState.isOutOfView(index: Int): Boolean {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return true
    return item.offset < info.viewportStartOffset || item.offset + item.size > info.viewportEndOffset
}

@Composable
private fun LibraryLine(
    row: LibraryRow,
    focused: Boolean,
) {
    val name = libraryName(row)
    val status = statusOf(row)
    val tickState = tickStateOf(row)
    val spoken = spokenOf(row)
    val colors = LocalSetColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SheetMeasures.RowMinHeight)
            .testTag(SettingsTags.row(row.id))
            // One announcement for the whole row: its name, its line (saving, removing, adding) and its tick.
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Checkbox
                toggleableState = ToggleableState(row.ticked)
                stateDescription = tickState
                selected = focused
            }.setRowFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tick(row.ticked)
        Column(Modifier.padding(start = SheetMeasures.RowTextPadding)) {
            Text(
                name,
                style = setUi(TypeScale.Min, setRowWeight(focused)),
                color = colors.textPrimary,
            )
            status?.let { (text, tag) ->
                Text(
                    text,
                    Modifier.testTag(tag),
                    style = setUi(TypeScale.SubLine, FontWeight.Medium),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

// A check box of the set: a cream fill with a chassis check when ticked, an outline when not.
@Composable
private fun Tick(ticked: Boolean) {
    val shape = RoundedCornerShape(3.dp)
    val colors = LocalSetColors.current
    Box(
        Modifier
            .size(TickSize)
            .background(if (ticked) colors.textPrimary else Color.Transparent, shape)
            .border(1.5.dp, if (ticked) colors.textPrimary else colors.textSecondary, shape),
    ) {
        if (ticked) {
            Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                val stroke = CheckStroke.toPx()
                val start = Offset(0f, size.height * CHECK_START_Y)
                val corner = Offset(size.width * CHECK_CORNER_X, size.height * CHECK_CORNER_Y)
                val end = Offset(size.width, size.height * CHECK_END_Y)
                drawLine(colors.chassis, start, corner, stroke, StrokeCap.Round)
                drawLine(colors.chassis, corner, end, stroke, StrokeCap.Round)
            }
        }
    }
}

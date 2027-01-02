// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetFocusStyle
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.feature.ondemand.BrowseMode
import tv.stationbreak.feature.ondemand.BrowseSort
import tv.stationbreak.feature.ondemand.R

// Q26 (dp on the 960 x 540 canvas): mode row at x 48, 32 tall; chip strip 28 tall; the sort sheet 220 wide, rows 38.
private val MODE_HEIGHT = 32.dp
private val MODE_RADIUS = 8.dp
private val MODE_PAD = 3.dp
private val CHIP_HEIGHT = 28.dp
private val CHIP_GAP = 6.dp
private val SHEET_WIDTH = 220.dp
private val SHEET_ROW = 38.dp
private val SHEET_GAP = 5.dp
private val SHEET_PAD = 12.dp
private val SHEET_RADIUS = 9.dp
private const val LABEL_SP = 14
private const val CHECK = "✓"
private const val SORT_DIM = 0.45f

// The mock's selected fill, which the palette has no name for: the jade at its deepest.
private val SELECTED_FILL = Color(0xFF0E5443)

/** The segments Channels, Shows and Movies: the selected one in jade, the focused one outlined in amber. */
@Composable
internal fun ModeRow(
    mode: BrowseMode,
    onMode: (BrowseMode) -> Unit,
    focus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSetColors.current
    Row(
        modifier
            .height(MODE_HEIGHT)
            .background(colors.panel, RoundedCornerShape(MODE_RADIUS))
            .border(1.dp, colors.seam, RoundedCornerShape(MODE_RADIUS))
            .padding(MODE_PAD),
        horizontalArrangement = Arrangement.spacedBy(MODE_PAD),
    ) {
        BrowseMode.entries.forEach { m ->
            val mine = if (m == mode) Modifier.focusRequester(focus) else Modifier
            Pill(modeLabel(m), m == mode, { onMode(m) }, mine.testTag(OnDemandTags.MODE), MODE_RADIUS - MODE_PAD)
        }
    }
}

/** The band chips (All and the bands on offer), a divider, and the Sort chip. */
@Composable
@Suppress("LongParameterList") // The chips, the sort, what each asks, and where focus returns from the sheet.
internal fun FilterStrip(
    bands: List<NumberBand?>,
    band: NumberBand?,
    sort: BrowseSort,
    onBand: (NumberBand?) -> Unit,
    onSort: () -> Unit,
    sortFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSetColors.current
    Row(modifier.height(CHIP_HEIGHT), horizontalArrangement = Arrangement.spacedBy(CHIP_GAP)) {
        bands.forEach { b ->
            Pill(bandLabel(b), b == band, { onBand(b) }, Modifier.testTag(OnDemandTags.BAND), CHIP_HEIGHT / 2)
        }
        Box(Modifier.width(1.dp).fillMaxSize().background(colors.seam))
        Pill(
            stringResource(R.string.ondemand_sort_chip, sortLabel(sort)),
            false,
            onSort,
            Modifier.focusRequester(sortFocus).testTag(OnDemandTags.SORT),
            CHIP_HEIGHT / 2,
        )
    }
}

/** The sort choices over a dimmed screen: OK picks one and closes; Back closes with no change. */
@Composable
internal fun SortSheet(
    current: BrowseSort,
    onPick: (BrowseSort) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalSetColors.current
    val first = remember { FocusRequester() }
    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) { first.requestFocus() }
    Box(modifier.fillMaxSize().background(colors.chassis.copy(alpha = SORT_DIM))) {
        Column(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = SHEET_TOP, end = SHEET_END)
                .width(SHEET_WIDTH)
                .background(colors.panel, RoundedCornerShape(SHEET_RADIUS))
                .border(1.dp, colors.seam, RoundedCornerShape(SHEET_RADIUS))
                .padding(SHEET_PAD)
                .testTag(OnDemandTags.SORT_SHEET),
            verticalArrangement = Arrangement.spacedBy(SHEET_GAP),
        ) {
            BrowseSort.entries.forEach { s ->
                SortRow(s, s == current, if (s == current) first else FocusRequester.Default) { onPick(s) }
            }
        }
    }
}

private val SHEET_TOP = 154.dp
private val SHEET_END = 48.dp

@Composable
private fun SortRow(
    sort: BrowseSort,
    current: Boolean,
    focus: FocusRequester,
    onClick: () -> Unit,
) {
    val colors = LocalSetColors.current
    Surface(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(SHEET_ROW)
                .focusRequester(focus)
                .testTag(OnDemandTags.SORT_ROW),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(MODE_RADIUS)),
        colors = ClickableSurfaceDefaults.colors(Color.Transparent, focusedContainerColor = colors.focusFill),
        scale = SetFocusStyle.surfaceScale(),
        border = SetFocusStyle.surfaceBorder(),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = SHEET_PAD), verticalAlignment = Alignment.CenterVertically) {
            Text(
                sortLabel(sort),
                style = labelStyle(FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (current) Text(CHECK, style = labelStyle(FontWeight.Bold), color = colors.jadeProgress)
        }
    }
}

@Composable
private fun Pill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    radius: Dp,
) {
    val colors = LocalSetColors.current
    Surface(
        onClick = onClick,
        modifier = modifier.height(CHIP_HEIGHT),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(radius)),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = if (selected) SELECTED_FILL else Color.Transparent,
                focusedContainerColor = if (selected) SELECTED_FILL else colors.focusFill,
            ),
        scale = SetFocusStyle.surfaceScale(),
        border = SetFocusStyle.surfaceBorder(),
    ) {
        Box(Modifier.padding(horizontal = PILL_PAD), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = labelStyle(if (selected) FontWeight.Bold else FontWeight.SemiBold),
                color = if (selected) colors.textPrimary else colors.textSecondary,
            )
        }
    }
}

private val PILL_PAD = 12.dp

private fun labelStyle(w: FontWeight) = TextStyle(fontFamily = SetType.Ui, fontWeight = w, fontSize = LABEL_SP.sp)

@Composable
private fun modeLabel(mode: BrowseMode): String =
    stringResource(
        when (mode) {
            BrowseMode.Channels -> R.string.ondemand_mode_channels
            BrowseMode.Shows -> R.string.ondemand_mode_shows
            BrowseMode.Movies -> R.string.ondemand_mode_movies
            BrowseMode.Search -> R.string.ondemand_mode_search
        },
    )

@Composable
internal fun bandLabel(band: NumberBand?): String =
    stringResource(
        when (band) {
            null -> R.string.ondemand_band_all
            NumberBand.Tots -> R.string.ondemand_band_tots
            NumberBand.Kids -> R.string.ondemand_band_kids
            NumberBand.Teens -> R.string.ondemand_band_teens
            NumberBand.Adults -> R.string.ondemand_band_adults
        },
    )

@Composable
internal fun sortLabel(sort: BrowseSort): String =
    stringResource(
        when (sort) {
            BrowseSort.AtoZ -> R.string.ondemand_sort_az
            BrowseSort.RecentlyAdded -> R.string.ondemand_sort_recent
            BrowseSort.YearNewest -> R.string.ondemand_sort_year
        },
    )

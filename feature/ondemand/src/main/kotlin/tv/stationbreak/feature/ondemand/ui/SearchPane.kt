// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetFocusStyle
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.feature.ondemand.OnDemandCard
import tv.stationbreak.feature.ondemand.OnDemandPosters
import tv.stationbreak.feature.ondemand.R
import tv.stationbreak.feature.ondemand.SearchHit
import tv.stationbreak.feature.ondemand.SearchState

// Q26 search (dp on the 960 x 540 canvas): the field at x 48, 38 tall; recent searches in two columns of 34 tall rows.
private val FIELD_WIDTH = 271.dp
private val FIELD_HEIGHT = 38.dp
private val FIELD_RADIUS = 7.dp
private val FIELD_PAD = 12.dp
private val RECENT_WIDTH = 132.dp
private val RECENT_HEIGHT = 34.dp
private val RECENT_GAP = 8.dp
private val GRID_GAP = 12.dp
private val SEARCH_X = 48.dp
private const val FIELD_SP = 16
private const val HEAD_SP = 17
private const val RECENT_COLUMNS = 2
private const val RESULT_COLUMNS = 4

/**
 * Search by title (Q26): the field, then the recent searches while it is empty, else the results. The keyboard is the
 * system's, which the field opens; the space under the first rows is left to it. Typing asks for a search on each
 * change, and the browse waits for the typing to stop.
 */
@Composable
internal fun SearchPane(
    search: SearchState,
    posters: OnDemandPosters,
    onQuery: (String) -> Unit,
    onOpen: (OnDemandCard) -> Unit,
    focus: BrowseFocus,
) {
    var text by remember { mutableStateOf(search.query) }
    Column(Modifier.padding(start = SEARCH_X)) {
        SearchField(text, focus) {
            text = it
            onQuery(it)
        }
        Spacer(Modifier.height(RECENT_GAP))
        when {
            text.isBlank() -> {
                Recents(search.recents) {
                    text = it
                    onQuery(it)
                }
            }

            else -> {
                Results(text, search.results, posters, onOpen, with(focus) { Modifier.inArea(BrowseArea.Results) })
            }
        }
    }
}

@Composable
private fun SearchField(
    text: String,
    focus: BrowseFocus,
    onChange: (String) -> Unit,
) {
    val colors = LocalSetColors.current
    var focused by remember { mutableStateOf(false) }
    val edge = if (focused) colors.focusAmber else colors.seam
    val shape = RoundedCornerShape(FIELD_RADIUS)
    Box(
        Modifier
            .width(FIELD_WIDTH)
            .height(FIELD_HEIGHT)
            .background(colors.fieldFill, shape)
            .border(if (focused) 2.dp else 1.dp, edge, shape)
            .padding(horizontal = FIELD_PAD),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = text,
            onValueChange = onChange,
            singleLine = true,
            textStyle =
                TextStyle(
                    color = colors.textPrimary,
                    fontSize = FIELD_SP.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = SetType.Ui,
                ),
            cursorBrush = SolidColor(colors.jadeProgress),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focus.field)
                    .onFocusChanged { focused = it.isFocused }
                    .then(with(focus) { Modifier.inArea(BrowseArea.Field) })
                    .testTag(OnDemandTags.SEARCH_FIELD),
        )
        if (text.isEmpty()) {
            Text(
                stringResource(R.string.ondemand_search_hint),
                style = TextStyle(fontFamily = SetType.Ui, fontSize = FIELD_SP.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textMuted72,
            )
        }
    }
}

@Composable
private fun Recents(
    recents: List<String>,
    onPick: (String) -> Unit,
) {
    if (recents.isEmpty()) return
    val colors = LocalSetColors.current
    Text(
        stringResource(R.string.ondemand_search_recent),
        style = TextStyle(fontFamily = SetType.Jost, fontSize = HEAD_SP.sp, fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
    )
    Spacer(Modifier.height(RECENT_GAP))
    recents.chunked(RECENT_COLUMNS).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(RECENT_GAP)) {
            pair.forEach { query -> Recent(query) { onPick(query) } }
        }
        Spacer(Modifier.height(RECENT_GAP))
    }
}

@Composable
private fun Recent(
    query: String,
    onClick: () -> Unit,
) {
    val colors = LocalSetColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier.width(RECENT_WIDTH).height(RECENT_HEIGHT).testTag(OnDemandTags.SEARCH_RECENT),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(FIELD_RADIUS)),
        colors = ClickableSurfaceDefaults.colors(colors.panel, focusedContainerColor = colors.focusFill),
        scale = SetFocusStyle.surfaceScale(),
        border = SetFocusStyle.surfaceBorder(),
    ) {
        Box(Modifier.padding(horizontal = FIELD_PAD), contentAlignment = Alignment.CenterStart) {
            Text(
                query,
                style = TextStyle(fontFamily = SetType.Ui, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Results(
    query: String,
    hits: List<SearchHit>,
    posters: OnDemandPosters,
    onOpen: (OnDemandCard) -> Unit,
    modifier: Modifier,
) {
    val colors = LocalSetColors.current
    if (hits.isEmpty()) {
        Text(
            stringResource(R.string.ondemand_search_none, query.trim()),
            style = TextStyle(fontFamily = SetType.Ui, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
            modifier = Modifier.testTag(OnDemandTags.SEARCH_NONE),
        )
        return
    }
    val summary =
        if (hits.size == 1) {
            stringResource(R.string.ondemand_search_result_one, query.trim())
        } else {
            stringResource(R.string.ondemand_search_results, hits.size, query.trim())
        }
    Text(
        summary,
        style = TextStyle(fontFamily = SetType.Jost, fontSize = HEAD_SP.sp, fontWeight = FontWeight.Bold),
        color = colors.textPrimary,
        modifier = Modifier.testTag(OnDemandTags.SEARCH_SUMMARY),
    )
    Spacer(Modifier.height(RECENT_GAP))
    LazyVerticalGrid(
        columns = GridCells.Fixed(RESULT_COLUMNS),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(GRID_GAP),
        verticalArrangement = Arrangement.spacedBy(GRID_GAP),
    ) {
        items(hits, key = { it.card.id.value }) { hit ->
            ResultCard(hit, posters) { onOpen(hit.card) }
        }
    }
}

@Composable
private fun ResultCard(
    hit: SearchHit,
    posters: OnDemandPosters,
    onClick: () -> Unit,
) {
    Column { TitleCard(hit.card, posters, onClick, subline(hit)) }
}

@Composable
private fun subline(hit: SearchHit): String =
    when {
        hit.isShow && hit.year != null -> stringResource(R.string.ondemand_hit_show, hit.year)
        hit.isShow -> stringResource(R.string.ondemand_hit_show_noyear)
        hit.year != null -> stringResource(R.string.ondemand_hit_movie, hit.year)
        else -> stringResource(R.string.ondemand_hit_movie_noyear)
    }

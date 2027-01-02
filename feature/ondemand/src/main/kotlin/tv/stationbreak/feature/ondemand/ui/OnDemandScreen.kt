// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.ProvideSetColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.SetFocusStyle
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.feature.ondemand.BrowseMode
import tv.stationbreak.feature.ondemand.BrowseView
import tv.stationbreak.feature.ondemand.OnDemandCard
import tv.stationbreak.feature.ondemand.OnDemandPosters
import tv.stationbreak.feature.ondemand.OnDemandRow
import tv.stationbreak.feature.ondemand.OnDemandState
import tv.stationbreak.feature.ondemand.R
import tv.stationbreak.feature.ondemand.TitleSheet
import kotlin.time.Duration

// SPEC Q22 (dp on the 960 x 540 canvas): header at x 48, rail x 40 to 226, rows 31 dp with a 6 dp gap, cards 160 x 90.
private val HEADER_X = 48.dp
private val RAIL_X = 40.dp
private val RAIL_WIDTH = 186.dp
private val RAIL_ROW = 31.dp
private val RAIL_GAP = 6.dp
private val CONTENT_X = 256.dp
private val CARD_WIDTH = 160.dp
private val CARD_HEIGHT = 90.dp
private val CARD_GAP = 14.dp
private val HEADER_GAP = 12.dp
private val STRIP_GAP = 10.dp
private val ROW_SHAPE = RoundedCornerShape(7.dp)
private val CARD_SHAPE = RoundedCornerShape(6.dp)
private val SELECTED_BAR = 2.dp
private val SECTION_GAP = 10.dp
private val LABEL_PAD = 10.dp
private val TITLE_GAP = 6.dp
private const val TITLE_SP = 28
private const val SUBTITLE_SP = 14
private const val SECTION_SP = 18
private const val LABEL_SP = 14
private const val COUNT_SP = 12
private const val FOCUSED_SCALE = 1.04f
private const val PLACEHOLDER_LINES = 3
private val PLACEHOLDER_PAD = 10.dp

/**
 * The On Demand browse (#1920, SPEC Q22): the title and what it is for, the rail of rows on the left and the selected
 * row's titles on the right. Focus follows the rail: a row that takes focus becomes the selected one ([onSelect]).
 * Card art, watch status and the footer come with later parts.
 */
@Composable
@Suppress("LongParameterList") // The state, the sheet over it, and what each part of them does.
internal fun OnDemandScreen(
    state: OnDemandState,
    sheet: TitleSheet?,
    onSelect: (Int) -> Unit,
    onOpen: (OnDemandCard) -> Unit,
    onClose: () -> Unit,
    onPlay: (OnDemandCard, Duration) -> Unit,
    modifier: Modifier = Modifier,
    colors: SetColors = SetColors.Night,
    posters: OnDemandPosters = OnDemandPosters.None,
    browse: BrowseActions = BrowseActions.None,
) {
    var sorting by remember { mutableStateOf(false) }
    val sortFocus = remember { FocusRequester() }
    val focus = remember { BrowseFocus() }
    // Back steps out one level; on the mode row it is left to the navigation, which leaves On Demand.
    val stepsOut = state is OnDemandState.Ready && !sorting && sheet == null && focus.area != BrowseArea.Mode
    BackHandler(enabled = stepsOut) { focus.back() }
    // The browse opens on the rail, as before the mode row was there.
    val listed = (state as? OnDemandState.Ready)?.view?.mode
    LaunchedEffect(state is OnDemandState.Ready) {
        if (listed == BrowseMode.Channels) runCatching { focus.rail.requestFocus() }
    }
    ProvideSetColors(colors) {
        Box(modifier.fillMaxSize().background(colors.chassis).testTag(OnDemandTags.SCREEN)) {
            Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
                Header()
                Spacer(Modifier.height(HEADER_GAP))
                when (state) {
                    OnDemandState.Loading -> {
                        Unit
                    }

                    OnDemandState.Empty -> {
                        Empty()
                    }

                    is OnDemandState.Ready -> {
                        val calls = ReadyCalls(onSelect, onOpen, browse) { sorting = true }
                        Listing(state, posters, calls, focus, sortFocus)
                    }
                }
            }
            val ready = state as? OnDemandState.Ready
            if (sorting && ready != null) {
                SortSheet(
                    ready.view.sort,
                    { sort ->
                        browse.onSort(sort)
                        sorting = false
                        sortFocus.requestFocus()
                    },
                    {
                        sorting = false
                        sortFocus.requestFocus()
                    },
                )
            }
            if (sheet != null) OnDemandTitleSheet(sheet, onPlay, onClose)
        }
    }
}

/** What the listing asks of the screen: a row to select, a title to open, the controls, and the Sort sheet to open. */
private class ReadyCalls(
    val onSelect: (Int) -> Unit,
    val onOpen: (OnDemandCard) -> Unit,
    val browse: BrowseActions,
    val onSort: () -> Unit,
)

@Composable
private fun Listing(
    state: OnDemandState.Ready,
    posters: OnDemandPosters,
    calls: ReadyCalls,
    focus: BrowseFocus,
    sortFocus: FocusRequester,
) {
    with(focus) {
        ModeRow(
            state.view.mode,
            calls.browse.onMode,
            focus.mode,
            Modifier.padding(start = HEADER_X).inArea(BrowseArea.Mode),
        )
    }
    Spacer(Modifier.height(STRIP_GAP))
    if (state.view.mode == BrowseMode.Search) {
        SearchPane(state.search, posters, calls.browse.onQuery, calls.onOpen, focus)
    } else {
        FilterStrip(
            state.bands,
            state.view.band,
            state.view.sort,
            calls.browse.onBand,
            calls.onSort,
            sortFocus,
            with(focus) { Modifier.padding(start = CONTENT_X).inArea(BrowseArea.Strip) },
        )
        Spacer(Modifier.height(STRIP_GAP))
        Browse(state, posters, calls, focus)
    }
}

@Composable
private fun Header() {
    val colors = LocalSetColors.current
    Column(Modifier.padding(start = HEADER_X)) {
        Text(
            stringResource(R.string.ondemand_title),
            style = text(SetType.Jost, TITLE_SP, FontWeight.Bold),
            color = colors.textPrimary,
        )
        Text(
            stringResource(R.string.ondemand_subtitle),
            style = text(SetType.Ui, SUBTITLE_SP, FontWeight.Medium),
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun Empty() {
    Text(
        stringResource(R.string.ondemand_empty),
        style = text(SetType.Ui, SUBTITLE_SP, FontWeight.Medium),
        color = LocalSetColors.current.textSecondary,
        modifier = Modifier.padding(start = HEADER_X).testTag(OnDemandTags.EMPTY),
    )
}

@Composable
private fun Browse(
    state: OnDemandState.Ready,
    posters: OnDemandPosters,
    calls: ReadyCalls,
    focus: BrowseFocus,
) {
    Row(Modifier.fillMaxSize()) {
        LazyColumn(
            with(focus) { Modifier.inArea(BrowseArea.Rail) }.padding(start = RAIL_X).width(RAIL_WIDTH).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(RAIL_GAP),
        ) {
            itemsIndexed(state.rows) { index, row ->
                val mine = if (index == state.selected) Modifier.focusRequester(focus.rail) else Modifier
                RailRow(row, index == state.selected, mine) { calls.onSelect(index) }
            }
        }
        val row = state.rows.getOrNull(state.selected)
        val grid = with(focus) { Modifier.inArea(BrowseArea.Grid) }
        Column(grid.padding(start = CONTENT_X - RAIL_X - RAIL_WIDTH).fillMaxSize()) {
            if (row == null || row.cards.isEmpty()) {
                EmptyCard(onBands = { calls.browse.onBand(null) }, onGenres = { calls.onSelect(0) })
            } else {
                Section(row, state.view)
                Spacer(Modifier.height(SECTION_GAP))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                    itemsIndexed(row.cards, key = { _, card -> card.id.value }) { _, card ->
                        TitleCard(card, posters, { calls.onOpen(card) })
                    }
                }
            }
        }
    }
}

@Composable
private fun RailRow(
    row: OnDemandRow,
    selected: Boolean,
    modifier: Modifier,
    onFocused: () -> Unit,
) {
    val colors = LocalSetColors.current
    Surface(
        onClick = onFocused,
        modifier =
            modifier
                .height(RAIL_ROW)
                .onFocusChanged { if (it.isFocused) onFocused() }
                .testTag(OnDemandTags.RAIL_ROW),
        shape = ClickableSurfaceDefaults.shape(ROW_SHAPE),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = if (selected) colors.panelRaised else Color.Transparent,
                focusedContainerColor = colors.focusFill,
            ),
        border = SetFocusStyle.surfaceBorder(),
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(
                        SELECTED_BAR,
                    ).fillMaxHeight()
                    .background(if (selected) colors.jadeProgress else Color.Transparent),
            )
            Text(
                railLabel(row),
                style = text(SetType.Ui, LABEL_SP, FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = LABEL_PAD),
            )
            if (row is OnDemandRow.Genre || row is OnDemandRow.AllTitles) {
                Text(
                    row.cards.size.toString(),
                    style = text(SetType.Ui, COUNT_SP, FontWeight.SemiBold),
                    color = colors.textSecondary,
                    modifier = Modifier.padding(end = LABEL_PAD),
                )
            }
        }
    }
}

@Composable
private fun railLabel(row: OnDemandRow): String =
    when (row) {
        is OnDemandRow.RecentlyAdded -> stringResource(R.string.ondemand_recently_added)
        is OnDemandRow.OfChannel -> stringResource(R.string.ondemand_channel_section, row.number, row.name)
        is OnDemandRow.AllTitles -> stringResource(R.string.ondemand_all_titles)
        is OnDemandRow.Genre -> row.name
    }

@Composable
private fun Section(
    row: OnDemandRow,
    view: BrowseView,
) {
    val colors = LocalSetColors.current
    Text(
        railLabel(row),
        style = text(SetType.Jost, SECTION_SP, FontWeight.Bold),
        color = colors.textPrimary,
        modifier = Modifier.testTag(OnDemandTags.SECTION),
    )
    if (view.mode != BrowseMode.Channels) {
        val shows = view.mode == BrowseMode.Shows
        val of = if (shows) R.string.ondemand_shows_in_band else R.string.ondemand_movies_in_band
        Text(
            stringResource(of, row.cards.size, bandLabel(view.band)),
            style = text(SetType.Ui, SUBTITLE_SP, FontWeight.Medium),
            color = colors.textSecondary,
        )
    }
}

@Composable
internal fun TitleCard(
    card: OnDemandCard,
    posters: OnDemandPosters,
    onClick: () -> Unit,
    subline: String? = null,
) {
    val colors = LocalSetColors.current
    val poster by produceState<ImageBitmap?>(null, card.id) { value = posters.load(card) }
    Column(Modifier.width(CARD_WIDTH)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(CARD_WIDTH, CARD_HEIGHT).testTag(OnDemandTags.CARD),
            shape = ClickableSurfaceDefaults.shape(CARD_SHAPE),
            colors =
                ClickableSurfaceDefaults.colors(containerColor = colors.panel, focusedContainerColor = colors.panel),
            scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUSED_SCALE),
            border = SetFocusStyle.surfaceBorder(),
        ) {
            poster?.let {
                Image(it, null, Modifier.fillMaxSize().testTag(OnDemandTags.POSTER), contentScale = ContentScale.Crop)
            } ?: Placeholder(card.title)
        }
        Text(
            card.title,
            style = text(SetType.Ui, LABEL_SP, FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = TITLE_GAP),
        )
        if (subline != null) {
            Text(
                subline,
                style = text(SetType.Ui, COUNT_SP, FontWeight.Medium),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

/** A card with no poster: the Set's raised panel with the title, so an empty frame never reads as broken. */
@Composable
private fun Placeholder(title: String) {
    val colors = LocalSetColors.current
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.panelRaised)
            .padding(PLACEHOLDER_PAD)
            .testTag(OnDemandTags.PLACEHOLDER),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            style = text(SetType.Jost, SECTION_SP, FontWeight.Bold),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = PLACEHOLDER_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun text(
    family: FontFamily,
    sp: Int,
    weight: FontWeight,
) = TextStyle(fontFamily = family, fontWeight = weight, fontSize = sp.sp)

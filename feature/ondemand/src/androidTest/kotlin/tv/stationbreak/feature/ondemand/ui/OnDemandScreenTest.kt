// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.feature.ondemand.BrowseMode
import tv.stationbreak.feature.ondemand.BrowseSort
import tv.stationbreak.feature.ondemand.BrowseView
import tv.stationbreak.feature.ondemand.OnDemandCard
import tv.stationbreak.feature.ondemand.OnDemandPosters
import tv.stationbreak.feature.ondemand.OnDemandRow
import tv.stationbreak.feature.ondemand.OnDemandState
import tv.stationbreak.feature.ondemand.SearchHit
import tv.stationbreak.feature.ondemand.SearchState
import tv.stationbreak.feature.ondemand.TitleSheet
import tv.stationbreak.feature.ondemand.WatchKind
import tv.stationbreak.feature.ondemand.WatchStatus
import tv.stationbreak.feature.ondemand.bandsUnder
import kotlin.time.Duration.Companion.minutes

@RunWith(AndroidJUnit4::class)
class OnDemandScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val recent = OnDemandRow.RecentlyAdded(listOf(OnDemandCard(id(1), "One"), OnDemandCard(id(2), "Two")))
    private val seven = OnDemandRow.OfChannel(CH7, 7, "Seven", null, listOf(OnDemandCard(id(3), "Three")))

    @Test
    fun theSelectedRowsTitlesShowOnTheRight() {
        val ready = OnDemandState.Ready(listOf(recent, seven), 1)
        compose.setContent { OnDemandScreen(ready, null, {}, {}, {}, { _, _ -> }) }
        compose.onNodeWithTag(OnDemandTags.SECTION).assertTextEquals("7 · Seven")
        compose.onAllNodesWithTag(OnDemandTags.CARD).assertCountEquals(1)
        compose.onAllNodesWithTag(OnDemandTags.RAIL_ROW).assertCountEquals(2)
    }

    @Test
    fun aCardShowsItsPosterAndOneWithNoneShowsThePlaceholder() {
        val ready =
            OnDemandState.Ready(
                listOf(OnDemandRow.RecentlyAdded(listOf(OnDemandCard(id(1), "One"), OnDemandCard(id(2), "Two")))),
                0,
            )
        val posters = OnDemandPosters { card -> if (card.title == "One") ImageBitmap(2, 2) else null }
        compose.setContent { OnDemandScreen(ready, null, {}, {}, {}, { _, _ -> }, posters = posters) }
        compose.waitForIdle()
        compose.onAllNodesWithTag(OnDemandTags.POSTER, useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithTag(OnDemandTags.PLACEHOLDER, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun aCardInProgressShowsItsBarAndMinutesLeft() {
        val ready =
            OnDemandState.Ready(
                listOf(OnDemandRow.ContinueWatching(listOf(OnDemandCard(id(1), "One"), OnDemandCard(id(2), "Two")))),
                0,
                progress = mapOf(id(1) to WatchStatus(WatchKind.InProgress, 15.minutes, 45, 0.25f)),
            )
        compose.setContent { OnDemandScreen(ready, null, {}, {}, {}, { _, _ -> }) }
        compose.waitForIdle()
        compose.onAllNodesWithTag(OnDemandTags.PROGRESS, useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("45 min left").assertExists()
        compose.onNodeWithText("Continue watching").assertExists()
    }

    @Test
    fun theModeRowBandChipsAndSortShowAndAskForTheChange() {
        val ready = OnDemandState.Ready(listOf(recent, seven), 0, bands = bandsUnder(66))
        var mode: BrowseMode? = null
        var band: NumberBand? = null
        compose.setContent {
            OnDemandScreen(
                ready,
                null,
                {},
                {},
                {},
                { _, _ -> },
                browse = BrowseActions({ mode = it }, { band = it }, {}),
            )
        }
        compose.onAllNodesWithTag(OnDemandTags.MODE).assertCountEquals(4)
        compose.onAllNodesWithTag(OnDemandTags.BAND).assertCountEquals(3)
        compose.choose(compose.onAllNodesWithTag(OnDemandTags.MODE)[1])
        compose.choose(compose.onAllNodesWithTag(OnDemandTags.BAND)[2])
        assertEquals(BrowseMode.Shows, mode)
        assertEquals(NumberBand.Kids, band)
    }

    @Test
    fun theSortSheetOffersThreeOrdersAndPicksOne() {
        val ready = OnDemandState.Ready(listOf(recent, seven), 0)
        var picked: BrowseSort? = null
        compose.setContent {
            OnDemandScreen(ready, null, {}, {}, {}, { _, _ -> }, browse = BrowseActions({}, {}, { picked = it }))
        }
        compose.onNodeWithTag(OnDemandTags.SORT).assertTextContains("Recently added", substring = true)
        compose.choose(compose.onNodeWithTag(OnDemandTags.SORT))
        compose.onAllNodesWithTag(OnDemandTags.SORT_ROW).assertCountEquals(3)
        compose.choose(compose.onAllNodesWithTag(OnDemandTags.SORT_ROW)[0])
        assertEquals(BrowseSort.AtoZ, picked)
        compose.onAllNodesWithTag(OnDemandTags.SORT_SHEET).assertCountEquals(0)
    }

    @Test
    fun aGenreRowListsItsCountAndAnEmptyBandSaysSo() {
        val genre = OnDemandRow.Genre("Comedy", listOf(OnDemandCard(id(1), "One")))
        val rows = listOf(OnDemandRow.AllTitles(genre.cards), genre)
        val ready = OnDemandState.Ready(rows, 1, BrowseView(BrowseMode.Movies))
        compose.setContent { OnDemandScreen(ready, null, {}, {}, {}, { _, _ -> }) }
        compose.onNodeWithTag(OnDemandTags.SECTION).assertTextEquals("Comedy")
        compose.onAllNodesWithTag(OnDemandTags.CARD).assertCountEquals(1)
        compose.onNodeWithText("1 movies · All").assertExists()
    }

    @Test
    fun searchShowsRecentSearchesWhenEmptyAndResultsWhenTyped() {
        val mode = BrowseView(BrowseMode.Search)
        var asked = ""
        val empty = OnDemandState.Ready(emptyList(), 0, mode, search = SearchState("", listOf("one", "two")))
        val actions = BrowseActions({}, {}, {}, { asked = it })
        compose.setContent { OnDemandScreen(empty, null, {}, {}, {}, { _, _ -> }, browse = actions) }
        compose.onAllNodesWithTag(OnDemandTags.SEARCH_RECENT).assertCountEquals(2)
        compose.choose(compose.onAllNodesWithTag(OnDemandTags.SEARCH_RECENT)[1])
        assertEquals("two", asked)
        compose.onAllNodesWithTag(OnDemandTags.SEARCH_SUMMARY).assertCountEquals(0)
    }

    @Test
    fun searchResultsSayHowManyAndNothingFoundSaysSo() {
        val hit = SearchHit(OnDemandCard(id(1), "One"), true, 2001)
        val search = SearchState("on", emptyList(), listOf(hit))
        val found = OnDemandState.Ready(emptyList(), 0, BrowseView(BrowseMode.Search), search = search)
        compose.setContent { OnDemandScreen(found, null, {}, {}, {}, { _, _ -> }) }
        compose.onNodeWithTag(OnDemandTags.SEARCH_SUMMARY).assertTextEquals("1 result for “on”")
        compose.onNodeWithText("Show · 2001").assertExists()
    }

    private fun emptyGenre(
        onBand: (NumberBand?) -> Unit = {},
        onSelect: (Int) -> Unit = {},
    ) {
        val rows = listOf(OnDemandRow.AllTitles(recent.cards), OnDemandRow.Genre("Drama", emptyList()))
        val ready = OnDemandState.Ready(rows, 1, BrowseView(BrowseMode.Movies, NumberBand.Tots))
        val actions = BrowseActions({}, onBand, {})
        compose.setContent { OnDemandScreen(ready, null, onSelect, {}, {}, { _, _ -> }, browse = actions) }
    }

    @Test
    fun aGenreWithNothingInTheBandShowsTheEmptyCardWithTwoWaysOut() {
        emptyGenre()
        compose.onNodeWithTag(OnDemandTags.EMPTY).assertExists()
        compose.onAllNodesWithTag(OnDemandTags.EMPTY_BUTTON).assertCountEquals(2)
    }

    @Test
    fun showAllBandsOnTheEmptyCardAsksForAllBands() {
        var band: NumberBand? = NumberBand.Tots
        emptyGenre(onBand = { band = it })
        compose.choose(compose.onAllNodesWithTag(OnDemandTags.EMPTY_BUTTON)[0])
        assertEquals(null, band)
    }

    @Test
    fun showAllGenresOnTheEmptyCardSelectsTheFirstRow() {
        var selected = -1
        emptyGenre(onSelect = { selected = it })
        compose.choose(compose.onAllNodesWithTag(OnDemandTags.EMPTY_BUTTON)[1])
        assertEquals(0, selected)
    }

    @Test
    fun backStepsFromTheGridToTheRailToTheModeRowAndThenLeaves() {
        var left = 0
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.addCallback { left++ } }
        val ready = OnDemandState.Ready(listOf(seven), 0)
        compose.setContent { OnDemandScreen(ready, null, {}, {}, {}, { _, _ -> }) }
        compose.onAllNodesWithTag(OnDemandTags.CARD)[0].requestFocus()
        compose.onAllNodesWithTag(OnDemandTags.CARD)[0].assertIsFocused()

        back()
        compose.onAllNodesWithTag(OnDemandTags.RAIL_ROW)[0].assertIsFocused()

        back()
        compose.onNode(hasTestTag(OnDemandTags.MODE) and hasText("Channels")).assertIsFocused()
        assertEquals(0, left)

        back()
        assertEquals(1, left)
    }

    private fun leavesCounted(): () -> Int {
        var left = 0
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.addCallback { left++ } }
        return { left }
    }

    private fun modeRowIsFocused() {
        compose.onNode(hasTestTag(OnDemandTags.MODE) and hasText("Channels")).assertIsFocused()
    }

    @Test
    fun backFromTheFilterStripGoesToTheModeRow() {
        val left = leavesCounted()
        compose.setContent { OnDemandScreen(OnDemandState.Ready(listOf(seven), 0), null, {}, {}, {}, { _, _ -> }) }
        compose.onNode(hasTestTag(OnDemandTags.BAND) and hasText("Tots")).requestFocus()
        compose.onNode(hasTestTag(OnDemandTags.BAND) and hasText("Tots")).assertIsFocused()

        back()
        modeRowIsFocused()
        assertEquals(0, left())
    }

    @Test
    fun inSearchBackGoesFromTheResultsToTheFieldToTheModeRowAndThenLeaves() {
        val left = leavesCounted()
        val hit = SearchHit(OnDemandCard(id(1), "One"), true, 2001)
        val search = SearchState("on", emptyList(), listOf(hit))
        val ready = OnDemandState.Ready(emptyList(), 0, BrowseView(BrowseMode.Search), search = search)
        compose.setContent { OnDemandScreen(ready, null, {}, {}, {}, { _, _ -> }) }
        compose.onAllNodesWithTag(OnDemandTags.CARD)[0].requestFocus()
        compose.onAllNodesWithTag(OnDemandTags.CARD)[0].assertIsFocused()

        back()
        compose.onNodeWithTag(OnDemandTags.SEARCH_FIELD).assertIsFocused()

        back()
        compose.onNode(hasTestTag(OnDemandTags.MODE) and hasText("Search")).assertIsFocused()
        assertEquals(0, left())

        back()
        assertEquals(1, left())
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun aBrowseWithNothingSaysSo() {
        compose.setContent { OnDemandScreen(OnDemandState.Empty, null, {}, {}, {}, { _, _ -> }) }
        compose.onNodeWithTag(OnDemandTags.EMPTY).assertTextEquals("Nothing to watch on demand yet.")
    }

    private fun sheetOf(status: WatchStatus) = TitleSheet(OnDemandCard(id(3), "Three"), seven, null, status)

    @Test
    fun aTitleInProgressOffersResumeAndStartOver() {
        compose.setContent {
            OnDemandScreen(
                OnDemandState.Empty,
                sheetOf(WatchStatus(WatchKind.InProgress, 83.minutes, 37, 0.7f)),
                {},
                {},
                {},
                { _, _ -> },
            )
        }
        compose.onNodeWithTag(OnDemandTags.SHEET_RESUME).assertExists()
        compose.onNodeWithTag(OnDemandTags.SHEET_START).assertExists()
        compose.onNodeWithTag(OnDemandTags.SHEET_STATUS).assertTextEquals("In progress · 37 min left")
        compose.onNodeWithTag(OnDemandTags.SHEET_CHANNEL).assertTextEquals("From channel 7 · Seven")
    }

    @Test
    fun anUnwatchedTitleOffersPlayOnly() {
        compose.setContent {
            OnDemandScreen(OnDemandState.Empty, sheetOf(WatchStatus(WatchKind.Unwatched)), {}, {}, {}, { _, _ -> })
        }
        compose.onNodeWithTag(OnDemandTags.SHEET_PLAY).assertExists()
        compose.onAllNodesWithTag(OnDemandTags.SHEET_RESUME).assertCountEquals(0)
    }
}

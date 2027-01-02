// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
        compose.onAllNodesWithTag(OnDemandTags.MODE).assertCountEquals(3)
        compose.onAllNodesWithTag(OnDemandTags.BAND).assertCountEquals(3)
        compose.onAllNodesWithTag(OnDemandTags.MODE)[1].performClick()
        compose.onAllNodesWithTag(OnDemandTags.BAND)[2].performClick()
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
        compose.onNodeWithTag(OnDemandTags.SORT).performClick()
        compose.onAllNodesWithTag(OnDemandTags.SORT_ROW).assertCountEquals(3)
        compose.onAllNodesWithTag(OnDemandTags.SORT_ROW)[0].performClick()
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

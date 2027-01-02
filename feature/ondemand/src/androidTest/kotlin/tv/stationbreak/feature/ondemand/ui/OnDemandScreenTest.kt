// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.id
import tv.stationbreak.feature.ondemand.OnDemandCard
import tv.stationbreak.feature.ondemand.OnDemandPosters
import tv.stationbreak.feature.ondemand.OnDemandRow
import tv.stationbreak.feature.ondemand.OnDemandState
import tv.stationbreak.feature.ondemand.TitleSheet
import tv.stationbreak.feature.ondemand.WatchKind
import tv.stationbreak.feature.ondemand.WatchStatus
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

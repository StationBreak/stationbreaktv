// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.activity.ComponentActivity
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
import tv.stationbreak.feature.ondemand.OnDemandRow
import tv.stationbreak.feature.ondemand.OnDemandState

@RunWith(AndroidJUnit4::class)
class OnDemandScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val recent = OnDemandRow.RecentlyAdded(listOf(OnDemandCard(id(1), "One"), OnDemandCard(id(2), "Two")))
    private val seven = OnDemandRow.OfChannel(CH7, 7, "Seven", null, listOf(OnDemandCard(id(3), "Three")))

    @Test
    fun theSelectedRowsTitlesShowOnTheRight() {
        compose.setContent { OnDemandScreen(OnDemandState.Ready(listOf(recent, seven), 1), {}, {}) }
        compose.onNodeWithTag(OnDemandTags.SECTION).assertTextEquals("7 · Seven")
        compose.onAllNodesWithTag(OnDemandTags.CARD).assertCountEquals(1)
        compose.onAllNodesWithTag(OnDemandTags.RAIL_ROW).assertCountEquals(2)
    }

    @Test
    fun aBrowseWithNothingSaysSo() {
        compose.setContent { OnDemandScreen(OnDemandState.Empty, {}, {}) }
        compose.onNodeWithTag(OnDemandTags.EMPTY).assertTextEquals("Nothing to watch on demand yet.")
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The station-ID cards show the channel and what is next, in the plain and the 4:3 look (ADR-0037, section 7). */
@RunWith(AndroidJUnit4::class)
class StationIdTest {
    @get:Rule val rule = createComposeRule()

    private val slots =
        listOf(
            StationIdSlot("9:00 PM", "The General"),
            StationIdSlot("10:30 PM", "Dusk"),
            StationIdSlot("11:00 PM", "Late"),
        )
    private val id = StationId("240", "Front Lines", markKey = null, band = StationIdBand.Adults, next = slots)

    @Test
    fun theBumperNamesTheChannelAndWhatIsOnLater() {
        rule.setContent { StationIdBumper(id, fourByThree = true, durationMs = 10_000L, elapsedMs = { 5_000L }) }

        rule.onNodeWithTag(STATION_ID_TAG).assertIsDisplayed()
        rule.onNodeWithText("Front Lines").assertIsDisplayed()
        rule.onNodeWithText("CHANNEL 240").assertIsDisplayed()
        rule.onNodeWithText("JOIN US LATER FOR").assertIsDisplayed()
        rule.onNodeWithText("The General").assertIsDisplayed()
        rule.onNodeWithText("STATIONBREAK").assertIsDisplayed()
    }

    @Test
    fun theOtherCopiesWordWhatIsNextTheirOwnWay() {
        rule.setContent {
            StationIdBumper(
                id.copy(copy = StationIdCopy.UpNextAt),
                fourByThree = false,
                durationMs = 10_000L,
                elapsedMs = { 5_000L },
            )
        }

        rule.onNodeWithText("UP NEXT AT 9:00 PM").assertIsDisplayed()
        rule.onNodeWithText("The General").assertIsDisplayed()
    }

    @Test
    fun withNothingNextTheBumperSaysStayTunedAndWhenItIsBack() {
        rule.setContent {
            StationIdBumper(
                id.copy(next = emptyList(), returnsAt = "6:00 AM"),
                fourByThree = false,
                durationMs = 10_000L,
                elapsedMs = { 5_000L },
            )
        }

        rule.onNodeWithText("STAY TUNED").assertIsDisplayed()
        rule.onNodeWithText("RETURNS AT 6:00 AM").assertIsDisplayed()
    }

    @Test
    fun theComingUpSlateListsThreeSlotsAndTheCountdown() {
        rule.setContent {
            ComingUpSlate(id, fromMs = 0L, untilMs = 600_000L, nowMs = { 300_000L }, fourByThree = false)
        }

        rule.onNodeWithText("COMING UP").assertIsDisplayed()
        rule.onNodeWithText("Late").assertIsDisplayed()
        rule.onNodeWithText("UP NEXT IN 5:00").assertIsDisplayed()
    }

    @Test
    fun aLongGapShowsTheSlateOnceTheIdentIsDone() {
        rule.setContent {
            StationIdCard(id, fromMs = 0L, untilMs = 600_000L, nowMs = { 60_000L }, fourByThree = false)
        }

        rule.onNodeWithTag(COMING_UP_TAG).assertIsDisplayed()
        rule.onNodeWithText("UP NEXT IN 9:00").assertIsDisplayed()
    }

    @Test
    fun aShortGapShowsTheBumperOnly() {
        rule.setContent {
            StationIdCard(id, fromMs = 0L, untilMs = 15_000L, nowMs = { 6_000L }, fourByThree = false)
        }

        rule.onNodeWithTag(STATION_ID_TAG).assertIsDisplayed()
        rule.onNodeWithText("Front Lines").assertIsDisplayed()
    }
}

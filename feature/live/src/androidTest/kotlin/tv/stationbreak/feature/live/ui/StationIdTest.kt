// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.mark.MarkKind
import tv.stationbreak.core.ui.mark.MarkKindKey
import tv.stationbreak.feature.live.PromoBucket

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

    private val promoted = StationIdLater(PromoBucket.Tonight, StationIdSlot("10:30 PM", "Dusk"))

    private fun idOf(
        number: String,
        next: List<StationIdSlot> = slots,
        later: StationIdLater? = promoted,
    ) = StationId(number, "Front Lines", markKey = null, band = StationIdBand.Adults, next = next, later = later)

    // A channel whose look is the classic one, with or without a show next, so its words can be asserted.
    private val id =
        idOf(
            (100..999).map { it.toString() }.first {
                StationIdVariant.of(idOf(it)) == StationIdVariant.Classic &&
                    StationIdVariant.of(idOf(it, emptyList())) == StationIdVariant.Classic
            },
        )

    // A channel number whose look is [variant] for the slots above.
    private fun idFor(variant: StationIdVariant): StationId {
        val number = (100..999).map { it.toString() }.first { StationIdVariant.of(idOf(it)) == variant }
        return idOf(number)
    }

    @Test
    fun theBumperNamesTheChannelAndWhatIsOnLater() {
        rule.setContent { StationIdBumper(id, fourByThree = true, durationMs = 10_000L, elapsedMs = { 5_000L }) }

        rule.onNodeWithTag(STATION_ID_TAG).assertIsDisplayed()
        rule.onNodeWithText("Front Lines").assertIsDisplayed()
        rule.onNodeWithText("CHANNEL ${id.channelNumber}").assertIsDisplayed()
        rule.onNodeWithText("UP NEXT").assertIsDisplayed()
        rule.onNodeWithText("The General").assertIsDisplayed()
        rule.onNodeWithText("TONIGHT AT 10:30 PM").assertIsDisplayed()
        rule.onNodeWithText("Dusk").assertIsDisplayed()
        rule.onNodeWithText("STATIONBREAK").assertIsDisplayed()
    }

    @Test
    fun aShowThatIsNotNextAtOnceSaysWhenItStarts() {
        rule.setContent {
            StationIdBumper(
                id.copy(lead = StationIdLead.UpNextAt),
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

    // #1866: the card read the schedule clock only while drawing, and that clock is not state, so on a device it stayed
    // on its first frame (a single bar). A frame must make it read the clock again, for each of the looks.
    private fun drawsAgainWithEachFrame(variant: StationIdVariant) {
        var reads = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            StationIdCard(idFor(variant), 0L, 15_000L, nowMs = { reads++ * 100L }, fourByThree = false)
        }
        rule.mainClock.advanceTimeByFrame()
        val first = reads
        rule.mainClock.advanceTimeBy(500L)
        assertTrue("$variant: $first reads, then ${reads - first} more over 500 ms of frames", reads > first + 3)
    }

    @Test
    fun theClassicCardDoesNotFreezeOnItsFirstFrame() = drawsAgainWithEachFrame(StationIdVariant.Classic)

    @Test
    fun theSplitCardDoesNotFreezeOnItsFirstFrame() = drawsAgainWithEachFrame(StationIdVariant.SplitCard)

    @Test
    fun theTeaserDoesNotFreezeOnItsFirstFrame() = drawsAgainWithEachFrame(StationIdVariant.Teaser)

    @Test
    fun theRuleFrameDoesNotFreezeOnItsFirstFrame() = drawsAgainWithEachFrame(StationIdVariant.RuleFrame)

    @Test
    fun theSplitCardShowsTheNumberTheNameAndWhatIsNext() {
        val split = idFor(StationIdVariant.SplitCard)
        rule.setContent { StationIdBumper(split, fourByThree = false, durationMs = 10_000L, elapsedMs = { 5_000L }) }

        rule.onNodeWithText(split.channelNumber).assertIsDisplayed()
        rule.onNodeWithText("Front Lines").assertIsDisplayed()
        rule.onNodeWithText("The General", substring = true).assertIsDisplayed()
    }

    @Test
    fun theTeaserShowsTheHeaderTheChannelAndTheTwoShows() {
        val teaser = idFor(StationIdVariant.Teaser)
        rule.setContent { StationIdBumper(teaser, fourByThree = false, durationMs = 10_000L, elapsedMs = { 5_000L }) }

        rule.onNodeWithText("TONIGHT ON").assertIsDisplayed()
        rule.onNodeWithText("Front Lines").assertIsDisplayed()
        rule.onNodeWithText("The General").assertIsDisplayed()
        rule.onNodeWithText("Dusk").assertIsDisplayed()
    }

    @Test
    fun theRuleFrameShowsEveryDigitOfTheNumberAndTheName() {
        val framed = idFor(StationIdVariant.RuleFrame)
        rule.setContent { StationIdBumper(framed, fourByThree = false, durationMs = 10_000L, elapsedMs = { 5_000L }) }

        framed.channelNumber.toSet().forEach { rule.onAllNodesWithText(it.toString())[0].assertIsDisplayed() }
        rule.onNodeWithText("Front Lines").assertIsDisplayed()
    }

    // #1886: every look draws the channel's mark, and a channel with no logo gets its initials in the same box.
    private fun showsTheMark(variant: StationIdVariant) {
        rule.setContent {
            StationIdBumper(idFor(variant), fourByThree = false, durationMs = 10_000L, elapsedMs = { 5_000L })
        }

        val mark = rule.onNodeWithTag(LiveTags.BANNER_MARK)
        mark.assertIsDisplayed()
        assertEquals(
            MarkKind.Initials,
            mark
                .onChild()
                .fetchSemanticsNode()
                .config
                .getOrNull(MarkKindKey),
        )
    }

    @Test
    fun theClassicCardShowsTheMark() = showsTheMark(StationIdVariant.Classic)

    @Test
    fun theSplitCardShowsTheMark() = showsTheMark(StationIdVariant.SplitCard)

    @Test
    fun theTeaserShowsTheMark() = showsTheMark(StationIdVariant.Teaser)

    @Test
    fun theRuleFrameShowsTheMark() = showsTheMark(StationIdVariant.RuleFrame)

    // #1886: in the middle of a full break the next show gives way to the promoted show, or to who is watching.
    @Test
    fun midBreakTheNextShowGivesWayToThePromotedShow() {
        rule.setContent { StationIdBumper(id, fourByThree = false, durationMs = 15_000L, elapsedMs = { 8_000L }) }

        rule.onNodeWithText("TONIGHT AT 10:30 PM").assertIsDisplayed()
        rule.onNodeWithText("Dusk").assertIsDisplayed()
    }

    @Test
    fun midBreakWithNothingPromotedItKeepsUpNext() {
        val number =
            (100..999).map { it.toString() }.first {
                StationIdVariant.of(idOf(it, later = null)) == StationIdVariant.Classic
            }
        rule.setContent {
            StationIdBumper(idOf(number, later = null), false, durationMs = 15_000L, elapsedMs = { 8_000L })
        }

        // Only the eyebrow over the mark: the channel is not said again, and the next show stays (#1903).
        assertEquals(1, rule.onAllNodesWithText("YOU'RE WATCHING").fetchSemanticsNodes().size)
        rule.onNodeWithText(slots.first().title).assertIsDisplayed()
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.itemOf
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.PictureLead
import tv.stationbreak.feature.live.demand.OnDemandState

/** The On Demand banner (#1920, SPEC Q22): ON DEMAND in place of NOW, the item's own position, and where it is from. */
@RunWith(AndroidJUnit4::class)
class OnDemandBannerTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now = 10_000_000L
    private val playing =
        OnDemandState.Playing(itemOf(1), CH7, false, 3_723_000, now, 6_000_000, null)

    @Test
    fun theBannerSaysOnDemandHowFarInAndWhereItIsFrom() {
        val about = DemandAbout("Odds", 1999, ChannelTag(7, "Seven", null))
        val banner = demandBanner(playing, about, now, "From channel 7 · Seven")
        compose.setContent { StationBreakTheme { CableBanner(banner, clock = { now }) } }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithText("ON DEMAND").fetchSemanticsNodes().size)
        val slot = compose.onNodeWithTag(LiveTags.BANNER_SLOT).fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals("1999 · 1:02:03 in", slot.joinToString("") { it.text })
        val from = compose.onNodeWithTag(LiveTags.BANNER_NEXT).fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals("From channel 7 · Seven", from.joinToString("") { it.text })
        assertTrue(compose.onAllNodesWithText("NOW").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun anItemFromNoChannelHasNoFromLine() {
        val banner = demandBanner(playing, DemandAbout("Odds", null, null), now, null)
        compose.setContent { StationBreakTheme { CableBanner(banner, clock = { now }) } }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("From channel", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theTubeCaptionLeadsWithTheOnDemandChipAndSaysMinutesLeft() {
        val label = PictureLabel(7, "Seven", null, PictureLead.OnDemand, "Odds", now + 3_000_000)
        compose.setContent { StationBreakTheme { PictureLabelBar(label, nowMs = { now }) } }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithText("ON DEMAND").fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithText("50 min left", substring = true).fetchSemanticsNodes().size)
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.TrackFlags
import tv.stationbreak.core.playback.AudioFacts
import tv.stationbreak.core.playback.Route
import tv.stationbreak.core.playback.SourceFacts
import tv.stationbreak.core.playback.StreamFacts
import tv.stationbreak.core.playback.SwitchCost
import tv.stationbreak.core.playback.VideoFacts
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
    fun anItemUnderAnHourCountsInMinutesAndSeconds() {
        val short = playing.copy(positionMs = 66_000, asOfMs = now)
        val banner = demandBanner(short, DemandAbout("Odds", null, ChannelTag(7, "Seven", null)), now, null)
        compose.setContent { StationBreakTheme { CableBanner(banner, clock = { now }) } }
        compose.waitForIdle()
        val slot = compose.onNodeWithTag(LiveTags.BANNER_SLOT).fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals("1:06 in", slot.joinToString("") { it.text })
    }

    @Test
    fun anItemFromNoChannelLeavesOutTheMarkAndNumberAndTheTitleLeads() {
        val banner = demandBanner(playing, DemandAbout("Odds", null, null), now, null)
        compose.setContent { StationBreakTheme { CableBanner(banner, clock = { now }) } }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithTag(LiveTags.BANNER_MARK).fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("00").fetchSemanticsNodes().isEmpty())
        assertEquals(1, compose.onAllNodesWithText("Odds").fetchSemanticsNodes().size)
    }

    @Test
    fun theBannerAskedForIsTheNowPlayingBannerWithTheStreamChipsAndNoInfoButton() {
        val source = MediaSourceId("od")
        val audio = listOf(AudioFacts(1, "eng", "ac3", 6, null, true, TrackFlags(), SwitchCost.Instant))
        val facts =
            StreamFacts(
                Route.DIRECT_PLAY,
                source,
                audioIndex = 1,
                subtitleIndex = null,
                sources = listOf(SourceFacts(source, null, VideoFacts(1920, 1080, "hevc"), audio, emptyList())),
            )
        val banner =
            demandBanner(playing, DemandAbout("Odds", null, ChannelTag(7, "Seven", null)), now, null)
                .copy(actions = true, stream = facts)
        compose.setContent { StationBreakTheme { CableBanner(banner, clock = { now }, buttons = false) } }
        compose.waitForIdle()
        compose.onNodeWithTag(LiveTags.BANNER_ACTIONS).assertExists()
        assertTrue(compose.onAllNodesWithTag(LiveTags.BANNER_ACTION_INFO).fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithTag(LiveTags.BANNER_ACTION_START_OVER).fetchSemanticsNodes().isEmpty())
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

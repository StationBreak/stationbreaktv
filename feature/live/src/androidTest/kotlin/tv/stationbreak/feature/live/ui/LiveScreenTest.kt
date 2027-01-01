// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.playback.Route
import tv.stationbreak.core.playback.SourceFacts
import tv.stationbreak.core.playback.StreamFacts
import tv.stationbreak.core.playback.VideoFacts
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.SlateLayout
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.NextProgram

/** The live screen's states on the API 25 emulator: what each one puts on screen (spec 14). */
@RunWith(AndroidJUnit4::class)
class LiveScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val id = CanonicalId.parse("1".padStart(32, '0'))
    private val movie = ProgramInfo(id, ScheduleItemKind.Movie, "Test Movie A", null, null, null)
    private val episode = ProgramInfo(id, ScheduleItemKind.Episode, "Test Episode One", "Test Series B", 2, 5)

    @Suppress("LongParameterList") // One parameter per fact a case varies.
    private fun banner(
        label: BannerLabel,
        info: ProgramInfo? = movie,
        title: String? = info?.seriesName ?: info?.title,
        joinedMs: Long? = 12 * MINUTE,
        actions: Boolean = false,
        recipeKey: String? = null,
        next: NextProgram? = null,
        stream: StreamFacts? = null,
    ) = Banner(
        4,
        "Test Channel",
        label,
        title,
        info,
        START,
        START + 30 * MINUTE,
        joinedMs,
        actions = actions,
        next = next,
        recipeKey = recipeKey,
        stream = stream,
    )

    private val facts =
        SourceFacts(MediaSourceId("src1"), null, VideoFacts(1920, 1080, "hevc"), emptyList(), emptyList()).let {
            StreamFacts(Route.DIRECT_PLAY, it.id, null, null, listOf(it))
        }

    private fun show(
        state: LiveState,
        change: ChannelChangeStyle = ChannelChangeStyle.Stan,
    ) {
        compose.setContent { StationBreakTheme { LiveScreen(state, changeStyle = change) {} } }
        compose.waitForIdle()
    }

    @Test
    fun tuningShowsStansStandbyScreenAndNoBanner() {
        show(LiveState.Tuning(banner(BannerLabel.TuningIn)))
        compose.onNodeWithTag(LiveTags.STAN_STANDBY).assertExists()
        // The test banner is channel 4.
        // The test window is narrow, so the name takes its own line (SPEC Q14).
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("TUNING CHANNEL 4")
        compose.onNodeWithTag(LiveTags.STAN_STATUS_NAME).assertTextEquals("TEST CHANNEL")
        compose.onNodeWithTag(LiveTags.STAN_DETAIL).assertTextEquals("TEST MOVIE A")
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
        // A slate has no banner over it (SPEC 3.10): its own title line is the Stan detail above.
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
        compose.onNodeWithTag(SlateLayout.SIGN_OFF_TAG).assertExists()
    }

    @Test
    fun tuningShowsSnowAndBannerWhenTheViewerChoseSnow() {
        show(LiveState.Tuning(banner(BannerLabel.TuningIn)), ChannelChangeStyle.Snow)
        compose.onNodeWithTag(LiveTags.SNOW).assertExists()
        compose.onNodeWithTag(LiveTags.STAN_STANDBY).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER).assertExists()
    }

    @Test
    fun anEpisodeShowsItsSeriesAndEpisodeLine() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn, info = episode)))
        compose.onNodeWithTag(LiveTags.BANNER_TITLE).assertTextEquals("Test Series B")
        compose.onNodeWithTag(LiveTags.BANNER_SUBTITLE).assertTextEquals("S2 E5 · Test Episode One")
    }

    @Test
    fun aMovieHasNoEpisodeLine() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn)))
        compose.onNodeWithTag(LiveTags.BANNER_SUBTITLE).assertDoesNotExist()
    }

    @Test
    fun theTuneBannerSaysHowFarInBeforeTheMinutesLeft() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn)))
        compose.onNodeWithTag(LiveTags.BANNER_JOINED).assertTextEquals("12 min in")
    }

    @Test
    fun aShowJoinedUnderAMinuteInSaysJustStarted() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn, joinedMs = 20_000)))
        compose.onNodeWithTag(LiveTags.BANNER_JOINED).assertTextEquals("Just started")
    }

    @Test
    fun aLingeringBannerKeepsHowFarIn() {
        show(LiveState.Watching(banner(BannerLabel.Now)))
        compose.onNodeWithTag(LiveTags.BANNER_JOINED).assertTextEquals("12 min in")
    }

    @Test
    fun theSelectBannerHasNoHowFarIn() {
        show(LiveState.Watching(banner(BannerLabel.Now, actions = true)))
        compose.onNodeWithTag(LiveTags.BANNER_JOINED).assertDoesNotExist()
    }

    @Test
    fun theTuneBannersRightColumnIsTheNextLineAloneWhateverIsPlaying() {
        val next = NextProgram("Test Movie B", START + 30 * MINUTE)
        show(LiveState.Watching(banner(BannerLabel.Now, next = next, stream = facts)))
        compose.onNodeWithTag(LiveTags.BANNER_NEXT).assertExists()
        compose.onNodeWithText("1080p", substring = true).assertDoesNotExist()
        compose.onNodeWithText("HEVC", substring = true).assertDoesNotExist()
    }

    @Test
    fun theSelectBannersRightColumnIsTheNextLineAloneWhateverIsPlaying() {
        val next = NextProgram("Test Movie B", START + 30 * MINUTE)
        show(LiveState.Watching(banner(BannerLabel.Now, actions = true, next = next, stream = facts)))
        // The stream facts are on the chips; the right column is the "Next" line and nothing else.
        val node = compose.onNodeWithTag(LiveTags.BANNER_NEXT).fetchSemanticsNode()
        val text = node.config[SemanticsProperties.Text].joinToString("") { it.text }
        assertTrue(text, text.startsWith("Up next: Test Movie B at "))
        assertFalse(text, text.contains("1080p") || text.contains("HEVC"))
    }

    @Test
    fun aFilmShowsItsYearOnTheMetaLine() {
        val film = ProgramInfo(id, ScheduleItemKind.Movie, "Test Movie A", null, null, null, 2002)
        show(LiveState.Watching(banner(BannerLabel.TuningIn, info = film)))
        compose.onNodeWithTag(LiveTags.BANNER_SUBTITLE).assertTextEquals("2002")
    }

    @Test
    fun anEpisodeShowsItsEpisodeLineNotAYear() {
        val withYear = ProgramInfo(id, ScheduleItemKind.Episode, "Test Episode One", "Test Series B", 2, 5, 2011)
        show(LiveState.Watching(banner(BannerLabel.TuningIn, info = withYear)))
        compose.onNodeWithTag(LiveTags.BANNER_SUBTITLE).assertTextEquals("S2 E5 · Test Episode One")
    }

    // TalkBack hears one polite line per tune: channel, program and minutes left (30 min slot, joined at its start).
    @Test
    fun theTuneBannerIsOnePoliteLiveRegionWithASpokenDescription() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn)))
        val spoken = compose.onNode(hasContentDescription("04 Test Channel, Test Movie A, 30 minutes left"))
        spoken.assertExists()
        spoken.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        )
    }

    @Test
    fun theChannelBannerIsOnePoliteLiveRegionWithASpokenDescription() {
        compose.setContent { StationBreakTheme { ChannelBanner(ChannelTag(4, "Test Channel", null)) } }
        compose.waitForIdle()
        compose
            .onNodeWithTag(LiveTags.BANNER)
            .assertContentDescriptionEquals("04 Test Channel")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun aChannelWithNoMarkNamesItselfAfterTheNumber() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn)))
        compose.onNodeWithTag(LiveTags.BANNER_CHANNEL).assertTextEquals("Test Channel")
    }

    @Test
    fun aChannelWithAMarkLeavesItsNameToTheMark() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn, recipeKey = "little-farm")))
        compose.onNodeWithTag(LiveTags.BANNER_CHANNEL).assertDoesNotExist()
    }

    @Test
    fun aCutInShowsNowAndNoJoinedLine() {
        show(LiveState.Watching(banner(BannerLabel.Now, joinedMs = null)))
        compose.onNodeWithText("NOW").assertExists()
        compose.onNodeWithTag(LiveTags.BANNER_JOINED).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER_SLOT).assertExists()
    }

    @Test
    fun aLingeringBannerOverThePictureSaysNowNotTuningIn() {
        show(LiveState.Watching(banner(BannerLabel.Now)))
        compose.onNodeWithText("NOW").assertExists()
        compose.onNodeWithText("TUNING IN").assertDoesNotExist()
    }

    @Test
    fun watchingWithBannerShowsBannerOnly() {
        show(LiveState.Watching(banner(BannerLabel.TuningIn)))
        compose.onNodeWithTag(LiveTags.BANNER).assertExists()
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
    }

    @Test
    fun watchingWithoutBannerShowsNeither() {
        show(LiveState.Watching(null))
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
    }

    @Test
    fun technicalDifficultiesShowsStansScreenWithUpNext() {
        show(LiveState.TechnicalDifficulties(banner(BannerLabel.UpNext, joinedMs = null)))
        compose.onNodeWithTag(LiveTags.DIFFICULTIES).assertExists()
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("TECHNICAL DIFFICULTIES")
        compose.onNodeWithTag(LiveTags.STAN_DETAIL).assertTextEquals("PLAYING SOMETHING ELSE SHORTLY")
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
    }

    @Test
    fun technicalDifficultiesWithoutAnUpNextShowsNoBanner() {
        show(LiveState.TechnicalDifficulties(null))
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("TECHNICAL DIFFICULTIES")
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun anIdentWithoutAnUpNextHasNoBannerOverIt() {
        show(LiveState.Ident(null, ChannelTag(7, "Laughs")))
        compose.onNodeWithTag(LiveTags.STAN_OFF_AIR).assertExists()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun theDifficultiesSlateWithoutAnUpNextHasNoBannerOverIt() {
        show(LiveState.TechnicalDifficulties(null, ChannelTag(7, "Laughs")))
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("TECHNICAL DIFFICULTIES")
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun identShowsStansOffAirScreenWithUpNext() {
        show(LiveState.Ident(banner(BannerLabel.UpNext, joinedMs = null)))
        compose.onNodeWithTag(LiveTags.STAN_OFF_AIR).assertExists()
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("OFF THE AIR")
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.DIFFICULTIES).assertDoesNotExist()
    }

    @Test
    fun startingShowsStanStandingByNotOffTheAir() {
        // Whichever the viewer chose for a channel change: nothing is changing channel, and the station is not closed.
        show(LiveState.Starting, ChannelChangeStyle.Snow)
        compose
            .onNodeWithTag(LiveTags.STAN_STARTING)
            .assertContentDescriptionEquals("Please stand by. Warming up.")
        compose.onNodeWithText("PLEASE").assertExists()
        compose.onNodeWithText("STAND BY").assertExists()
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("WARMING UP")
        compose.onNodeWithTag(LiveTags.STAN_OFF_AIR).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun noChannelsShowsStansScreenAndSaysItPlainly() {
        show(LiveState.NoChannels)
        compose
            .onNodeWithTag(LiveTags.NO_CHANNELS)
            .assertContentDescriptionEquals(
                "No channels on the air yet. Press Back for the guide, then Menu, then Channels.",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onNodeWithText("NOTHING ON").assertExists()
        compose.onNodeWithText("THE AIR").assertExists()
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("NO CHANNELS YET")
        compose.onNodeWithTag(LiveTags.STAN_DETAIL).assertTextEquals("BACK, THEN MENU › CHANNELS")
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun noLibrariesShowsStansScreenAndSaysWhereToChooseThem() {
        // Whichever the viewer chose for a channel change: nothing is changing channel.
        show(LiveState.NoLibraries, ChannelChangeStyle.Snow)
        compose
            .onNodeWithTag(LiveTags.NO_LIBRARIES)
            .assertContentDescriptionEquals(
                "No libraries available. Press Back for the guide, then Menu, then Settings, then Libraries.",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onNodeWithText("NOTHING ON").assertExists()
        compose.onNodeWithText("THE SHELF").assertExists()
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("NO LIBRARIES")
        compose.onNodeWithTag(LiveTags.STAN_DETAIL).assertTextEquals("BACK, THEN MENU › SETTINGS › LIBRARIES")
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun fillingInBannerSaysProgrammeChange() {
        show(LiveState.Watching(banner(BannerLabel.FillingIn)))
        compose.onNodeWithText("PROGRAMME CHANGE").assertExists()
    }

    @Test
    fun choosingOverPictureShowsTheChannelOnlyBanner() {
        show(LiveState.Choosing(ChannelTag(7, "Laughs"), overPicture = true))
        compose.onNodeWithTag(LiveTags.BANNER_CHOOSING).assertExists()
        compose.onNodeWithText("07").assertExists()
        compose.onNodeWithText("Laughs").assertExists()
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER_TITLE).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER_SLOT).assertDoesNotExist()
    }

    @Test
    fun choosingWithNoPictureShowsStansStandbyScreenAndNoBanner() {
        show(LiveState.Choosing(ChannelTag(12, "Westerns"), overPicture = false))
        compose.onNodeWithTag(LiveTags.STAN_STANDBY).assertExists()
        compose.onNodeWithTag(LiveTags.STAN_STATUS).assertTextEquals("TUNING CHANNEL 12")
        compose.onNodeWithTag(LiveTags.STAN_STATUS_NAME).assertTextEquals("WESTERNS")
        compose.onNodeWithTag(LiveTags.SNOW).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER_CHOOSING).assertDoesNotExist()
    }

    @Test
    fun choosingOverSnowShowsSnowAndTheBanner() {
        show(LiveState.Choosing(ChannelTag(12, "Westerns"), overPicture = false), ChannelChangeStyle.Snow)
        compose.onNodeWithTag(LiveTags.SNOW).assertExists()
        compose.onNodeWithTag(LiveTags.BANNER_CHOOSING).assertExists()
        compose.onNodeWithText("12").assertExists()
        compose.onNodeWithText("Westerns").assertExists()
    }

    private companion object {
        const val MINUTE = 60_000L
        const val START = 1_800_000_000_000L
    }
}

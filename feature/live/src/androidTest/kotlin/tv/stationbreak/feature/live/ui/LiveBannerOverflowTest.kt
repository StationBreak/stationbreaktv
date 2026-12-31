// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.TrackFlags
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.playback.AudioFacts
import tv.stationbreak.core.playback.Route
import tv.stationbreak.core.playback.SourceFacts
import tv.stationbreak.core.playback.StreamFacts
import tv.stationbreak.core.playback.SubtitleFacts
import tv.stationbreak.core.playback.SubtitleForm
import tv.stationbreak.core.playback.SwitchCost
import tv.stationbreak.core.playback.VideoFacts
import tv.stationbreak.core.ui.ChannelChangeStyle.Stan
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.NextProgram
import tv.stationbreak.feature.live.PickerKind
import tv.stationbreak.feature.live.TransportView
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Long text in the banners (spec 14, device finding): every single-line text is one line that ends in an ellipsis, and
 * nothing leaves the banner or the 5% safe area at either side. Checks the text layout itself, not just the bounds,
 * since a clipped line and an ellipsized one occupy the same box.
 */
@RunWith(AndroidJUnit4::class)
class LiveBannerOverflowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val id = CanonicalId.parse("1".padStart(32, '0'))
    private val longWords = "With A Very Long Synthetic Name ".repeat(12)
    private val longEpisode =
        ProgramInfo(id, ScheduleItemKind.Episode, "Test Episode $longWords", "Test Series B", 29, 3)
    private val longSeries =
        ProgramInfo(id, ScheduleItemKind.Episode, "Test Episode One", "Test Series $longWords", 29, 3)

    private fun banner(
        info: ProgramInfo,
        channelName: String = "Test Channel",
        recipeKey: String? = null,
    ) = Banner(
        4,
        channelName,
        BannerLabel.Now,
        info.seriesName,
        info,
        START,
        START + 30 * MINUTE,
        12 * MINUTE,
        recipeKey = recipeKey,
    )

    private fun show(state: LiveState) {
        compose.setContent { StationBreakTheme { LiveScreen(state, changeStyle = Stan) {} } }
        compose.waitForIdle()
    }

    private fun layout(node: SemanticsNodeInteraction): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val action = node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action
        assertTrue("the node has a text layout", action != null && action(results))
        return results.first()
    }

    private fun assertEllipsized(tag: String) {
        val result = layout(compose.onNodeWithTag(tag))
        assertEquals("$tag is one line", 1, result.lineCount)
        assertTrue("$tag has visual overflow", result.hasVisualOverflow)
        assertTrue("$tag line is ellipsized", result.isLineEllipsized(0))
        assertTrue(
            "$tag shows less than its text",
            result.getLineEnd(0, visibleEnd = true) < result.layoutInput.text.length,
        )
    }

    /** The root's size and every tagged node's bounds, all read from one pass over one semantics tree (#385). */
    private class Frame(
        val root: Rect,
        val tagged: Map<String, Rect>,
    ) {
        override fun toString() = "root=$root, tagged=$tagged"
    }

    private fun frame(): Frame {
        val tagged = mutableMapOf<String, Rect>()

        fun walk(node: SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.TestTag)?.let { tagged[it] = node.boundsInRoot }
            node.children.forEach(::walk)
        }
        val root = compose.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        walk(root)
        return Frame(root.boundsInRoot, tagged)
    }

    /**
     * The node sits between the banner's sides, and the banner between the safe-area insets. The bounds come from one
     * [frame]: separate reads can straddle a layout pass and disagree (#385), and a failure now says what every bound
     * was.
     */
    private fun assertInside(tag: String) {
        val frame = frame()
        val tolerance = compose.activity.resources.displayMetrics.density
        val banner = checkNotNull(frame.tagged[LiveTags.BANNER]) { "no banner in $frame" }
        val node = checkNotNull(frame.tagged[tag]) { "no $tag in $frame" }
        val inset = frame.root.right * SAFE
        assertTrue("banner left is inside the safe area: $frame", banner.left >= inset - tolerance)
        assertTrue("banner right is inside the safe area: $frame", banner.right <= frame.root.right - inset + tolerance)
        assertTrue("$tag left is inside the banner: $frame", node.left >= banner.left - tolerance)
        assertTrue("$tag right is inside the banner: $frame", node.right <= banner.right + tolerance)
    }

    @Test
    fun aLongEpisodeTitleEndsInAnEllipsisInsideTheBanner() {
        show(LiveState.Watching(banner(longEpisode)))
        assertEllipsized(LiveTags.BANNER_SUBTITLE)
        assertInside(LiveTags.BANNER_SUBTITLE)
        assertInside(LiveTags.BANNER_SLOT)
    }

    @Test
    fun theTitleIs20spBoldAndTheMetaLineIs16sp() {
        show(LiveState.Watching(banner(longEpisode)))
        val title = layout(compose.onNodeWithTag(LiveTags.BANNER_TITLE)).layoutInput.style
        assertEquals(20.sp, title.fontSize)
        assertEquals(FontWeight.Bold, title.fontWeight)
        assertEquals(16.sp, layout(compose.onNodeWithTag(LiveTags.BANNER_SLOT)).layoutInput.style.fontSize)
    }

    @Test
    fun theBannerStaysAtItsHeightWithTheBiggerTitle() {
        show(LiveState.Watching(banner(longEpisode)))
        val density = compose.activity.resources.displayMetrics.density
        // The tagged node is inside the 1 dp border on each side of the 58 dp bar.
        assertEquals((58f - 2f) * density, frame().tagged.getValue(LiveTags.BANNER).height, density)
    }

    /**
     * The "Up next" line with a long title and a wide time (12:59 PM, or 12:59 on a 24-hour TV): the title is cut until
     * the whole line, time included, fits the column, so the line's own ellipsis never cuts the time. A screen reader
     * still hears the whole title.
     */
    @Test
    fun aLongNextTitleIsCutSoTheWholeLineAndItsTimeFit() = assertTheNextLineFits("Test Movie $longWords", 1f)

    /** The same at the larger text size a TV can be set to. */
    @Test
    fun aLongNextTitleIsCutSoTheWholeLineAndItsTimeFitAtFontScale115() {
        assertTheNextLineFits("Test Movie $longWords", 1.15f)
    }

    /** A title in capitals is wider for its length: it is cut further, and the time still fits at 1.15. */
    @Test
    fun aLongNextTitleInCapitalsIsCutSoTheTimeFitsAtFontScale115() {
        assertTheNextLineFits("TEST MOVIE ${longWords.uppercase()}", 1.15f)
    }

    private fun assertTheNextLineFits(
        title: String,
        fontScale: Float,
    ) {
        val at =
            LocalDateTime
                .of(2026, 1, 1, 12, 59)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        val state = LiveState.Watching(banner(longEpisode).copy(next = NextProgram(title, at)))
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                StationBreakTheme { LiveScreen(state, changeStyle = Stan) {} }
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag(LiveTags.BANNER_NEXT)
        val result = layout(node)
        val text = result.layoutInput.text.text
        assertTrue("the title is cut: $text", "\u2026" in text)
        assertEquals("$text is one line", 1, result.lineCount)
        assertTrue("$text is not ellipsized", !result.isLineEllipsized(0))
        assertTrue("$text has no visual overflow", !result.hasVisualOverflow)
        assertEquals("$text shows whole", text.length, result.getLineEnd(0, visibleEnd = true))
        val said = node.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        assertTrue("a screen reader hears the whole title: $said", title.trim() in said)
        assertInside(LiveTags.BANNER_NEXT)
    }

    @Test
    fun aLongSeriesTitleEndsInAnEllipsisInsideTheBanner() {
        show(LiveState.Watching(banner(longSeries)))
        assertEllipsized(LiveTags.BANNER_TITLE)
        assertInside(LiveTags.BANNER_TITLE)
    }

    @Test
    fun aChannelWithAMarkHasNoNameOnTheTuneBannerSoTheTextKeepsItsRoom() {
        val marked = banner(longEpisode, channelName = "Test Channel $longWords", recipeKey = "little-farm")
        show(LiveState.Watching(marked))
        compose.onNodeWithTag(LiveTags.BANNER_CHANNEL).assertDoesNotExist()
        assertEllipsized(LiveTags.BANNER_SUBTITLE)
        assertInside(LiveTags.BANNER_SUBTITLE)
    }

    @Test
    fun aLongNameOfAChannelWithNoMarkEndsInAnEllipsisAndTheTitleKeepsItsRoom() {
        show(LiveState.Watching(banner(longEpisode, channelName = "Test Channel $longWords")))
        assertEllipsized(LiveTags.BANNER_CHANNEL)
        assertInside(LiveTags.BANNER_CHANNEL)
        assertInside(LiveTags.BANNER_TITLE)
        assertEllipsized(LiveTags.BANNER_SUBTITLE)
        assertInside(LiveTags.BANNER_SUBTITLE)
    }

    @Test
    fun theChannelOnlyBannerKeepsALongNameInsideItsBounds() {
        show(LiveState.Ident(null, ChannelTag(7, "Test Channel $longWords")))
        assertEllipsized(LiveTags.BANNER_CHANNEL)
        assertInside(LiveTags.BANNER_CHANNEL)
    }

    /**
     * The widest the chips row gets (design doc B2.7): the Live button (behind), Info, Last, a transcode's
     * "Converting for this TV", the longest Version value in the fixtures, a subtitle in use, and the used chip saying
     * "Couldn't switch". At the Safe screen fit (the default). Every text is whole, and every node ends inside the
     * banner and the safe area.
     */
    @Test
    fun theChipsRowAfterAFailedSwitchFitsAtTheSafeScreenFitWithLiveAndTheLongestVersion() {
        val state = LiveState.Watching(failedChipBanner())
        compose.setContent { StationBreakTheme { LiveScreen(state, transport = behindView(), changeStyle = Stan) {} } }
        compose.waitForIdle()
        compose.onNodeWithTag(LiveTags.BANNER_ACTION_LIVE).assertExists()
        for (tag in WIDE_ROW) assertInside(tag)
        for (text in listOf("Couldn't switch", LONGEST_VERSION, "English", "Converting for this TV")) {
            val node = compose.onNode(hasText(text, substring = true), useUnmergedTree = true)
            val result = layout(node)
            assertTrue("$text is not clipped: width overflow", !result.didOverflowWidth)
            assertTrue("$text is not clipped: no visual overflow", !result.hasVisualOverflow)
        }
        // Nothing underneath another: each node starts where the one before it ends, or later.
        val bounds = frame().tagged
        val order = listOf(LiveTags.BANNER_CHIP_AUDIO, LiveTags.BANNER_CHIP_SUBTITLES, LiveTags.BANNER_CHIP_VERSION)
        for ((left, right) in order.zipWithNext()) {
            assertTrue("$left ends before $right starts", bounds.getValue(left).right <= bounds.getValue(right).left)
        }
    }

    private fun failedChipBanner(): Banner {
        val audio =
            listOf(
                AudioFacts(1, "eng", "ac3", 6, null, true, TrackFlags(), SwitchCost.Instant),
                AudioFacts(2, "spa", "ac3", 6, null, false, TrackFlags(), SwitchCost.Retune),
            )
        val subtitles =
            listOf(SubtitleFacts(4, "eng", "subrip", SubtitleForm.Text, null, false, false, TrackFlags()))
        val source = SourceFacts(SOURCE, "Director's Cut", VideoFacts(1920, 1080, "hevc"), audio, subtitles)
        val facts = StreamFacts(Route.TRANSCODE, SOURCE, audioIndex = 1, subtitleIndex = 4, sources = listOf(source))
        return banner(longEpisode).copy(
            actions = true,
            hasLast = true,
            stream = facts,
            chip = PickerKind.Audio,
            switchFailed = true,
        )
    }

    private fun behindView() =
        TransportView(
            paused = true,
            seeking = false,
            seekable = true,
            visible = true,
            mediaMs = 10 * MINUTE,
            targetMs = null,
            asOfMs = START,
            blockStartMs = START - 15 * MINUTE,
            inPointMs = 0,
            cutMs = 60 * MINUTE,
            driftMs = 0,
        )

    private companion object {
        val SOURCE = MediaSourceId("src1")
        const val LONGEST_VERSION = "1080p · HEVC · Director's Cut"
        val WIDE_ROW =
            listOf(
                LiveTags.BANNER_ACTION_LIVE,
                LiveTags.BANNER_ACTION_INFO,
                LiveTags.BANNER_ACTION_START_OVER,
                LiveTags.BANNER_ACTION_LAST,
                LiveTags.BANNER_CHIP_AUDIO,
                LiveTags.BANNER_CHIP_SUBTITLES,
                LiveTags.BANNER_CHIP_VERSION,
                LiveTags.BANNER_TRANSCODING,
            )
        const val MINUTE = 60_000L
        const val START = 1_800_000_000_000L
        const val SAFE = 0.05f
    }
}

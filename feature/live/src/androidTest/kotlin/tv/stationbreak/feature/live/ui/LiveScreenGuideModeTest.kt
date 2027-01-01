// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.SlateLayout
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.BannerLabel
import tv.stationbreak.feature.live.ChannelTag
import tv.stationbreak.feature.live.FillerWindow
import tv.stationbreak.feature.live.LiveInfo
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.PictureLead

/**
 * Live TV with the guide open (spec 17, Task 10): the picture goes to the guide's corner through the surface's
 * modifier, what stands in for a picture (snow, the cards) is drawn there and nowhere else, and the banners and the
 * info overlay make way for the guide.
 */
@RunWith(AndroidJUnit4::class)
class LiveScreenGuideModeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val corner = ScreenLayout.pictureRect(DpSize(WIDTH_DP.dp, HEIGHT_DP.dp))
    private val full = DpRect(0.dp, 0.dp, WIDTH_DP.dp, HEIGHT_DP.dp)
    private val hole = mutableStateOf<DpRect?>(null)
    private val shown = mutableStateOf<LiveState>(LiveState.Watching(null))

    private val upNext =
        Banner(4, "Test Channel", BannerLabel.UpNext, "Test Movie A", null, START, START + 30 * MINUTE, null)

    @Suppress("LongParameterList") // The state, the guide, the layout direction, the label and the viewer's choice.
    private fun show(
        state: LiveState,
        info: LiveInfo? = null,
        guideOpen: Boolean = true,
        direction: LayoutDirection = LayoutDirection.Ltr,
        label: PictureLabel? = null,
        change: ChannelChangeStyle = ChannelChangeStyle.Stan,
    ) {
        shown.value = state
        compose.setContent {
            StationBreakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.requiredSize(WIDTH_DP.dp, HEIGHT_DP.dp).testTag(HOST)) {
                        LiveScreen(
                            shown.value,
                            info,
                            guide =
                                if (guideOpen) {
                                    { pictureHole ->
                                        hole.value = pictureHole
                                        Box(Modifier.fillMaxSize().testTag(GUIDE))
                                    }
                                } else {
                                    null
                                },
                            pictureLabel = label,
                            changeStyle = change,
                        ) { Box(Modifier.fillMaxSize().testTag(SURFACE)) }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    // In the screen's own coordinates: the host is a 960 x 540 dp screen wherever the test device places it (a
    // right-to-left layout puts it at the device's right edge).
    private fun SemanticsNodeInteraction.bounds(): DpRect {
        val host = compose.onNodeWithTag(HOST).getBoundsInRoot()
        val node = getBoundsInRoot()
        return DpRect(node.left - host.left, node.top - host.top, node.right - host.left, node.bottom - host.top)
    }

    private fun assertRect(
        expected: DpRect,
        actual: DpRect,
    ) {
        val message = "expected $expected, was $actual"
        assertEquals(message, expected.left.value, actual.left.value, EPS)
        assertEquals(message, expected.top.value, actual.top.value, EPS)
        assertEquals(message, expected.right.value, actual.right.value, EPS)
        assertEquals(message, expected.bottom.value, actual.bottom.value, EPS)
    }

    @Test
    fun thePictureIsInTheCornerAndTheGuideIsToldWhere() {
        show(LiveState.Watching(null))
        assertRect(corner, compose.onNodeWithTag(SURFACE).bounds())
        assertRect(corner, checkNotNull(hole.value))
        compose.onNodeWithTag(GUIDE).assertExists()
    }

    @Test
    fun theCornerIsTopRightInARightToLeftLayoutToo() {
        // The guide's hole is in screen coordinates; the picture must not be mirrored away from it.
        show(LiveState.Watching(null), direction = LayoutDirection.Rtl)
        assertRect(corner, compose.onNodeWithTag(SURFACE).bounds())
    }

    @Test
    fun thePictureIsFullScreenWithoutTheGuide() {
        show(LiveState.Watching(null), guideOpen = false)
        assertRect(full, compose.onNodeWithTag(SURFACE).bounds())
    }

    @Test
    fun stansStandbyScreenIsInTheCorner() {
        show(LiveState.Tuning(upNext.copy(label = BannerLabel.TuningIn)))
        assertRect(corner, compose.onNodeWithTag(LiveTags.STAN_STAGE).bounds())
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
        // The corner has no sign-off or clock: they would be set at the floor size over a picture a third as wide.
        compose.onNodeWithTag(LiveTags.STAN_SIGN_OFF).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.STAN_CLOCK).assertDoesNotExist()
    }

    @Test
    fun aFillerGapShowsItsStationIdCardInTheCornerNotStansOffAirScreen() {
        val channel = ChannelTag(4, "Test Channel")
        show(LiveState.Ident(upNext, channel, filler = FillerWindow(START, START + 15_000L)))
        compose.onNodeWithTag(STATION_ID_TAG, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(LiveTags.STAN_OFF_AIR).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun aFillerCardHasNoTubeFrameSignOffOrClockAndCoversTheOpening() {
        val channel = ChannelTag(4, "Test Channel")
        show(
            LiveState.Ident(upNext, channel, filler = FillerWindow(START, START + 15_000L)),
            label = nowPlaying.copy(lead = PictureLead.UpNext),
        )
        val node = compose.onNodeWithTag(STATION_ID_CARD_TAG, useUnmergedTree = true)
        // SPEC Q19: only the slate's opening content, laid out at the opening's size, then scaled to cover the guide's
        // opening and cropped by it, so what shows of the card (its bounds, clipped by the opening) is the opening.
        val laidOut = node.fetchSemanticsNode().size
        assertEquals(SlateLayout.OpeningSize.width.value, laidOut.width / compose.density.density, EPS)
        assertEquals(SlateLayout.OpeningSize.height.value, laidOut.height / compose.density.density, EPS)
        assertRect(corner, node.bounds())
        // No tube inside the tube: no slate frame, no sign-off row (wordmark and clock).
        for (tag in listOf(SlateLayout.TUBE_TAG, SlateLayout.SIGN_OFF_TAG, SlateLayout.CLOCK_TAG)) {
            compose.onNodeWithTag(tag, useUnmergedTree = true).assertDoesNotExist()
        }
        // The caption's scrim is over the card and ends in the dark chassis, so the caption reads on any card.
        val caption = compose.onNodeWithTag(LiveTags.PICTURE_LABEL).bounds()
        assertEquals(corner.bottom.value, caption.bottom.value, EPS)
        val px = pixelAt(compose.onNodeWithTag(LiveTags.PICTURE_LABEL).fetchSemanticsNode().boundsInRoot)
        val dark = listOf(16, 8, 0).all { (px shr it) and 0xFF < DARK }
        assertTrue("the caption row is not dark: ${Integer.toHexString(px)}", dark)
    }

    // The pixel just inside the lower left corner of [box], from the window's drawing (captureToImage needs API 26).
    private fun pixelAt(box: Rect): Int {
        var pixel = 0
        compose.runOnUiThread {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            pixel = bitmap.getPixel(box.left.toInt() + 2, box.bottom.toInt() - 3)
        }
        return pixel
    }

    @Test
    fun snowIsInTheCornerWhenTheViewerChoseSnow() {
        show(LiveState.Tuning(upNext.copy(label = BannerLabel.TuningIn)), change = ChannelChangeStyle.Snow)
        assertRect(corner, compose.onNodeWithTag(LiveTags.SNOW).bounds())
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun identAndDifficultiesAreClippedToTheCorner() {
        show(LiveState.Ident(upNext, ChannelTag(4, "Test Channel")))
        assertRect(corner, compose.onNodeWithTag(LiveTags.STAN_STAGE).bounds())
        compose.onNodeWithTag(LiveTags.STAN_OFF_AIR, useUnmergedTree = true).assertExists()
        // The card's "Up next" banner is a banner: the guide says what is next.
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
        compose.onNodeWithText("UP NEXT").assertDoesNotExist()

        compose.runOnIdle { shown.value = LiveState.TechnicalDifficulties(upNext, ChannelTag(4, "Test Channel")) }
        compose.waitForIdle()
        assertRect(corner, compose.onNodeWithTag(LiveTags.STAN_STAGE).bounds())
        compose.onNodeWithTag(LiveTags.DIFFICULTIES, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun bannerHiddenInGuideMode() {
        val banner = upNext.copy(label = BannerLabel.Now, actions = true)
        show(LiveState.Watching(banner), LiveInfo(banner, null, loading = false))
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER_ACTIONS).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.INFO).assertDoesNotExist()
        compose.onNodeWithTag(GUIDE).assertExists()
    }

    @Test
    fun noChannelsKeepsItsScreenInTheCornerUnderTheGuide() {
        // With no channels the guide is still drawn (it shows its own empty state, GuideScreenTest), and live's "no
        // channels" screen stays in the picture's corner, not full screen over the guide.
        show(LiveState.NoChannels)
        compose.onNodeWithTag(GUIDE).assertExists()
        assertRect(corner, compose.onNodeWithTag(LiveTags.STAN_STAGE).bounds())
        compose.onNodeWithTag(LiveTags.NO_CHANNELS, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    @Test
    fun startingStandsByInTheCornerUnderTheGuide() {
        show(LiveState.Starting)
        compose.onNodeWithTag(GUIDE).assertExists()
        assertRect(corner, compose.onNodeWithTag(LiveTags.STAN_STAGE).bounds())
        compose.onNodeWithTag(LiveTags.STAN_STARTING, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(LiveTags.STAN_OFF_AIR, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.BANNER).assertDoesNotExist()
    }

    private val nowPlaying = PictureLabel(4, "Test Channel", null, PictureLead.NowPlaying, "Test Movie A")

    @Test
    fun theCaptionRunsAlongTheBottomOfThePicture() {
        show(LiveState.Watching(null), label = nowPlaying)
        val caption = compose.onNodeWithTag(LiveTags.PICTURE_LABEL)
        // SPEC 4.1: a 94 px (47 dp) scrim across the foot of the tube's opening: number and the programme's title.
        val bounds = caption.bounds()
        assertEquals(corner.left.value, bounds.left.value, EPS)
        assertEquals(corner.right.value, bounds.right.value, EPS)
        assertEquals(corner.bottom.value, bounds.bottom.value, EPS)
        assertEquals(47f, (bounds.bottom - bounds.top).value, EPS)
        caption.assertTextContains("4", substring = true)
        caption.assertTextContains("Test Movie A", substring = true)
    }

    @Test
    fun theCaptionCountsTheMinutesLeftOnlyWhenTheProgrammeEndIsKnown() {
        show(LiveState.Watching(null), label = nowPlaying.copy(endMs = System.currentTimeMillis() + 53 * 60_000L - 1))
        compose.onNodeWithTag(LiveTags.PICTURE_LABEL).assertTextContains("53 min left", substring = true)
    }

    @Test
    fun theCaptionFillsThePictureInARightToLeftLayoutToo() {
        show(LiveState.Watching(null), direction = LayoutDirection.Rtl, label = nowPlaying)
        val bounds = compose.onNodeWithTag(LiveTags.PICTURE_LABEL).bounds()
        assertEquals(corner.left.value, bounds.left.value, EPS)
        assertEquals(corner.right.value, bounds.right.value, EPS)
    }

    @Test
    fun aChannelAloneIsNamedWithoutALead() {
        show(LiveState.Watching(null), label = nowPlaying.copy(lead = null, title = null))
        val label = compose.onNodeWithTag(LiveTags.PICTURE_LABEL)
        label.assertTextContains("Test Channel", substring = true)
    }

    @Test
    fun noLabelIsDrawnWithoutOne() {
        show(LiveState.Watching(null))
        compose.onNodeWithTag(LiveTags.PICTURE_LABEL).assertDoesNotExist()
    }

    @Test
    fun noLabelIsDrawnWhenTheGuideIsClosed() {
        // The full-screen picture has its own banners; the label is the guide's.
        show(LiveState.Watching(null), guideOpen = false, label = nowPlaying)
        compose.onNodeWithTag(LiveTags.PICTURE_LABEL).assertDoesNotExist()
    }

    private companion object {
        const val WIDTH_DP = 960
        const val HEIGHT_DP = 540
        const val EPS = 1f
        const val DARK = 0x40
        const val MINUTE = 60_000L
        const val START = 1_800_000_000_000L
        const val GUIDE = "test:guide"
        const val SURFACE = "test:surface"
        const val HOST = "test:host"
    }
}

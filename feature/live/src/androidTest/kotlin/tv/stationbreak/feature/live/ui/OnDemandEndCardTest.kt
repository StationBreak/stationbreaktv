// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.SlateLayout
import tv.stationbreak.core.ui.TubeKind

/** SPEC Q23: the On Demand end card holds, shows what is on and next, and keeps its column inside the opening. */
@RunWith(AndroidJUnit4::class)
class OnDemandEndCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var back = 0
    private var more = 0

    private fun KeyInjectionScope.tap(key: Key) {
        keyDown(key)
        keyUp(key)
    }

    private fun opening(): DpRect {
        val kind = TubeKind.Slate
        val left = SlateLayout.TubeX + (kind.openingX / TubeKind.PX_PER_DP).dp
        val top = SlateLayout.TubeY + (kind.openingY / TubeKind.PX_PER_DP).dp
        return DpRect(
            left,
            top,
            left + (kind.openingWidth / TubeKind.PX_PER_DP).dp,
            top + (kind.openingHeight / TubeKind.PX_PER_DP).dp,
        )
    }

    private fun show(model: EndCardModel) {
        compose.setContent {
            Box(Modifier.requiredSize(960.dp, 540.dp)) {
                OnDemandEndCard(model, onBackToChannel = { back++ }, onMore = { more++ })
            }
        }
        compose.waitForIdle()
    }

    private val known =
        EndCardModel(199, "Vesper", null, "Last Train to Vesper", EndCardShow("Starfarer Seven", 1L), 3)

    private fun assertColumnInsideOpening(lowest: String) {
        val opening = opening()
        val head = compose.onNodeWithTag(LiveTags.END_CARD_HEADLINE).getBoundsInRoot()
        val last = compose.onNodeWithTag(lowest).getBoundsInRoot()
        assertTrue("headline $head inside $opening", head.top >= opening.top)
        assertTrue("$lowest $last ends 24 dp above ${opening.bottom}", last.bottom + 24.dp <= opening.bottom)
        assertTrue("right edge ${last.right} inside ${SlateLayout.TextRight}", last.right <= SlateLayout.TextRight)
    }

    @Test
    fun withTheNextShowKnownItSaysOnNowUpNextAndHolds() {
        show(known)
        compose.onNodeWithTag(LiveTags.END_CARD_ON_NOW).assertTextEquals("On now: Last Train to Vesper")
        compose.onNodeWithTag(LiveTags.END_CARD_UP_NEXT).assertExists()
        // The test window may be shorter than the canvas: the hold line is checked by bounds, not displayed.
        val head = compose.onNodeWithTag(LiveTags.END_CARD_HEADLINE).getBoundsInRoot()
        val blocks = compose.onNodeWithTag(LiveTags.END_CARD_BLOCKS).getBoundsInRoot()
        val kept = compose.onAllNodesWithTag(LiveTags.END_CARD_HOLD).fetchSemanticsNodes().isNotEmpty()
        assertTrue("hold kept; column $head to $blocks, opening ${opening()}", kept)
        compose.onNodeWithTag(LiveTags.END_CARD_BACK).assertIsFocused().assertTextEquals("Back to channel 199")
        assertColumnInsideOpening(LiveTags.END_CARD_BLOCKS)
        assertColumnInsideOpening(LiveTags.END_CARD_HOLD)
    }

    @Test
    fun afterTheNextShowStartedThereIsNoUpNextAndNoHoldLine() {
        show(known.copy(onNow = "Starfarer Seven", upNext = null))
        compose.onNodeWithTag(LiveTags.END_CARD_ON_NOW).assertTextEquals("On now: Starfarer Seven")
        compose.onNodeWithTag(LiveTags.END_CARD_UP_NEXT).assertDoesNotExist()
        compose.onNodeWithTag(LiveTags.END_CARD_HOLD).assertDoesNotExist()
        assertColumnInsideOpening(LiveTags.END_CARD_BLOCKS)
    }

    @Test
    fun withNoChannelThePrimaryButtonGoesToTheGuide() {
        show(EndCardModel(null, null, null, null, null, 0))
        compose.onNodeWithTag(LiveTags.END_CARD_BACK).assertTextEquals("Back to the guide")
        compose.onNodeWithTag(LiveTags.END_CARD_ON_NOW).assertDoesNotExist()
        assertColumnInsideOpening(LiveTags.END_CARD_BLOCKS)
    }

    @Test
    fun theButtonsAct() {
        show(known)
        // A TV button acts on the D-pad's centre key; the primary one starts focused, Down moves to the other.
        compose.onNodeWithTag(LiveTags.END_CARD_BACK).performKeyInput {
            tap(Key.DirectionCenter)
            tap(Key.DirectionDown)
            tap(Key.DirectionCenter)
        }
        assertEquals(1, back)
        assertEquals(1, more)
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.feature.live.PictureLabel

/**
 * The bug waits 3 s of steady picture, fades in, and hides at once when something else takes the corner; a banner
 * closing does not start the wait again.
 */
@RunWith(AndroidJUnit4::class)
class CornerBugUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val label = PictureLabel(7, "Test", "little-farm", lead = null, title = null)

    @Test
    fun itWaitsThreeSecondsThenShowsAndYieldsToAnOverlay() {
        val wanted = mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CornerBug(label, playing = true, wanted = wanted.value, screen = DpSize(960.dp, 540.dp), PictureFrame.Full)
        }
        compose.mainClock.advanceTimeBy(2_900)
        compose.onNodeWithTag(LiveTags.CORNER_BUG).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag(LiveTags.CORNER_BUG).assertExists()
        // An overlay takes the corner: gone once its fade-out is over.
        wanted.value = false
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag(LiveTags.CORNER_BUG).assertDoesNotExist()
        // It closes: back, with no new three-second wait.
        wanted.value = true
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag(LiveTags.CORNER_BUG).assertExists()
    }

    @Test
    fun aPictureThatIsNotPlayingShowsNoBug() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CornerBug(label, playing = false, wanted = true, screen = DpSize(960.dp, 540.dp), PictureFrame.Full)
        }
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithTag(LiveTags.CORNER_BUG).assertDoesNotExist()
    }
}

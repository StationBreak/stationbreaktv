// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.SlateLayout
import tv.stationbreak.core.ui.SlateScaffold
import tv.stationbreak.core.ui.TubeKind

/** SPEC Q18: on the tuning slate the show title and the loader blocks never overlap, and both sit in the opening. */
@RunWith(AndroidJUnit4::class)
class StanSlateFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val longName = "The Very Long Channel Name That Will Not Fit Beside The Number"

    private val longTitle = "The Extraordinarily Long Title of a Programme That Will Not Fit on One Line of the Slate"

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

    private fun check(name: String?) {
        compose.setContent {
            Box(Modifier.requiredSize(960.dp, 540.dp)) {
                SlateScaffold { StanScreen(tuningSpec(73, name, longTitle), full = true) }
            }
        }
        compose.waitForIdle()
        val title = compose.onNodeWithTag(LiveTags.STAN_DETAIL).getBoundsInRoot()
        val opening = opening()
        assertTrue("title $title sits in $opening", title.top >= opening.top && title.bottom <= opening.bottom)
        // The loader blocks are drawn, not nodes: they start 14 dp under the title and are 15 dp tall, so the
        // title must end at least that far above the opening's lower edge (and 24 dp clear of it).
        val clear = title.bottom + (14 + 15 + 24).dp
        assertTrue("title $title ends 24 dp above ${opening.bottom}", clear <= opening.bottom)
    }

    @Test
    fun aShortNameKeepsTheTitleClearOfTheBlocks() = check("Westerns")

    @Test
    fun aLongNameThatWrapsKeepsTheTitleClearOfTheBlocks() = check(longName)
}

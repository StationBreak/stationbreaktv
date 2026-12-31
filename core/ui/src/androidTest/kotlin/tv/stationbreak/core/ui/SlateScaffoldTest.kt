// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The slate is the spec's frame: tube at x 80, y 46 px (40, 23 dp), sign-off at y 970 inset to the safe area. */
@RunWith(AndroidJUnit4::class)
class SlateScaffoldTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        signOff: Boolean = true,
        fit: ScreenFit = ScreenFit.Safe,
    ) = compose.setContent {
        CompositionLocalProvider(LocalScreenFit provides fit) {
            // The design screen: 1920 x 1080 px is 960 x 540 dp.
            Box(Modifier.requiredSize(960.dp, 540.dp)) {
                SlateScaffold(signOff = signOff) {}
            }
        }
    }

    @Test
    fun theTubeIsAt40And23DpAtItsOuterSize() {
        show()
        compose
            .onNodeWithTag(SlateLayout.TUBE_TAG)
            .assertLeftPositionInRootIsEqualTo(40.dp)
            .assertTopPositionInRootIsEqualTo(23.dp)
            .assertWidthIsEqualTo(880.dp)
            .assertHeightIsEqualTo(455.dp)
    }

    @Test
    fun theSignOffRowIsInsetToTheSafeAreaUnderSafe() {
        show()
        // 5% of 960 dp is 48 dp: 96 px in, 1824 px out. The row is 485 dp down and 31 dp tall.
        compose
            .onNodeWithTag(SlateLayout.SIGN_OFF_TAG)
            .assertLeftPositionInRootIsEqualTo(48.dp)
            .assertTopPositionInRootIsEqualTo(485.dp)
            .assertWidthIsEqualTo(864.dp)
            .assertHeightIsEqualTo(31.dp)
        compose.onNodeWithTag(SlateLayout.CLOCK_TAG).assertIsDisplayed()
    }

    @Test
    fun noSignOffMeansNoRowAndNoClock() {
        show(signOff = false)
        compose.onNodeWithTag(SlateLayout.SIGN_OFF_TAG).assertDoesNotExist()
        compose.onNodeWithTag(SlateLayout.CLOCK_TAG).assertDoesNotExist()
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.stan

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.ui.SlateLayout

/** The opening is on the slate: the tube, and no sign-off row, because the wordmark is the name. */
@RunWith(AndroidJUnit4::class)
class StanOpeningTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theOpeningIsInTheSlateTubeWithNoSignOffRow() {
        compose.setContent {
            Box(Modifier.requiredSize(960.dp, 540.dp)) {
                StanOpening(appReady = false, skip = false, onHandOver = {}, onDissolved = {})
            }
        }
        compose.onNodeWithTag(SlateLayout.TUBE_TAG).assertIsDisplayed()
        compose.onNodeWithTag(SlateLayout.SIGN_OFF_TAG).assertDoesNotExist()
    }
}

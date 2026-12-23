// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.SyncNowState
import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.ProvideGuideColors

/** The Settings sheet's Channel change times row (#553): last in the Help group, with its explainer in the well. */
@RunWith(AndroidJUnit4::class)
class GuideTuneTimingsRowUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { ProvideGuideColors(GuideColors.Dark) { content() } }
        compose.waitForIdle()
    }

    @Test
    fun theRowIsOnTheSheetWithItsExplainerInTheWell() {
        show { GuideSettingsSheet(SettingsValues(), SettingsRow.TuneTimings, SyncNowState.Idle) }
        compose
            .onNodeWithTag(GuideTags.settingsRow(SettingsRow.TuneTimings))
            .assertContentDescriptionEquals("Channel change times")
        compose
            .onNodeWithTag(GuideTags.SETTINGS_HELP, useUnmergedTree = true)
            .assertTextEquals("How long your recent channel changes took. It stays on this TV.")
    }

    @Test
    fun familyModeDoesNotShutTheRow() {
        val on = SettingsValues(kidsOn = true, kidsPinSet = true)
        show { GuideSettingsSheet(on, SettingsRow.TuneTimings, SyncNowState.Idle) }
        compose.onNodeWithTag(GuideTags.settingsRow(SettingsRow.TuneTimings)).assertIsEnabled()
    }
}

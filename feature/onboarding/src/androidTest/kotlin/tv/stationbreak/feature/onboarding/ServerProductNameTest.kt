// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.onboarding.welcome.WelcomeDestination

/** A real screen says Emby once the provided kind becomes Emby, and Jellyfin before (#1351). */
@RunWith(AndroidJUnit4::class)
class ServerProductNameTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theWelcomeScreenFollowsTheProvidedKind() {
        val kind = mutableStateOf(ServerKind.Jellyfin)
        compose.setContent {
            CompositionLocalProvider(LocalServerKind provides kind.value) {
                StationBreakTheme { WelcomeDestination(onGetStarted = {}) }
            }
        }
        compose.waitForIdle()
        assertTrue(compose.onAllNodes(hasText("Jellyfin", substring = true)).fetchSemanticsNodes().isNotEmpty())

        kind.value = ServerKind.Emby
        compose.waitForIdle()
        assertTrue(compose.onAllNodes(hasText("Emby", substring = true)).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodes(hasText("Jellyfin", substring = true)).fetchSemanticsNodes().isEmpty())
    }
}

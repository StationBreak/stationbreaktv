// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.tv.material3.Text
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.model.ServerKind

/** A screen reads the product name from [LocalServerKind], and says Emby once the kind becomes Emby (#1351). */
@RunWith(AndroidJUnit4::class)
class ServerProductNameTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theNameFollowsTheProvidedKind() {
        val kind = mutableStateOf<ServerKind?>(null)
        compose.setContent {
            val provided = kind.value
            if (provided == null) {
                Text(serverProductName())
            } else {
                CompositionLocalProvider(LocalServerKind provides provided) { Text(serverProductName()) }
            }
        }
        compose.onNodeWithText("Jellyfin").assertExists()

        kind.value = ServerKind.Emby
        compose.waitForIdle()
        compose.onNodeWithText("Emby").assertExists()
    }
}

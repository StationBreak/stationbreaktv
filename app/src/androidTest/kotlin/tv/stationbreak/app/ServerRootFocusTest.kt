// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.feature.onboarding.server.ServerTags
import tv.stationbreak.feature.onboarding.welcome.WelcomeTags

/** D-pad focus on the app's root, the server screen (retargeted from the hello-world screen, S0.2.2), on API 25. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class ServerRootFocusTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    // The selection's resume, as the app's start runs it, before the activity starts (spec 26).
    @get:Rule(order = 1)
    val selection = SelectionResumeRule()

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun pressDpad(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    private fun awaitFocused(tag: String) {
        compose.waitUntil(FOCUS_TIMEOUT_MS) { runCatching { compose.onNodeWithTag(tag).assertIsFocused() }.isSuccess }
    }

    // The app opens on launch routing, which finds nothing stored and replaces itself with the welcome screen; Get
    // started (default focus) opens the server screen, whose field then has focus.
    private fun openServerScreen() {
        awaitFocused(WelcomeTags.GET_STARTED)
        pressDpad(Key.DirectionCenter)
        awaitFocused(ServerTags.FIELD)
    }

    @Test
    fun theAddressFieldHasFocusAfterGetStarted() {
        openServerScreen()
    }

    @Test
    fun dpadDownMovesFocusToTest() {
        openServerScreen()
        pressDpad(Key.DirectionDown)
        // Focus moves on the next frame, so wait for it as the other two tests do (#370).
        awaitFocused(ServerTags.TEST)
    }

    @Test
    fun dpadUpMovesFocusBackToTheField() {
        openServerScreen()
        pressDpad(Key.DirectionDown)
        awaitFocused(ServerTags.TEST)
        pressDpad(Key.DirectionUp)
        awaitFocused(ServerTags.FIELD)
    }

    private companion object {
        const val FOCUS_TIMEOUT_MS = 10_000L
    }
}

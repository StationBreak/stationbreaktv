// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.plex

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.ServerChoice
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.onboarding.awaitFocusedForKeys
import tv.stationbreak.feature.onboarding.awaitWindowFocus

private const val FOCUS_TIMEOUT_MS = 10_000L

/**
 * The Plex sign-in screen on the API 25 emulator: what each phase shows, where focus lands, and Back, driven with real
 * key events (the way a remote sends them).
 */
@RunWith(AndroidJUnit4::class)
class PlexSignInScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val phase = mutableStateOf<PlexPhase>(PlexPhase.Code("AB12"))
    private val chosen = mutableListOf<ServerId>()
    private var tryAgain = 0
    private var cancelled = 0

    private fun launch(start: PlexPhase) {
        phase.value = start
        compose.setContent {
            StationBreakTheme {
                PlexSignInScreen(
                    phase = phase.value,
                    onChoose = { chosen += it },
                    onTryAgain = { tryAgain++ },
                    onCancel = { cancelled++ },
                )
            }
        }
        compose.waitForIdle()
    }

    private fun awaitFocused(tag: String) = compose.awaitFocusedForKeys(tag, FOCUS_TIMEOUT_MS)

    private fun press(keyCode: Int) {
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
        compose.waitForIdle()
    }

    @Test
    fun theCodeIsShownWithCancelFocused() {
        launch(PlexPhase.Code("AB12"))

        compose.onNodeWithTag(PlexSignInTags.CODE).assertExists()
        compose.onNodeWithTag(PlexSignInTags.WAITING).assertExists()
        awaitFocused(PlexSignInTags.CANCEL)
        compose.onNodeWithTag(PlexSignInTags.CANCEL).assertIsFocused()
    }

    @Test
    fun selectOnCancelCancels() {
        launch(PlexPhase.Code("AB12"))
        awaitFocused(PlexSignInTags.CANCEL)

        press(KeyEvent.KEYCODE_DPAD_CENTER)

        assertEquals(1, cancelled)
    }

    @Test
    fun backCancelsWhileTheCodeIsShown() {
        launch(PlexPhase.Code("AB12"))
        awaitFocused(PlexSignInTags.CANCEL)

        press(KeyEvent.KEYCODE_BACK)

        assertEquals(1, cancelled)
    }

    @Test
    fun thePickerFocusesTheFirstServerAndSelectChoosesIt() {
        launch(PlexPhase.Choose(listOf(ServerChoice(ServerId("a"), "Home"), ServerChoice(ServerId("b"), "Den"))))
        compose.onAllNodesWithTag(PlexSignInTags.SERVER).assertCountEquals(1)
        awaitFocused(PlexSignInTags.SERVER_FIRST)

        press(KeyEvent.KEYCODE_DPAD_CENTER)

        assertEquals(listOf(ServerId("a")), chosen)
    }

    @Test
    fun anEndedFlowFocusesTryAgainAndSelectTriesAgain() {
        launch(PlexPhase.Expired)
        awaitFocused(PlexSignInTags.TRY_AGAIN)

        press(KeyEvent.KEYCODE_DPAD_CENTER)

        assertEquals(1, tryAgain)
    }

    @Test
    fun focusFollowsThePhase() {
        launch(PlexPhase.Starting)

        phase.value = PlexPhase.Code("CD34")
        compose.waitForIdle()

        awaitFocused(PlexSignInTags.CANCEL)
    }
}

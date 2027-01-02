// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.libraries

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.onboarding.MinScrollRegion
import tv.stationbreak.feature.onboarding.SetupTags
import tv.stationbreak.feature.onboarding.awaitFocusedForKeys
import java.io.File

/**
 * The library picker in the slate's short opening (960 x 540): the list must have a height whatever the number of
 * libraries, the first row has focus, and Continue is reached with Down. A test that only checks the nodes exist let
 * a list with no height through (#2045).
 */
@RunWith(AndroidJUnit4::class)
class LibrariesLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun libraries(count: Int) = List(count) { Library(ItemId("lib$it"), "Library $it", LibraryKind.Movies) }

    private fun show(count: Int) {
        val all = libraries(count)
        val state = LibrariesUiState(LibrariesPhase.Choosing, all, all.map { it.id }.toSet())
        compose.setContent {
            StationBreakTheme {
                Box(Modifier.requiredSize(SCREEN_WIDTH.dp, SCREEN_HEIGHT.dp)) {
                    LibrariesScreen(state, onToggle = {}, onToggleCollections = {}, onDone = {}, onRetry = {})
                }
            }
        }
        compose.waitForIdle()
    }

    private fun down(expectedFocus: String) {
        compose.awaitFocusedForKeys(expectedFocus, TIMEOUT_MS)
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.waitForIdle()
    }

    private fun check(count: Int) {
        show(count)
        val first = LibrariesTags.row("lib0")
        compose.awaitFocusedForKeys(first, TIMEOUT_MS)
        compose.onNodeWithTag(first).assertIsDisplayed()
        assertTrue(compose.onNodeWithTag(first).getBoundsInRoot().height >= FIRST_ROW_MIN.dp)
        assertTrue(compose.onNodeWithTag(SetupTags.SCROLL_REGION).getBoundsInRoot().height >= MinScrollRegion)
        for (i in 0 until count) down(LibrariesTags.row("lib$i"))
        down(LibrariesTags.COLLECTIONS)
        compose.awaitFocusedForKeys(LibrariesTags.DONE, TIMEOUT_MS)
    }

    @Test
    fun oneLibraryHasARowAndContinueIsReached() = check(1)

    @Test
    fun threeLibrariesHaveRowsAndContinueIsReached() = check(3)

    @Test
    fun tenLibrariesScrollAndContinueIsReached() = check(10)

    @Test
    fun theSlateOpeningPicture() {
        show(3)
        compose.awaitFocusedForKeys(LibrariesTags.row("lib0"), TIMEOUT_MS)
        // Let the frame reach the screen before it is taken (Compose's captureToImage needs API 26).
        Thread.sleep(FRAME_WAIT_MS)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        assertNotNull("no screenshot", bitmap)
        val directory = checkNotNull(InstrumentationRegistry.getInstrumentation().context.getExternalFilesDir(null))
        val file = File(directory, "libraries-960x540.png")
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)) }
        assertTrue("picture is empty", file.length() > 0)
    }

    private companion object {
        const val SCREEN_WIDTH = 960
        const val SCREEN_HEIGHT = 540
        const val FIRST_ROW_MIN = 40
        const val TIMEOUT_MS = 10_000L
        const val FRAME_WAIT_MS = 500L
        const val PNG_QUALITY = 100
    }
}

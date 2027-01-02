// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.kids.PinRecovery
import tv.stationbreak.core.ui.StationBreakTheme
import kotlin.math.abs

/**
 * The Settings sub-pages of the old-style sweep (#2009, batch B), read from what is drawn: none has a coral pixel
 * (#E8642C, the old focus ring and fills), and the pages with a row under the D-pad draw the amber (#FFB838) focus.
 */
@RunWith(AndroidJUnit4::class)
class SetSweepBatchBTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val coral = Color(0xFFE8642C)
    private val amber = Color(0xFFFFB838)

    private fun near(
        a: Color,
        b: Color,
    ) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue) < TOLERANCE

    private fun drawn(
        tag: String,
        content: @Composable () -> Unit,
    ): (Color) -> Int {
        compose.setContent { StationBreakTheme { content() } }
        compose.waitForIdle()
        val box = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        return { colour ->
            var n = 0
            compose.runOnUiThread {
                val view = compose.activity.window.decorView
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                for (y in box.top.toInt() until box.bottom.toInt().coerceAtMost(bitmap.height)) {
                    for (x in box.left.toInt() until box.right.toInt().coerceAtMost(bitmap.width)) {
                        if (near(Color(bitmap.getPixel(x, y)), colour)) n++
                    }
                }
            }
            n
        }
    }

    @Test
    fun theFamilyQuestionIsSetAndItsFocusIsAmber() {
        val count = drawn(GuideTags.FAMILY_QUESTION) { GuideFamilyQuestion(FamilyQuestion(FamilyAsk.TurnOff)) }
        assertEquals(0, count(coral))
        assertTrue(count(amber) > 0)
    }

    @Test
    fun theKidsPinPadIsSetAndItsFocusIsAmber() {
        val count = drawn(GuideTags.KIDS_PIN) { GuideKidsPin(PinEntry.start(PinPurpose.Set)) }
        assertEquals(0, count(coral))
        assertTrue(count(amber) > 0)
    }

    @Test
    fun theResetScreenIsSet() {
        val count = drawn(GuideTags.KIDS_RESET) { GuideKidsPinReset(PinReset(PinRecovery.Code("123456"))) }
        assertEquals(0, count(coral))
    }

    @Test
    fun theUserGuideIsSet() {
        val count = drawn(GuideTags.USER_GUIDE) { GuideUserGuide() }
        assertEquals(0, count(coral))
    }

    private companion object {
        const val TOLERANCE = 0.12f
    }
}

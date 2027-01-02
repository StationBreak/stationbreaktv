// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.TrackFlags
import tv.stationbreak.core.playback.AudioFacts
import tv.stationbreak.core.playback.Route
import tv.stationbreak.core.playback.SourceFacts
import tv.stationbreak.core.playback.StreamFacts
import tv.stationbreak.core.playback.SwitchCost
import tv.stationbreak.core.playback.VideoFacts
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.live.PickerKind
import kotlin.math.abs

/** The live pickers of the old-style sweep (#2009, batch E), read from what is drawn: amber focus, no coral. */
@RunWith(AndroidJUnit4::class)
class SetSweepBatchETest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val coral = Color(0xFFE8642C)
    private val amber = Color(0xFFFFB838)
    private val source = MediaSourceId("batch-e")

    private val facts =
        StreamFacts(
            route = Route.DIRECT_PLAY,
            sourceId = source,
            audioIndex = 1,
            subtitleIndex = null,
            sources =
                listOf(
                    SourceFacts(
                        source,
                        null,
                        VideoFacts(1920, 1080, "hevc"),
                        audio =
                            listOf(
                                AudioFacts(1, "eng", "ac3", 6, null, true, TrackFlags(), SwitchCost.Instant),
                                AudioFacts(2, "spa", "ac3", 6, null, false, TrackFlags(), SwitchCost.Instant),
                            ),
                        subtitles = emptyList(),
                    ),
                ),
        )

    private fun near(
        a: Color,
        b: Color,
    ) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue) < TOLERANCE

    private fun count(
        tag: String,
        colour: Color,
    ): Int {
        val box = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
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
        return n
    }

    @Test
    fun theAudioPickerFocusIsAmberAndNothingIsCoral() {
        compose.setContent { StationBreakTheme { TrackPicker(PickerKind.Audio, facts, onChoose = {}) } }
        compose.waitForIdle()
        assertEquals(0, count(LiveTags.PICKER, coral))
        assertTrue(count(LiveTags.PICKER, amber) > 0)
    }

    private companion object {
        const val TOLERANCE = 0.12f
    }
}

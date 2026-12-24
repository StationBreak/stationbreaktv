// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource.MediaPeriodId
import androidx.media3.exoplayer.source.SinglePeriodTimeline
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.seconds

// Instrumented: building a MediaItem with a URI needs the real android.net.Uri, which the JVM unit tests stub out.
@UnstableApi
@RunWith(AndroidJUnit4::class)
class LevelKeyTest {
    private fun source(
        url: String,
        key: String? = null,
    ) = PlayerSource(url, false, 2.seconds, emptyList(), null, null, true, levelKey = key)

    private fun timelineOf(item: MediaItem) = SinglePeriodTimeline(C.TIME_UNSET, true, false, false, null, item)

    private fun periodOf(timeline: SinglePeriodTimeline) = MediaPeriodId(timeline.getUidOfPeriod(0))

    @Test
    fun theKeyIsTheOneTheMediaItemCarries() {
        val source = source("https://x/v", "item-1")
        val timeline = timelineOf(mediaItem(source, "7"))
        assertEquals("item-1", levelKeyOf(timeline, periodOf(timeline)))
    }

    @Test
    fun anItemWithNoKeyReadsAsNull() {
        val timeline = timelineOf(mediaItem(source("https://x/v"), "7"))
        assertNull(levelKeyOf(timeline, periodOf(timeline)))
    }

    @Test
    fun aPeriodTheTimelineDoesNotHoldReadsAsNull() {
        val timeline = timelineOf(mediaItem(source("https://x/v", "a"), "7"))
        assertNull(levelKeyOf(timeline, MediaPeriodId(Any())))
    }

    @Test
    fun eachItemCarriesItsOwnKey() {
        val first = timelineOf(mediaItem(source("https://x/a", "a"), "1"))
        val second = timelineOf(mediaItem(source("https://x/b", "b"), "2"))
        assertEquals("a", levelKeyOf(first, periodOf(first)))
        assertEquals("b", levelKeyOf(second, periodOf(second)))
    }
}

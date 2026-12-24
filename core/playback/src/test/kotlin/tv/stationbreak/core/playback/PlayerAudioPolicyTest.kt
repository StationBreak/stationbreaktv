// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * #1640: the audio attributes every slot's player is built with. Media3 has no getter for audio focus handling or the
 * becoming-noisy pause, so those are proved on the emulator: Media3VideoPlayerTest (another app taking focus pauses the
 * play) and WarmSwapTest.
 */
@UnstableApi
class PlayerAudioPolicyTest {
    @Test
    fun theAudioIsMovieMedia() {
        assertEquals(C.USAGE_MEDIA, PlayerAudioPolicy.attributes.usage)
        assertEquals(C.AUDIO_CONTENT_TYPE_MOVIE, PlayerAudioPolicy.attributes.contentType)
    }
}

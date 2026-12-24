// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** #1640: the audio policy every slot's player is built with. */
@UnstableApi
class PlayerAudioPolicyTest {
    @Test
    fun theAudioIsMovieMedia() {
        assertEquals(C.USAGE_MEDIA, PlayerAudioPolicy.attributes.usage)
        assertEquals(C.AUDIO_CONTENT_TYPE_MOVIE, PlayerAudioPolicy.attributes.contentType)
    }

    @Test
    fun itHandlesAudioFocusAndTheBecomingNoisyPause() {
        assertTrue(PlayerAudioPolicy.HANDLE_AUDIO_FOCUS)
        assertTrue(PlayerAudioPolicy.HANDLE_BECOMING_NOISY)
    }
}

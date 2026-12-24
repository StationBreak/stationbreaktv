// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer

/**
 * How every slot's player behaves toward the rest of the device's audio (#1640): it is movie audio, it asks Android for
 * audio focus when it plays (and gives way when another app, or the Assistant, takes it), and it pauses when the audio
 * output goes away (headphones unplugged). Media3 asks for focus only when `playWhenReady` is true, so the hidden
 * standby, which is held at `playWhenReady = false` (StandbySlots), neither takes focus from the front player nor
 * drops it; the front takes it when the swap sets it playing.
 */
internal object PlayerAudioPolicy {
    val attributes: AudioAttributes =
        AudioAttributes
            .Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

    const val HANDLE_AUDIO_FOCUS = true
    const val HANDLE_BECOMING_NOISY = true

    fun applyTo(builder: ExoPlayer.Builder): ExoPlayer.Builder =
        builder
            .setAudioAttributes(attributes, HANDLE_AUDIO_FOCUS)
            .setHandleAudioBecomingNoisy(HANDLE_BECOMING_NOISY)
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import android.content.Context
import android.os.Handler
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecAdapter
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.MediaSource.MediaPeriodId

/**
 * The level key ([PlayerSource.levelKey]) the item of [periodId] carries as its tag, read from [timeline]; null when
 * the timeline has no such period or the item has no key. The key rides on the media item, so the playback thread
 * reads it from the timeline it already holds and never from a field the app looper writes ahead of it (#654).
 */
@UnstableApi
internal fun levelKeyOf(
    timeline: Timeline,
    periodId: MediaPeriodId,
): String? {
    val index = timeline.getIndexOfPeriod(periodId.periodUid)
    if (index == C.INDEX_UNSET) return null
    val window = timeline.getPeriod(index, Timeline.Period()).windowIndex
    return timeline
        .getWindow(window, Timeline.Window())
        .mediaItem.localConfiguration
        ?.tag as? String
}

/**
 * The audio renderer that tells [onItem] which item its stream belongs to, on the playback thread, when the stream
 * changes (the new item's audio is enabled or replaces the last). The levelling processor takes the key at its next
 * flush, so a flush that still belongs to the old item never sees the new key.
 */
@UnstableApi
@Suppress("LongParameterList") // The renderer's own constructor arguments, passed straight through.
internal class LevelKeyedAudioRenderer(
    context: Context,
    adapterFactory: MediaCodecAdapter.Factory,
    selector: MediaCodecSelector,
    decoderFallback: Boolean,
    handler: Handler?,
    listener: AudioRendererEventListener?,
    sink: AudioSink,
    private val onItem: (String?) -> Unit,
) : MediaCodecAudioRenderer(context, adapterFactory, selector, decoderFallback, handler, listener, sink) {
    override fun onStreamChanged(
        formats: Array<Format>,
        startPositionUs: Long,
        offsetUs: Long,
        mediaPeriodId: MediaPeriodId,
    ) {
        super.onStreamChanged(formats, startPositionUs, offsetUs, mediaPeriodId)
        onItem(levelKeyOf(timeline, mediaPeriodId))
    }
}

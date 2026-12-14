// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.bench

import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.SubtitleDelivery
import tv.stationbreak.core.playback.PlayerEvent
import tv.stationbreak.core.playback.Route

// The words a result line uses for a file's tracks and for the route. Plain facts: no ID, title or URL.

/** An image subtitle is one by its codec, whatever the server does with it. */
internal fun isImage(stream: MediaStreamInfo): Boolean = Codecs.isImageSubtitle(stream.codec)

internal fun subtitleClass(chosen: MediaStreamInfo?): String =
    when {
        chosen == null -> "none"
        isImage(chosen) -> "image"
        chosen.delivery == SubtitleDelivery.SEPARATE -> "text-separate"
        else -> "text-in-stream"
    }

internal fun describeVideo(stream: MediaStreamInfo): String =
    listOfNotNull(
        stream.codec?.lowercase() ?: "?",
        if (stream.width != null && stream.height != null) "${stream.width}x${stream.height}" else null,
        stream.bitDepth?.let { "${it}bit" },
    ).joinToString(" ")

internal fun describeAudio(stream: MediaStreamInfo): String =
    listOfNotNull(stream.codec?.lowercase() ?: "?", stream.channels?.let { "${it}ch" }).joinToString(" ")

/**
 * What reached the audio sink, as plain words: the codec (a MIME subtype with its dots as dashes, so it is no host name
 * or path) and channels the renderer was given, and the channels the sink opened with. "?" is a value not known.
 */
internal fun describeDelivered(delivered: PlayerEvent.AudioDelivered): String {
    val codec =
        delivered.mime
            ?.substringAfter('/')
            ?.lowercase()
            ?.replace('.', '-') ?: "?"
    val input = delivered.channels?.let { "${it}ch" } ?: "?"
    val sink = delivered.sinkChannels?.let { "${it}ch" } ?: "?"
    return "$codec $input (sink $sink)"
}

internal fun Route.wire(): String =
    when (this) {
        Route.DIRECT_PLAY -> "direct-play"
        Route.DIRECT_STREAM -> "direct-stream"
        Route.TRANSCODE -> "transcode"
    }

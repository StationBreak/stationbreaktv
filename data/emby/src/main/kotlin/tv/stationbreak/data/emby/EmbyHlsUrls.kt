// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.StreamUrls
import tv.stationbreak.core.model.SubtitleDelivery
import tv.stationbreak.data.net.NumericIds

/**
 * Stream URLs for Emby, made from the base address, IDs and the device's own limits and nothing else: never the
 * server's `TranscodingUrl`, `DirectStreamUrl`, `DeliveryUrl` or file path (R2), and no credential in the query or
 * userinfo (`X-Emby-Token` is added by [EmbyMediaCallFactory]). Emby answers the same shapes as Jellyfin under its
 * `emby` root (checked on embydemo, Emby 4.11): `Videos/{id}/stream?static=true`, `Videos/{id}/master.m3u8` and
 * `Videos/{id}/{source}/Subtitles/{n}/0/Stream.vtt`. Modelled on data:jellyfin's `HlsUrls` but not shared with it on
 * purpose (#1515): the root, the path order and the parameters each server reads differ, so one builder would be all
 * switches.
 */
internal class EmbyHlsUrls(
    private val address: ServerAddress,
    private val item: ItemId,
    private val playSession: PlaySessionId?,
) : StreamUrls {
    private fun base(): HttpUrl.Builder =
        checkNotNull(address.baseUrl.toHttpUrlOrNull()) { "A stored address is always a URL" }
            .newBuilder()
            .addPathSegment("emby")
            .addPathSegment("Videos")
            .addPathSegment(segment(NumericIds.toWire(item)))

    override fun original(source: MediaSourceId): String =
        base()
            .addPathSegment("stream")
            .addQueryParameter("static", "true")
            .addQueryParameter("mediaSourceId", source.value)
            .apply { playSession?.let { addQueryParameter("playSessionId", it.value) } }
            .build()
            .toString()

    override fun hls(
        source: MediaSource,
        audioIndex: Int?,
        burnIn: Int?,
        limits: DeviceCapabilities,
        forceTranscode: Boolean,
    ): String {
        val h264 = limits.videoCodecs.firstOrNull { it.codec == Codecs.H264 }
        val maxBitrate = limits.maxStreamingBitrate
        val audio = audioIndex ?: source.defaultAudioIndex
        return base()
            .addPathSegment("master.m3u8")
            .apply {
                param("MediaSourceId", source.id.value)
                playSession?.let { param("PlaySessionId", it.value) }
                param("VideoCodec", Codecs.H264)
                param("AudioCodec", (listOf(Codecs.AAC) + limits.audioPassthrough.sorted()).joinToString(","))
                param("MaxAudioChannels", limits.maxAudioChannels)
                h264?.let {
                    param("MaxWidth", it.maxWidth)
                    param("MaxHeight", it.maxHeight)
                    param("h264-videobitdepth", it.maxBitDepth)
                }
                param("MaxStreamingBitrate", maxBitrate)
                param("VideoBitrate", (maxBitrate - AUDIO_RESERVE).coerceAtLeast(1))
                param("AudioBitrate", AUDIO_RESERVE)
                param("SegmentContainer", Codecs.TS)
                param("AllowVideoStreamCopy", !forceTranscode)
                param("AllowAudioStreamCopy", true)
                audio?.let { param("AudioStreamIndex", it) }
                burnIn?.let {
                    param("SubtitleStreamIndex", it)
                    param("SubtitleMethod", "Encode")
                }
            }.build()
            .toString()
    }

    override fun subtitle(
        source: MediaSourceId,
        stream: MediaStreamInfo,
    ): String? {
        val text = stream.kind == StreamKind.SUBTITLE && Codecs.isTextSubtitle(stream.codec)
        // A dot segment would climb out of the path; no real source ID is one.
        if (!text || stream.delivery != SubtitleDelivery.SEPARATE || source.value in DOT_SEGMENTS) return null
        return base()
            .addPathSegment(source.value)
            .addPathSegment("Subtitles")
            .addPathSegment(stream.index.toString())
            .addPathSegment("0")
            .addPathSegment("Stream.vtt")
            .build()
            .toString()
    }

    /** An ID that is a dot segment would climb out of the path, however it is encoded; no real ID is one. */
    private fun segment(id: String): String {
        require(id !in DOT_SEGMENTS) { "An ID can't be a dot segment" }
        return id
    }

    private fun HttpUrl.Builder.param(
        name: String,
        value: Any,
    ) {
        addQueryParameter(name, value.toString())
    }

    private companion object {
        /** What the audio takes of the budget (stereo AAC, as Jellyfin's), so the video is asked for the rest. */
        const val AUDIO_RESERVE = 192_000

        val DOT_SEGMENTS = setOf(".", "..")
    }
}

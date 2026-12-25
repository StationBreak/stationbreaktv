// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.jellyfin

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
import tv.stationbreak.core.model.VideoCodecSupport

/**
 * Stream URLs made from the base address, IDs and the device's own limits, and nothing else: never the server's
 * `TranscodingUrl`, `DeliveryUrl` or file path (R2), and no credential in the query or userinfo. `playSessionId` is a
 * hint for the server, not a secret. The `Authorization` header is added by the media client (`mediaCallFactory`),
 * which also tells the server the device: a `DELETE` of the encode by play session ends it without a `DeviceId` in the
 * URL (contract test, 12.1 and 12.2).
 */
internal class HlsUrls(
    private val address: ServerAddress,
    private val item: ItemId,
    private val playSession: PlaySessionId?,
) : StreamUrls {
    private fun base(): HttpUrl.Builder =
        checkNotNull(address.baseUrl.toHttpUrlOrNull()) { "A stored address is always a URL" }.newBuilder()

    override fun original(source: MediaSourceId): String =
        base()
            .addPathSegment("Videos")
            .addPathSegment(segment(item.value))
            .addPathSegment("stream")
            .addQueryParameter("static", "true")
            .addQueryParameter("mediaSourceId", segment(source.value))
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
        val hevc = if (forceTranscode || burnIn != null) null else copiedHevc(source, limits)
        val maxBitrate = limits.maxStreamingBitrate
        // The server resolved the user's own track preference into the source's default; without this the server would
        // fall back to the file's first track.
        val audio = audioIndex ?: source.defaultAudioIndex
        return base()
            .addPathSegment("Videos")
            .addPathSegment(segment(item.value))
            .addPathSegment("master.m3u8")
            .apply {
                param("MediaSourceId", segment(source.id.value))
                playSession?.let { param("PlaySessionId", it.value) }
                // H.264 stays first: it is what the server encodes to if it won't copy after all.
                param("VideoCodec", listOfNotNull(Codecs.H264, hevc?.codec).joinToString(","))
                param("AudioCodec", DeviceProfiles.transcodeAudio(limits, fmp4 = hevc != null))
                param("MaxAudioChannels", limits.maxAudioChannels)
                param("TranscodingMaxAudioChannels", limits.maxAudioChannels)
                (hevc ?: h264)?.let {
                    param("MaxWidth", it.maxWidth)
                    param("MaxHeight", it.maxHeight)
                }
                h264?.let { codecLimits(it) }
                hevc?.let { codecLimits(it) }
                param("MaxStreamingBitrate", maxBitrate)
                param("VideoBitrate", (maxBitrate - AUDIO_RESERVE).coerceAtLeast(1))
                param("AudioBitrate", AUDIO_RESERVE)
                // The server only puts HEVC in fragmented MP4.
                param("SegmentContainer", if (hevc != null) Codecs.MP4 else Codecs.TS)
                param("BreakOnNonKeyFrames", "True")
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

    /**
     * The device's HEVC support when the server is to copy [source]'s HEVC video and convert only the rest: a direct
     * stream (the caller has ruled out a forced transcode and a burn-in) of HEVC the device takes. Null otherwise, and
     * the URL asks for H.264 in MPEG-TS. A transcode the server decided on stays H.264 even if only the audio is at
     * fault (#351).
     */
    private fun copiedHevc(
        source: MediaSource,
        limits: DeviceCapabilities,
    ): VideoCodecSupport? {
        val video = source.streams.firstOrNull { it.kind == StreamKind.VIDEO }
        if (!source.supportsDirectStream || video == null || Codecs.normalize(video.codec) != Codecs.HEVC) return null
        return limits.videoCodecs.firstOrNull { it.codec == Codecs.HEVC && it.takes(video) }
    }

    /** [support]'s level, profiles and bit depth, under the codec's own parameter names (`h264-level`, ...). */
    private fun HttpUrl.Builder.codecLimits(support: VideoCodecSupport) {
        support.maxLevel?.let { param("${support.codec}-level", it) }
        if (support.profiles.isNotEmpty()) {
            // The server's own spelling has no space ("constrainedbaseline", "main10").
            val names = profileNames(support).joinToString(",") { it.replace(" ", "") }
            param("${support.codec}-profile", names)
        }
        param("${support.codec}-videobitdepth", support.maxBitDepth)
    }

    override fun subtitle(
        source: MediaSourceId,
        stream: MediaStreamInfo,
    ): String? {
        val text = stream.kind == StreamKind.SUBTITLE && Codecs.isTextSubtitle(stream.codec)
        // A dot segment would climb out of the path; no real source ID is one.
        if (!text || stream.delivery != SubtitleDelivery.SEPARATE || source.value in DOT_SEGMENTS) return null
        return base()
            .addPathSegment("Videos")
            .addPathSegment(segment(item.value))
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
        /**
         * What the audio takes of the budget, so the video is asked for the rest: the 192 kb/s the server itself
         * reserves for stereo AAC (`AudioBitrate=192000` in its own transcoding URL, 12.1 and 12.2). It is also sent as
         * `AudioBitrate`. It assumes stereo AAC: with more channels the server's own audio bitrate would be higher.
         */
        const val AUDIO_RESERVE = 192_000

        val DOT_SEGMENTS = setOf(".", "..")
    }
}

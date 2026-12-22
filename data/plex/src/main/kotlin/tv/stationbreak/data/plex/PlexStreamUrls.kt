// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.StreamUrls
import tv.stationbreak.core.model.SubtitleDelivery

/** Where one source's file is in the answer: its `Media` index, the first part's id and a safe extension. */
internal class PlexPartRef(
    val mediaIndex: Int,
    val partId: Long,
    val extension: String,
)

/** What the server was asked to do with an item: [session], and whether the stream may be copied. */
internal class PlexPlan(
    val session: String,
    val allowCopy: Boolean,
    val bitrateKbps: Int,
)

internal fun plexPlanQuery(
    item: ItemId,
    mediaIndex: Int,
    plan: PlexPlan,
): List<Pair<String, String>> {
    val copy = if (plan.allowCopy) "1" else "0"
    // The first part only, and from the start: the playlist covers the whole runtime and the player seeks.
    return listOf(
        "path" to "/library/metadata/${item.value}",
        "mediaIndex" to mediaIndex.toString(),
        "partIndex" to "0",
        "protocol" to "hls",
        "directPlay" to copy,
        "directStream" to copy,
        "offset" to "0",
        "session" to plan.session,
        "videoBitrate" to plan.bitrateKbps.toString(),
    )
}

/**
 * Stream URLs for Plex, made from the session's address, numeric ids and the plan's own session id: never a `key`,
 * `file` or URL the server supplied, and no credential in the query or userinfo (the media call factory is
 * meant to add the token, but `PlexMediaClient` does not yet: playback is not wired, to verify). The file is
 * `/library/parts/{id}/file.{ext}`, the playlist `/video/:/transcode/universal/start.m3u8`
 * (the same query as the decision, ADR-0036 section 7) and a sidecar subtitle `/library/streams/{id}`.
 *
 * **Not verified on a real server:** that the served subtitle is WebVTT (it is the stream's own format), and the
 * `subtitles` argument for burning a subtitle in, so `burnIn` is ignored, and `audioIndex` is ignored too: the
 * server's own default track plays (see [PlexPlayback]).
 */
internal class PlexStreamUrls(
    private val address: ServerAddress,
    private val item: ItemId,
    private val session: String,
    private val parts: Map<MediaSourceId, PlexPartRef>,
) : StreamUrls {
    private fun base(): HttpUrl.Builder =
        checkNotNull(address.baseUrl.toHttpUrlOrNull()) { "A stored address is always a URL" }.newBuilder()

    private fun urlOf(path: String) = base().addPathSegments(path).build().toString()

    private fun part(source: MediaSourceId) = requireNotNull(parts[source]) { "A source this answer did not name" }

    override fun original(source: MediaSourceId): String =
        part(source).let { "library/parts/${it.partId}/file.${it.extension}" }.let(::urlOf)

    override fun hls(
        source: MediaSource,
        audioIndex: Int?,
        burnIn: Int?,
        limits: DeviceCapabilities,
        forceTranscode: Boolean,
    ): String {
        val plan = PlexPlan(session, !forceTranscode, kbps(limits))
        val url = base().addPathSegments("video/:/transcode/universal/start.m3u8")
        val part = part(source.id)
        plexPlanQuery(item, part.mediaIndex, plan).forEach { (name, value) ->
            url.addQueryParameter(name, value)
        }
        return url.build().toString()
    }

    override fun subtitle(
        source: MediaSourceId,
        stream: MediaStreamInfo,
    ): String? {
        val text = stream.kind == StreamKind.SUBTITLE && Codecs.isTextSubtitle(stream.codec)
        if (!text || stream.delivery != SubtitleDelivery.SEPARATE) return null
        return urlOf("library/streams/${stream.index}")
    }
}

/** The device's ceiling in kilobits a second, which is what Plex's `videoBitrate` takes. */
internal fun kbps(limits: DeviceCapabilities): Int = limits.maxStreamingBitrate / KILO

internal const val KILO = 1000

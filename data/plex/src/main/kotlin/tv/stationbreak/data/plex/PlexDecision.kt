// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery
import tv.stationbreak.data.net.ServerText

/**
 * A transcode `decision` answer as sources (ADR-0036 section 7): `MediaContainer.Metadata[0].Media[]`, each with its
 * first `Part` and that part's `Stream`s. Read by name and type like the other Plex answers: an odd value drops its own
 * field, a `Media` or `Part` with no usable numeric id is dropped whole, and null means no source at all. A stream's
 * `index` here is its Plex stream `id`; its `streamType` is 1 video, 2 audio, 3 subtitle. A subtitle with a `key`
 * is a sidecar file, any other is in the file. The part's `file` path, and every `key` and URL, are never read (R2).
 */
internal object PlexDecision {
    private const val DIRECT_PLAY_OK = 1000L
    private val KINDS = mapOf(1 to StreamKind.VIDEO, 2 to StreamKind.AUDIO, 3 to StreamKind.SUBTITLE)
    private val TOKEN = Regex("[A-Za-z0-9_.+-]{1,24}")

    fun answer(
        text: String,
        mayDirectPlay: Boolean,
    ): PlexAnswer? {
        val container = PlexItems.container(text)
        val direct = mayDirectPlay && number(container?.get("directPlayDecisionCode")) == DIRECT_PLAY_OK
        val entry = (container?.get("Metadata") as? JsonArray)?.firstOrNull() as? JsonObject
        val medias =
            (entry?.get("Media") as? JsonArray).orEmpty().mapIndexedNotNull { i, m ->
                (m as? JsonObject)?.let { source(it, i, direct && i == 0) }
            }
        if (medias.isEmpty()) return null
        return PlexAnswer(medias.map { it.first }, medias.associate { it.first.id to it.second })
    }

    private fun source(
        media: JsonObject,
        mediaIndex: Int,
        direct: Boolean,
    ): Pair<MediaSource, PlexPartRef>? {
        val (id, partId, part) = ids(media) ?: return null
        val container = token(part["container"]) ?: token(media["container"])
        val streams = streams(part)
        val source =
            MediaSource(
                id = MediaSourceId(id.toString()),
                name = null,
                container = container,
                runtime = number(media["duration"])?.let(::duration),
                supportsDirectPlay = direct,
                supportsDirectStream = false,
                supportsTranscoding = true,
                streams = streams.map { it.first },
                defaultAudioIndex = selected(streams, StreamKind.AUDIO),
                defaultSubtitleIndex = selected(streams, StreamKind.SUBTITLE),
                bitrate = int(media["bitrate"])?.takeIf { it in 1..Int.MAX_VALUE / KILO }?.times(KILO),
                sizeBytes = number(part["size"])?.takeIf { it > 0 },
            )
        return source to PlexPartRef(mediaIndex, partId, container ?: "bin")
    }

    // The `Media` id, its first `Part`'s id and that part, or null when either id is not a positive number.
    private fun ids(media: JsonObject): Triple<Long, Long, JsonObject>? {
        val part = (media["Part"] as? JsonArray)?.firstOrNull() as? JsonObject
        val id = number(media["id"])?.takeIf { it > 0 }
        val partId = number(part?.get("id"))?.takeIf { it > 0 }
        return if (id == null || part == null || partId == null) null else Triple(id, partId, part)
    }

    // A flag is `true`, `"true"` or 1; anything else (or absent) is false.
    private fun flag(element: JsonElement?): Boolean {
        val primitive = element as? JsonPrimitive ?: return false
        return primitive.booleanOrNull ?: (primitive.longOrNull == 1L)
    }

    // Each stream with whether the server marked it `selected`; the position among embedded streams counts every one.
    private fun streams(part: JsonObject): List<Pair<MediaStreamInfo, Boolean>> {
        val seen = mutableMapOf<StreamKind, Int>()
        return (part["Stream"] as? JsonArray).orEmpty().mapNotNull { element ->
            val stream = element as? JsonObject ?: return@mapNotNull null
            val kind = KINDS[int(stream["streamType"])] ?: return@mapNotNull null
            val external = kind == StreamKind.SUBTITLE && stream["key"] != null
            val position = if (external) null else seen.merge(kind, 1, Int::plus)?.minus(1)
            val id = int(stream["id"])?.takeIf { it > 0 } ?: return@mapNotNull null
            info(stream, id, kind, external, position) to flag(stream["selected"])
        }
    }

    private fun info(
        stream: JsonObject,
        id: Int,
        kind: StreamKind,
        external: Boolean,
        position: Int?,
    ) = MediaStreamInfo(
        index = id,
        kind = kind,
        codec = token(stream["codec"])?.lowercase(),
        language = token(stream["languageTag"]) ?: token(stream["languageCode"]),
        channels = limited(stream["channels"], CHANNELS_MAX),
        width = limited(stream["width"], PIXELS_MAX),
        height = limited(stream["height"], PIXELS_MAX),
        isExternal = external,
        isDefault = flag(stream["default"]),
        isForced = flag(stream["forced"]),
        delivery =
            if (kind != StreamKind.SUBTITLE) {
                null
            } else if (external) {
                SubtitleDelivery.SEPARATE
            } else {
                SubtitleDelivery.IN_STREAM
            },
        positionInKind = position,
        videoProfile = if (kind == StreamKind.VIDEO) token(stream["profile"])?.lowercase() else null,
        videoLevel = limited(stream["level"], LEVEL_MAX),
        bitDepth = limited(stream["bitDepth"], BIT_DEPTH_MAX),
        title = ServerText.label(text(stream["title"])),
        displayTitle = ServerText.label(text(stream["displayTitle"])),
        isHearingImpaired = flag(stream["hearingImpaired"]),
        frameRate = (stream["frameRate"] as? JsonPrimitive)?.doubleOrNull?.takeIf { it > 0.0 && it <= FPS_MAX },
        sampleRate = limited(stream["samplingRate"], SAMPLE_RATE_MAX),
    )

    private fun selected(
        streams: List<Pair<MediaStreamInfo, Boolean>>,
        kind: StreamKind,
    ) = streams.firstOrNull { it.second && it.first.kind == kind }?.first?.index

    // A short plain token (a codec, a container, a language tag); anything else is no value, never cleaned up.
    private fun token(element: JsonElement?): String? = text(element)?.takeIf { TOKEN.matches(it) }

    private fun limited(
        element: JsonElement?,
        max: Int,
    ): Int? = int(element)?.takeIf { it in 1..max }

    private const val CHANNELS_MAX = 32
    private const val PIXELS_MAX = 16_384
    private const val LEVEL_MAX = 1_000
    private const val BIT_DEPTH_MAX = 32
    private const val SAMPLE_RATE_MAX = 768_000
    private const val FPS_MAX = 1_000.0
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Ticks (100 ns) as a [Duration]; zero or less is no value. Both servers count runtime and position in ticks. */
fun ticksToDuration(ticks: Long): Duration? = (ticks / TICKS_PER_MS).milliseconds.takeIf { ticks > 0 }

private const val TICKS_PER_MS = 10_000L

/**
 * What both Jellyfin and Emby answer to `PlaybackInfo` (the same fields, checked on jellyfindemo and embydemo), and
 * what the app keeps of it. An unknown track type or delivery method is read as unknown, never as an error, and
 * nothing the server supplies as a URL or a path is kept (R2).
 */
object PlaybackWire {
    /** One source of an answer as the app's own type. A dot-segment id is refused (`IllegalArgumentException`). */
    fun source(dto: MediaSourceDto): MediaSource {
        // A dot segment would climb out of the subtitle path (the stream URLs); no real source id is one.
        require(dto.id !in DOT_SEGMENTS) { "A source id can't be a dot segment" }
        return MediaSource(
            id = MediaSourceId(dto.id),
            name = dto.name,
            container = dto.container,
            runtime = dto.runTimeTicks?.let(::ticksToDuration),
            supportsDirectPlay = dto.supportsDirectPlay,
            supportsDirectStream = dto.supportsDirectStream,
            supportsTranscoding = dto.supportsTranscoding,
            streams = streams(dto.mediaStreams),
            defaultAudioIndex = dto.defaultAudioStreamIndex,
            defaultSubtitleIndex = dto.defaultSubtitleStreamIndex,
            bitrate = dto.bitrate?.coerceIn(0L, Int.MAX_VALUE.toLong())?.toInt(),
            transcodeReasons = reasons(dto.transcodeReasons),
            sizeBytes = (dto.size as? JsonPrimitive)?.takeUnless { it.isString }?.longOrNull?.takeIf { it > 0 },
        )
    }

    /**
     * Video, audio and subtitle tracks; any other kind is dropped. Each embedded track also gets its position among
     * the embedded tracks of its kind, counted over the list as the server sent it.
     */
    private fun streams(dtos: List<MediaStreamDto>): List<MediaStreamInfo> {
        val seen = mutableMapOf<StreamKind, Int>()
        return dtos.mapNotNull { dto ->
            val kind = STREAM_KINDS[dto.type] ?: return@mapNotNull null
            val external = kind == StreamKind.SUBTITLE && dto.isExternal
            val position = if (external) null else seen.getOrDefault(kind, 0).also { seen[kind] = it + 1 }
            stream(dto, kind, position)
        }
    }

    private fun stream(
        dto: MediaStreamDto,
        kind: StreamKind,
        position: Int?,
    ): MediaStreamInfo? {
        val index = dto.index ?: return null
        val video = kind == StreamKind.VIDEO
        return MediaStreamInfo(
            index = index,
            kind = kind,
            codec = Codecs.normalize(dto.codec),
            language = dto.language,
            channels = dto.channels,
            width = dto.width,
            height = dto.height,
            isExternal = dto.isExternal,
            isDefault = dto.isDefault,
            isForced = dto.isForced,
            delivery = delivery(dto, kind),
            positionInKind = position,
            videoProfile = Codecs.normalize(dto.profile).takeIf { video },
            videoLevel = number(dto.level).takeIf { video },
            bitDepth = number(dto.bitDepth).takeIf { video },
            title = dto.title?.takeIf { it.isNotBlank() },
            displayTitle = dto.displayTitle?.takeIf { it.isNotBlank() },
            isHearingImpaired = dto.isHearingImpaired,
            frameRate = (rate(dto.realFrameRate) ?: rate(dto.averageFrameRate)).takeIf { video },
            sampleRate = number(dto.sampleRate)?.takeIf { kind == StreamKind.AUDIO && it > 0 },
        )
    }

    private fun delivery(
        dto: MediaStreamDto,
        kind: StreamKind,
    ): SubtitleDelivery? {
        if (kind != StreamKind.SUBTITLE) return null
        return DELIVERY_METHODS[dto.deliveryMethod] ?: SubtitleDelivery.NONE
    }

    private fun number(value: JsonElement?): Int? = (value as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull

    /** A positive, finite rate the server sent as a number; anything else is no fact. */
    private fun rate(value: JsonElement?): Double? =
        (value as? JsonPrimitive)?.takeUnless { it.isString }?.doubleOrNull?.takeIf { it.isFinite() && it > 0.0 }

    private fun reasons(value: JsonElement?): Set<String> =
        when (value) {
            is JsonArray -> {
                value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.toSet()
            }

            is JsonPrimitive -> {
                value.contentOrNull
                    .orEmpty()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }

            else -> {
                emptySet()
            }
        }

    private val DOT_SEGMENTS = setOf(".", "..")

    private val STREAM_KINDS =
        mapOf("Video" to StreamKind.VIDEO, "Audio" to StreamKind.AUDIO, "Subtitle" to StreamKind.SUBTITLE)

    // How the server delivers a subtitle. Anything else is not delivered: a missing method, "Drop", and "Hls" (the
    // device profile never offers it, and the playlist carries it, so it is not fetched separately).
    private val DELIVERY_METHODS =
        mapOf(
            "Embed" to SubtitleDelivery.IN_STREAM,
            "External" to SubtitleDelivery.SEPARATE,
            "Encode" to SubtitleDelivery.BURNED_IN,
        )
}

/** The answer. `Path`, `DirectStreamUrl`, `TranscodingUrl` and the like are not here (R2). */
@Serializable
class PlaybackInfoDto(
    @SerialName("MediaSources") val mediaSources: List<MediaSourceDto> = emptyList(),
    @SerialName("PlaySessionId") val playSessionId: String? = null,
    @SerialName("ErrorCode") val errorCode: String? = null,
)

@Serializable
@Suppress("LongParameterList") // One property per wire field.
class MediaSourceDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String? = null,
    @SerialName("Container") val container: String? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("SupportsDirectPlay") val supportsDirectPlay: Boolean = false,
    @SerialName("SupportsDirectStream") val supportsDirectStream: Boolean = false,
    @SerialName("SupportsTranscoding") val supportsTranscoding: Boolean = false,
    @SerialName("Bitrate") val bitrate: Long? = null,
    @SerialName("DefaultAudioStreamIndex") val defaultAudioStreamIndex: Int? = null,
    @SerialName("DefaultSubtitleStreamIndex") val defaultSubtitleStreamIndex: Int? = null,
    // A list or a comma-separated string; read as a JSON value so neither can fail the whole answer.
    @SerialName("TranscodeReasons") val transcodeReasons: JsonElement? = null,
    @SerialName("MediaStreams") val mediaStreams: List<MediaStreamDto> = emptyList(),
    // Read as a JSON value so an odd size can't fail the whole answer; it is a log fact only.
    @SerialName("Size") val size: JsonElement? = null,
)

/** One track. Text is read as text so a type or delivery method a newer server invents is unknown, not an error. */
@Serializable
@Suppress("LongParameterList") // One property per wire field.
class MediaStreamDto(
    // A track with no index can't be chosen or addressed, so it is dropped rather than failing the answer.
    @SerialName("Index") val index: Int? = null,
    @SerialName("Type") val type: String = "",
    @SerialName("Codec") val codec: String? = null,
    @SerialName("Language") val language: String? = null,
    @SerialName("Channels") val channels: Int? = null,
    @SerialName("Width") val width: Int? = null,
    @SerialName("Height") val height: Int? = null,
    @SerialName("IsExternal") val isExternal: Boolean = false,
    @SerialName("IsDefault") val isDefault: Boolean = false,
    @SerialName("IsForced") val isForced: Boolean = false,
    @SerialName("DeliveryMethod") val deliveryMethod: String? = null,
    @SerialName("Profile") val profile: String? = null,
    @SerialName("Level") val level: JsonElement? = null,
    @SerialName("BitDepth") val bitDepth: JsonElement? = null,
    @SerialName("Title") val title: String? = null,
    @SerialName("DisplayTitle") val displayTitle: String? = null,
    @SerialName("IsHearingImpaired") val isHearingImpaired: Boolean = false,
    @SerialName("RealFrameRate") val realFrameRate: JsonElement? = null,
    @SerialName("AverageFrameRate") val averageFrameRate: JsonElement? = null,
    @SerialName("SampleRate") val sampleRate: JsonElement? = null,
)

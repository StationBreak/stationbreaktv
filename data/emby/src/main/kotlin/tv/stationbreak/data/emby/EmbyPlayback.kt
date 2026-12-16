// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.MediaStreamInfo
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.model.SubtitleDelivery

/**
 * Emby's `PlaybackInfo` and the end of a transcode, checked against embydemo (Emby 4.11.0.24):
 *
 * - `POST /emby/Items/{id}/PlaybackInfo` takes its fields in the JSON body. **`IsPlayback` must be `false`**: without
 *   it that server answers 200 with no sources and `ErrorCode: "PlanLimitExceeded"` (the same with `StartTimeTicks`,
 *   `AutoOpenLiveStream` or a device profile alone), and the adapter reads an `ErrorCode` as a server error. No
 *   `DeviceProfile` is sent: the server's own default answers direct play, direct stream and transcode as supported,
 *   and the player's limits travel in the HLS URL ([EmbyHlsUrls]) instead.
 * - Nothing the server supplies as a URL or a path is kept (R2): the sources carry facts only, and the player's URLs
 *   are made from IDs.
 * - `DELETE /emby/Videos/ActiveEncodings?DeviceId=&PlaySessionId=` ends an encode; it answers 204 for a live
 *   session and for an unknown one, and a 404 is read as success too, as Jellyfin's.
 *
 * The DTOs and the mapper are COPIED from data:jellyfin (#43, dedupe later): Emby's answer has the same fields.
 */
internal class EmbyPlayback(
    private val calls: EmbyAuthorizedCall,
    private val deviceIds: DeviceIdProvider,
) {
    suspend fun playbackInfo(
        session: Session,
        item: ItemId,
        request: PlaybackRequest,
    ): ServerResult<PlaybackInfo> {
        val body =
            EmbyPlaybackInfoBodyDto(
                userId = session.userId.value,
                isPlayback = false,
                startTimeTicks = embyTicks(request.start),
                maxStreamingBitrate = request.capabilities.maxStreamingBitrate,
                audioStreamIndex = request.audioIndex,
                subtitleStreamIndex = request.subtitleIndex,
            )
        val endpoint =
            EmbyEndpoint(
                method = "POST",
                segments = listOf("emby", "Items", item.value, "PlaybackInfo"),
                body = EmbyWire.encode(EmbyPlaybackInfoBodyDto.serializer(), body),
            )
        return calls.send(session, endpoint).flatMap { text ->
            EmbyWire.parse(text, EmbyPlaybackInfoDto.serializer()).flatMap { info ->
                if (info.errorCode != null) {
                    ServerResult.Failure(MediaServerError.ServerError())
                } else {
                    convert { info(session, item, info) }
                }
            }
        }
    }

    /** Ends the encode for [playSession]; one that is already gone is what was wanted, so it is success. */
    suspend fun stopEncoding(
        session: Session,
        playSession: PlaySessionId,
    ): ServerResult<Unit> {
        val endpoint =
            EmbyEndpoint(
                method = "DELETE",
                segments = listOf("emby", "Videos", "ActiveEncodings"),
                query = listOf("DeviceId" to deviceIds.deviceId(), "PlaySessionId" to playSession.value),
            )
        val answer = calls.send(session, endpoint)
        val gone = answer is ServerResult.Failure && answer.error is MediaServerError.NotFound
        return if (answer is ServerResult.Failure && !gone) answer else ServerResult.Success(Unit)
    }

    private inline fun <T> convert(build: () -> T): ServerResult<T> =
        try {
            ServerResult.Success(build())
        } catch (_: IllegalArgumentException) {
            // A blank or unsafe ID in an otherwise well-formed answer.
            ServerResult.Failure(MediaServerError.NotAMediaServer())
        }

    private fun info(
        session: Session,
        item: ItemId,
        dto: EmbyPlaybackInfoDto,
    ): PlaybackInfo {
        val playSession = dto.playSessionId?.takeIf { it.isNotBlank() }?.let(::PlaySessionId)
        return PlaybackInfo(
            itemId = item,
            playSessionId = playSession,
            sources = dto.mediaSources.map(::source),
            streams = EmbyHlsUrls(session.address, item, playSession),
        )
    }

    private fun source(dto: EmbyMediaSourceDto): MediaSource {
        // A dot segment would climb out of the subtitle path ([EmbyHlsUrls]); no real source id is one.
        require(dto.id !in DOT_SEGMENTS) { "A source id can't be a dot segment" }
        return MediaSource(
            id = MediaSourceId(dto.id),
            name = dto.name,
            container = dto.container,
            runtime = dto.runTimeTicks?.let(::embyDuration),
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
    private fun streams(dtos: List<EmbyMediaStreamDto>): List<MediaStreamInfo> {
        val seen = mutableMapOf<StreamKind, Int>()
        return dtos.mapNotNull { dto ->
            val kind = STREAM_KINDS[dto.type] ?: return@mapNotNull null
            val external = kind == StreamKind.SUBTITLE && dto.isExternal
            val position = if (external) null else seen.getOrDefault(kind, 0).also { seen[kind] = it + 1 }
            stream(dto, kind, position)
        }
    }

    private fun stream(
        dto: EmbyMediaStreamDto,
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
        dto: EmbyMediaStreamDto,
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

    private companion object {
        val DOT_SEGMENTS = setOf(".", "..")

        val STREAM_KINDS =
            mapOf("Video" to StreamKind.VIDEO, "Audio" to StreamKind.AUDIO, "Subtitle" to StreamKind.SUBTITLE)

        // How the server delivers a subtitle. Anything else, including a missing method and "Drop", is not delivered.
        val DELIVERY_METHODS =
            mapOf(
                "Embed" to SubtitleDelivery.IN_STREAM,
                "External" to SubtitleDelivery.SEPARATE,
                "Hls" to SubtitleDelivery.SEPARATE,
                "Encode" to SubtitleDelivery.BURNED_IN,
            )
    }
}

/** The `PlaybackInfo` body. No field has a default: `IsPlayback=false` must always be sent (see [EmbyPlayback]). */
@Serializable
@Suppress("LongParameterList") // One property per wire field.
internal class EmbyPlaybackInfoBodyDto(
    @SerialName("UserId") val userId: String,
    @SerialName("IsPlayback") val isPlayback: Boolean,
    @SerialName("StartTimeTicks") val startTimeTicks: Long,
    @SerialName("MaxStreamingBitrate") val maxStreamingBitrate: Int,
    @SerialName("AudioStreamIndex") val audioStreamIndex: Int?,
    @SerialName("SubtitleStreamIndex") val subtitleStreamIndex: Int?,
)

/**
 * The answer. `Path`, `DirectStreamUrl`, `TranscodingUrl` and the like are not here, so they can't be passed on (R2).
 */
@Serializable
internal class EmbyPlaybackInfoDto(
    @SerialName("MediaSources") val mediaSources: List<EmbyMediaSourceDto> = emptyList(),
    @SerialName("PlaySessionId") val playSessionId: String? = null,
    @SerialName("ErrorCode") val errorCode: String? = null,
)

@Serializable
@Suppress("LongParameterList") // One property per wire field.
internal class EmbyMediaSourceDto(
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
    @SerialName("MediaStreams") val mediaStreams: List<EmbyMediaStreamDto> = emptyList(),
    // Read as a JSON value so an odd size can't fail the whole answer; it is a log fact only.
    @SerialName("Size") val size: JsonElement? = null,
)

/** One track. Text is read as text so a type or delivery method a newer server invents is unknown, not an error. */
@Serializable
@Suppress("LongParameterList") // One property per wire field.
internal class EmbyMediaStreamDto(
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

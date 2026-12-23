// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.stationbreak.core.domain.DeviceIdProvider
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.flatMap
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.NumericIds
import tv.stationbreak.data.net.PlaybackInfoDto
import tv.stationbreak.data.net.PlaybackWire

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
 * The answer's DTOs and mapper are shared with data:jellyfin ([PlaybackWire], #1515).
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
                segments = listOf("emby", "Items", NumericIds.toWire(item), "PlaybackInfo"),
                body = EmbyWire.encode(EmbyPlaybackInfoBodyDto.serializer(), body),
            )
        return calls.send(session, endpoint).flatMap { text ->
            EmbyWire.parse(text, PlaybackInfoDto.serializer()).flatMap { info ->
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
        dto: PlaybackInfoDto,
    ): PlaybackInfo {
        val playSession = dto.playSessionId?.takeIf { it.isNotBlank() }?.let(::PlaySessionId)
        return PlaybackInfo(
            itemId = item,
            playSessionId = playSession,
            sources = dto.mediaSources.map(PlaybackWire::source),
            streams = EmbyHlsUrls(session.address, item, playSession),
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

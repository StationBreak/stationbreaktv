// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.map
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.Session
import tv.stationbreak.data.net.NumericIds
import kotlin.time.Duration

/**
 * Playback check-ins from the Emby REST docs: `POST /Sessions/Playing`, `/Sessions/Playing/Progress` and
 * `/Sessions/Playing/Stopped` (PlaystateService and the Playback Check-ins page). The body is the documented
 * fields the port already has. Nothing is logged.
 *
 * Progress always sends `EventName=TimeUpdate`. The port does not say which progress event happened; `IsPaused`
 * carries the pause flag on its own. A stop sends `Failed` only when it is true. `PlaybackStopInfo` does not list
 * `IsPaused`, `PlayMethod` or `CanSeek`, so those stay off the stop body.
 */
internal class EmbyReports(
    private val calls: EmbyAuthorizedCall,
) {
    suspend fun start(
        session: Session,
        report: PlaybackReport,
    ): ServerResult<Unit> = send(session, listOf("Sessions", "Playing"), report, progress = true, failed = false)

    suspend fun progress(
        session: Session,
        report: PlaybackReport,
    ): ServerResult<Unit> =
        send(
            session,
            listOf("Sessions", "Playing", "Progress"),
            report,
            progress = true,
            failed = false,
        )

    suspend fun stopped(
        session: Session,
        report: PlaybackReport,
        failed: Boolean,
    ): ServerResult<Unit> =
        send(
            session,
            listOf("Sessions", "Playing", "Stopped"),
            report,
            progress = false,
            failed = failed,
        )

    private suspend fun send(
        session: Session,
        segments: List<String>,
        report: PlaybackReport,
        progress: Boolean,
        failed: Boolean,
    ): ServerResult<Unit> {
        val body =
            EmbyPlaybackReportDto(
                itemId = NumericIds.toWire(report.itemId),
                mediaSourceId = report.sourceId.value,
                positionTicks = embyTicks(report.position),
                playSessionId = report.playSessionId?.value,
                isPaused = report.isPaused.takeIf { progress },
                playMethod = report.playMethod?.name.takeIf { progress },
                canSeek = report.canSeek.takeIf { progress },
                eventName = if (progress && segments.last() == "Progress") TIME_UPDATE else null,
                failed = true.takeIf { failed },
            )
        val endpoint =
            EmbyEndpoint(
                method = "POST",
                segments = listOf("emby") + segments,
                body = EmbyWire.encode(EmbyPlaybackReportDto.serializer(), body),
            )
        return calls.send(session, endpoint).map { }
    }

    private companion object {
        /** The documented reason for a periodic progress report. */
        const val TIME_UPDATE = "TimeUpdate"
    }
}

/** 100 ns ticks, the unit `PositionTicks` uses. A negative position is reported as zero. */
internal fun embyTicks(position: Duration): Long =
    if (position.isNegative()) {
        0L
    } else {
        position.inWholeNanoseconds / NANOS_PER_TICK
    }

private const val NANOS_PER_TICK = 100L

@Serializable
@Suppress("LongParameterList") // One property per documented check-in field.
internal class EmbyPlaybackReportDto(
    @SerialName("ItemId") val itemId: String,
    @SerialName("MediaSourceId") val mediaSourceId: String,
    @SerialName("PositionTicks") val positionTicks: Long,
    @SerialName("PlaySessionId") val playSessionId: String? = null,
    @SerialName("IsPaused") val isPaused: Boolean? = null,
    @SerialName("PlayMethod") val playMethod: String? = null,
    @SerialName("CanSeek") val canSeek: Boolean? = null,
    @SerialName("EventName") val eventName: String? = null,
    @SerialName("Failed") val failed: Boolean? = null,
)

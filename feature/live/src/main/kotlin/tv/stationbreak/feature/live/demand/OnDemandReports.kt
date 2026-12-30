// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.demand

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.Session
import tv.stationbreak.feature.live.ReportFacts
import tv.stationbreak.feature.live.report.ReportingConfig
import kotlin.time.Duration.Companion.milliseconds

/**
 * What On Demand tells the server, as a normal player does: started, checked in, and stopped at the real position,
 * which is what stores the resume point and, near the end, the played flag (the server's own rule). Live reporting is
 * ADR-0018's and differs on purpose: it reports a safe position, never the real one. Each call is bounded by
 * [ReportingConfig.callTimeout] and a failure is only logged (a label, never an id): the picture does not wait on it.
 * With no [server] or no [facts] from the route, nothing is reported.
 */
internal class OnDemandReports(
    private val server: MediaServer?,
    private val session: Session,
    private val item: ItemId,
    private val facts: ReportFacts?,
    private val config: ReportingConfig,
    private val log: (String) -> Unit,
) {
    suspend fun started(positionMs: Long) = send("start", positionMs, paused = false) { s, r -> reportStart(s, r) }

    suspend fun progress(
        positionMs: Long,
        paused: Boolean,
    ) = send("progress", positionMs, paused) { s, r -> reportProgress(s, r) }

    /** The stop is sent even when the sitting is being cancelled: it is what saves the resume point. */
    suspend fun stopped(
        positionMs: Long,
        failed: Boolean,
    ) = withContext(NonCancellable) {
        send("stop", positionMs, paused = false) { s, r -> reportStopped(s, r, failed) }
    }

    private suspend fun send(
        label: String,
        positionMs: Long,
        paused: Boolean,
        call: suspend MediaServer.(Session, PlaybackReport) -> ServerResult<Unit>,
    ) {
        val known = facts
        val target = server
        if (known == null || target == null) return
        val report =
            PlaybackReport(
                itemId = item,
                sourceId = known.sourceId,
                playSessionId = known.playSessionId,
                position = positionMs.milliseconds,
                isPaused = paused,
                playMethod = known.playMethod,
            )
        val result = withTimeoutOrNull(config.callTimeout) { target.call(session, report) }
        if (result !is ServerResult.Success) log("ondemand report $label failed")
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.demand

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.model.Session
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveTimings
import tv.stationbreak.feature.live.TunePort
import tv.stationbreak.feature.live.report.ReportingConfig
import kotlin.time.Clock

/**
 * On Demand (#1918, epic #301): plays a library item from its beginning outside the live schedule, while the schedule
 * keeps going and is never changed. The screens (#1919 to #1921) call [play], [handle], [leave] and read [state]; this
 * has none. Pro only. Reporting is a normal player's: the real position and resume points, unlike live (ADR-0018).
 *
 * It plays through the same [TunePort] as the live channel, so starting an item replaces the picture of the channel
 * in the one player; the host keeps the two from running at once: it calls [leave] (or [handle] a `Tune`) before the
 * live channel is tuned again. Nothing here logs an id or a title.
 */
@Suppress("LongParameterList") // Its ports, one for one.
class OnDemand(
    private val scope: CoroutineScope,
    private val tuner: TunePort,
    private val sessions: SessionRepository,
    private val schedule: ScheduleSource,
    private val pro: ProEntitlement,
    private val gate: OnDemandGate,
    private val clock: Clock,
    private val server: MediaServer? = null,
    private val timings: LiveTimings = LiveTimings(),
    private val config: ReportingConfig = ReportingConfig(),
    private val log: (String) -> Unit = {},
) {
    private val shown = MutableStateFlow<OnDemandState>(OnDemandState.Off)

    /** Where On Demand is: for the player screen, the end card and the guide's corner preview. */
    val state: StateFlow<OnDemandState> = shown.asStateFlow()

    private var running: Running? = null

    // One change of sitting at a time: play, leave and a Tune's leave never interleave.
    private val changing = Mutex()

    private class Running(
        val sitting: OnDemandSitting,
        val job: Job,
    )

    /**
     * Starts [request] from its beginning, ending any On Demand play before it. Null when it started; else why not,
     * with nothing changed: Pro first, then the [gate] (Family Mode), then a signed-in session.
     */
    suspend fun play(request: PlayNow): Refusal? = changing.withLock { playLocked(request) }

    /** Why [request] would not start now, or null: what [play] would say, with nothing started or stopped. */
    suspend fun check(request: PlayNow): Refusal? = refusalOf(request, sessions.current.value)

    private suspend fun playLocked(request: PlayNow): Refusal? {
        val session = sessions.current.value
        val refusal = refusalOf(request, session)
        if (refusal == null && session != null) start(request, session)
        return refusal
    }

    private suspend fun refusalOf(
        request: PlayNow,
        session: Session?,
    ): Refusal? =
        when {
            !pro.pro.value -> Refusal.NeedsPro
            session == null -> Refusal.SignedOut
            else -> gate.check(request.item)
        }

    private suspend fun start(
        request: PlayNow,
        session: Session,
    ) {
        end(stopPlayer = false)
        // At once, so a host that waits for Off never sees the gap before the sitting's own first state.
        shown.value = OnDemandState.Starting(request.item)
        val ports = SittingPorts(tuner, schedule, server, clock, timings, config, log)
        val sitting = OnDemandSitting(request, session, ports, shown)
        running = Running(sitting, scope.launch { sitting.run() })
    }

    /**
     * A key while in On Demand: Play, Pause, Back and Ahead and a track choice act on the picture; a channel flip does
     * nothing (there is no flipping here). A `Tune` leaves On Demand, saving the resume point, and leaves the picture
     * to the live tune that follows it. Anything else is the screen's.
     */
    fun handle(command: LiveCommand) {
        when (command) {
            is LiveCommand.Tune -> {
                scope.launch(start = CoroutineStart.UNDISPATCHED) { changing.withLock { end(stopPlayer = false) } }
            }

            else -> {
                running?.sitting?.inbox?.trySend(Order.Key(command))
            }
        }
    }

    /** Leaves On Demand: the resume point is saved at the real position and the picture stops. */
    suspend fun leave() = changing.withLock { end(stopPlayer = true) }

    private suspend fun end(stopPlayer: Boolean) {
        val was = running ?: return
        running = null
        if (shown.value is OnDemandState.Starting) {
            // Not playing yet: nothing to save. The tune is cancelled and the player stopped.
            was.job.cancelAndJoin()
            if (stopPlayer) tuner.stop(was.sitting.session)
            shown.value = OnDemandState.Off
        } else {
            was.sitting.leaving.trySend(Order.Leave(stopPlayer))
            was.job.join()
            // An item that had already ended or failed is left too.
            shown.value = OnDemandState.Off
        }
    }
}

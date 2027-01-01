// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.demand

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.playback.PlaybackEnd
import tv.stationbreak.core.playback.SwitchCost
import tv.stationbreak.core.playback.TrackChoice
import tv.stationbreak.core.playback.TrackOverride
import tv.stationbreak.feature.live.HeldFlip
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveTimings
import tv.stationbreak.feature.live.SeekDirection
import tv.stationbreak.feature.live.TrackSelection
import tv.stationbreak.feature.live.TuneOutcome
import tv.stationbreak.feature.live.TunePort
import tv.stationbreak.feature.live.planSwitch
import tv.stationbreak.feature.live.report.ReportingConfig
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/** What the owner tells a running sitting besides the viewer's keys. */
internal sealed interface Order {
    data class Key(
        val command: LiveCommand,
    ) : Order

    /** End it, saving the resume point; [stopPlayer] stops the picture too (a live tune replaces it instead). */
    data class Leave(
        val stopPlayer: Boolean,
    ) : Order
}

/** What a sitting needs from its [OnDemand]: everything it was built with, as one value. */
@Suppress("LongParameterList") // Its ports, one for one.
internal class SittingPorts(
    val tuner: TunePort,
    val schedule: ScheduleSource,
    val server: MediaServer?,
    val clock: Clock,
    val timings: LiveTimings,
    val config: ReportingConfig,
    val log: (String) -> Unit,
)

/**
 * One On Demand play of [request] (#1918): tuned from its beginning, then followed until the viewer leaves, it ends or
 * it breaks. It owns the player's state for that time ([state] is the engine's) and tells the server the real
 * position. It never reads or changes the channel schedule, except to say at the end what the channel airs.
 */
@Suppress("TooManyFunctions") // One step per thing the viewer or the player does; the state is shared.
internal class OnDemandSitting(
    private val request: PlayNow,
    val session: Session,
    private val ports: SittingPorts,
    private val state: MutableStateFlow<OnDemandState>,
    val inbox: Channel<Order> = Channel(CAPACITY, BufferOverflow.DROP_OLDEST),
    // Apart from the keys, so a burst of them can never push it out: it is what saves the resume point.
    val leaving: Channel<Order.Leave> = Channel(Channel.CONFLATED),
) {
    private val item = request.item
    private val pace = HeldFlip(ports.timings.flipRepeatDelay, ports.timings.flipRepeatEvery)
    private lateinit var play: TuneOutcome.Playing
    private lateinit var reports: OnDemandReports
    private lateinit var within: CoroutineScope
    private lateinit var ended: Deferred<PlaybackEnd>
    private var paused = false
    private var knownMs = 0L
    private var made: TrackOverride? = null
    private var over = false

    /** Tunes and follows the play until it is over; the state ends as [OnDemandState.Off], Ended or Failed. */
    suspend fun run() {
        state.value = OnDemandState.Starting(item)
        when (val out = ports.tuner.tune(session, item, request.from)) {
            is TuneOutcome.Playing -> watch(out)
            is TuneOutcome.Dead -> state.value = OnDemandState.Failed(item)
            TuneOutcome.Expired, TuneOutcome.Cancelled -> state.value = OnDemandState.Off
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class) // select's onTimeout: the check-in.
    private suspend fun watch(first: TuneOutcome.Playing) =
        coroutineScope {
            within = this
            adopt(first)
            reports.started(request.from.inWholeMilliseconds)
            publish(request.from.inWholeMilliseconds)
            while (!over) {
                val woke =
                    select<Wake> {
                        ended.onAwait { Wake.End(it) }
                        leaving.onReceive { Wake.Ordered(it) }
                        inbox.onReceive { Wake.Ordered(it) }
                        onTimeout(ports.config.progressEvery.inWholeMilliseconds) { Wake.CheckIn }
                    }
                when (woke) {
                    is Wake.End -> finish(woke.end)
                    is Wake.Ordered -> ordered(woke.order)
                    Wake.CheckIn -> checkIn()
                }
            }
            ended.cancel()
        }

    private sealed interface Wake {
        data class End(
            val end: PlaybackEnd,
        ) : Wake

        data class Ordered(
            val order: Order,
        ) : Wake

        data object CheckIn : Wake
    }

    private fun adopt(next: TuneOutcome.Playing) {
        if (this::ended.isInitialized) ended.cancel()
        play = next
        ended = within.async { next.end.firstOrNull() ?: PlaybackEnd.Ended }
        reports = OnDemandReports(ports.server, session, item, next.report, ports.config, ports.log)
    }

    private suspend fun ordered(order: Order) {
        when (order) {
            is Order.Key -> key(order.command)
            is Order.Leave -> leave(order.stopPlayer)
        }
    }

    /** What On Demand does with a key. Channel flips, banners and the guide are the screen's, not the picture's. */
    private suspend fun key(command: LiveCommand) {
        when (command) {
            LiveCommand.PlayPause -> if (paused) resume() else pause()
            LiveCommand.Play -> if (paused) resume()
            LiveCommand.Pause -> if (!paused) pause()
            is LiveCommand.Seek -> seek(command)
            is LiveCommand.Choose -> switchTo(command.selection)
            else -> Unit
        }
    }

    private suspend fun read(): Long = play.control.position()?.inWholeMilliseconds ?: knownMs

    private fun nowMs(): Long = ports.clock.now().toEpochMilliseconds()

    private fun publish(positionMs: Long) {
        knownMs = positionMs
        state.value =
            OnDemandState.Playing(
                item = item,
                channel = request.channel,
                paused = paused,
                positionMs = positionMs,
                asOfMs = nowMs(),
                durationMs = play.report?.runtime?.inWholeMilliseconds,
                facts = play.facts,
            )
    }

    private suspend fun checkIn() {
        val at = read()
        publish(at)
        reports.progress(at, paused)
    }

    private suspend fun pause() {
        play.control.pause()
        paused = true
        checkIn()
    }

    private suspend fun resume() {
        play.control.resume()
        paused = false
        checkIn()
    }

    /** One Back or Ahead step at the live channel's own step sizes; a held key at the flip's pace. */
    private suspend fun seek(command: LiveCommand.Seek) {
        val atMs = command.atMs ?: nowMs()
        if (!command.repeat) pace.press(atMs)
        if (!play.control.seekable() || (command.repeat && !pace.repeatSteps(atMs))) return
        val step =
            when (command.direction) {
                SeekDirection.Back -> -ports.timings.stepBack.inWholeMilliseconds
                SeekDirection.Ahead -> ports.timings.stepAhead.inWholeMilliseconds
            }
        val ceiling = play.report?.runtime?.inWholeMilliseconds ?: Long.MAX_VALUE
        val to = (read() + step).coerceIn(0L, ceiling)
        play.control.seekTo(to.milliseconds)
        publish(to)
        reports.progress(to, paused)
    }

    /**
     * The viewer's audio or subtitle choice: in place when the player takes it at once, else the item is tuned again
     * from where it is. A retune that does not play is undone by tuning the choice before it; if that fails too, the
     * item is lost.
     */
    private suspend fun switchTo(selection: TrackSelection) {
        val plan = play.facts?.let { planSwitch(selection, it, made, item) } ?: return
        val inPlace = plan.inPlace
        if (plan.cost == SwitchCost.Instant && inPlace != null && play.control.switchTracks(inPlace)) {
            play = play.copy(facts = plan.facts)
            made = plan.choice.tracks
        } else if (retune(plan.choice)) {
            made = plan.choice.tracks
        } else if (!retune(made?.let { TrackChoice(plan.choice.source, it) })) {
            return finish(PlaybackEnd.Failed("switch"))
        }
        plan.remember?.let { ports.tuner.remember(session, it) }
        publish(read())
    }

    private suspend fun retune(choice: TrackChoice?): Boolean {
        val out = ports.tuner.tune(session, item, read().milliseconds, choice)
        if (out is TuneOutcome.Playing) adopt(out)
        return out is TuneOutcome.Playing
    }

    private suspend fun leave(stopPlayer: Boolean) {
        reports.stopped(read(), failed = false)
        if (stopPlayer) ports.tuner.stop(session)
        state.value = OnDemandState.Off
        over = true
    }

    /** The play ended: the resume point is the real position, the end of the media for a natural end. */
    private suspend fun finish(end: PlaybackEnd) {
        val failed = end is PlaybackEnd.Failed
        val at = if (failed) read() else play.report?.runtime?.inWholeMilliseconds ?: read()
        reports.stopped(at, failed)
        val next = if (failed) null else ports.schedule.nextOn(request.channel, ports.clock.now())
        state.value = if (failed) OnDemandState.Failed(item) else OnDemandState.Ended(item, next)
        over = true
    }

    companion object {
        const val CAPACITY = 16
    }
}

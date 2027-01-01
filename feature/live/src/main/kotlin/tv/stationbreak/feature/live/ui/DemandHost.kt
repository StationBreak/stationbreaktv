// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import tv.stationbreak.feature.live.Kept
import tv.stationbreak.feature.live.LiveChannel
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.demand.OnDemand
import tv.stationbreak.feature.live.demand.OnDemandState
import tv.stationbreak.feature.live.demand.PlayNow
import tv.stationbreak.feature.live.demand.Refusal

/**
 * Where On Demand (#1918) meets the live screen (#1920 part C): the live channel runs until a [PlayNow] is asked, then
 * it is ended and the item plays in the same period, on the same player; when On Demand is left the live channel runs
 * again, from the clock, on the channel the viewer last had. A `Tune` that leaves On Demand is carried to that live
 * run, so "Back to channel N" lands on N. Only the host decides which of the two the keys go to.
 */
internal class DemandHost(
    private val commands: Channel<LiveCommand>,
) {
    private val asks = Channel<PlayNow>(Channel.CONFLATED)
    private val leaves = Channel<Unit>(Channel.CONFLATED)
    private val shown = MutableStateFlow<OnDemandState>(OnDemandState.Off)
    private val refused = MutableSharedFlow<Refusal>(extraBufferCapacity = 1)

    /** Where On Demand is, for the screen's player layer and the end card. */
    val state: StateFlow<OnDemandState> = shown.asStateFlow()

    /** Why a [play] did not start (Pro, Family Mode, signed out), once each. */
    val refusals: SharedFlow<Refusal> = refused.asSharedFlow()

    /** Asks for [request] to play; the running period takes it up. Several asks in a row keep the last. */
    fun play(request: PlayNow) {
        asks.trySend(request)
    }

    /** Leaves On Demand from anywhere, saving the resume point; the live channel comes back. */
    fun leave() {
        leaves.trySend(Unit)
    }

    /**
     * Runs [live] and [demand] for one period: returns when [live] ends by itself (the session ended) or the caller is
     * cancelled, after leaving On Demand so its resume point is saved.
     */
    suspend fun run(
        live: LiveChannel,
        demand: (CoroutineScope) -> OnDemand,
        resume: Kept?,
    ) = coroutineScope {
        val engine = demand(this)
        val mirror = launch { engine.state.collect { shown.value = it } }
        try {
            var from = resume
            var carried = emptyList<LiveCommand>()
            while (true) {
                val place = from
                val job = launch { live.run(commands.receiveAsFlow(), place) }
                from = null
                carried.forEach { commands.trySend(it) }
                carried = emptyList()
                val ask = nextAsk(job, engine) ?: break
                job.cancelAndJoin()
                // A leave made while the channel played is not about this item.
                while (leaves.tryReceive().isSuccess) Unit
                engine.play(ask)
                carried = inDemand(engine)
            }
        } finally {
            withContext(NonCancellable) {
                engine.leave()
                shown.value = OnDemandState.Off
            }
            mirror.cancel()
        }
    }

    // The next ask the engine would start, while [job] (the live channel) runs; null when [job] ends first. A refused
    // ask is told to the screen and the channel runs on untouched: a viewer without Pro is never retuned.
    @OptIn(ExperimentalCoroutinesApi::class) // select's onJoin.
    private suspend fun nextAsk(
        job: Job,
        engine: OnDemand,
    ): PlayNow? {
        while (true) {
            val ask =
                select<PlayNow?> {
                    job.onJoin { null }
                    asks.onReceive { it }
                } ?: return null
            val refusal = engine.check(ask) ?: return ask
            refused.tryEmit(refusal)
        }
    }

    // The keys go to On Demand until it is off: by a leave, or by a Tune, which is handed on to the live channel with
    // any key that arrived once it was off.
    private suspend fun inDemand(engine: OnDemand): List<LiveCommand> =
        coroutineScope {
            val handOn = mutableListOf<LiveCommand>()
            val keys =
                launch {
                    for (command in commands) {
                        if (engine.state.value is OnDemandState.Off) {
                            handOn += command
                        } else {
                            if (command is LiveCommand.Tune) handOn += command
                            engine.handle(command)
                        }
                    }
                }
            val ended =
                launch {
                    leaves.receive()
                    engine.leave()
                }
            engine.state.first { it is OnDemandState.Off }
            keys.cancel()
            ended.cancel()
            handOn
        }
}

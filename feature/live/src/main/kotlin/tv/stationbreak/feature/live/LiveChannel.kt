// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import androidx.annotation.VisibleForTesting
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LastChannelStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.kids.KidsLockState
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelAiring
import tv.stationbreak.core.domain.lineup.ChannelOnAir
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.ChannelStatus
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.FIRST_LINEUP_WAIT
import tv.stationbreak.core.domain.lineup.FirstLineup
import tv.stationbreak.core.domain.lineup.FirstLineupState
import tv.stationbreak.core.domain.lineup.PlayingAiring
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.lineup.firstOnAir
import tv.stationbreak.core.domain.lineup.neighbourOf
import tv.stationbreak.core.domain.lineup.onLineup
import tv.stationbreak.core.domain.selection.ChoiceView
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.logName
import tv.stationbreak.feature.live.report.AiringKey
import tv.stationbreak.feature.live.report.PlaybackReporter
import tv.stationbreak.feature.live.report.ReportingConfig
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * The live channel (spec 14, F1.3): one sitting. [run] picks a channel, tunes it at the schedule's offset and follows
 * its blocks, and [state] says what the screen shows. The block loop is [Sitting]; dead items are in `DeadItems.kt`.
 * Time comes only from [clock] and `delay`, so virtual time drives it in tests. Nothing here logs: titles and IDs are
 * for the screen only. What it measures about each tune goes to [report] as numbers (see [TuneReport]); the host logs.
 */
@Suppress("LongParameterList", "TooManyFunctions", "LargeClass") // Its ports, one for one; large, due a split.
class LiveChannel(
    private val schedule: ScheduleSource,
    private val tuner: TunePort,
    private val lastChannel: LastChannelStore,
    private val sessions: SessionRepository,
    private val library: LibraryRepository,
    private val channels: ChannelRepository,
    private val clock: Clock,
    private val timings: LiveTimings = LiveTimings(),
    private val report: (TuneReport) -> Unit = {},
    /** The server the playback reporter (spec 16) talks to; null turns reporting off. */
    private val server: MediaServer? = null,
    private val reportingConfig: ReportingConfig = ReportingConfig(),
    /** Fetches what the program info overlay shows beyond the banner; null leaves the overlay with the banner only. */
    details: ProgramDetailsCache? = null,
    /**
     * The stored library selection (spec 26). While it is gone, [LiveState.NoLibraries] shows and nothing is tuned;
     * null leaves it unwatched.
     */
    private val selection: StateFlow<ChoiceView?>? = null,
    /**
     * Whether the TV's output is there (#423). While it is not, nothing is tuned, retried or reported, and the screen
     * holds the one a start shows ([LiveState.Starting]); the output coming back tunes once, as at any start. Null
     * leaves it unwatched.
     */
    private val output: StateFlow<Boolean>? = null,
    /**
     * Whether the first lineup is still being built (just after setup). While it is and no channel airs,
     * [LiveState.BuildingChannels] shows, not [LiveState.NoChannels], for [FIRST_LINEUP_WAIT] at most. Null leaves it
     * unwatched: no channel is no channels.
     */
    private val firstLineup: FirstLineup? = null,
    /**
     * The Kids Mode lock, or the hours of operation's effective audience in its place (#789). [schedule] and [channels]
     * already leave out what it hides; this is followed so that a channel it hides while it plays is left at once for
     * the first allowed one, and so that a remembered channel it hides gives the first allowed one rather than its
     * neighbour. While it is [KidsLockState.offAir] nothing is allowed: playback stops and the off-the-air card shows
     * until a period ends or the PIN turns the lock off. Null leaves it unwatched.
     */
    private val kidsLock: Flow<KidsLockState>? = null,
    /** Called once, after the first channel of a first visit is tuned and saved (#94): the host opens the guide. */
    private val onFirstVisit: () -> Unit = {},
    /** Reads the memory for the `mem flip` lines; the device's by default (#636). */
    private val memory: MemorySampler = DeviceMemory,
) {
    // Stan stands by until the first look at the lineup: never a blank screen, never a false "no channels".
    private val tuned = Tuned()
    private val screen =
        Screen(LiveState.Starting, onNumber = { report(TuneReport.NumberShown(it)) }) { tuned.previous != null }
    private val overlays = Overlays(screen, timings, tuned, details)

    // The channel last saved as the last channel, and the account it is saved for: shared by the sittings of one run.
    private var saved: ChannelId? = null

    /** The item saved with [saved], so a cold start can prepare it before the listings return (#1215). */
    private var savedItem: ItemId? = null

    /** The prepare started for [savedItem], so a second choose does not start another. */
    private var openingPrime: Job? = null
    private var account: LibraryAccount? = null

    // Set by [choose] when nothing was saved for the account: this sitting is its first visit (#94). A pick that
    // finds no channel never reaches a tune, so a lineup still building leaves it for the next sitting.
    private var firstVisit = false

    // A commit queued and not yet begun by a sitting: replaced, it is a flip that never resolved.
    private var unstarted: SitRequest? = null
    private var refresher: () -> Unit = {}
    private var lineup: suspend () -> FlipOrder = { FlipOrder(emptyList()) }
    private var looking: Job? = null
    private var lookingAt: ChannelId? = null

    // Read by the screen that lists the flips (#553) from another thread: a whole list, replaced, never changed.
    @Volatile
    private var flipLog: List<TuneReport.Flip> = emptyList()
    private var sittings = 0L

    // The sitting that is running, for the transport presses to reach; set and cleared by [sit].
    private var current: Sitting? = null

    // The kept place this run was given, until its return has a behind play or the place is dropped: a screen stop
    // during the return's own start (the landing, the tune) keeps it as it was given.
    private var pendingResume: Kept? = null

    // When the pause this run was given began (the host's clock), for the place it gives back while still untended.
    private var heldSinceMs: Long? = null

    /** The sitting that is running, for tests that look at its transport state. */
    @VisibleForTesting
    internal fun currentSitting(): Sitting? = current

    // The running run's reporter, so that [leave] can end its reporting before the run's own teardown gets to it.
    @Volatile
    @VisibleForTesting
    internal var reporting: PlaybackReporter? = null
        private set

    val state: StateFlow<LiveState> = screen.flow

    /** The program info overlay (spec 17) while one is open: closed by a tune, a boundary or a flip. */
    val info: StateFlow<LiveInfo?> = screen.info

    /** What the screen shows of the transport while the viewer is behind or paused; null while live (spec 20). */
    val transport: StateFlow<TransportView?> = screen.transport

    /** What the label on the guide's picture says (#722): the channel and what is on, or coming on. */
    val pictureLabel: StateFlow<PictureLabel?> = screen.pictureLabel

    /**
     * The channel tuned last (the one playing, or being tuned). Before the first tune, the saved channel the run is
     * about to tune, once it has been read (#1215); null before that. The guide opens on it.
     */
    val playingChannel: ChannelId? get() = tuned.playing?.id ?: tuned.expected

    /**
     * What the picture is playing on the channel tuned last, with the block's real start and end; null while it is
     * tuning or showing no program. The guide shows it as that channel's now cell until it ends (#556).
     */
    val playingAiring: PlayingAiring?
        get() = screen.playingNow?.let { PlayingAiring(it.channel, it.block) }

    /** The latest flips, the newest last, at most [LiveTimings.flipLogSize]. */
    val flips: List<TuneReport.Flip> get() = flipLog

    /**
     * The viewer has left live TV (#431): ends reporting now, without suspending, so the final Stopped is queued at
     * once and goes out on the reporter's next dispatch, ahead of the run's own teardown (a tuner stop, the
     * neighbours' release), which may still be waiting. The host calls it as the screen leaves, then cancels the run.
     * Reporting stays closed for the rest of this run; a later [run] reports afresh.
     */
    fun leave() {
        reporting?.close()
    }

    /**
     * The place to keep across a screen stop (spec 20, ADR-0021 5): the paused place of the running sitting (a
     * program's block or a stand-in piece), with a program's watched time so far. Null unless the viewer is paused:
     * live or playing behind, the viewer joins live after the stop. Never suspends and never asks the player: the place
     * is the one the behind play last knew (its last Paused or SeekDone), and a paused player does not move. Main
     * thread only.
     */
    fun kept(): Kept? = pendingResume?.copy(untended = true) ?: current?.behind?.let(::keptOf)

    /** [behind]'s paused place with a program's watched time (a stand-in has none), or null unless it is paused. */
    private fun keptOf(behind: BehindPlay): Kept? {
        val place = behind.pausedPlace() ?: return null
        val program = place.block.airing as? Airing.Program
        val key = program?.let { AiringKey(place.channel, place.block.startMs, ItemId(it.itemId.value)) }
        // Capped at the place: a pause the reporter has not handled yet must not count the time since as watched.
        val watched = reporting?.snapshot(atMostMs = place.mediaMs)?.takeIf { it.key == key }
        return Kept(place, watched, behind.untended, heldSinceMs.takeIf { behind.untended })
    }

    /** Where live goes when its channel has left the lineup: [neighbour] is the lineup's `neighbourOf` answer. */
    private class Departure(
        val neighbour: ChannelId,
        val note: CardNote,
    )

    /**
     * Null while [gone] is still in the lineup (its show just ended: look again as before). Otherwise it left (switched
     * off, shelved by a refresh, or empty for today), and its show has now ended: the neighbour is the next higher
     * number among the channels that can air, else the next lower, never the lowest (#562). Null too when no other
     * channel airs: the empty-lineup behaviour stands.
     */
    private suspend fun departure(gone: ChannelAiring): Departure? {
        val airing =
            try {
                schedule.airings(clock.now()).filter { it.hidden == null }
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
            ) {
                emptyList()
            }
        val neighbour =
            airing.takeIf { list -> list.none { it.id == gone.id } }?.let { list ->
                list.map { it.id to it.number }.neighbourOf(gone.number)?.let { id -> list.first { it.id == id } }
            }
        return neighbour?.let { Departure(it.id, CardNote.OffTheAir(gone.name, it.number)) }
    }

    /**
     * The channel stopped airing: the ident card for [LiveTimings.slateHold], then look again. A channel that left the
     * lineup (#562) moves on to its neighbour, and the card says why; the request returned lands there.
     */
    private suspend fun holdLostCard(
        gone: ChannelAiring,
        neighbours: Neighbours,
    ): SitRequest? {
        val left = departure(gone)
        screen.value = LiveState.Ident(null, note = left?.note)
        // A flip off the card is as likely as one off a picture: look ahead while it waits.
        coroutineScope {
            lookAhead(this, neighbours, gone, picture = false)
            delay(timings.slateHold)
            coroutineContext[Job]?.cancelChildren()
        }
        val onAir = left?.let { schedule.onAir(it.neighbour, clock.now(), Sitting.WINDOW) }
        return onAir?.let { SitRequest(it, null) }
    }

    /**
     * Follows the viewer: picks a channel, tunes it at the schedule's offset and follows its blocks, and obeys
     * [commands] (spec 15). Everything here runs on one dispatcher (the main thread; the host launches it there), so
     * the shared fields need no locks; only [Screen], which the UI reads, has one.
     * Returns only when the session ends; otherwise it runs until cancelled.
     *
     * One sitting runs at a time ([sit]), and a flip's commit replaces it: the requests are collected with
     * `collectLatest`, so a newer one cancels the old sitting, whose finally stops the tuner, and only then does the
     * new one start. Moving the number ([Flipper]) never reaches the sitting, so the old channel plays on until then.
     * A tune that is cancelled while this run is still active (the tuner stopped under it) starts a fresh sitting
     * from the clock instead of ending the run. The finally of a sitting stops the tuner under [NonCancellable], so
     * backgrounding never leaves picture, sound or an encode running. It does not close the tuner: the host does,
     * then releases the player (ADR-0016).
     *
     * A [resume] kept from before a screen stop (in memory only, never persisted) seeds the reporter with its watched
     * time, and the first sitting returns to its place, paused, when its channel is on air and the return rules keep it
     * ([returnTo]); otherwise the viewer joins live.
     */
    suspend fun run(
        commands: Flow<LiveCommand> = emptyFlow(),
        resume: Kept? = null,
    ) {
        val session = sessions.current.value
        if (session == null) {
            screen.value = LiveState.SignedOut
            return
        }
        val neighbours = Neighbours(session, tuner, schedule, clock)
        val requests = Channel<SitRequest>(Channel.CONFLATED)
        requests.trySend(SitRequest(null, null, resume?.place))
        // Its own scope and job, so it outlives every sitting (a flip cancels them) and run's own cancel: the final
        // Stopped is drained from that scope after run ends (finishReporting). Never a child of a sitting (R1).
        val reporterScope = CoroutineScope(currentCoroutineContext().minusKey(Job) + SupervisorJob())
        val reporter =
            server?.let {
                PlaybackReporter(
                    reporterScope,
                    it,
                    session,
                    clock,
                    reportingConfig.copy(pauseReportMax = timings.pauseReportMax),
                ) { line ->
                    report(TuneReport.Reported(line))
                }
            }
        reporting = reporter
        pendingResume = resume.also { heldSinceMs = it?.heldSinceMs }
        // Before any visit of this run, so the kept airing's watched time goes on.
        resume?.watched?.let { reporter?.seed(it) }
        try {
            coroutineScope {
                val flipper =
                    Flipper(schedule, clock, timings, screen, tuned, ::record, this, ::earlyLineup, ::cardLineup) {
                        send(requests, it.also { sent -> sent.direction?.let(neighbours::noteFlip) })
                    }
                refresher = flipper::refresh
                lineup = flipper::lineup
                follow(this, commands, flipper)
                followChanges(flipper, requests)
                try {
                    requests.receiveAsFlow().collectLatest { request ->
                        if (sit(session, request, neighbours, reporter)) throw RunEnded()
                    }
                } finally {
                    // Presses still waiting for a first sitting can never be acted on now.
                    flipper.abandonEarly()
                }
            }
        } catch (
            @Suppress("SwallowedException") e: RunEnded,
        ) {
            // The session ended: the sitting already said so on the screen.
        } finally {
            // A commit nobody started a sitting for is a flip that never resolved.
            logFlip(unstarted?.flip, "abandoned")
            unstarted = null
            refresher = {}
            lineup = { FlipOrder(emptyList()) }
            try {
                withContext(NonCancellable) { neighbours.release() }
            } finally {
                reporting = null
                finishReporting(reporter, reporterScope)
                screen.drop()
            }
        }
    }

    // Followed for the run's life: a lineup change builds flipping's order afresh, and the libraries going end the
    // sitting that plays (the next one waits for a library, spec 26).
    private fun CoroutineScope.followChanges(
        flipper: Flipper,
        requests: Channel<SitRequest>,
    ) {
        launch { followLineup { flipper.lineupChanged() } }
        launch { followLibrariesGone { send(requests, SitRequest(null, null)) } }
        launch { followOutputGone { send(requests, SitRequest(null, null)) } }
        launch { followKidsLock(kidsLock, { tuned.playing }) { send(requests, SitRequest(null, null)) } }
    }

    /**
     * Queues a commit's sitting; a commit still waiting for its sitting is replaced, and its flip is logged so. The
     * flip's direction is noted by the caller as it sends, so a replaced commit still moves it (#636).
     */
    private fun send(
        requests: Channel<SitRequest>,
        request: SitRequest,
    ) {
        logFlip(unstarted?.flip, "superseded")
        // A flip leaves the kept place behind: a stop during its snow keeps nothing from before it.
        pendingResume = null
        unstarted = request
        request.flip?.sentAt = clock.now()
        requests.trySend(request)
    }

    /** Ends [run] from inside its sitting without being mistaken for a fault ([sit] returns instead of throwing). */
    private class RunEnded : RuntimeException()

    private fun record(what: TuneReport) {
        if (what is TuneReport.Flip) flipLog = (flipLog + what).takeLast(timings.flipLogSize)
        report(what)
    }

    /**
     * One sitting for one [request]: choose the channel (the one the flip landed on, or as at start), tune and follow
     * it, and when it ends of itself, look again. Returns true when the session ended.
     */
    private suspend fun sit(
        session: Session,
        request: SitRequest,
        neighbours: Neighbours,
        reporter: PlaybackReporter?,
    ): Boolean {
        if (unstarted === request) unstarted = null
        if (request.flip != null) screen.handOver()
        var sitting: Sitting? = null
        var known: ChannelTag? = null
        // Only the first sitting of a request lands where it says; one after it chooses afresh.
        var landing: SitRequest? = request
        var flip = request.flip
        try {
            while (true) {
                try {
                    val (acct, first, place) = land(landing)
                    landing = null
                    val id = first.channel.id
                    known = first.tag()
                    tuned.moveTo(first.channel)
                    refresher()
                    rememberChannel(acct, id, first)
                    if (firstVisit) {
                        firstVisit = false
                        onFirstVisit()
                    }
                    val next = newSitting(session, first, flip, neighbours, reporter)
                    flip = null
                    // The sitting this one replaces takes no more presses: its inbox is closed with it.
                    sitting?.commands?.close()
                    sitting = next
                    current = next
                    val exit = next.follow(first, place)
                    if (exit == Exit.SignedOut) return true
                    closeFlip(next, null, "abandoned")
                    // Cancelled from outside is not an exit: it throws here, and the finally stops everything.
                    currentCoroutineContext().ensureActive()
                    next.release()
                    tuner.stop(session)
                    if (exit == Exit.Lost) {
                        landing = holdLostCard(first.channel, neighbours)
                    } else {
                        // The tuner was stopped under a live run (R24): re-anchor to the clock with a fresh sitting,
                        // under the snow of its tune. The pause only keeps a tuner that stays stopped from spinning
                        // this loop.
                        delay(timings.minSnow)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    closeFlip(sitting, flip, "abandoned")
                    flip = null
                    recoverFrom(e, session, sitting, known)
                }
            }
        } finally {
            // A newer commit waiting means this sitting was replaced; else the run is ending.
            closeFlip(sitting, flip, if (unstarted != null) "superseded" else "abandoned")
            sitting?.commands?.close()
            current = null
            withContext(NonCancellable) {
                sitting?.release()
                tuner.stop(session)
            }
        }
    }

    /**
     * Follows the viewer's [commands] in [scope], one at a time and in order: a transport press goes straight to the
     * sitting's inbox (ADR-0021, 9: not through the flipper), everything else to the flipper's handler (and the
     * overlays). Neither suspends, so a transport press never waits on anything that does, and a press queued behind a
     * flip sees the screen that flip left (the number up: dropped). A command that throws is dropped, as the flipper
     * drops its own.
     */
    private fun follow(
        scope: CoroutineScope,
        commands: Flow<LiveCommand>,
        flipper: Flipper,
    ) {
        scope.launch {
            commands.collect { command ->
                val op = transportOp(command)
                if (op != null) {
                    // A choice closes its picker (the overlays) as well as going to the sitting.
                    if (command is LiveCommand.Choose) flipper.guarded { overlays.handle(command, scope) }
                    flipper.guarded { routeTransport(op) }
                } else {
                    flipper.handle(command) { overlays.handle(it, scope) }
                }
            }
        }
    }

    /** The sitting's op for a transport press; null for any other command (the flipper's or an overlay's). */
    private fun transportOp(command: LiveCommand): TransportOp? =
        when (command) {
            LiveCommand.PlayPause -> TransportOp.Toggle
            LiveCommand.Play -> TransportOp.Play
            LiveCommand.Pause -> TransportOp.Pause
            is LiveCommand.Seek -> TransportOp.Step(command.direction, command.repeat, command.atMs)
            LiveCommand.SeekReleased -> TransportOp.StepReleased
            LiveCommand.GoLive -> TransportOp.GoLive
            LiveCommand.StartOver -> TransportOp.StartOver
            is LiveCommand.Choose -> TransportOp.Switch(command.selection)
            else -> null
        }

    /**
     * Hands a transport [op] to the running sitting's inbox, tagged with the sitting and the block whose picture is
     * up. Dropped, with a line, unless the picture plays: snow, a number being chosen and every card drop it.
     */
    private fun routeTransport(op: TransportOp) {
        val state = screen.flow.value
        val sitting = current
        val held = sitting?.heldBlockStartMs
        if (state !is LiveState.Watching || sitting == null || held == null) {
            report(TuneReport.PressDropped("transport-not-watching", state.javaClass.logName()))
            return
        }
        // Refused when the inbox is closed (the sitting is ending) or is another sitting's.
        if (!sitting.commands.offer(Tagged(sitting.sittingId, held, op))) {
            report(TuneReport.PressDropped("transport-refused", state.javaClass.logName()))
        }
    }

    /** The sitting on [first]'s channel, playing the look-ahead's handle if it is still for what is on. */
    private suspend fun newSitting(
        session: Session,
        first: ChannelOnAir,
        flip: FlipTiming?,
        neighbours: Neighbours,
        reporter: PlaybackReporter?,
    ): Sitting {
        val id = first.channel.id
        val lead = neighbours.take(id, first)
        val sittingId = ++sittings
        reporter?.sittingStarted(sittingId)
        return Sitting(
            session,
            id,
            schedule,
            tuner,
            clock,
            timings,
            screen,
            ::record,
            flip,
            lead,
            reporter,
            sittingId,
            SittingCommands(sittingId),
            memory,
            resumeSettled = { pendingResume = null },
            number = first.channel.number,
        ) { scope, picture ->
            lookAhead(scope, neighbours, first.channel, picture)
        }
    }

    /**
     * Each time the screen settles on a picture or a card: resolves the channels above and below beside it, and again
     * as their blocks end. Not while the viewer is moving the number (the press is about to commit, and a commit ends
     * these anyway); it looks again when the number is still. A look-ahead already running for this channel is kept.
     */
    private fun lookAhead(
        scope: CoroutineScope,
        neighbours: Neighbours,
        playing: ChannelAiring,
        picture: Boolean,
    ) {
        // Already looking ahead from this channel and this is a card (a picture, then its card): leave it be, it is the
        // same work, and what it warms is checked against the screen when it would warm. A picture starts it again, so
        // a picture after a card warms now (held handles are kept, nothing is resolved twice).
        val running = lookingAt == playing.id && looking?.isActive == true
        if (running && !picture) return
        looking?.cancel()
        lookingAt = playing.id
        looking =
            scope.launch {
                try {
                    neighbours.keepAround(
                        playing,
                        { screen.flow.value is LiveState.Watching },
                        lineup,
                        { screen.flow.value !is LiveState.Choosing },
                        { current?.behind?.isPaused == true },
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
                ) {
                    // No look-ahead is a slower flip, never a failed sitting.
                }
            }
    }

    /** Logs the flip a sitting (or the request not yet a sitting) still holds, once: it ended without resolving. */
    private fun closeFlip(
        sitting: Sitting?,
        flip: FlipTiming?,
        outcome: String,
    ) {
        val open = sitting?.flip ?: flip
        sitting?.flip = null
        logFlip(open, outcome)
    }

    /** Writes the line of a flip that ended without resolving, unless its line is already written. */
    private fun logFlip(
        timing: FlipTiming?,
        outcome: String,
    ) {
        if (timing != null && timing.claim()) record(timing.ended(outcome, clock.now()))
    }

    /**
     * An unexpected exception (a failed schedule or library read, say) must not end the screen: report its class name
     * (never its message, which may hold an id), put the card up with the channel if one was chosen (Stan stands by as
     * at a start when none was: no channel is off the air), stop what plays, and wait [LiveTimings.crashBackoff] so a
     * fault that repeats cannot spin. The loop then starts a fresh sitting from the clock. Only cancellation is ever
     * rethrown.
     */
    private suspend fun recoverFrom(
        error: Exception,
        session: Session,
        sitting: Sitting?,
        known: ChannelTag?,
    ) {
        report(TuneReport.Failed(error.javaClass.logName().ifEmpty { "Unknown" }))
        screen.value = known?.let { LiveState.Ident(null, it) } ?: LiveState.Starting
        withContext(NonCancellable) {
            try {
                sitting?.release()
                tuner.stop(session)
            } catch (
                @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
            ) {
                // The cleanup failed too; the fresh sitting stops the tuner again before it tunes.
            }
        }
        delay(timings.crashBackoff)
    }

    /**
     * Calls [changed] whenever the On channels' ids or numbers change after the first list is seen (a switch-off or a
     * renumber from the channels screen), so flipping builds its order afresh at once.
     */
    private suspend fun followLineup(changed: () -> Unit) {
        channels
            .activeChannels()
            .map { it.onLineup() }
            .distinctUntilChanged()
            .drop(1)
            .collect { changed() }
    }

    /**
     * The lineup list as the banner can use it before the day is built: the switched-on channels with a number, from
     * the first list that has any. See [EarlyPresses] for the anchor rule. Waits for an account and a lineup, so it
     * runs in a job of its own, never on the press collector.
     */
    private suspend fun earlyLineup(): EarlyLineup? {
        val account = library.activeAccount().filterNotNull().first()
        val airings = onAirings(account)
        val saved = lastChannel.load(account)
        return EarlyLineup(FlipOrder(airings), airings.firstOrNull { it.id == saved })
    }

    /** The lineup list as the channel card of a guide tune can use it: no last-channel read, no day built. */
    private suspend fun cardLineup(): FlipOrder = FlipOrder(onAirings(library.activeAccount().filterNotNull().first()))

    // A channel the planner switched on for a later boundary (`onSince` after now) is not on the air yet, so a flip
    // never lands on it. `onSince` is ahead only for such a channel, and then it is the next day start, so this is the
    // day build's rule (`ChannelSummary.onSince`).
    private suspend fun onAirings(account: LibraryAccount): List<ChannelAiring> =
        channels
            .channels(account)
            .map { list ->
                val now = clock.now()
                list.filter { it.state == ChannelStatus.On && it.number != null && it.onSince <= now }
            }.first { it.isNotEmpty() }
            .map { it.toEarlyAiring() }

    /** Where a sitting lands: the account, the channel with what is on it, and a kept place to return to on it. */
    private data class Landing(
        val account: LibraryAccount,
        val onAir: ChannelOnAir,
        val place: Place?,
    )

    /**
     * Where [request]'s sitting lands: the channel a flip landed on; else a kept place's channel when it is on air,
     * with the place; else the channel chosen as at start (and a kept place is dropped: the viewer joins live).
     */
    private suspend fun land(request: SitRequest?): Landing {
        // No libraries: nothing is tuned until one is chosen again, and then the channel is chosen afresh.
        val noLibraries = awaitLibraries()
        // No output: nothing is tuned until it is back, and then the channel is chosen afresh, as for a first start.
        val noOutput = awaitOutput()
        val asked = if (noLibraries || noOutput) null else request
        val kept = asked?.resume
        // A kept place goes with the first sitting of its run only: any other landing settles it.
        if (kept == null) pendingResume = null
        // A flip's sitting reads the active account afresh, as a sitting at start does; the one read when `run`
        // began is the fallback for a moment with none.
        asked?.first?.let {
            val acct = library.activeAccount().first() ?: checkNotNull(account)
            account = acct
            return Landing(acct, it, null)
        }
        val (acct, onAir) = kept?.let { onAirFor(it) } ?: awaitChannel()
        account = acct
        val place = kept?.takeIf { it.channel == onAir.channel.id && stillScheduled(it, onAir) }
        if (place == null) pendingResume = null
        return Landing(acct, onAir, place)
    }

    /**
     * True when [place]'s block can be had again: a program's block is still the one its channel airs in its slot, and
     * a stand-in piece is still one its dead block's stand-ins would lay (ADR-0017 4: they are deterministic). A lineup
     * built again, or stand-ins chosen otherwise, drop the place.
     */
    private suspend fun stillScheduled(
        place: Place,
        onAir: ChannelOnAir,
    ): Boolean {
        val block = place.block
        val standIn =
            block.airing as? Airing.StandIn ?: return scheduledAt(place, block.startMs, onAir)?.sameAs(block) == true
        val dead = scheduledAt(place, standIn.forBlockStartMs, onAir)
        val program = dead?.airing as? Airing.Program
        return dead != null && program != null &&
            schedule.standIns(place.channel, dead, setOf(program.itemId)).any { it.sameAs(block) }
    }

    /**
     * The block [place]'s channel airs from [startMs]: what is on now ([onAir]) when it started then, with no second
     * read; else, once the clock has passed the place's own block, the one looked up at [startMs]. Otherwise another
     * block holds the slot now: null (another lineup).
     */
    private suspend fun scheduledAt(
        place: Place,
        startMs: Long,
        onAir: ChannelOnAir,
    ): AiringBlock? =
        when {
            onAir.now.startMs == startMs -> {
                onAir.now
            }

            clock.now().toEpochMilliseconds() >= place.block.endMs -> {
                val at = Instant.fromEpochMilliseconds(startMs)
                schedule.onAir(place.channel, at, 0)?.now?.takeIf { it.startMs == startMs }
            }

            else -> {
                null
            }
        }

    /** A kept [place]'s channel with what is on it now, and the active account; null when it is not on air. */
    private suspend fun onAirFor(place: Place): Pair<LibraryAccount, ChannelOnAir>? {
        val acct = library.activeAccount().first() ?: return null
        return schedule.onAir(place.channel, clock.now(), Sitting.WINDOW)?.let { acct to it }
    }

    /**
     * While the selection is gone (spec 26), shows [LiveState.NoLibraries] and waits until it is not. True when it
     * waited: whatever the sitting was asked to land on is out of date then.
     */
    private suspend fun awaitLibraries(): Boolean {
        val choices = selection?.takeIf { it.value?.gone == true } ?: return false
        screen.value = LiveState.NoLibraries
        choices.first { it?.gone != true }
        return true
    }

    /**
     * Calls [gone] each time the selection goes from available to gone (spec 26): [run] then ends the sitting that
     * plays, and the next one waits for a library.
     */
    private suspend fun followLibrariesGone(gone: () -> Unit) {
        val choices = selection ?: return
        choices
            .map { it?.gone == true }
            .distinctUntilChanged()
            .drop(1)
            .collect { if (it) gone() }
    }

    /**
     * While the TV's output is gone (#423), shows [LiveState.Starting] and waits until it is back. True when it
     * waited: whatever the sitting was asked to land on is out of date then. The screen is the one a start shows, so
     * it needs no state of its own for a picture nobody can see.
     */
    private suspend fun awaitOutput(): Boolean {
        val present = output?.takeIf { !it.value } ?: return false
        screen.value = LiveState.Starting
        present.first { it }
        return true
    }

    /**
     * Calls [gone] each time the output goes from there to gone (#423): [run] then ends the sitting that plays, which
     * stops the tuner and ends its reporting, and the next one waits for the output.
     */
    private suspend fun followOutputGone(gone: () -> Unit) {
        val present = output ?: return
        // A state flow only emits a change, so every value after the first is a going or a coming back.
        present.drop(1).collect { if (!it) gone() }
    }

    /**
     * Waits for a channel on the air, choosing afresh at each change of the lineup, and every
     * [LiveTimings.noChannelsRecheck] while none airs (#1417). While none airs, it says why:
     * [LiveState.BuildingChannels] while the first lineup is still being built ([firstLineup], looked at only then,
     * choosing again at each change of it), and [LiveState.NoChannels] once it is settled, or once [FIRST_LINEUP_WAIT]
     * has passed since this wait began, so live TV never stands by for good.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun awaitChannel(): Pair<LibraryAccount, ChannelOnAir> {
        val lineup = firstLineupUntil(firstLineup, clock, clock.now() + FIRST_LINEUP_WAIT)
        return library
            .activeAccount()
            .flatMapLatest { account ->
                // No account is active until a library has been synced: nothing is on the air yet.
                if (account == null) {
                    screen.value = LiveState.NoChannels
                    emptyFlow()
                } else {
                    channels.channels(account).transformLatest {
                        val chosen = choose(account)
                        if (chosen != null) {
                            emit(account to chosen)
                        } else {
                            // A change of the lineup state, or a recheck tick (#1417: today's days can fill in with the
                            // channel list unchanged, and no port says so), looks again. Merged, so no lineup state is
                            // lost to a tick; a tick does not prime the saved item again.
                            var latest: FirstLineupState? = null
                            var first = true
                            merge(lineup.map(Look::Lineup), rechecks(timings.noChannelsRecheck).map { Look.Tick })
                                .collect { look ->
                                    val tick = look is Look.Tick
                                    if (look is Look.Lineup) latest = look.state
                                    // The first state is the one just chosen against: only a change looks again.
                                    val again = tick || !first
                                    if (!tick) first = false
                                    val now = if (again) choose(account, prime = !tick) else null
                                    val shown = latest
                                    if (now != null) {
                                        emit(account to now)
                                    } else if (shown != null) {
                                        screen.value = nothingOn(shown)
                                    }
                                }
                        }
                    }
                }
            }.first()
    }

    /**
     * What shows while no channel can be tuned: the off-the-air card while the hours of operation have the TV off the
     * air (#789, [KidsLockState.offAir]), else [noChannelState] for the first lineup's [lineup] state.
     */
    private suspend fun nothingOn(lineup: FirstLineupState): LiveState =
        if (kidsLock?.first()?.offAir == true) LiveState.Ident(upNext = null) else noChannelState(lineup)

    /**
     * Starts [item] loading on the player while this choose waits for the listings (#1215). One at a time; a failure
     * leaves the tune to load the item itself. The child is the run's, so leaving live TV cancels it.
     */
    private suspend fun primeSavedItem(item: ItemId?) {
        val session = sessions.current.value
        val context = currentCoroutineContext()
        val busy = item == null || openingPrime?.isActive == true
        if (busy || session == null || context[Job] == null) return
        // The caller's dispatcher, not a fresh one: the listings delay and this prepare share one clock.
        openingPrime =
            CoroutineScope(context).launch {
                try {
                    tuner.prime(session, item)
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
                ) {
                    // A prime that fails is an ordinary tune.
                }
            }
    }

    /**
     * Remembers [first]'s channel, and the item on it. A new channel is written before the sitting (the next start
     * needs it). The same channel with a new item is written off the cut, so a boundary does not wait on the file.
     */
    private suspend fun rememberChannel(
        account: LibraryAccount,
        id: ChannelId,
        first: ChannelOnAir,
    ) {
        val airingItem = (first.now.airing as? Airing.Program)?.itemId?.let { ItemId(it.value) }
        if (id != saved) {
            lastChannel.save(account, id, first.channel.number, airingItem)
            saved = id
            savedItem = airingItem
        } else if (airingItem != null && airingItem != savedItem) {
            savedItem = airingItem
            rememberItem(account, id, first.channel.number, airingItem)
        }
    }

    /** Writes [item] for [channel] without the caller waiting: a cut must not sit on the file. */
    private suspend fun rememberItem(
        account: LibraryAccount,
        channel: ChannelId,
        number: Int,
        item: ItemId,
    ) {
        val context = currentCoroutineContext()
        if (context[Job] == null) return
        CoroutineScope(context).launch { lastChannel.save(account, channel, number, item) }
    }

    /**
     * The saved channel, else the first of these with something on now (#375): the lowest-numbered unhidden channel
     * whose rating ceiling is the PG tier, then the lowest held to a ceiling below PG, then the lowest. Nobody has
     * chosen yet and anyone may be in the room, so little kids' channels are not preferred. While Kids Mode is on and
     * the saved channel is hidden (#789), the first allowed channel in number order instead: no neighbour, no group.
     */
    private suspend fun choose(
        account: LibraryAccount,
        prime: Boolean = true,
    ): ChannelOnAir? {
        val saved = lastChannel.load(account)
        val remembered = lastChannel.loadItem(account)
        savedItem = remembered
        if (prime) primeSavedItem(remembered)
        firstVisit = saved == null
        tuned.expect(saved)
        val locked = kidsLock?.first()?.enabled == true
        return schedule.firstOnAir(clock.now()) { visible ->
            if (locked && saved != null && visible.none { it.id == saved }) return@firstOnAir visible
            // A saved channel that has left the lineup (the viewer switched it off, say) lands on its neighbour first.
            val near = saved?.takeIf { s -> visible.none { it.id == s } }?.let { neighbourOfGone(account, it, visible) }
            // The sort is stable, so each group stays in number order.
            val rest = visible.filter { it.id != saved && it.id != near?.id }
            listOfNotNull(near) + visible.filter { it.id == saved } + rest.sortedBy { firstOpenGroup(it.ceilingRank) }
        }
    }

    /**
     * The `neighbourOf` answer for the channel [gone], among [unhidden], by the number the lineup still has for it,
     * else the number saved with it (it was deleted, or shelved without one). Null when neither is known (a save from
     * before the number was kept) or no other channel airs.
     */
    private suspend fun neighbourOfGone(
        account: LibraryAccount,
        gone: ChannelId,
        unhidden: List<ChannelAiring>,
    ): ChannelAiring? {
        val listed =
            channels
                .channels(account)
                .first()
                .firstOrNull { it.id == gone }
                ?.number
        val number = listed ?: lastChannel.loadNumber(account) ?: return null
        val id = unhidden.map { it.id to it.number }.neighbourOf(number)
        return unhidden.firstOrNull { it.id == id }
    }
}

/**
 * Calls [hidden] each time the Kids Mode [lock] changes so that it hides the channel [playing] (#789): the run then
 * chooses afresh, which lands on the first allowed channel. Returns at once with no lock.
 */
private suspend fun followKidsLock(
    lock: Flow<KidsLockState>?,
    playing: () -> ChannelAiring?,
    hidden: () -> Unit,
) {
    lock?.collect { state ->
        val now = playing()
        if (now != null && !state.allows(now.number, now.floor)) hidden()
    }
}

/** What shows while no channel can be tuned: Stan stands by while the first lineup is built, else no channels. */
private fun noChannelState(lineup: FirstLineupState): LiveState =
    when (lineup) {
        FirstLineupState.Building -> LiveState.BuildingChannels
        FirstLineupState.Settled -> LiveState.NoChannels
    }

// One tick each [every], the first after one [every] (the wait began with a choose), for as long as it is collected.
private fun rechecks(every: Duration): Flow<Unit> =
    flow {
        while (true) {
            delay(every)
            emit(Unit)
        }
    }

// What awaitChannel looks again at: a state of the first lineup, or a timed recheck.
private sealed interface Look {
    class Lineup(
        val state: FirstLineupState,
    ) : Look

    data object Tick : Look
}

// [firstLineup]'s state until [deadline], then settled: after it, no channel is no channels. The port is asked only
// when the flow is collected, that is only when no channel is on the air.
private fun firstLineupUntil(
    firstLineup: FirstLineup?,
    clock: Clock,
    deadline: Instant,
): Flow<FirstLineupState> {
    val states = flow { emitAll(firstLineup?.firstLineup() ?: flowOf(FirstLineupState.Settled)) }
    val over =
        flow {
            val left = deadline - clock.now()
            if (left.isPositive()) {
                emit(false)
                delay(left)
            }
            emit(true)
        }
    return combine(states, over) { state, late -> if (late) FirstLineupState.Settled else state }.distinctUntilChanged()
}

/** 0 for the PG tier, 1 for a ceiling below PG, 2 for a higher ceiling or none. */
private fun firstOpenGroup(ceilingRank: Int?): Int =
    when {
        ceilingRank == ChannelAiring.PG_TIER -> 0
        ceilingRank != null && ceilingRank < ChannelAiring.PG_TIER -> 1
        else -> 2
    }

/**
 * A lineup entry as the early lineup and the channel card use it before a day is built: the channel's own floor goes
 * with it, so Kids Mode decides on the channel and not on its number alone (#1108).
 */
internal fun ChannelSummary.toEarlyAiring(): ChannelAiring {
    val shown = checkNotNull(number)
    return ChannelAiring(id, shown, name, onSince, hidden = null, floor = floor)
}

/**
 * Ends reporting without waiting for it: the final Stopped is sent from the reporter's own scope, which outlives
 * this run, so leaving live TV never delays the host's teardown (the player's release, a sign-out). The drain is
 * bounded by closeAndJoin's limit, and the scope is cancelled after it.
 */
internal fun finishReporting(
    reporter: PlaybackReporter?,
    reporterScope: CoroutineScope,
) {
    if (reporter == null) {
        reporterScope.cancel()
        return
    }
    reporter.close()
    reporterScope.launch {
        reporter.closeAndJoin()
        reporterScope.cancel()
    }
}

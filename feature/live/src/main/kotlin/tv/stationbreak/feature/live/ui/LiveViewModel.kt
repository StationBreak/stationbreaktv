// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.view.SurfaceView
import androidx.lifecycle.ViewModel
import androidx.media3.common.text.Cue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LastChannelStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ProEntitlement
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.kids.KidsLockView
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.FirstLineup
import tv.stationbreak.core.domain.lineup.GuideOpening
import tv.stationbreak.core.domain.lineup.PlayingAiring
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.ondemand.OnDemandHandoff
import tv.stationbreak.core.domain.ondemand.OnDemandPlay
import tv.stationbreak.core.domain.selection.LibrarySelectionView
import tv.stationbreak.core.domain.tracks.TrackChoiceStore
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.logName
import tv.stationbreak.core.playback.PlaybackResolver
import tv.stationbreak.core.playback.TuneController
import tv.stationbreak.core.playback.VideoPlayer
import tv.stationbreak.core.playback.VideoPlayerFactory
import tv.stationbreak.core.playback.WarmConfig
import tv.stationbreak.core.playback.WarmSwitches
import tv.stationbreak.core.ui.chip.TitleChipPort
import tv.stationbreak.feature.live.DisplayOutput
import tv.stationbreak.feature.live.Kept
import tv.stationbreak.feature.live.LiveChannel
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveInfo
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.LiveTimings
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.RecentFlips
import tv.stationbreak.feature.live.Remembered
import tv.stationbreak.feature.live.TransportView
import tv.stationbreak.feature.live.TunePort
import tv.stationbreak.feature.live.TunePortAdapter
import tv.stationbreak.feature.live.TuneReport
import tv.stationbreak.feature.live.demand.OnDemand
import tv.stationbreak.feature.live.demand.OnDemandState
import tv.stationbreak.feature.live.demand.PlayNow
import tv.stationbreak.feature.live.demand.Refusal
import tv.stationbreak.feature.live.tag
import javax.inject.Inject
import kotlin.time.Clock

/** The logcat tag of the live channel's numbers: `SBLIVE tune ...`, `SBLIVE cut ...` and `SBLIVE sitting ...`. */
private const val LOG_TAG = "SBLIVE"

/**
 * Empties [commands] at the start of a sitting: a press from before the stop would flip a channel the viewer is no
 * longer looking at. Writes one `press dropped` line to [log] when there was any, with the count (#392).
 */
internal fun drainStalePresses(
    commands: Channel<LiveCommand>,
    state: String,
    noSession: Boolean,
    log: (String) -> Unit,
) {
    var drained = 0
    while (commands.tryReceive().isSuccess) drained++
    if (drained > 0) {
        val reason = if (noSession) "no-session" else "drained-at-sit"
        log(TuneReport.PressDropped(reason, state, drained).line())
    }
}

/**
 * A paused place kept across a screen stop, and when its untended pause began, on a monotonic clock that counts sleep
 * (`SystemClock.elapsedRealtime`, ms): in memory only. A stop while the place has not been played since it was given
 * back keeps the first [keptAtMs]: the hold measures one untended pause (ADR-0021 5).
 */
internal data class KeptPlace(
    val kept: Kept,
    val keptAtMs: Long,
) {
    /** True while the hold [holdMs] has not run out at [nowMs]; a monotonic clock that went back counts as run out. */
    fun heldAt(
        nowMs: Long,
        holdMs: Long,
    ): Boolean = (nowMs - keptAtMs) in 0..holdMs
}

/** How a sitting gets its tuner: over [VideoPlayer], for [Session]. A test swaps it for one that records. */
internal fun interface TunerFactory {
    fun create(
        player: VideoPlayer,
        session: Session,
    ): TunePort
}

/** The real tuner: a [TuneController] over the player, behind the [TunePort] seam. */
internal class ControllerTunerFactory
    @Inject
    constructor(
        private val resolver: PlaybackResolver,
        private val server: MediaServer,
        // The same instances the player was built with (app DI), so both agree on whether warming is on.
        private val warm: WarmConfig,
        private val warmSwitches: WarmSwitches,
        private val trackChoices: TrackChoiceStore,
    ) : TunerFactory {
        override fun create(
            player: VideoPlayer,
            session: Session,
        ): TunePort =
            TunePortAdapter(
                TuneController(
                    resolver,
                    server,
                    player,
                    warm = warm,
                    warmSwitches = warmSwitches,
                    onStopFailed = { Log.i(LOG_TAG, TuneReport.EncodeStopFailed(it).line()) },
                    clock = SystemClock::elapsedRealtime,
                ),
                keep = { who, what -> keepChoice(trackChoices, LibraryAccount(who.server.id, who.userId), what) },
                // What the viewer chose before, for this account on this device (never from the server).
                preferences = { trackChoices.preferences(LibraryAccount(it.server.id, it.userId)) },
                // The version the viewer chose for an item, played again while the item still offers it (#630).
                version = { who, item -> trackChoices.version(LibraryAccount(who.server.id, who.userId), item) },
            )
    }

/**
 * Supplies the live screen's collaborators and holds what it shows. It does NOT own the player: the player lives for
 * one STARTED period of the screen ([sit]), so backgrounding or standby stops everything at once and returning starts a
 * fresh sitting that re-anchors to the clock (review of spec 14: one player at a time, none kept while stopped). Only
 * a paused place ([KeptPlace], in memory only) is kept across a stop, for `LiveTimings.pauseHoldMax` (ADR-0021 5).
 */
@Suppress("LongParameterList", "TooManyFunctions") // The machine's ports one for one; a function per screen ask.
@HiltViewModel
internal class LiveViewModel
    @Inject
    constructor(
        private val schedule: ScheduleSource,
        private val lastChannel: LastChannelStore,
        private val sessions: SessionRepository,
        private val library: LibraryRepository,
        private val channels: ChannelRepository,
        private val clock: Clock,
        private val controllers: ControllerTunerFactory,
        private val players: VideoPlayerFactory,
        private val server: MediaServer,
        private val details: ProgramDetailsCache,
        // The live screen's tunables, with the device's own key-repeat timeout (the app builds them).
        private val timings: LiveTimings,
        // The stored library selection: while it is gone, nothing plays (spec 26).
        private val choices: LibrarySelectionView,
        // Whether the TV's output is there: while it is not, nothing is tuned or reported (#423).
        private val display: DisplayOutput,
        // Whether the first lineup is still being built: Stan stands by then, not the no-channels card.
        private val firstLineup: FirstLineup,
        // Kids Mode or the hours (#789): the schedule and lineup already hide what it hides; live follows it.
        private val kidsLock: KidsLockView,
        // Whether Pro is unlocked: the CRT look (#92) is Pro, and a lapsed Pro stops drawing it.
        private val entitlement: ProEntitlement,
        // The hide and age-gate chip (#991): what Select over the program info opens. A test leaves it off.
        val chip: TitleChipPort = TitleChipPort.None,
        // Where the screen that lists the recent flips (#553) finds the running channel's log.
        private val recent: RecentFlips = RecentFlips(),
        // What the On Demand browse asked to play (#1920); a test leaves it unused.
        private val handoff: OnDemandHandoff = OnDemandHandoff(),
    ) : ViewModel() {
        private val shown = MutableStateFlow<LiveState>(LiveState.Starting)
        val state: StateFlow<LiveState> = shown.asStateFlow()

        /**
         * Whether Family Mode is on, which shuts what edits the lineup, the chip (#991) among it, as the guide's Title
         * entry is shut. The screen reads it as on until it has been read.
         */
        val lineupLocked: Flow<Boolean> = kidsLock.state.map { it.enabled }

        /** Whether Pro is unlocked, read at each draw so a purchase or a refund reaches a screen already open. */
        val pro: StateFlow<Boolean> get() = entitlement.pro

        private val shownPlaying = MutableStateFlow<ChannelId?>(null)

        /** The channel tuned last, which a channel's own 4:3 frame follows (#92); null before the first tune. */
        val playing: StateFlow<ChannelId?> = shownPlaying.asStateFlow()

        private val shownInfo = MutableStateFlow<LiveInfo?>(null)

        /** The program info overlay (spec 17), while one is open. */
        val info: StateFlow<LiveInfo?> = shownInfo.asStateFlow()

        private val shownLabel = MutableStateFlow<PictureLabel?>(null)

        /** What the label on the guide's picture says (#722); null until a channel is named. */
        val pictureLabel: StateFlow<PictureLabel?> = shownLabel.asStateFlow()

        private val shownTransport = MutableStateFlow<TransportView?>(null)

        /** The transport while the viewer is behind or paused; null while live (spec 20). */
        val transport: StateFlow<TransportView?> = shownTransport.asStateFlow()

        private val shownAspect = MutableStateFlow<Float?>(null)

        /**
         * The picture's shape (width over height) as the current period's player reports it; null until a size is
         * known. Kept across flips, a stop and the next sitting's player until a new size arrives, so the surface is
         * never stretched in between.
         */
        val videoAspect: StateFlow<Float?> = shownAspect.asStateFlow()

        private val shownCues = MutableStateFlow<List<Cue>>(emptyList())

        /** The caption cues the current period's player is showing (empty when none); empty when no sitting runs. */
        val cues: StateFlow<List<Cue>> = shownCues.asStateFlow()

        private val guide = GuideSwitch()

        /**
         * The program guide (spec 17) is open over the picture. Closed as soon as the screen is paused (it leaves the
         * foreground: the screen closes it), and again when the screen stops, should the pause have been missed.
         */
        val guideOpen: StateFlow<Boolean> = guide.shown

        /** How long a held flip key may go without a down or repeat before its release is taken as lost (#447). */
        val heldStaleAfterMs: Long get() = timings.flipReleaseFallback.inWholeMilliseconds

        /** The channel that was playing when the guide last opened: the guide opens with focus on it. */
        val guideChannel: ChannelId? get() = guide.channel

        /** The item that was playing on [guideChannel] when the guide last opened, with its real start and end. */
        val guidePlaying: PlayingAiring? get() = guide.playing

        /** True when the guide's last opening is the first visit's (#94). */
        val guideFirstVisit: Boolean get() = guide.firstVisit

        /**
         * When the guide last opened, in `System.nanoTime` units: each opening's own, for the guide's open-time
         * measurement and so each opening is a fresh guide session.
         */
        val guideOpenedAt: StateFlow<Long> = guide.openedAt

        // The running sitting's machine, while there is one: the guide asks it which channel is playing.
        @Volatile
        private var live: LiveChannel? = null

        // The running sitting's player and machine, while there is one: [leave] ends them at once.
        @Volatile
        private var period: LivePeriod? = null

        // Here, not in the composition, because the ViewModel outlives it; drained at the start of each sitting.
        private val commands = Channel<LiveCommand>(Channel.UNLIMITED)

        // Runs the live channel, and On Demand (#1920) in its place while it plays.
        private val demandHost = DemandHost(commands)

        /** Where On Demand is; [OnDemandState.Off] while the live channel plays. */
        val onDemand: StateFlow<OnDemandState> get() = demandHost.state

        /** Why a [playOnDemand] did not start, once each: Pro, Family Mode or signed out. */
        val onDemandRefusals: SharedFlow<Refusal> get() = demandHost.refusals

        private val aboutDemand = MutableStateFlow<DemandAbout?>(null)

        /** What the On Demand banner says of the item (#1920): its name, then its year and channel. */
        val demandAbout: StateFlow<DemandAbout?> = aboutDemand.asStateFlow()

        /** Plays [request] in On Demand over the live channel, which ends until [leaveOnDemand] or a `Tune`. */
        fun playOnDemand(request: PlayNow) = demandHost.play(request)

        /** Leaves On Demand, saving the resume point; the live channel returns on the channel it left. */
        fun leaveOnDemand() = demandHost.leave()

        // The paused place the last screen stop kept (ADR-0021 5): taken once by the next sitting within
        // pauseHoldMax, measured on the monotonic clock. Never persisted, so it is gone with the process. Main thread
        // only.
        private var kept: KeptPlace? = null

        /** Opens the guide over the channel playing now; [atNanos] is when its key arrived (`System.nanoTime`). */
        fun openGuide(atNanos: Long) {
            guide.open(atNanos, live?.playingChannel, live?.playingAiring)
            // Queued behind the presses before it, so an Info key the machine has not reached yet is closed too.
            send(LiveCommand.CloseInfo)
        }

        // The first visit's guide (#94): over the channel just tuned, with the welcome note.
        private fun openFirstVisitGuide() {
            guide.open(System.nanoTime(), live?.playingChannel, live?.playingAiring, firstVisit = true)
        }

        /** The clock now (epoch ms), the one the transport view's times are in: the strip reads it. */
        fun nowMs(): Long = clock.now().toEpochMilliseconds()

        fun closeGuide() {
            guide.close()
        }

        /**
         * What is up over the picture now, for the key that has just arrived. Read from these flows, not from the last
         * composition: the guide flag is set by the key that opened it, at once, and the overlays are the machine's
         * latest. A command still in the queue is not in them yet, which errs towards doing less: a Back right behind
         * a Back that is closing an overlay closes again (a no-op) rather than opening the guide or leaving.
         */
        fun overlayUpNow(): OverlayUp = overlayUpOf(state.value, info.value, guideOpen.value, transport.value)

        /** A key press, in order. Presses made while the screen was stopped are dropped by the next [sit]. */
        fun send(command: LiveCommand) {
            if (commands.trySend(command).isFailure) Log.i(LOG_TAG, "press dropped reason=send-failed")
        }

        /**
         * The screen is leaving the foreground (#431): stops and releases the running sitting's player, ends its
         * reporting and cancels it, at once, on the caller's thread ([LivePeriod.leave]). The tuner's close follows as
         * the sitting unwinds. The slot is cleared at once, not when that teardown ends, so a second leave meanwhile
         * finds nothing to leave. Nothing when no sitting runs; a second call does nothing.
         */
        fun leave() {
            val running = period ?: return
            if (running.leave() && period === running) {
                period = null
                // No sitting, no transport: a paused place must not make Select play or Left and Right seek nothing.
                shownTransport.value = null
            }
        }

        /**
         * One STARTED period: makes the player, shows it on [surface], runs the live channel, and on the way out
         * closes the tuner, then detaches and releases the player. When the session ends that is the order
         * (ADR-0016, 5); when the screen leaves, [leave] has already stopped, detached and released the player, and the
         * close only ends the server's encode. Returns when the session ends or the screen left ([leave]); otherwise
         * runs until cancelled. The guide closes with it, so live TV comes back from Home or standby on the picture.
         */
        suspend fun sit(
            context: Context,
            surface: SurfaceView,
            tuners: TunerFactory = controllers,
        ) {
            val elapsed = SystemClock::elapsedRealtime
            sit({ players.create(context, elapsed) }, surface, tuners, elapsed, ContextTrimHost(context)) {
                Log.i(LOG_TAG, it)
            }
        }

        /**
         * [sit] with its Android parts passed in, so a JVM test can run a sitting: [makePlayer] makes the period's
         * player, [surface] is what it shows on (null: none), [elapsedMs] is the monotonic clock the pause hold is
         * measured on and [log] takes the logcat lines.
         */
        internal suspend fun sit(
            makePlayer: () -> VideoPlayer,
            surface: SurfaceView?,
            tuners: TunerFactory,
            elapsedMs: () -> Long,
            trimHost: TrimHost = TrimHost.None,
            log: (String) -> Unit,
        ) = guide.whileSitting { sitting(makePlayer, surface, tuners, elapsedMs, trimHost, log) }

        @Suppress("SwallowedException") // The period's own cancel ends it; a cancel of the caller is rethrown.
        private suspend fun sitting(
            makePlayer: () -> VideoPlayer,
            surface: SurfaceView?,
            tuners: TunerFactory,
            elapsedMs: () -> Long,
            trimHost: TrimHost,
            log: (String) -> Unit,
        ) {
            // Once only: within the hold the next run returns to the place, paused; past it the viewer joins live,
            // playing (the place is dropped).
            val resume = kept?.takeIf { it.heldAt(elapsedMs(), timings.pauseHoldMax.inWholeMilliseconds) }
            kept = null
            val before = shown.value.javaClass.logName()
            shown.value = LiveState.Starting
            shownInfo.value = null
            shownLabel.value = null
            shownTransport.value = null
            val session = sessions.current.value
            drainStalePresses(commands, before, session == null, log)
            if (session == null) {
                shown.value = LiveState.SignedOut
                return
            }
            var ended = false
            try {
                // Its own scope, so a leave cancels this period and never the caller's job.
                coroutineScope {
                    val given = resume?.let { it.kept.copy(heldSinceMs = it.keptAtMs) }
                    val running =
                        LivePeriod(makePlayer(), coroutineContext.job, given, trimHost) { place ->
                            // A place never played since it was given back carries the pause's start (#526).
                            kept = place?.let { KeptPlace(it, it.heldSinceMs ?: elapsedMs()) }
                        }
                    ended = period(running, session, surface, tuners, log, given)
                }
            } catch (e: CancellationException) {
                // The leave cancelled the period: the sitting is over and the caller carries on. A cancel of the caller
                // itself goes on up.
                currentCoroutineContext().ensureActive()
                return
            }
            // As everywhere else, the rejected session and its account's cached library go together; only then does
            // the screen learn it, because it navigates away at once and a cancelled sitting would skip the cleanup.
            if (ended) {
                publishAfterCleanup(
                    { sessions.onServerError(MediaServerError.SessionExpired(), session) },
                    { shown.value = LiveState.SignedOut },
                )
            }
        }

        // What the browse asks for is played over the channel, and its banner told of the item.
        private suspend fun CoroutineScope.followHandoff() {
            var lookup: Job? = null
            handoff.requests.collect {
                // A second pick must not be overwritten by the first one's slower lookup.
                lookup?.cancel()
                aboutDemand.value = DemandAbout(it.title, null, null)
                lookup = launch { aboutDemand.value = aboutOf(it) }
                demandHost.play(it.toPlayNow())
            }
        }

        // The year and the channel a chosen item points back to, for its banner; what cannot be read is left out.
        private suspend fun aboutOf(play: OnDemandPlay): DemandAbout {
            val year =
                runCatching { details.details(CanonicalId.parse(play.item.value))?.year }
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()
            val channel =
                play.channel?.let { id -> schedule.onAir(id, clock.now(), 1)?.tag() }
            return DemandAbout(play.title, year, channel)
        }

        // Family Mode (the Kids lock or a parent's hours) shuts On Demand, as it shuts what edits the lineup.
        private fun onDemandOf(
            scope: CoroutineScope,
            port: TunePort,
        ) = OnDemand(
            scope,
            port,
            sessions,
            schedule,
            entitlement,
            { if (kidsLock.state.first().enabled) Refusal.NotAllowed else null },
            clock,
            server,
            timings,
        )

        /** The live channel of one period, tuning through [port]. */
        private fun liveChannel(
            port: TunePort,
            log: (String) -> Unit,
        ): LiveChannel =
            LiveChannel(
                schedule,
                port,
                lastChannel,
                sessions,
                library,
                channels,
                clock,
                timings = timings,
                // The measurements are numbers and fixed names only (TuneReport), so they may go to logcat.
                report = { log(it.line()) },
                server = server,
                details = details,
                selection = choices.selection,
                output = display.present,
                firstLineup = firstLineup,
                kidsLock = kidsLock.state,
                onFirstVisit = ::openFirstVisitGuide,
            )

        /** Runs [running]'s live channel until the session ends (true) or it is cancelled, then tears it down. */
        @Suppress("LongParameterList") // The period, its session, the sitting's Android parts and a kept place.
        private suspend fun period(
            running: LivePeriod,
            session: Session,
            surface: SurfaceView?,
            tuners: TunerFactory,
            log: (String) -> Unit,
            resume: Kept?,
        ): Boolean {
            period = running
            val player = running.player
            var tuner: TunePort? = null
            var ended = false
            try {
                player.attach(surface)
                val port = tuners.create(player, session).also { tuner = it }
                val machine =
                    liveChannel(port, log).also {
                        live = it
                        recent.running(it)
                        running.machine = it
                    }
                coroutineScope {
                    // SignedOut is held back: the screen must not navigate away before the session is cleared.
                    val mirror =
                        launch {
                            machine.state.collect {
                                if (it != LiveState.SignedOut) shown.value = it
                                shownPlaying.value = machine.playingChannel
                            }
                        }
                    val infoMirror = launch { machine.info.collect { shownInfo.value = it } }
                    val labelMirror = launch { machine.pictureLabel.collect { shownLabel.value = it } }
                    val transportMirror = launch { machine.transport.collect { shownTransport.value = it } }
                    // The real player never returns to null (it keeps the last shape); the filter is for fakes.
                    val aspectMirror =
                        launch { player.videoAspect.collect { size -> if (size != null) shownAspect.value = size } }
                    val cuesMirror = launch { player.cues.collect { shownCues.value = it } }
                    val asks = launch { followHandoff() }
                    demandHost.run(machine, { scope -> onDemandOf(scope, port) }, resume)
                    asks.cancel()
                    // run() returns only when the session ended.
                    cuesMirror.cancel()
                    mirror.cancel()
                    infoMirror.cancel()
                    labelMirror.cancel()
                    transportMirror.cancel()
                    aspectMirror.cancel()
                }
                ended = machine.state.value == LiveState.SignedOut
                if (!ended) shown.value = machine.state.value
            } finally {
                // A newer sitting may already have taken these slots.
                if (live === running.machine) {
                    live = null
                    recent.running(null)
                    shownCues.value = emptyList()
                }
                // A sitting started after this one was cancelled may already have taken the slot.
                if (period === running) period = null
                withContext(NonCancellable) {
                    tuner?.close(session)
                    player.attach(null)
                    player.release()
                }
            }
            return ended
        }
    }

/** Runs [cleanup] to its end, even if the caller is cancelled, and only then calls [publish]. */
internal suspend fun publishAfterCleanup(
    cleanup: suspend () -> Unit,
    publish: () -> Unit,
) = withContext(NonCancellable) {
    cleanup()
    publish()
}

/** Keeps a viewer's [what] in [store] for [account]; the store never throws, so a failed save is only not kept. */
private suspend fun keepChoice(
    store: TrackChoiceStore,
    account: LibraryAccount,
    what: Remembered,
) {
    when (what) {
        is Remembered.AudioLanguage -> store.saveAudioLanguage(account, what.language)
        is Remembered.Subtitles -> store.saveSubtitles(account, what.preference)
        is Remembered.Version -> store.saveVersion(account, what.item, what.source)
    }
}

/** What the guide is handed for its opening at [openedAt]: channel, airing, first-visit flag. */
internal fun LiveViewModel.guideOpening(at: Long) = GuideOpening(guideChannel, guidePlaying, at, guideFirstVisit)

private fun OnDemandPlay.toPlayNow() = PlayNow(item, channel, from)

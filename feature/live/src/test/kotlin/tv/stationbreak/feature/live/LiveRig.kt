// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemoryLastChannelStore
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.LastChannelStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.KidsLockedChannelRepository
import tv.stationbreak.core.domain.kids.KidsLockedScheduleSource
import tv.stationbreak.core.domain.kids.NO_FLOOR
import tv.stationbreak.core.domain.lineup.ChannelKind
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.ChannelStatus
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.FakeFirstLineup
import tv.stationbreak.core.domain.lineup.FakeSchedule
import tv.stationbreak.core.domain.lineup.PlayKey
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.selection.FakeLibraryChoices
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.playback.PlayControl
import tv.stationbreak.core.playback.PlaybackEnd
import tv.stationbreak.core.playback.PlayerEvent
import tv.stationbreak.core.playback.TrackChoice
import tv.stationbreak.core.playback.TrackSwitch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** One thing the machine asked the port to do, and when (milliseconds since the test began). */
sealed interface Call {
    val at: Long

    data class Tune(
        val item: ItemId,
        val start: Duration,
        override val at: Long,
        val choice: TrackChoice? = null,
    ) : Call

    data class Prime(
        val item: ItemId,
        override val at: Long,
    ) : Call

    data class PreResolve(
        val item: ItemId,
        val start: Duration,
        override val at: Long,
    ) : Call

    data class TuneHandle(
        val item: ItemId,
        val start: Duration,
        override val at: Long,
    ) : Call

    data class Discard(
        val item: ItemId,
        override val at: Long,
    ) : Call

    data class Warm(
        val item: ItemId,
        override val at: Long,
    ) : Call

    data class Stop(
        override val at: Long,
    ) : Call

    data class Close(
        override val at: Long,
    ) : Call
}

private class Prepared(
    val item: ItemId,
    val start: Duration,
    val id: Int,
)

/** A [TunePort] that records its calls and answers from a script per item (default: plays, never ends). */
class FakeTune(
    private val now: () -> Long,
) : TunePort {
    val calls = mutableListOf<Call>()
    val scripts = mutableMapOf<ItemId, ArrayDeque<suspend () -> TuneOutcome>>()

    /** How long each [stop] takes on the virtual clock (a slow player). */
    var stopDelayMs = 0L
    var preResolveResult: (ItemId) -> Boolean = { true }

    /** What [warmNext] answers for an item (false: a transcode handle, nothing to warm). */
    var warmResult: (ItemId) -> Boolean = { true }

    /** How long each [preResolve] takes on the virtual clock (a slow server resolve); cancellable. */
    var preResolveDelayMs = 0L

    /** What became of each handle made, by the order it was made in: `tune` or `discard`, in order. */
    val handleFates = linkedMapOf<Int, MutableList<String>>()

    /** What every play tells the reporter about its route (null: nothing, so nothing is reported). */
    var reportFacts: ReportFacts? = null

    /** Where a [FakePlayControl] runs its delayed seek ends; the rig sets it to the test's background scope. */
    var controlScope: CoroutineScope? = null

    /** Each play's transport handle, with the item it plays, in tune order (a script's own control is not here). */
    val controls = mutableListOf<Pair<ItemId, FakePlayControl>>()

    /** The transport handle of the last play the port answered. */
    val lastControl: FakePlayControl? get() = controls.lastOrNull()?.second

    /** The transport handle of the last play of [item]. */
    fun controlOf(item: ItemId): FakePlayControl? = controls.lastOrNull { it.first == item }?.second

    fun script(
        item: ItemId,
        vararg steps: suspend () -> TuneOutcome,
    ) {
        scripts.getOrPut(item) { ArrayDeque() }.addAll(steps)
    }

    /** A play that ends [after] from the moment the tune is answered (not from when someone starts collecting). */
    fun playsThenEnds(
        after: Duration,
        end: PlaybackEnd,
    ): suspend () -> TuneOutcome =
        {
            val due = now() + after.inWholeMilliseconds
            plays(
                flow {
                    delay(due - now())
                    emit(end)
                },
            )
        }

    /** The scripted outcome; a play gets the rig's report facts and, unless it has its own, a [FakePlayControl]. */
    private suspend fun outcomeFor(
        item: ItemId,
        start: Duration,
    ): TuneOutcome {
        val outcome = scripts[item]?.removeFirstOrNull()?.invoke() ?: plays()
        if (outcome !is TuneOutcome.Playing) return outcome
        val control =
            if (outcome.control == PlayControl.None) {
                FakePlayControl(now, start.inWholeMilliseconds, controlScope).also { controls += item to it }
            } else {
                outcome.control
            }
        return outcome.copy(control = control, report = outcome.report ?: reportFacts)
    }

    override suspend fun prime(
        session: Session,
        item: ItemId,
    ) {
        calls += Call.Prime(item, now())
    }

    override suspend fun tune(
        session: Session,
        item: ItemId,
        start: Duration,
        choice: TrackChoice?,
    ): TuneOutcome {
        calls += Call.Tune(item, start, now(), choice)
        return outcomeFor(item, start)
    }

    override suspend fun preResolve(
        session: Session,
        item: ItemId,
        start: Duration,
    ): NextHandle? {
        calls += Call.PreResolve(item, start, now())
        delay(preResolveDelayMs)
        if (!preResolveResult(item)) return null
        val id = handleFates.size
        handleFates[id] = mutableListOf()
        return NextHandle(Prepared(item, start, id))
    }

    override suspend fun tune(
        session: Session,
        next: NextHandle,
        start: Duration?,
        choice: TrackChoice?,
    ): TuneOutcome {
        val p = next.token as Prepared
        handleFates.getValue(p.id) += "tune"
        calls += Call.TuneHandle(p.item, start ?: p.start, now())
        return outcomeFor(p.item, start ?: p.start)
    }

    override suspend fun discard(
        session: Session,
        next: NextHandle,
    ) {
        val p = next.token as Prepared
        handleFates.getValue(p.id) += "discard"
        calls += Call.Discard(p.item, now())
    }

    override fun warmNext(
        session: Session,
        next: NextHandle,
    ): Boolean {
        val p = next.token as Prepared
        calls += Call.Warm(p.item, now())
        return warmResult(p.item)
    }

    override suspend fun stop(session: Session) {
        calls += Call.Stop(now())
        delay(stopDelayMs)
    }

    override suspend fun close(session: Session) {
        calls += Call.Close(now())
    }

    /** What the viewer's choices left for the next programmes, in the order they were kept. */
    val remembered = mutableListOf<Remembered>()

    override suspend fun remember(
        session: Session,
        what: Remembered,
    ) {
        remembered += what
    }

    companion object {
        fun plays(
            end: Flow<PlaybackEnd> = flow { awaitCancellation() },
            timings: TuneTimings = TuneTimings(),
            control: PlayControl = PlayControl.None,
        ): TuneOutcome = TuneOutcome.Playing(end, control, timings)

        /** A tune that takes [wait] to show a picture, with the [timings] the controller would have measured. */
        fun playsAfter(
            wait: Duration,
            timings: TuneTimings = TuneTimings(firstFrameMs = wait.inWholeMilliseconds),
        ): suspend () -> TuneOutcome =
            {
                delay(wait)
                plays(timings = timings)
            }

        fun dead(timedOut: Boolean = false): suspend () -> TuneOutcome = { TuneOutcome.Dead(timedOut) }

        fun deadAfter(
            wait: Duration,
            timedOut: Boolean = false,
        ): suspend () -> TuneOutcome =
            {
                delay(wait)
                TuneOutcome.Dead(timedOut)
            }

        fun playing(): suspend () -> TuneOutcome = { plays() }
    }
}

/**
 * A [PlayControl] on the virtual clock [now]: the position starts at [startMs] and moves with the clock (at [rate])
 * while playing. It records its calls (`pause`, `resume`, `seek:<ms>`) and sends the events a player would.
 */
class FakePlayControl(
    private val now: () -> Long,
    startMs: Long,
    private val scope: CoroutineScope? = null,
) : PlayControl {
    override val generation: Long = 1L
    val calls = mutableListOf<String>()

    /** When true, [position] answers null (the play is no longer on the player) and events carry no position. */
    var positionUnknown = false
    var seekableValue = true

    /** How long a seek takes to be done; 0 sends `SeekDone` at once. A delay needs the control's scope. */
    var seekDelayMs = 0L

    /** A `SeekDone` at this position left over from an earlier seek, sent (once) just before the next seek's events. */
    var staleDoneMs: Long? = null

    /** When true, a seek is folded into one already pending: no `Seeking`, only its `SeekDone`. */
    var coalesces = false

    /** When true, a seek never lands: no `SeekDone` comes for it. */
    var dropsSeekDone = false

    /** How long the next [position] read suspends (once), as a read on the player's looper can; 0: at once. */
    var nextPositionDelayMs = 0L

    override val events = MutableSharedFlow<PlayerEvent>(extraBufferCapacity = 64)

    private var baseMs = startMs
    private var sinceMs = now()
    private var playing = true

    /** How fast the media runs against the clock while playing (1.0: real time). */
    var rate: Double = 1.0
        set(value) {
            rebase()
            field = value
        }

    /** The true media position now. */
    fun positionMs(): Long = if (playing) baseMs + ((now() - sinceMs) * rate).toLong() else baseMs

    private fun rebase() {
        baseMs = positionMs()
        sinceMs = now()
    }

    private fun known(ms: Long) = if (positionUnknown) PlayerEvent.NOT_KNOWN else ms

    override fun pause() {
        calls += "pause"
        if (!playing) return
        rebase()
        playing = false
        events.tryEmit(PlayerEvent.Paused(generation, now(), known(baseMs)))
    }

    override fun resume() {
        calls += "resume"
        if (playing) return
        rebase()
        playing = true
        events.tryEmit(PlayerEvent.Resumed(generation, now()))
        events.tryEmit(PlayerEvent.Playing(now(), baseMs.milliseconds, generation))
    }

    override fun seekTo(position: Duration) {
        val from = positionMs()
        val to = position.inWholeMilliseconds
        calls += "seek:$to"
        baseMs = to
        sinceMs = now()
        staleDoneMs?.let { events.tryEmit(PlayerEvent.SeekDone(generation, now(), known(it))) }
        staleDoneMs = null
        if (!coalesces) events.tryEmit(PlayerEvent.Seeking(generation, now(), from, to))
        val delayed = scope
        if (dropsSeekDone) return
        if (seekDelayMs <= 0 || delayed == null) {
            events.tryEmit(PlayerEvent.SeekDone(generation, now(), known(to)))
        } else {
            delayed.launch {
                delay(seekDelayMs)
                events.emit(PlayerEvent.SeekDone(generation, now(), known(to)))
            }
        }
    }

    /** How many times [position] was read. */
    var positionReads = 0
        private set

    override suspend fun position(): Duration? {
        val wait = nextPositionDelayMs
        nextPositionDelayMs = 0
        if (wait > 0) delay(wait)
        positionReads++
        return if (positionUnknown) null else positionMs().milliseconds
    }

    override fun seekable(): Boolean = seekableValue

    /** What [switchTracks] answers: true when the player took the switch, false when it could not (then a retune). */
    var switchTaken = true

    /** Every in-place switch asked for, in order. */
    val switches = mutableListOf<TrackSwitch>()

    override suspend fun switchTracks(switch: TrackSwitch): Boolean {
        calls += "switch"
        switches += switch
        return switchTaken
    }
}

class CountingLastChannel(
    private val inner: InMemoryLastChannelStore = InMemoryLastChannelStore(),
) : LastChannelStore {
    var saves = 0

    /** How long each save takes on the virtual clock. */
    var saveDelayMs = 0L

    override suspend fun load(account: LibraryAccount): ChannelId? = inner.load(account)

    override suspend fun loadNumber(account: LibraryAccount): Int? = inner.loadNumber(account)

    override suspend fun loadItem(account: LibraryAccount): ItemId? = inner.loadItem(account)

    override suspend fun save(
        account: LibraryAccount,
        channel: ChannelId,
        number: Int?,
        item: ItemId?,
    ): Boolean {
        kotlinx.coroutines.delay(saveDelayMs)
        saves++
        return inner.save(account, channel, number, item)
    }
}

class FakeChannels : ChannelRepository {
    val flow = MutableStateFlow<List<ChannelSummary>>(emptyList())

    override fun channels(account: LibraryAccount): Flow<List<ChannelSummary>> = flow

    override fun activeChannels(): Flow<List<ChannelSummary>> = flow

    /** Channels switched on for a later boundary: their `onSince`, a time ahead. */
    val startsAt = mutableMapOf<ChannelId, Long>()

    /** Channels that are in the lineup list but not On (switched off, hidden, shelved), with the number they have. */
    val notOn = mutableMapOf<ChannelId, Pair<ChannelStatus, Int?>>()

    fun publish(vararg ids: Pair<ChannelId, Int>) {
        flow.value =
            ids.map { (id, number) ->
                val since = Instant.fromEpochMilliseconds(startsAt[id] ?: T0)
                ChannelSummary(
                    id,
                    number,
                    "Test Channel $number",
                    ChannelStatus.On,
                    ChannelKind.Starter,
                    since,
                    defaultNumber = number,
                    kid = false,
                    optIn = false,
                    playKey = PlayKey("test"),
                    floor = NO_FLOOR,
                )
            } +
            notOn.map { (id, off) ->
                val (status, number) = off
                ChannelSummary(
                    id,
                    number,
                    "Test Channel",
                    status,
                    ChannelKind.Starter,
                    Instant.fromEpochMilliseconds(T0),
                    defaultNumber = number,
                    kid = false,
                    optIn = false,
                    playKey = PlayKey("test"),
                    floor = NO_FLOOR,
                )
            }
    }
}

/** Everything a live-channel test needs, on the test scope's virtual time. The clock starts [startMin] into the day. */
class Rig(
    val scope: TestScope,
    startMin: Long = 10,
    timings: LiveTimings = LiveTimings(),
    server: MediaServer? = null,
    /** The Kids Mode lock (#789): when given, live reads the schedule and lineup through the app's lock wrappers. */
    val kidsLock: FakeKidsLock? = null,
) {
    private val startMs = T0 + startMin * MIN

    /** Added to the clock by a test that wants the clock to jump. */
    var jumpMs = 0L

    fun nowMs(): Long = startMs + scope.currentTime + jumpMs

    val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(nowMs())
        }
    val schedule = FakeSchedule()
    val tune = FakeTune { scope.currentTime }.also { it.controlScope = scope.backgroundScope }
    val lastChannel = CountingLastChannel()
    val channels = FakeChannels()
    val library = InMemoryLibraryRepository()
    val account = LibraryAccount(ServerId("srv1"), UserId("u"))
    val session =
        Session(
            UserId("u"),
            AccessToken("fake-token"),
            ServerInfo("Home", ServerId("srv1"), ServerVersion(12, 2, 0)),
            ServerAddress(Scheme.Https, "jellyfin.example", 443),
            null,
            false,
        )
    val media = FakeMediaServer()
    val sessions = SessionRepository(InMemorySecretStore(), media)

    /** The stored library selection live reads (spec 26); none stored by default. */
    val choices = FakeLibraryChoices(null)

    /** Whether the first lineup is still being built (just after setup); settled by default: no channel is none. */
    val firstLineup = FakeFirstLineup()

    /** Whether the TV's output is there (#423); there by default. */
    val output = MutableStateFlow(true)

    /** The details the info overlay fetches: asks [media], which a test scripts with `itemDetailsResult`. */
    val details = ProgramDetailsCache(media, sessions, scope.backgroundScope)

    /** How many times the machine asked for the first visit's guide (#94). */
    var firstVisits = 0

    /** Every report the machine made, in order. */
    val reports = mutableListOf<TuneReport>()

    val live =
        LiveChannel(
            kidsLock?.let { KidsLockedScheduleSource(schedule, it) } ?: schedule,
            tune,
            lastChannel,
            sessions,
            library,
            kidsLock?.let { KidsLockedChannelRepository(channels, it) } ?: channels,
            clock,
            timings,
            { reports += it },
            server,
            details = details,
            selection = choices.selection,
            output = output,
            firstLineup = firstLineup,
            kidsLock = kidsLock?.state,
            onFirstVisit = { firstVisits++ },
            memory = { TuneReport.Memory(javaKb = 1_000, javaMaxKb = 4_000, nativeKb = 250) },
        )

    /** Every state in order, each with how many port calls had been made when it appeared. */
    val states = mutableListOf<Pair<LiveState, Int>>()

    val seen: List<LiveState> get() = states.map { it.first }

    suspend fun start(
        withAccount: Boolean = true,
        commands: Flow<LiveCommand> = emptyFlow(),
        resume: Kept? = null,
    ): Job {
        sessions.save(session)
        if (withAccount) library.useAccount(account)
        channels.publish(*schedule.channels.map { it.key to it.value.number }.toTypedArray())
        scope.backgroundScope.launch(UnconfinedTestDispatcher(scope.testScheduler)) {
            live.state.collect { states += it to tune.calls.size }
        }
        val job = scope.backgroundScope.launch { live.run(commands, resume) }
        scope.runCurrent()
        return job
    }

    /** Starts another sitting on the same machine (the setup is already done). */
    fun launchRun(): Job {
        val job = scope.backgroundScope.launch { live.run() }
        scope.runCurrent()
        return job
    }

    /** Moves virtual time to [ms] after the test began (and runs what is due then). */
    fun at(ms: Long) {
        scope.advanceTimeBy(ms - scope.currentTime)
        scope.runCurrent()
    }

    fun atMin(min: Long) = at(min * MIN)

    val state: LiveState get() = live.state.value

    val tunes: List<Call.Tune> get() = tune.calls.filterIsInstance<Call.Tune>()
}

/**
 * Every handle the port made ended exactly once: tuned (which takes it) or discarded, never both, never twice, and
 * none left over. Call it once the run holds nothing (after it ended, or once every resolve was used).
 */
fun Rig.assertEveryPreResolveEndsOnce() {
    tune.handleFates.forEach { (id, fates) ->
        check(fates.size == 1) { "handle $id (made in order $id) ended ${fates.ifEmpty { listOf("never") }}" }
    }
}

/** JUnit 4 has no assertIs: this fails the test with the actual value when it is not a [T]. */
inline fun <reified T> assertIs(value: Any?): T {
    check(value is T) { "Expected ${T::class.simpleName} but was $value" }
    return value
}

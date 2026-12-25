// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.logName
import tv.stationbreak.core.domain.tracks.TrackPreferences
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.Session
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Why a tune failed. An expired session is not one of these: see [TuneResult.SessionExpired]. */
enum class TuneFailure { TIMEOUT, SERVER, PLAYER }

/** Why the first attempt was abandoned for a forced transcode. */
sealed interface FallbackCause {
    /** The first attempt played but landed too far from the requested start (ADR-0016, 4). */
    data object SeekMiss : FallbackCause

    /** The first attempt did not load or play. [diagnostic] is a stable name, as in [TuneResult.Failed.diagnostic]. */
    data class LoadFailed(
        val reason: TuneFailure,
        val diagnostic: String?,
        val attempt: FailedAttempt? = null,
    ) : FallbackCause
}

/**
 * What the failed attempt cost, for the line of the tune that followed it (#417): the server's [container] for the
 * file, and the media requests made before the failure ([loads]; null when none were seen). Numbers and a container
 * name only, never a title, path or URL.
 */
data class FailedAttempt(
    val container: String,
    val loads: LoadStats?,
)

/** The first attempt, on route [from], was abandoned for [cause]; what followed was always a forced transcode. */
data class Fallback(
    val from: Route,
    val cause: FallbackCause,
)

/** How a play that had started came to an end. */
sealed interface PlaybackEnd {
    /** The media played to its end. */
    data object Ended : PlaybackEnd

    /** The play broke after it started, or stalled longer than the playing timeout. [errorCode] is a stable name. */
    data class Failed(
        val errorCode: String,
        val httpStatus: Int = -1,
        val afterMs: Long = -1,
        val positionMs: Long = -1,
        val bufferedMs: Long = -1,
        val stalls: Int = 0,
    ) : PlaybackEnd
}

/**
 * A stall in a play that had reached playing, and its end: numbers only (diagnostics, #392). Times are milliseconds;
 * -1 where the player could not say.
 */
sealed interface PlayNote {
    /** Playback stopped to buffer at [positionMs] with [bufferedMs] buffered, [afterMs] after the play began. */
    data class Stall(
        val positionMs: Long,
        val bufferedMs: Long,
        val afterMs: Long,
    ) : PlayNote

    /** Playing resumed after a [Stall] that lasted [ms]. */
    data class Resumed(
        val ms: Long,
    ) : PlayNote
}

/**
 * What became of the warm standby at a tune (spec 24): [warm] is true when the play was a hand-over to it, and then
 * [reason] is [WarmReason.None]. [ageMs] is how long the standby had been ready (0 when the tune had none) and
 * [readyMs] how long it took to become ready (0 if it never did). Numbers and a fixed name only: it feeds the SBLIVE
 * lines. A hand-over that then fell back (a seek miss) still reports [warm] true, so the picture that ended up playing
 * was cold; the tune's fallback says so.
 */
data class WarmUse(
    val warm: Boolean,
    val reason: WarmReason,
    val ageMs: Long,
    val readyMs: Long,
)

/**
 * An item resolved ahead of time by [TuneController.preResolve], to be played by [TuneController.tune] without a
 * server round trip. Opaque: it holds the resolved stream, whose URL is a secret. The caller owns it until it is
 * played, discarded, or the controller is closed. What a held handle costs the server, and how long to keep one, is
 * ADR-0016 (pre-resolve); it goes stale when the item's block ends.
 */
class Prepared internal constructor(
    /** The item this handle resolved (the live machine asks it which version the viewer remembers for it). */
    val item: ItemId,
    internal val start: Duration,
    internal val resolved: ResolvedPlayback,
    /** The carried preferences this handle was resolved with: a tune with other preferences cannot use it. */
    internal val preferences: TrackPreferences? = null,
) {
    /** The version this handle resolved to: the source a viewer's track choice on it must name. */
    val sourceId: MediaSourceId get() = resolved.media.id

    /**
     * True when this handle, resolved with the server's default (or carried) tracks, is what a tune with [choice] and
     * [carried] preferences wants: no choice of tracks (it cannot honour one), no other version chosen, and the same
     * preferences it was resolved with (one changed since, mid-programme, makes it stale).
     */
    internal fun serves(
        choice: TrackChoice?,
        carried: TrackPreferences?,
    ): Boolean {
        val sameVersion = choice == null || choice.source == resolved.media.id
        return choice?.tracks == null && sameVersion && carried == preferences
    }

    /** Set once nothing else need end any encode this handle's play started: a tune adopted it, or stopped it. */
    @Volatile internal var adopted: Boolean = false

    /**
     * The handle the player issued for this item's standby ([TuneController.warmNext]); null when it holds none. Set
     * and cleared under the controller's warm lock, together with the controller's record of who holds the standby.
     */
    @Volatile internal var warmHandle: String? = null

    /** True when the player was asked to warm this handle and answered that it cannot (`NO_WARM_HANDLE`). */
    @Volatile internal var warmDeclined: Boolean = false

    override fun toString(): String = "Prepared"
}

/**
 * What one tune did. The app branches on the case, never on a string. The times run from the start of the call to
 * the player's events, fallback included.
 */
sealed interface TuneResult {
    /**
     * Playing. [resolved] is the last route tried. [positionError] is how far from the requested start the last
     * attempt landed; it is set only when that attempt missed too (the retry after the fallback also missed).
     * [fallback] is null when the first attempt played; otherwise it says which route was abandoned and why.
     * [end] is how this play ends: it emits the first [PlaybackEnd] of this play and completes. The controller watches
     * the play from before it starts, so an end that comes before anyone collects is still delivered to a late
     * collector. It completes without a value from the moment a newer tune (either overload) takes the tune lock, or
     * [TuneController.stop] or [TuneController.close] ends the play: the old picture may keep playing until the new one
     * is ready, but its end is no longer reported. It defaults to an empty flow, for the other constructors of this
     * result. [tracksMs] is the time from the play call to Media3's first tracks report for that play (the container
     * parsed), and [skippedFrames] the video frames the decoder dropped before the first picture, to reach an exact
     * seek position; both are null when the player could not say (diagnostics only). [loads] is what the media loads
     * before the tracks cost (count, time, bytes, container), also diagnostics only. [notes] are the play's stalls and
     * their ends (at most [MAX_STALL_NOTES] stalls), and complete when [end] does; diagnostics only.
     * [av] times the audio and video start-up steps (diagnostics only). [control] is the transport of this play (pause,
     * resume, seek, position); it acts on this play's generation only, so it can never touch a newer play. [warm] is
     * what became of the warm standby (spec 24); null only for a result built by hand. For a tune that handed over to
     * the standby and then fell back (a seek miss) it is the hand-over, so the swap stays visible; [fallback] says the
     * play that ended up playing was not it.
     */
    data class Played(
        val resolved: ResolvedPlayback,
        val firstFrameMs: Long?,
        val playingMs: Long,
        val positionError: Duration?,
        val fallback: Fallback?,
        val control: PlayControl,
        val end: Flow<PlaybackEnd> = emptyFlow(),
        val tracksMs: Long? = null,
        val skippedFrames: Long? = null,
        val loads: LoadStats? = null,
        val notes: Flow<PlayNote> = emptyFlow(),
        val av: AvTimings? = null,
        val warm: WarmUse? = null,
    ) : TuneResult

    /** A newer tune replaced this one before it finished. */
    data object Superseded : TuneResult

    /** [TuneController.stop] ended this tune before it finished. */
    data object Stopped : TuneResult

    /** The server refused the session (HTTP 401 or 403, or a session error): sign in again. No fallback is tried. */
    data class SessionExpired(
        val resolved: ResolvedPlayback?,
    ) : TuneResult

    /**
     * Nothing is playing. [resolved] is the last route tried, null when nothing could be resolved. [diagnostic] is a
     * stable name (a Media3 error code name, a server error name, or "Unexpected"), never a message, class name or
     * URL: those may hold a token. It is for logs and the playback matrix, not for the app to branch on. [fallback] is
     * null when no second attempt was made.
     */
    data class Failed(
        val reason: TuneFailure,
        val diagnostic: String?,
        val resolved: ResolvedPlayback?,
        val fallback: Fallback?,
    ) : TuneResult
}

/**
 * Tunes an item: resolve, play, check where playback landed (within [seekTolerance], 2 s by default), and fall back
 * once to a forced transcode when it missed by more, or failed (ADR-0016, 4). The transcode starts at the requested
 * time and is judged with the same tolerance; if it misses too, [TuneResult.Played.positionError] says so. An expired
 * session (HTTP 401 or 403 on a media load) never falls back, and neither does a timeout. Every encode it starts and
 * abandons is stopped (ADR-0016, 5): the server call is issued in the background, so a tune never waits for it, and
 * [close] awaits every one still running. When a tune ends with anything but [TuneResult.Played] the controller has
 * already stopped the player and begun ending the encode, so the caller need not call [stop]. Nothing here is logged.
 * A [ResolvedPlayback] it returns holds the stream URL, which is a secret: its `toString` hides it, so do not read it
 * out for a log.
 *
 * [watchScope] runs the watcher that sees how a play ends ([TuneResult.Played.end]), and the background encode stops
 * (which its cancel does not lose: they run on a separate scope the controller owns, never cancelled, which borrows
 * only the dispatcher of [watchScope], or Dispatchers.Default when the controller makes its own). The watcher is
 * cancelled when a newer tune takes the lock, and by [stop] and [close], so it never outlives them. Left null, the
 * controller makes its own scope and [close] cancels it; a scope passed in is the caller's, and [close] leaves it
 * alone. A [Prepared] handle that the caller drops without [tune], [discard] or [close] keeps
 * its server encode until the server times it out.
 */
@Suppress("TooManyFunctions", "LongParameterList", "LargeClass") // One controller by decision; one input each.
class TuneController(
    private val resolver: PlaybackResolver,
    private val server: MediaServer,
    private val player: VideoPlayer,
    private val seekTolerance: Duration = SeekCheck.TOLERANCE,
    watchScope: CoroutineScope? = null,
    private val warm: WarmConfig = WarmConfig(),
    private val warmSwitches: WarmSwitches = WarmSwitches.None,
    /** Told the exception's class name (never its message) when a background encode stop failed (#393). */
    private val onStopFailed: (errorClass: String) -> Unit = {},
    private val clock: () -> Long,
) {
    private val ownsScope = watchScope == null
    private val scope: CoroutineScope = watchScope ?: CoroutineScope(SupervisorJob())

    /** The attempt now on the player, so [stop] can end its encode. */
    @Volatile private var current: ResolvedPlayback? = null
    private val lock = Mutex()
    private val inFlight = AtomicReference<Deferred<TuneResult>?>(null)

    /** The tune [stop] cancelled, so it reports [TuneResult.Stopped] and not [TuneResult.Superseded]. */
    private val stopped = AtomicReference<Deferred<TuneResult>?>(null)

    /** Set by [close]: no tune runs after it. */
    private val closed = AtomicBoolean(false)

    // True until the first play of this controller (a cold process): that play waits COLD_PLAYING_TIMEOUT (#1215).
    private val coldPlay = AtomicBoolean(true)

    /** The watcher of the current play's end; one at a time, cancelled by a newer tune, [stop] and [close]. */
    @Volatile private var watching: Job? = null

    /** The [Prepared] handles not yet played or discarded, so [close] can end their encodes. */
    private val outstanding: MutableSet<Prepared> = Collections.newSetFromMap(ConcurrentHashMap())

    /** Guards [holder] and every [Prepared.warmHandle]: who holds the one standby, and under which handle. */
    private val warmLock = Any()

    /** The prepared handle the player's standby is held for, if any. At most one: exactly one standby exists. */
    private var holder: Prepared? = null

    /**
     * A direct-play item resolved and handed to the player while the listings were still loading (#1215). At most one.
     * The next tune of that item plays it; any other tune drops it.
     */
    private val opening = AtomicReference<Prepared?>(null)

    /**
     * Runs the encode stops, apart from the watch scope. Never cancelled: a stop ends by itself and [close] awaits its
     * children (up to its cap). It borrows only the dispatcher of the watch scope (so a test's virtual time covers
     * it), or Dispatchers.Default when the controller made its own scope.
     */
    private val stopScope =
        CoroutineScope(SupervisorJob() + (scope.coroutineContext[ContinuationInterceptor] ?: EmptyCoroutineContext))

    /**
     * Tunes [item]. Tunes are serialized: a new call cancels the one in flight (which returns [TuneResult.Superseded])
     * and starts only when that one has finished, so two never share the player. A [choice] is the viewer's version and
     * tracks (its tracks travel with their source, ADR-0016, update 2026-11-09); [preferences] are the carried
     * language preferences, applied by the resolver where the viewer chose no tracks.
     */
    suspend fun tune(
        session: Session,
        item: ItemId,
        start: Duration,
        choice: TrackChoice?,
        preferences: TrackPreferences? = null,
    ): TuneResult {
        val ready = takeOpening(item)
        if (ready != null && ready.serves(choice, preferences)) {
            return tune(session, ready, choice, start, preferences)
        }
        // Taken, or still held for another item. A tune with nothing primed must not touch the player.
        val forget = ready != null || opening.get() != null
        if (ready != null) discard(ready)
        dropOpening()
        if (forget) player.dropPrime()
        return tuneWith(session, item, start, Ask(choice, preferences), null)
    }

    /**
     * Resolves [item] and, when it direct-plays, starts the player loading it without playing, so the listings read
     * can overlap that load (#1215). [preferences] and [choice] are the ones the tune will pass: a handle resolved
     * with others is stale and is not played. Nothing when a tune is already running, a prime is already held, or the
     * item does not direct-play. Never throws for a resolve failure.
     */
    suspend fun prime(
        session: Session,
        item: ItemId,
        preferences: TrackPreferences? = null,
        choice: TrackChoice? = null,
    ) {
        if (closed.get() || opening.get() != null || inFlight.get() != null) return
        val prepared = preResolve(session, item, Duration.ZERO, preferences, choice)
        if (prepared == null || !keepOpening(prepared)) discardOpening(prepared)
    }

    /** Holds [prepared] and starts the player on it. False when it must be discarded instead. */
    private fun keepOpening(prepared: Prepared): Boolean {
        val usable =
            !closed.get() &&
                inFlight.get() == null &&
                prepared.resolved.route == Route.DIRECT_PLAY &&
                opening.compareAndSet(null, prepared)
        if (usable) player.prime(prepared.resolved.source)
        return usable
    }

    private fun discardOpening(prepared: Prepared?) {
        if (prepared != null) discard(prepared)
    }

    /** The held opening prime when it is [item]; null, and the prime stays held, when it is another item or none. */
    private fun takeOpening(item: ItemId): Prepared? {
        val held = opening.get()
        val matches = held != null && held.item == item && opening.compareAndSet(held, null)
        return if (matches) held else null
    }

    /** Drops a held opening prime. */
    private fun dropOpening() {
        opening.getAndSet(null)?.let { discard(it) }
    }

    /** What one tune asks of the tracks: the viewer's [choice], and the carried [preferences] beneath it. */
    private data class Ask(
        val choice: TrackChoice?,
        val preferences: TrackPreferences?,
    ) {
        /** The same ask pinned to [source]: a fallback transcodes the version that just failed (ADR-0016). */
        fun pinnedTo(source: MediaSourceId?): Ask {
            if (source == null) return this
            return copy(choice = TrackChoice(source, choice?.tracks))
        }
    }

    private suspend fun tuneWith(
        session: Session,
        item: ItemId,
        start: Duration,
        ask: Ask,
        prepared: Prepared?,
    ): TuneResult =
        coroutineScope {
            lateinit var mine: Deferred<TuneResult>
            mine =
                async(start = CoroutineStart.LAZY) {
                    // Checked inside the lock, after any [close] that raced this call has set the flag: a tune that
                    // close() could not see (not yet in flight) still never plays.
                    lock.withLock {
                        // A newer tune silences the old play's end from here on, before it resolves anything.
                        watching?.cancel()
                        if (closed.get()) {
                            TuneResult.Stopped
                        } else {
                            run(session, item, start, ask, mine, prepared)
                        }
                    }
                }
            inFlight.getAndSet(mine)?.cancel()
            try {
                mine.await()
            } catch (
                @Suppress("SwallowedException") e: CancellationException,
            ) {
                // Cancelled by a newer tune: report it. Cancelled from outside: ensureActive rethrows.
                currentCoroutineContext().ensureActive()
                if (stopped.get() === mine) TuneResult.Stopped else TuneResult.Superseded
            } finally {
                inFlight.compareAndSet(mine, null)
                stopped.compareAndSet(mine, null)
            }
        }

    /**
     * Resolves [item] at [start] with [choice], or the server's default tracks, and the carried [preferences], ahead
     * of the [tune] that will play it, and returns a handle for it; null when it could not be resolved or the
     * controller is closed. It does not touch the player and does not take the tune lock, so it can run while another
     * item plays. Cancelled after the server has answered, it drops the answer: the play session that answer opened is
     * not ended (the server expires it), as nothing holds a handle that was never returned.
     */
    suspend fun preResolve(
        session: Session,
        item: ItemId,
        start: Duration,
        preferences: TrackPreferences? = null,
        choice: TrackChoice? = null,
    ): Prepared? {
        val resolved =
            if (closed.get()) null else resolve(session, item, start, Ask(choice, preferences), false).resolved
        val prepared = resolved?.let { Prepared(item, start, it, preferences) }
        if (prepared != null) {
            outstanding.add(prepared)
            // Added before this check and close() sets the flag before it reads the set: one of the two sees the other.
            if (closed.get()) discard(prepared)
        }
        return prepared?.takeUnless { closed.get() }
    }

    /**
     * Asks the player to warm a standby for [prepared] (spec 24); true when a standby was requested. Only a direct
     * play handle is warmed, and only when warming is wanted (the tunable and the switches). A handle already played,
     * discarded or from a closed controller is not. If another handle holds the standby it is dropped first, so exactly
     * one handle holds it. It resolves nothing: [preResolve] stays resolve-only, so a handle can be warmed later, when
     * the direction changes. The player issues the handle ([VideoPlayer.warm]); the controller keeps it on [prepared]
     * and stamps it on the play of that handle in [tune].
     *
     * Call it from the player's looper (the host's main thread). The player posts a warm and a play to one handler in
     * order, so a warm returned before a play always runs first from any thread; what another thread costs is the
     * same-handle reuse, which only the looper can answer exactly: every [warmNext] from elsewhere issues a new handle
     * and builds the standby again. The controller does no thread switch of its own.
     */
    fun warmNext(prepared: Prepared): Boolean {
        val wanted =
            !closed.get() &&
                prepared in outstanding &&
                prepared.resolved.route == Route.DIRECT_PLAY &&
                warm.warmOn(warmSwitches)
        return wanted && requestStandby(prepared)
    }

    private fun requestStandby(prepared: Prepared): Boolean =
        synchronized(warmLock) {
            val other = holder?.takeIf { it !== prepared }
            if (other != null) forgetHeld(other)
            val handle = player.warm(prepared.resolved.source)
            val issued = handle != VideoPlayer.NO_WARM_HANDLE
            prepared.warmDeclined = !issued
            if (issued) {
                if (prepared.warmHandle != handle) WarmLog.line("requested route=direct")
                prepared.warmHandle = handle
                holder = prepared
            }
            issued
        }

    /** Drops the standby [prepared] holds, if it holds it and it has not been played. Idempotent. */
    private fun dropHeld(prepared: Prepared) {
        synchronized(warmLock) { if (holder === prepared) forgetHeld(prepared) }
    }

    /** Tells the player to drop [prepared]'s standby and forgets it. Under [warmLock]. */
    private fun forgetHeld(prepared: Prepared) {
        val handle = prepared.warmHandle
        prepared.warmHandle = null
        if (holder === prepared) holder = null
        if (handle != null) player.dropWarm(handle)
    }

    /**
     * Takes [prepared]'s handle for its play: the key to stamp on the source, or null when it holds none. The standby
     * is the player's from here (a play with the key consumes it), so the controller no longer holds it.
     */
    private fun takeWarmKey(prepared: Prepared?): String? =
        prepared?.let {
            synchronized(warmLock) {
                it.warmHandle.also { _ ->
                    it.warmHandle = null
                    if (holder === it) holder = null
                }
            }
        }

    /** True when warming is wanted: the tunable and the switches. */
    private fun masterOn(): Boolean = warm.warmOn(warmSwitches)

    /**
     * Why a play given no warm key was cold, decided before the play (spec 24): `Transcode` when it does not play
     * direct, `Disabled` when warming is not wanted or the player answered that it cannot warm, `WrongDirection` when a
     * standby is held for another handle, `NotWarmed` when this handle was never warmed and none is held, `NoHandle`
     * when there was no prepared handle at all.
     */
    private fun coldReason(
        resolved: ResolvedPlayback,
        prepared: Prepared?,
    ): WarmReason =
        when {
            resolved.route != Route.DIRECT_PLAY -> WarmReason.Transcode
            !masterOn() || prepared?.warmDeclined == true -> WarmReason.Disabled
            synchronized(warmLock) { holder != null } -> WarmReason.WrongDirection
            prepared != null -> WarmReason.NotWarmed
            else -> WarmReason.NoHandle
        }

    /**
     * Plays [prepared] with no resolve call. If its play breaks, the normal fallback applies and that re-resolves.
     *
     * A handle is gone once it is passed here, whatever the result: the call takes it on entry, and if the tune ends
     * without having started its play (cancelled while waiting for the lock, superseded, stopped, or [close]d) the
     * handle's encode is ended before this returns. So [discard] on a handle already passed here does nothing. A
     * handle that was already discarded is tuned the ordinary way, with a fresh resolve. A [choice] of tracks cannot be
     * honoured by a handle resolved with the default tracks, so the handle is ended and the item is tuned the ordinary
     * way. So is a [choice] of another source than the one the handle resolved, and so are [preferences] other than
     * the ones the handle was resolved with: the handle is stale. The same [preferences] also carry through a fallback
     * after the handle's play, which resolves again.
     *
     * [start] replaces the start the handle was resolved with (a handle held a while is played from where the schedule
     * is now); null keeps it. The handle itself is not changed. Direct play and HLS both seek to it.
     */
    suspend fun tune(
        session: Session,
        prepared: Prepared,
        choice: TrackChoice?,
        start: Duration? = null,
        preferences: TrackPreferences? = null,
    ): TuneResult {
        // Taken before waiting for the lock, so the caller never has to wonder whether it still owns the handle.
        val taken = outstanding.remove(prepared)
        return try {
            if (taken && prepared.serves(choice, preferences)) {
                // The preferences ride along for a fallback, which resolves again and must still carry the language.
                tuneWith(session, prepared.item, start ?: prepared.start, Ask(null, preferences), prepared)
            } else {
                if (taken) {
                    // Resolved without the override, so it is of no use: end its encode now, not after this tune, so
                    // the server never runs two encodes of the item while the user waits. This one stop is awaited
                    // (the others are not). Handled, so the finally below does not stop it again.
                    prepared.adopted = true
                    dropHeld(prepared)
                    stopEncodeNow(session, prepared.resolved)
                }
                tuneWith(session, prepared.item, start ?: prepared.start, Ask(choice, preferences), null)
            }
        } finally {
            if (taken) {
                // Whatever the end, a standby still held for this handle is dropped: nothing else will. Does nothing
                // once the play took its key (the player owns the standby then).
                dropHeld(prepared)
                // A play that began owns the encode now (it is the current attempt); otherwise nothing will end it.
                if (!prepared.adopted) stopEncode(session, prepared.resolved)
            }
        }
    }

    /**
     * Gives up [prepared]. Idempotent. A handle already passed to [tune] is gone, so this does nothing for it. A
     * pre-resolve is one PlaybackInfo call and starts no encode, so nothing is stopped on the server: the stop would
     * only answer 404 (#389).
     */
    fun discard(prepared: Prepared) {
        if (outstanding.remove(prepared)) dropHeld(prepared)
    }

    /**
     * One tune's attempts. A cancel at any point stops the encode of whatever attempt is current before it
     * propagates. A cancel by a newer tune leaves the player running, because the new play replaces the item (a fast
     * flip must not blank the screen); a stop, a close or a cancel from outside stops the player too. A newer tune
     * only starts after this one has unwound, so its play is never disturbed by this clean-up. [mine] is this tune's
     * own job. [ready] is a stream resolved ahead of time for the first attempt.
     */
    @Suppress("LongParameterList") // One call's context.
    private suspend fun run(
        session: Session,
        item: ItemId,
        start: Duration,
        ask: Ask,
        mine: Deferred<TuneResult>,
        ready: Prepared?,
    ): TuneResult =
        try {
            attempts(session, item, start, ask, ready)
        } catch (e: CancellationException) {
            val supersededByNewer = inFlight.get() !== mine && stopped.get() !== mine
            if (supersededByNewer) abandonEncode(session) else release(session)
            throw e
        }

    @Suppress("LongParameterList") // One call's context.
    private suspend fun attempts(
        session: Session,
        item: ItemId,
        start: Duration,
        ask: Ask,
        ready: Prepared?,
    ): TuneResult {
        // An earlier tune's play that is still current (a flip after it returned Played): end its encode now. A
        // cancelled tune already released its own attempt, so nothing is stopped twice. The player is left running:
        // the new play replaces the item.
        abandonEncode(session)
        val began = clock()
        var fallback: Fallback? = null
        // The standby swap of an attempt that then fell back (a seek miss): kept, so the result still shows it.
        var swapped: WarmUse? = null
        var attempt =
            if (ready != null) {
                // Recorded before anything can be cancelled, so a cancel still finds its encode to stop; then a cancel
                // that came during the clean-up above is seen before the player is touched.
                val resolved = ready.resolved.startingAt(start)
                current = resolved
                ready.adopted = true
                currentCoroutineContext().ensureActive()
                // A cancel above leaves the standby held: the finally in tune() drops it. Below, the play owns it.
                val key = takeWarmKey(ready)
                if (key == null) {
                    play(resolved, began, false, coldReason(resolved, ready))
                } else {
                    play(resolved.copy(source = resolved.source.copy(warmKey = key)), began, false, null)
                }
            } else {
                attempt(session, item, start, ask, false, began)
            }
        while (fallback == null && attempt.canFallBack) {
            fallback = Fallback(checkNotNull(attempt.resolved).route, attempt.fallbackCause())
            (attempt as? Landed)?.warm?.takeIf { it.warm }?.let { swapped = it }
            // A stop or supersede here must not lose the first attempt's encode: it is issued before the next step.
            abandonEncode(session)
            val next = attempt(session, item, start, ask.pinnedTo(attempt.resolved?.media?.id), true, began)
            // A fallback that could not even resolve leaves the first attempt's route on record.
            attempt = if (next is Broke && next.resolved == null) next.copy(resolved = attempt.resolved) else next
        }
        // The caller is told nothing is playing, so nothing is left running (stop() is not needed after this).
        if (attempt is Broke) release(session)
        return when (attempt) {
            is Landed -> {
                TuneResult.Played(
                    attempt.resolved,
                    attempt.firstFrameMs,
                    attempt.playingMs,
                    attempt.positionError,
                    fallback,
                    attempt.control,
                    attempt.end,
                    attempt.tracksMs,
                    attempt.skippedFrames,
                    attempt.loads,
                    attempt.notes,
                    attempt.av,
                    swapped ?: attempt.warm,
                )
            }

            is Broke -> {
                if (attempt.expired) {
                    TuneResult.SessionExpired(attempt.resolved)
                } else {
                    TuneResult.Failed(attempt.reason, attempt.diagnostic, attempt.resolved, fallback)
                }
            }
        }
    }

    /**
     * Ends what is playing: cancels the tune in flight (which returns [TuneResult.Stopped] and never plays after
     * this), then, once it has finished unwinding, stops the player and starts ending the server's encode for the
     * current play session, if there is one (in the background: [close] awaits it). It takes the same lock as [tune],
     * so it never overlaps a tune's own steps.
     */
    suspend fun stop(session: Session) {
        inFlight.get()?.let {
            stopped.set(it)
            it.cancel()
        }
        lock.withLock { release(session) }
    }

    /**
     * Ends the controller for good: what [stop] does, but it runs to the end even when the caller's scope is already
     * cancelled, and every [tune] after it returns [TuneResult.Stopped] without playing. A host calls it when it is
     * done (a screen closing), so a scope that is cancelled after [TuneResult.Played] still stops the player and the
     * server's encode (ADR-0016, 5). It waits for the encode stops still running in the background, but for at most
     * [CLOSE_STOP_WAIT]: with an unreachable server the screen must not hang on them, and the server's idle reaper
     * ends what is left. It does not release the player: the host that created
     * it does, and only after this returns (close, then release), so the stop it makes is never sent to a released
     * player.
     */
    suspend fun close(session: Session) {
        closed.set(true)
        withContext(NonCancellable) {
            outstanding.toList().forEach { discard(it) }
            stop(session)
            // The encode stops issued in the background are done before this returns (ADR-0016, 5), or the cap is up.
            withTimeoutOrNull(CLOSE_STOP_WAIT) {
                while (true) {
                    val waiting =
                        stopScope.coroutineContext.job.children
                            .toList()
                    if (waiting.isEmpty()) break
                    waiting.joinAll()
                }
            }
            if (ownsScope) scope.cancel()
        }
    }

    /** Stops the player and the encode of the current attempt, and forgets it. */
    private fun release(session: Session) {
        watching?.cancel()
        player.stop()
        abandonEncode(session)
    }

    /** Stops the server's encode for the current attempt, if there is one, and forgets the attempt. */
    private fun abandonEncode(session: Session) {
        val last = current
        current = null
        if (last != null) stopEncode(session, last)
    }

    private sealed interface Attempt {
        val resolved: ResolvedPlayback?
        val canFallBack: Boolean

        /** Why this attempt is being abandoned for a transcode. */
        fun fallbackCause(): FallbackCause
    }

    /** The player reached Playing. [positionError] is set when it landed off the requested start. */
    @Suppress("LongParameterList") // One play's measures, as Played reports them.
    private class Landed(
        override val resolved: ResolvedPlayback,
        val firstFrameMs: Long?,
        val playingMs: Long,
        val positionError: Duration?,
        override val canFallBack: Boolean,
        val control: PlayControl,
        val end: Flow<PlaybackEnd>,
        val tracksMs: Long?,
        val skippedFrames: Long?,
        val loads: LoadStats?,
        val notes: Flow<PlayNote>,
        val av: AvTimings?,
        val warm: WarmUse,
    ) : Attempt {
        override fun fallbackCause() = FallbackCause.SeekMiss
    }

    /** Nothing played. [expired] means the server refused the session. */
    private data class Broke(
        override val resolved: ResolvedPlayback?,
        val reason: TuneFailure,
        val diagnostic: String?,
        val expired: Boolean = false,
        override val canFallBack: Boolean = false,
        val attempt: FailedAttempt? = null,
    ) : Attempt {
        override fun fallbackCause() = FallbackCause.LoadFailed(reason, diagnostic, attempt)
    }

    private class Resolution(
        val resolved: ResolvedPlayback?,
        val broke: Broke? = null,
    )

    /** The versions the last resolve of [item] listed: an override's answer names one, and must not shrink them. */
    private fun knownVersions(item: ItemId): List<MediaSource> {
        val last = current?.takeIf { it.source.itemKey == item.value }
        return last?.sources.orEmpty()
    }

    @Suppress("TooGenericExceptionCaught", "LongParameterList") // A resolver failure becomes a stable name.
    private suspend fun resolve(
        session: Session,
        item: ItemId,
        start: Duration,
        ask: Ask,
        forceTranscode: Boolean,
    ): Resolution =
        try {
            val known = knownVersions(item)
            val answered = resolver.resolve(session, item, start, ask.choice, forceTranscode, ask.preferences, known)
            when (val answer = answered) {
                is ServerResult.Failure -> {
                    val error = answer.error
                    Resolution(null, Broke(null, TuneFailure.SERVER, error.stableName(), error.refusesSession()))
                }

                is ServerResult.Success -> {
                    Resolution(answer.value)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("SwallowedException") e: Exception,
        ) {
            Resolution(null, Broke(null, TuneFailure.SERVER, UNEXPECTED))
        }

    @Suppress("LongParameterList") // One call's context.
    private suspend fun attempt(
        session: Session,
        item: ItemId,
        start: Duration,
        ask: Ask,
        forceTranscode: Boolean,
        began: Long,
    ): Attempt {
        val resolution = resolve(session, item, start, ask, forceTranscode)
        val resolved = resolution.resolved ?: return checkNotNull(resolution.broke)
        // A stop or a newer tune during the resolve must not be followed by a play.
        currentCoroutineContext().ensureActive()
        current = resolved
        return play(resolved, began, forceTranscode, coldReason(resolved, null))
    }

    /** [cold] is why the play carries no warm key (decided before it); null when [resolved]'s source has one. */
    private suspend fun play(
        resolved: ResolvedPlayback,
        began: Long,
        forceTranscode: Boolean,
        cold: WarmReason?,
    ): Attempt {
        // A cancel mid-wait is cleaned up by run().
        return when (val result = playAndWait(resolved.source)) {
            Wait.TimedOut -> {
                // Nothing played; run() stops what is loading, on the player and on the server.
                Broke(resolved, TuneFailure.TIMEOUT, TIMEOUT)
            }

            is Wait.Failed -> {
                failed(resolved, result.event, forceTranscode)
            }

            is Wait.Landed -> {
                landed(resolved, result, began, forceTranscode, cold)
            }
        }
    }

    private fun failed(
        resolved: ResolvedPlayback,
        event: PlayerEvent.Failed,
        forced: Boolean,
    ): Attempt {
        val expired = event.httpStatus == HTTP_UNAUTHORIZED || event.httpStatus == HTTP_FORBIDDEN
        val diagnostic = event.httpStatus?.let { "${event.errorCode} (HTTP $it)" } ?: event.errorCode
        // A transcode is already the last resort: asking for one again would play the same thing.
        val canFallBack = !expired && !forced && resolved.route != Route.TRANSCODE
        val attempt = FailedAttempt(containerSubtype(resolved.media.container?.let { "video/$it" }), event.loads)
        return Broke(resolved, TuneFailure.PLAYER, diagnostic, expired, canFallBack, attempt)
    }

    private fun landed(
        resolved: ResolvedPlayback,
        landing: Wait.Landed,
        began: Long,
        forced: Boolean,
        cold: WarmReason?,
    ): Attempt {
        val actual = landing.playing.position
        val verdict = SeekCheck.check(resolved.requested, actual, seekTolerance)
        val missed = verdict as? SeekVerdict.Missed
        return Landed(
            resolved,
            firstFrameMs = landing.firstFrameAtMs?.minus(began),
            playingMs = landing.playing.atMs - began,
            positionError = missed?.error,
            canFallBack = missed != null && !forced,
            control = landing.control,
            end = landing.end,
            tracksMs = landing.tracksMs,
            skippedFrames = landing.skippedFrames,
            loads = landing.loads,
            notes = landing.notes,
            av = landing.playing.av?.copy(playCallMs = landing.playCalledAt - began),
            warm = warmUse(cold, landing.warmOutcome),
        )
    }

    /**
     * What became of the standby for the play that landed: the player's [outcome] when the play carried a key; else
     * the controller's own [cold] reason. A keyed play whose player said nothing is a cold mismatch, never a swap.
     */
    private fun warmUse(
        cold: WarmReason?,
        outcome: WarmOutcome?,
    ): WarmUse =
        when {
            cold != null -> WarmUse(false, cold, 0, 0)
            outcome == null -> WarmUse(false, WarmReason.Mismatch, 0, 0)
            else -> WarmUse(outcome.swapped, outcome.reason, outcome.ageMs, outcome.readyMs)
        }

    private sealed interface Wait {
        data object TimedOut : Wait

        class Failed(
            val event: PlayerEvent.Failed,
        ) : Wait

        @Suppress("LongParameterList") // One play's measures, as Landed carries them.
        class Landed(
            val firstFrameAtMs: Long?,
            val playing: PlayerEvent.Playing,
            val control: PlayControl,
            val end: Flow<PlaybackEnd>,
            val tracksMs: Long?,
            val skippedFrames: Long?,
            val loads: LoadStats?,
            val notes: Flow<PlayNote>,
            val playCalledAt: Long,
            val warmOutcome: WarmOutcome?,
        ) : Wait
    }

    /**
     * Starts [source] and waits for its play to start or fail. Only events of this play's own generation count, so
     * a late event of an earlier play cannot answer for it. [Wait.TimedOut] when neither happens in
     * [PLAYING_TIMEOUT], or [COLD_PLAYING_TIMEOUT] for the first play of a cold process, whose JIT-cold index parse can
     * take 8 to 12 s and more under load (#1215). Once playing, it waits up to [FIRST_FRAME_WAIT] more for the first
     * frame.
     */
    @Suppress("LongMethod") // One play's listener and its measures, kept together.
    private suspend fun playAndWait(source: PlayerSource): Wait =
        coroutineScope {
            val generation = CompletableDeferred<Long>()
            val outcome = CompletableDeferred<PlayerEvent>()
            val firstFrame = CompletableDeferred<PlayerEvent.FirstFrame>()
            val decided = AtomicReference<WarmOutcome?>(null)
            val tracksAt = AtomicLong(NO_TIME)
            val loads = AtomicReference<LoadStats?>(null)
            // Before play(), like the listener, so the end of this play cannot be missed.
            val watch = watchEnd(generation)
            // Listening starts before play(), so no event of this play is missed; events wait for its generation.
            val listener =
                launch(start = CoroutineStart.UNDISPATCHED) {
                    player.events.collect { event ->
                        if (event.generation != generation.await()) return@collect
                        when (event) {
                            is PlayerEvent.FirstFrame -> {
                                firstFrame.complete(event)
                            }

                            is PlayerEvent.WarmDecided -> {
                                decided.compareAndSet(null, event.outcome)
                            }

                            is PlayerEvent.TracksReady -> {
                                if (tracksAt.compareAndSet(NO_TIME, event.atMs)) loads.set(event.loads)
                            }

                            is PlayerEvent.Playing, is PlayerEvent.Failed -> {
                                outcome.complete(event)
                            }

                            else -> {
                                Unit
                            }
                        }
                    }
                }
            var landed = false
            val limit = if (coldPlay.getAndSet(false)) COLD_PLAYING_TIMEOUT else PLAYING_TIMEOUT
            try {
                val playCalledAt = clock()
                val mine = player.play(source)
                generation.complete(mine)
                val wait =
                    when (val event = withTimeoutOrNull(limit) { outcome.await() }) {
                        is PlayerEvent.Playing -> {
                            val frame = withTimeoutOrNull(FIRST_FRAME_WAIT) { firstFrame.await() }
                            // The tracks come before the picture, so they are known by now or not at all.
                            val tracksMs = tracksAt.get().takeIf { it != NO_TIME }?.minus(playCalledAt)
                            val skipped = frame?.skippedFrames
                            Wait.Landed(
                                frame?.atMs,
                                event,
                                GenerationControl(player, mine),
                                watch.flow,
                                tracksMs,
                                skipped,
                                loads.get(),
                                watch.notes,
                                playCalledAt,
                                decided.get(),
                            )
                        }

                        is PlayerEvent.Failed -> {
                            Wait.Failed(event)
                        }

                        else -> {
                            Wait.TimedOut
                        }
                    }
                landed = wait is Wait.Landed
                wait
            } finally {
                listener.cancel()
                // Every way out but a landed play (a failure, a timeout, a cancel, an exception) ends the watcher.
                if (!landed) watch.job.cancel()
            }
        }

    /** A running watcher: its [job], and [flow], which emits the end it saw (nothing if the watcher was cancelled). */
    private class Watch(
        val job: Job,
        val flow: Flow<PlaybackEnd>,
        val notes: Flow<PlayNote>,
    )

    /**
     * Starts watching the play whose generation [generation] will hold, in the watch scope, replacing the previous
     * watcher. It ends at the first [PlayerEvent.Ended] or [PlayerEvent.Failed] of that play, or at a
     * [PlayerEvent.Stalled] that no [PlayerEvent.Playing] follows within [PLAYING_TIMEOUT]. The result is kept, so a
     * collector that comes late still gets it. Subscribing is not dispatched, so no event after this call is missed.
     */
    @Suppress("LongMethod", "CyclomaticComplexMethod") // One collector with its three timers, kept together.
    private fun watchEnd(generation: CompletableDeferred<Long>): Watch {
        val result = CompletableDeferred<PlaybackEnd?>()
        val notes = Channel<PlayNote>(Channel.UNLIMITED)
        watching?.cancel()
        val job =
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                val watcher = currentCoroutineContext()[Job]
                var stall: Job? = null
                var seek: Job? = null
                var resume: Job? = null
                val held = HeldPlay()

                fun startStall(event: PlayerEvent.Stalled) {
                    stall?.cancel()
                    // The stall's own timer takes over from the resume's.
                    resume?.cancel()
                    stall =
                        launch {
                            delay(PLAYING_TIMEOUT)
                            result.complete(held.timedOut(event, PLAYING_TIMEOUT.inWholeMilliseconds))
                            watcher?.cancel()
                        }
                }
                player.events.collect { event ->
                    if (event.generation != generation.await()) return@collect
                    held.see(event, notes)
                    val end: PlaybackEnd? =
                        when (event) {
                            is PlayerEvent.Ended -> PlaybackEnd.Ended
                            is PlayerEvent.Failed -> held.failed(event)
                            else -> null
                        }
                    when {
                        end != null -> {
                            result.complete(end)
                            watcher?.cancel()
                        }

                        event is PlayerEvent.Stalled -> {
                            // Paused, or mid-seek: no stall to time; the seek has its own timer.
                            if (held.timesStalls) startStall(event)
                        }

                        event is PlayerEvent.Playing -> {
                            stall?.cancel()
                            seek?.cancel()
                            resume?.cancel()
                        }

                        event is PlayerEvent.Paused -> {
                            stall?.cancel()
                            resume?.cancel()
                        }

                        event is PlayerEvent.Resumed -> {
                            // Media3 stays BUFFERING through a resume, so a paused stall sends no new Stalled: time it.
                            stall?.cancel()
                            resume?.cancel()
                            resume =
                                launch {
                                    delay(PLAYING_TIMEOUT)
                                    result.complete(held.resumeTimedOut(event, PLAYING_TIMEOUT.inWholeMilliseconds))
                                    watcher?.cancel()
                                }
                        }

                        event is PlayerEvent.Seeking -> {
                            // The seek timer covers a stall now running; one that outlives the seek restarts below.
                            stall?.cancel()
                            resume?.cancel()
                            seek?.cancel()
                            seek =
                                launch {
                                    delay(PLAYING_TIMEOUT)
                                    result.complete(held.seekTimedOut(event, PLAYING_TIMEOUT.inWholeMilliseconds))
                                    watcher?.cancel()
                                }
                        }

                        event is PlayerEvent.SeekDone -> {
                            seek?.cancel()
                            // A stall that began or ran during the seek and is still open is timed from here.
                            held.openStall?.takeIf { held.timesStalls }?.let(::startStall)
                        }
                    }
                }
            }
        job.invokeOnCompletion {
            result.complete(null)
            notes.close()
        }
        watching = job
        return Watch(job, flow { result.await()?.let { emit(it) } }, notes.receiveAsFlow())
    }

    /**
     * What the watcher knows of one play that reached playing, for its stall notes and its failure's numbers: when it
     * first played, how many times it stalled, and the open stall. Used from the watcher's collector only.
     */
    private class HeldPlay {
        private var playedAt = NO_TIME
        private var stallAt = NO_TIME
        private var stalls = 0
        private var paused = false
        private var resuming = false
        private var seeking = false
        private var pausedPositionMs = PlayerEvent.NOT_KNOWN

        /** The last [PlayerEvent.Stalled] not yet ended by a Playing or a pause, noted or not. */
        var openStall: PlayerEvent.Stalled? = null
            private set

        /** False while paused or mid-seek: a [PlayerEvent.Stalled] then is no stall to time. */
        val timesStalls get() = !paused && !seeking

        fun see(
            event: PlayerEvent,
            notes: Channel<PlayNote>,
        ) {
            when (event) {
                is PlayerEvent.Playing -> {
                    if (playedAt == NO_TIME) playedAt = event.atMs
                    closeStall(event.atMs, notes)
                    paused = false
                    resuming = false
                    seeking = false
                    openStall = null
                }

                is PlayerEvent.Paused -> {
                    // A pause closes an open stall, so the reporter's stall flag clears (paused time is not counted).
                    closeStall(event.atMs, notes)
                    paused = true
                    pausedPositionMs = event.positionMs
                    openStall = null
                }

                is PlayerEvent.Resumed -> {
                    paused = false
                    resuming = true
                }

                is PlayerEvent.Seeking -> {
                    seeking = true
                }

                is PlayerEvent.SeekDone -> {
                    seeking = false
                }

                is PlayerEvent.Stalled -> {
                    // A slow first segment after a resume (ADR-0021, 7) and a seek's buffering are normal, not stalls.
                    if (!paused) openStall = event
                    if (timesStalls && !resuming) noteStall(event, notes)
                }

                else -> {
                    Unit
                }
            }
        }

        private fun noteStall(
            event: PlayerEvent.Stalled,
            notes: Channel<PlayNote>,
        ) {
            if (playedAt != NO_TIME && ++stalls <= MAX_STALL_NOTES) {
                stallAt = if (event.atMs < 0) NO_TIME else event.atMs
                notes.trySend(PlayNote.Stall(event.positionMs, event.bufferedMs, since(event.atMs)))
            }
        }

        private fun closeStall(
            atMs: Long,
            notes: Channel<PlayNote>,
        ) {
            if (stallAt != NO_TIME) notes.trySend(PlayNote.Resumed(atMs - stallAt))
            stallAt = NO_TIME
        }

        fun failed(event: PlayerEvent.Failed) =
            PlaybackEnd.Failed(
                event.errorCode,
                event.httpStatus ?: -1,
                since(event.atMs),
                event.positionMs,
                event.bufferedMs,
                stalls,
            )

        /** The failure of a stall that [Stalled] began and no Playing ended within [waitedMs]. */
        fun timedOut(
            stall: PlayerEvent.Stalled,
            waitedMs: Long,
        ) = PlaybackEnd.Failed(
            STALLED,
            -1,
            since(stall.atMs).let { if (it < 0) it else it + waitedMs },
            stall.positionMs,
            stall.bufferedMs,
            stalls,
        )

        /** The failure of a resume that no Playing, pause, seek or Stalled followed within [waitedMs]. */
        fun resumeTimedOut(
            resume: PlayerEvent.Resumed,
            waitedMs: Long,
        ) = PlaybackEnd.Failed(
            STALLED,
            -1,
            since(resume.atMs).let { if (it < 0) it else it + waitedMs },
            pausedPositionMs,
            -1,
            stalls,
        )

        /**
         * The failure of a seek that [Seeking] began and no SeekDone or Playing ended within [waitedMs]. Its
         * `positionMs` is the position before the seek, and `bufferedMs` -1 means unknown.
         */
        fun seekTimedOut(
            seek: PlayerEvent.Seeking,
            waitedMs: Long,
        ) = PlaybackEnd.Failed(
            SEEK_TIMEOUT,
            -1,
            since(seek.atMs).let { if (it < 0) it else it + waitedMs },
            seek.fromMs,
            -1,
            stalls,
        )

        private fun since(atMs: Long) = if (playedAt == NO_TIME || atMs < 0) -1L else atMs - playedAt
    }

    /**
     * Ends the server's encode for [resolved], if it started one, without making the caller wait for the server: the
     * call runs in the background and is tracked, so [close] can await it. It is outside the caller's cancellation (a
     * cancel never loses a stop) and its failure is swallowed, as a failed stop always was. A flip away from a
     * transcode would otherwise hold the next tune for the round trips of the stop (issue #392).
     */
    private fun stopEncode(
        session: Session,
        resolved: ResolvedPlayback,
    ) {
        launchStop(session, resolved)
    }

    /** [stopEncode], then waits for the server's answer, even if the caller is cancelled meanwhile. */
    private suspend fun stopEncodeNow(
        session: Session,
        resolved: ResolvedPlayback,
    ) {
        val job = launchStop(session, resolved) ?: return
        withContext(NonCancellable) { job.join() }
    }

    @Suppress("TooGenericExceptionCaught") // A failed stop must not take the app down from a background coroutine.
    private fun launchStop(
        session: Session,
        resolved: ResolvedPlayback,
    ): Job? {
        // Direct play started no encode on the server; direct stream and transcode did.
        val playSession: PlaySessionId =
            resolved.playSession?.takeUnless { resolved.route == Route.DIRECT_PLAY } ?: return null
        // On its own scope, so a cancel of the caller or of the watch scope cannot lose it; [close] awaits it.
        // Started undispatched, so a stop that does not wait is done before this returns.
        return stopScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                server.stopEncoding(session, playSession)
            } catch (
                @Suppress("SwallowedException") e: Exception,
            ) {
                // Nothing more can be done for an encode the server would not stop: it is only counted (#393).
                onStopFailed(e.javaClass.logName().ifEmpty { UNEXPECTED })
            }
        }
    }

    private companion object {
        const val NO_TIME = Long.MIN_VALUE
        val CLOSE_STOP_WAIT = 3.seconds
        val PLAYING_TIMEOUT = 20.seconds
        val COLD_PLAYING_TIMEOUT = 45.seconds
        val FIRST_FRAME_WAIT = 2.seconds
        const val TIMEOUT = "Timeout"
        const val STALLED = "StallTimeout"
        const val SEEK_TIMEOUT = "SeekTimeout"
        const val MAX_STALL_NOTES = 20
        const val UNEXPECTED = "Unexpected"
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_FORBIDDEN = 403
    }
}

/** A name per error, written out so a rename of a class cannot change what a log or a matrix row says. */
@Suppress("CyclomaticComplexMethod") // One branch per error: the closed set is the point.
private fun MediaServerError.stableName(): String =
    when (this) {
        is MediaServerError.DnsFailure -> "DnsFailure"
        is MediaServerError.ConnectionRefused -> "ConnectionRefused"
        is MediaServerError.NetworkUnreachable -> "NetworkUnreachable"
        is MediaServerError.Timeout -> "Timeout"
        is MediaServerError.TlsUntrusted -> "TlsUntrusted"
        is MediaServerError.TlsHostnameMismatch -> "TlsHostnameMismatch"
        is MediaServerError.TlsCertificateExpired -> "TlsCertificateExpired"
        is MediaServerError.TlsCertificateNotYetValid -> "TlsCertificateNotYetValid"
        is MediaServerError.TlsCertificateChanged -> "TlsCertificateChanged"
        is MediaServerError.TlsHandshakeFailed -> "TlsHandshakeFailed"
        is MediaServerError.NotTls -> "NotTls"
        is MediaServerError.HttpUnauthorized -> "HttpUnauthorized"
        is MediaServerError.HttpForbidden -> "HttpForbidden"
        is MediaServerError.NotAMediaServer -> "NotAMediaServer"
        is MediaServerError.UnsupportedVersion -> "UnsupportedVersion"
        is MediaServerError.ServerNotSetUp -> "ServerNotSetUp"
        is MediaServerError.Redirected -> "Redirected"
        is MediaServerError.CleartextNotConfirmed -> "CleartextNotConfirmed"
        is MediaServerError.SessionExpired -> "SessionExpired"
        is MediaServerError.ServerMismatch -> "ServerMismatch"
        is MediaServerError.QuickConnectDisabled -> "QuickConnectDisabled"
        is MediaServerError.NotSupported -> "NotSupported"
        is MediaServerError.ServerError -> "ServerError"
        is MediaServerError.InvalidAddress -> "InvalidAddress"
        is MediaServerError.NotFound -> "NotFound"
        is MediaServerError.Unknown -> "Unknown"
    }

/** The server no longer accepts this session: sign in again (ADR-0016, 4). */
private fun MediaServerError.refusesSession(): Boolean =
    this is MediaServerError.HttpUnauthorized ||
        this is MediaServerError.HttpForbidden ||
        this is MediaServerError.SessionExpired

/**
 * This play with its start moved to [start]. The URL does not carry the start (the player seeks, for HLS as for direct
 * play), so only the source's start and the start the seek check judges against change.
 */
private fun ResolvedPlayback.startingAt(start: Duration): ResolvedPlayback =
    copy(source = source.copy(playerStart = start), requested = start)

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.lineup.ChannelAiring
import tv.stationbreak.core.domain.lineup.ChannelOnAir
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.logName
import tv.stationbreak.core.model.ChannelId
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** The tune line's `via` for a channel picked in the guide, or by Watch on the channels screen over it. */
private const val VIA_GUIDE = "guide"
private const val VIA_CHANNELS = "channels"

/** When the viewer last pressed a key for a flip, and how long the settle waited after it (for [TuneReport.Flip]). */
internal class FlipTiming(
    val lastCommandAt: Instant,
    val settleMs: Long,
    /** What made the commit when it was not a key on live TV: `guide` or `channels`; null for a flip, Menu. */
    val via: String? = null,
) {
    private var logged = false

    /** Time spent in the commit's schedule lookups, once it has looked (-1 before). */
    var lookupMs = TuneReport.NOT_SEPARATE

    /** When the commit was sent to the machine; set by the machine, to time the hand-over. */
    var sentAt: Instant? = null

    /** From [sentAt] to the new sitting's tune starting (-1 until a tune starts). */
    var handoverMs = TuneReport.NOT_SEPARATE

    /** True the first time only: a flip writes one line, whoever gets to it first. */
    fun claim(): Boolean = !logged.also { logged = true }
}

/**
 * Which channel the next sitting is on: [first] is what was on it at the commit, or null to choose as spec 14 does (the
 * saved channel, else the first with something on). [flip] is set when a flip asked for it. [resume] is a kept paused
 * place (spec 20): its channel is chosen when it is on air, and the sitting returns to the place if the return rules
 * keep it.
 */
internal class SitRequest(
    val first: ChannelOnAir?,
    val flip: FlipTiming?,
    val resume: Place? = null,
    /** Which way the flip that made this request went, null when it was not a flip's step (Menu, the guide). */
    val direction: FlipDirection? = null,
)

/**
 * The channel being watched and the one before it, for Menu. Both are written from the sitting and from [Flipper], and
 * [moveTo] is idempotent, so whichever sees a channel change first sets it and the other changes nothing. Kept for this
 * run only (design: not persisted).
 */
internal class Tuned {
    // Volatile: the screen reads it on a key press (the guide opens on it) while the run writes it.
    @Volatile
    var playing: ChannelAiring? = null
        private set

    var previous: ChannelId? = null
        private set

    /**
     * The saved channel the run is about to tune, known as soon as it is read and before the schedule says what is
     * on it. A cold start spends seconds between the two, and the guide opened in that time would otherwise find no
     * channel to open on (#1215). Never replaces [playing].
     */
    @Volatile
    var expected: ChannelId? = null
        private set

    fun expect(channel: ChannelId?) {
        expected = channel
    }

    @Synchronized
    fun moveTo(channel: ChannelAiring) {
        val was = playing
        if (was != null && was.id != channel.id) previous = was.id
        playing = channel
    }
}

// The states with no channel on the screen: nothing to flip from.
private val OFF_SCREEN: Set<LiveState> =
    setOf(LiveState.NoChannels, LiveState.BuildingChannels, LiveState.NoLibraries, LiveState.SignedOut)

/**
 * Flipping (spec 15): follows the viewer's [LiveCommand]s and asks for a new sitting with [start] when a flip commits.
 * It never touches the running sitting: [LiveState.Choosing] is only laid over the screen ([Screen]), so the old
 * channel plays on while the number moves, and the commit is the one place a sitting is replaced (the machine's
 * `collectLatest` cancels the old sitting, which stops the tuner, before the new one starts). Commands are handled one
 * at a time; only the settle runs beside them, and each command cancels a pending settle before it acts. It does not
 * wait for the settle to stop: a schedule lookup can run on for seconds (a day being built), and the number must keep
 * moving meanwhile. A cancelled settle never reaches [land], so a commit is either whole or never began, and the flip
 * it had begun is logged as superseded. The collector never waits on the schedule either: presses made before there is
 * a lineup to step through are queued and applied, in order, when a read launched for them arrives, and Menu looks its
 * channel up in a job of its own.
 */
@Suppress("LongParameterList", "TooManyFunctions") // The machine's ports, one for one; one flip, step by step.
internal class Flipper(
    private val schedule: ScheduleSource,
    private val clock: Clock,
    private val timings: LiveTimings,
    private val screen: Screen,
    private val tuned: Tuned,
    private val report: (TuneReport) -> Unit,
    private val scope: CoroutineScope,
    private val earlyLineup: suspend () -> EarlyLineup?,
    private val cardLineup: suspend () -> FlipOrder,
    private val start: (SitRequest) -> Unit,
) {
    // The lineup as of the last refresh, read off the key path (a sitting starting). A press uses it and reads the
    // lineup itself only when there is none yet.
    private var cached: FlipOrder? = null
    private var refreshing: Job? = null

    // The snapshot a run of presses steps through: the cache as of the first press after a commit.
    private var order: FlipOrder? = null

    // Where a commit would go; null before the first press after a commit.
    private var target: ChannelAiring? = null
    private var settling: Job? = null

    // The last step's settle, to start again with another wait (the key held, or let go), the key's last down or repeat
    // it counts from, and whether it is still waiting rather than committing. The flip key is down from a Flip to its
    // FlipReleased; the held key's pace.
    private var resettle: (suspend (pressedAt: Instant, wait: Duration) -> Unit)? = null
    private var lastDownAt: Instant? = null
    private var waiting = false
    private var keyDown = false
    private val held =
        HeldFlip(timings.flipRepeatDelay, timings.flipRepeatEvery, timings.flipFastAfter, timings.flipFastEvery)

    // Presses made while there was no lineup to step through, and the read being made for them.
    private val queued = ArrayList<Pair<FlipDirection, Instant>>()
    private var reading: Job? = null

    // Presses made before the first sitting had a channel, and the read of the lineup list for their banner.
    private val early = EarlyPresses()
    private var earlyRead: Job? = null
    private var earlyShown = false

    // The channel the guide picked before the first sitting had a channel (#442), with the tune line's via, tuned
    // once it has one.
    private var heldPick: Pair<ChannelId, String>? = null

    // Menu's lookups of the previous channel, in the order pressed, while they are running.
    private val recalls = ArrayList<Job>()

    // The guide's tune, while its lookup runs; a newer press or tune replaces it.
    private var tuning: Job? = null

    /**
     * Drops the cached lineup: the On channels or their numbers changed (the channels screen), so the next press builds
     * its order afresh. A run of presses already moving keeps the order it took ([order]); the drop applies at its
     * next build. A refresh in flight is cancelled, as it may carry the old lineup, and a new one starts (so the next
     * press does not pay the read). A read outside it (find() keeping what it read, readThenStep holding a lineup read
     * before the drop) can still write the old lineup; the next landing's refresh heals that.
     */
    fun lineupChanged() {
        cached = null
        refresh()
    }

    /** Reads the lineup in the background for the presses to come; a read still running is replaced. */
    fun refresh() {
        refreshing?.cancel()
        refreshing =
            scope.launch {
                try {
                    cached = FlipOrder(schedule.airings(clock.now()))
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
                ) {
                    // Keep the last good snapshot; a press reads for itself if there is none.
                }
            }
        anchored()
    }

    /**
     * The first sitting has a channel: presses made before are applied now, as one flip from where it landed. Decided
     * on the sitting having been given a channel, not on [onScreen]: the screen still shows what it showed before
     * (the card, or no channels) until the sitting writes its first state.
     *
     * The applied flip's timing counts from the cold-launch press, so its settle and time to playing include the wait
     * for the first sitting.
     */
    private fun anchored() {
        if (tuned.playing == null || releaseHeldPick() || early.isEmpty) return
        earlyRead?.cancel()
        val presses = early.take()
        // Each press the viewer waited out is a commit that the next one absorbed.
        // Appended: an earlier hand-off's logged presses may still wait in [queued].
        earlyLogged += writeLines(presses, presses.size - 1, "superseded")
        earlyTail = presses.last()
        queued += presses
        if (reading?.isActive != true) reading = scope.launch { readThenStep(fromEarly = true) }
    }

    /**
     * Tunes the guide's pick made before there was an account to tune with, now from the landed channel; true when
     * there was one (it replaces the early presses, as a guide tune does).
     */
    private fun releaseHeldPick(): Boolean {
        val (pick, via) = heldPick ?: return false
        heldPick = null
        if (pick != tuned.playing?.id) tune(pick, via)
        return true
    }

    /**
     * Writes a line for each of the first [count] [presses] that waited out the settle before the next (or now), and
     * returns those presses (the very objects, not equal ones).
     */
    private fun writeLines(
        presses: List<Press>,
        count: Int,
        outcome: String,
    ): List<Press> {
        val now = clock.now()
        val written = ArrayList<Press>()
        for (i in 0 until count) {
            val at = presses[i].second
            if ((presses.getOrNull(i + 1)?.second ?: now) - at < timings.flipSettle) continue
            report(FlipTiming(at, timings.flipSettle.inWholeMilliseconds).ended(outcome, now))
            written += presses[i]
        }
        return written
    }

    /**
     * Presses still waiting for a first sitting will never be acted on: the run is ending ([outcome] `abandoned`), or a
     * newer intent replaced them (`superseded`).
     */
    fun abandonEarly(outcome: String = "abandoned") {
        earlyRead?.cancel()
        val presses = early.take()
        writeLines(presses, presses.size, outcome)
        if (earlyShown) screen.drop()
        earlyShown = false
    }

    /** The last early press, until its settle owns its line (or the read for it failed and wrote one). */
    private var earlyTail: Press? = null

    // The early presses before the tail that already have their line, while they wait in [queued] (by identity).
    private var earlyLogged: List<Press> = emptyList()

    /** The lineup as of the last refresh, or a fresh read when there is none yet (not kept: a refresh sets it). */
    suspend fun lineup(): FlipOrder {
        // A refresh in flight is the read being made: wait for it rather than read the lineup twice. A newer refresh
        // cancels it (the waiter wakes with nothing cached), so look again while one is still running.
        while (true) {
            cached?.let { return it }
            val running = refreshing?.takeIf { it.isActive } ?: break
            running.join()
        }
        return FlipOrder(schedule.airings(clock.now()))
    }

    /**
     * One command, at once (nothing here suspends; a settle carries on in the run's scope). [overlay] sees it first:
     * the overlays' commands are its alone, and a flip's key also keeps the actions banner up. A command that throws
     * is dropped, not fatal.
     */
    fun handle(
        command: LiveCommand,
        overlay: (LiveCommand) -> Unit = {},
    ) = guarded {
        overlay(command)
        when (command) {
            is LiveCommand.Flip -> flip(command)

            LiveCommand.FlipReleased -> released()

            LiveCommand.Previous -> recall()

            is LiveCommand.Tune -> tune(command.channel, if (command.fromChannels) VIA_CHANNELS else VIA_GUIDE)

            LiveCommand.ShowBanner, LiveCommand.ShowInfo, LiveCommand.DismissOverlay, LiveCommand.CloseInfo -> Unit

            // The overlays' (Overlays.handle); Choose also goes to the sitting (LiveChannel.follow).
            is LiveCommand.OpenPicker, is LiveCommand.Choose -> Unit

            // The sitting's inbox takes these (LiveChannel.routeTransport), not the flipper.
            LiveCommand.PlayPause, LiveCommand.Play, LiveCommand.Pause, is LiveCommand.Seek,
            LiveCommand.SeekReleased, LiveCommand.GoLive,
            -> Unit
        }
    }

    /** Runs [block], one command's work: if it throws, the command is dropped with a line, never fatal to the run. */
    fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            failed(e)
        }
    }

    private val onScreen: Boolean
        get() = screen.value !in OFF_SCREEN

    /**
     * A press steps at once. A held key's repeat steps only when [held] says it is due, on the key events' own times;
     * between steps it only starts the release fallback again. While the key is down nothing is tuned (#430).
     */
    private fun flip(command: LiveCommand.Flip) {
        val now = clock.now()
        val keyAtMs = command.atMs ?: now.toEpochMilliseconds()
        keyDown = true
        lastDownAt = now
        when {
            !command.repeat -> held.press(keyAtMs)
            !held.repeatSteps(keyAtMs) -> return settleAgain(now, timings.flipReleaseFallback)
        }
        press(command.direction, now)
    }

    /**
     * The flip key came up (R55): the commit is at the later of the last down or repeat plus the settle, and now. A tap
     * commits at its press plus the settle, as a flip always did; a key held past that commits at once.
     */
    private fun released() {
        if (!keyDown) return
        keyDown = false
        val downAt = lastDownAt ?: return
        val left = (downAt + timings.flipSettle - clock.now()).coerceAtLeast(Duration.ZERO)
        settleAgain(downAt, left)
    }

    /**
     * Starts the pending settle again on the same channel, waiting [wait] from now; [pressedAt] is the press its flip
     * line counts from. Only while it is still waiting: a commit already looking its channel up is left alone.
     */
    private fun settleAgain(
        pressedAt: Instant,
        wait: Duration,
    ) {
        val again = resettle.takeIf { waiting && settling?.isActive == true } ?: return
        settling?.cancel()
        settling = scope.launch { again(pressedAt, wait) }
    }

    private fun press(
        direction: FlipDirection,
        now: Instant,
    ) {
        // Cancelled, not joined: the number must not wait for a commit's lookup to unwind.
        settling?.cancel()
        tuning?.cancel()
        recalls.forEach {
            dropped("menu-superseded")
            it.cancel()
        }
        if (!onScreen) {
            dropped("off-screen")
            abandonEarly()
        } else if (tuned.playing == null) {
            holdEarly(direction, now)
        } else {
            stepOrQueue(direction, now)
        }
    }

    private fun stepOrQueue(
        direction: FlipDirection,
        now: Instant,
    ) {
        val steps = order ?: cached
        if (steps == null || queued.isNotEmpty()) {
            // No lineup yet: the collector must not wait for the read. Presses behind this one queue in order.
            queued += direction to now
            if (reading?.isActive != true) reading = scope.launch { readThenStep() }
            return
        }
        step(steps, direction, now)
    }

    /**
     * A press before the first sitting: kept, never dropped. The banner follows it as soon as the lineup list is
     * loaded, read in a job of its own so the collector never waits for it (nor for the day build). With no saved
     * channel in the lineup there is no banner (see [EarlyPresses]); the press is still kept.
     */
    private fun holdEarly(
        direction: FlipDirection,
        pressedAt: Instant,
    ) {
        heldPick = null
        early.add(direction, pressedAt)
        if (early.lineup != null) {
            showEarly()
        } else if (earlyRead?.isActive != true) {
            earlyRead = scope.launch { readEarly() }
        }
    }

    private suspend fun readEarly() {
        early.lineup =
            try {
                earlyLineup()
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
            ) {
                // No early banner; the presses still wait for the sitting.
                null
            }
        if (tuned.playing == null) showEarly()
    }

    private fun showEarly() {
        if (early.isEmpty) return
        val next = early.target() ?: return
        earlyShown = true
        screen.choose(LiveState.Choosing(next.tag(), overPicture = false))
    }

    /** Reads the lineup for the presses that queued, then applies them in the order they were made. */
    private suspend fun readThenStep(fromEarly: Boolean = false) {
        val steps =
            try {
                lineup()
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                queued.clear()
                earlyLogged = emptyList()
                closeEarlyTail("failed")
                failed(e)
                return
            }
        val presses = queued.toList()
        queued.clear()
        // Early presses were pressed against a screen that has not caught up with the sitting yet.
        presses.forEach { (direction, at) ->
            if (fromEarly || onScreen) step(steps, direction, at) else dropped("off-screen-queued")
        }
        earlyTail = null
        // Safe to clear all: nothing above suspends after [lineup] returns ([step] is not a suspend function) and the
        // flip state is collected on one coroutine, so a hand-off ([anchored]) cannot add entries between the
        // [queued] snapshot and this clear. One that arrived during the read is in [queued] and was applied above.
        earlyLogged = emptyList()
    }

    private fun closeEarlyTail(outcome: String) {
        val (_, at) = earlyTail ?: return
        earlyTail = null
        val now = clock.now()
        report(FlipTiming(at, timings.flipSettle.inWholeMilliseconds).ended(outcome, now))
    }

    /** Moves the number one step from where the last press left it and starts the settle. */
    private fun step(
        steps: FlipOrder,
        direction: FlipDirection,
        pressedAt: Instant,
    ) {
        val playing =
            tuned.playing ?: run {
                dropped("no-anchor")
                return
            }
        settling?.cancel()
        order = steps
        val next = steps.step(target?.number ?: playing.number, direction)
        if (next == null) {
            // Nowhere to go: take down a banner the early presses put up.
            dropped("nowhere-to-go")
            if (earlyShown) screen.drop()
            earlyShown = false
            return
        }
        earlyShown = false
        target = next
        screen.choose(LiveState.Choosing(next.tag(), overPicture = screen.pictureUp))
        val again: suspend (Instant, Duration) -> Unit = { at, wait -> settle(steps, next, direction, at, wait) }
        resettle = again
        // A key still down waits for its release (or the fallback); one already up settles now.
        val wait = if (keyDown) timings.flipReleaseFallback else timings.flipSettle
        waiting = true
        settling = scope.launch { again(pressedAt, wait) }
    }

    /** Waits [wait] (the settle, or the fallback for a lost release), then commits to [chosen]. */
    @Suppress("LongParameterList") // The step's choice and how long to wait for it.
    private suspend fun settle(
        steps: FlipOrder,
        chosen: ChannelAiring,
        direction: FlipDirection,
        pressedAt: Instant,
        wait: Duration,
    ) {
        var timing: FlipTiming? = null
        try {
            waiting = true
            delay(wait)
            waiting = false
            timing = FlipTiming(pressedAt, (clock.now() - pressedAt).inWholeMilliseconds)
            commit(steps, chosen, direction, timing)
        } catch (e: CancellationException) {
            unresolved(timing)
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            // A lookup that failed on its way out of a cancel is that cancel, not a fault of the newer presses.
            if (currentCoroutineContext().isActive) {
                failed(e)
                close(timing, "failed")
            } else {
                unresolved(timing)
            }
        }
    }

    /**
     * Writes the line of a flip that was committed (the settle ran out) but stopped before it was handed to a sitting:
     * a newer press replaced it (superseded) or the run ended (abandoned). A flip never sent has no sitting to log it.
     */
    private fun unresolved(timing: FlipTiming?) = close(timing, if (scope.isActive) "superseded" else "abandoned")

    /** Writes [timing]'s line with [outcome], unless it was handed to a sitting or already has its line. */
    private fun close(
        timing: FlipTiming?,
        outcome: String,
    ) {
        if (timing == null || timing.sentAt != null || !timing.claim()) return
        report(timing.ended(outcome, clock.now()))
    }

    /**
     * Commit to [chosen]; a channel with nothing on the air is stepped past in [direction], at most once round the
     * order, and if none has anything on the sitting chooses as it does at start. This is the one point where a flip
     * becomes a tune.
     */
    private suspend fun commit(
        steps: FlipOrder,
        chosen: ChannelAiring,
        direction: FlipDirection,
        timing: FlipTiming,
    ) {
        var candidate: ChannelAiring? = chosen
        var onAir: ChannelOnAir? = null
        var looked = 0
        var lookupMs = 0L
        while (candidate != null && onAir == null && looked < steps.size) {
            val lookedAt = clock.now()
            onAir = schedule.onAir(candidate.id, lookedAt, Sitting.WINDOW)
            lookupMs += (clock.now() - lookedAt).inWholeMilliseconds
            // A lookup that ran on past a newer press must not land: only the newest press commits.
            currentCoroutineContext().ensureActive()
            if (onAir == null) candidate = steps.step(candidate.number, direction)
            looked++
        }
        timing.lookupMs = lookupMs
        land(onAir, chosen, timing, direction)
    }

    /**
     * Menu: the channel before this one, now. The lookup runs in its own job so the collector, and the number, never
     * wait on it; a number press cancels it. Menu twice in a row is two commits, so each waits for the one before.
     */
    private fun recall() {
        // Menu is the newer intent: presses still waiting for a lineup are not applied after it. Only when it can act:
        // with no previous channel it does nothing, and must not take a queued press with it. The presses are held
        // aside until it is known that Menu has a channel to go to: if it has not (the channel is gone or off the air),
        // they go back to the queue and are applied (#399).
        var held: List<Press> = emptyList()
        if (tuned.previous != null && tuned.playing != null && onScreen) {
            reading?.cancel()
            held = queued.toList()
            queued.clear()
            // A guide tune still looking its channel up is older too: it must not land after Menu.
            tuning?.cancel()
        }
        val before = recalls.lastOrNull()
        lateinit var job: Job
        var nowhere = false
        job =
            scope.launch(start = CoroutineStart.LAZY) {
                try {
                    // Cancelled here (a press came first) it has no timing yet, so there is no flip line to write.
                    before?.join()
                    nowhere = previous()
                    if (nowhere) restoreHeld(held)
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    // Cancelled meanwhile, the failure belongs to a flip a newer press replaced: it is not reported.
                    if (currentCoroutineContext().isActive) failed(e)
                } finally {
                    recalls.remove(job)
                }
            }
        // However it ends (even cancelled before it began), a press held aside that was not given back leaves its line.
        job.invokeOnCompletion { if (!nowhere) dropHeld(held) }
        recalls += job
        job.start()
    }

    /** Menu took the place of the presses [held] aside: each leaves its line. */
    private fun dropHeld(held: List<Press>) = repeat(held.size) { dropped("superseded-by-menu") }

    /** Menu had nowhere to go: the presses [held] aside for it go back in front of the queue and are applied. */
    private fun restoreHeld(held: List<Press>) {
        if (held.isEmpty()) return
        queued.addAll(0, held)
        if (reading?.isActive != true) reading = scope.launch { readThenStep() }
    }

    /**
     * Goes to the channel before this one. Nothing happens when there is no previous channel, or it is gone or off the
     * air. True when it had nowhere to go for that reason (gone or off the air): the presses held aside for it are
     * still wanted. Every other end (it landed, a commit beat it, it failed) is the newer intent's.
     */
    @Suppress("ReturnCount") // One way out per outcome, each with its line.
    private suspend fun previous(): Boolean {
        val now = clock.now()
        val wanted = tuned.previous?.takeIf { tuned.playing != null && onScreen }
        if (wanted == null) {
            dropped(
                when {
                    !onScreen -> "menu-off-screen"
                    tuned.playing == null -> "menu-no-anchor"
                    else -> "menu-no-previous"
                },
            )
            return true
        }
        // Menu is a commit: from here it owes a flip line, `superseded` if a newer press replaces it.
        val timing = FlipTiming(now, 0)
        try {
            val lookedAt = clock.now()
            val steps = order ?: lineup()
            val onAir = steps.byId(wanted)?.let { schedule.onAir(it.id, lookedAt, Sitting.WINDOW) }
            // A lookup that ran on past a newer press must not touch that press's settle or overlay.
            currentCoroutineContext().ensureActive()
            if (onAir == null) {
                dropped("menu-previous-off-air")
                close(timing, "off-air")
                return true
            }
            timing.lookupMs = (clock.now() - lookedAt).inWholeMilliseconds
            settling?.cancelAndJoin()
            // A settle that finished while this looked would have moved the channel on: leave that commit be.
            if (tuned.previous != wanted) {
                // The commit that landed meanwhile owns the screen: Menu has nothing left to do, and says so.
                dropped("menu-superseded-by-commit")
                close(timing, "superseded")
                return false
            }
            land(onAir, onAir.channel, timing)
            return false
        } catch (e: CancellationException) {
            unresolved(timing)
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            // As in [settle]: the failure first, then the flip's line; a cancel meanwhile is not a failure.
            if (currentCoroutineContext().isActive) {
                failed(e)
                close(timing, "failed")
            } else {
                unresolved(timing)
            }
            return false
        }
    }

    /**
     * The guide's Select on a program on now: [channel], at once. The newest intent, like Menu: a flip still settling,
     * a Menu lookup and presses waiting for a lineup are dropped. The lookup runs in a job of its own, so the collector
     * never waits on it, and the landing is a flip's commit ([land]): the same tune line, Menu back to the channel
     * before, the look-ahead from the new channel.
     */
    private fun tune(
        channel: ChannelId,
        via: String,
    ) {
        heldPick = null
        settling?.cancel()
        recalls.forEach {
            dropped("menu-superseded")
            it.cancel()
        }
        reading?.cancel()
        // One line per press: the early press handed on last has its flip's line (closed below), not a dropped one too.
        // Compared by identity: two presses can be equal (same direction, same instant) and are still two presses.
        val tail = earlyTail
        queued.forEach { press ->
            if (press !== tail && earlyLogged.none { it === press }) dropped("superseded-by-tune")
        }
        queued.clear()
        earlyLogged = emptyList()
        // Early presses too: stepped from the guide's channel once it plays, they would undo the viewer's pick.
        closeEarlyTail("superseded")
        abandonEarly("superseded")
        tuning?.cancel()
        // Started at once, not queued behind the frame: the card goes up in the step that closed the guide.
        tuning = scope.launch(start = CoroutineStart.UNDISPATCHED) { tuneTo(channel, via) }
    }

    /**
     * False when the guide's pick cannot be tuned now: off screen it is dropped; before the first sitting has a channel
     * there is no account to tune with yet (a cold launch, #442), so it waits for the sitting ([anchored]), which
     * lands as it would have meanwhile. A later flip press replaces it.
     */
    private fun tuneNowOrHold(
        channel: ChannelId,
        via: String,
    ): Boolean {
        when {
            !onScreen -> dropped("tune-off-screen")
            tuned.playing == null -> heldPick = channel to via
            else -> return true
        }
        return false
    }

    private suspend fun tuneTo(
        channel: ChannelId,
        via: String,
    ) {
        if (!tuneNowOrHold(channel, via)) return
        // From here a commit: it owes a flip line, `superseded` if a newer press replaces it.
        val timing = FlipTiming(clock.now(), 0, via = via)
        try {
            // The lookup can take many seconds (every channel's day is built first), so the channel's number and name
            // are up over snow from the press, never over plain black: at once when the cached lineup has the channel,
            // else as soon as the lineup list says (beside the lookup, which never waits for it). Cancelled, not
            // joined: it cannot overwrite a tune that has landed only because this machine runs on Main (one thread),
            // so the cancel below takes effect before the landing below.
            val known = cached?.byId(channel)?.tag()
            val card =
                if (known != null) null else scope.launch(start = CoroutineStart.UNDISPATCHED) { showCard(channel) }
            if (known != null) screen.choose(LiveState.Choosing(known, overPicture = screen.pictureUp))
            val lookedAt = clock.now()
            val onAir =
                try {
                    find(channel)?.let { schedule.onAir(it.id, lookedAt, Sitting.WINDOW) }
                } finally {
                    card?.cancel()
                }
            // A lookup that ran on past a newer press must not land.
            currentCoroutineContext().ensureActive()
            if (onAir == null) {
                dropped("tune-off-air")
                // A number a cancelled flip had put up goes with it, and so does this tune's own card.
                screen.drop()
                order = null
                target = null
                return
            }
            timing.lookupMs = (clock.now() - lookedAt).inWholeMilliseconds
            land(onAir, onAir.channel, timing)
        } catch (e: CancellationException) {
            unresolved(timing)
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            if (currentCoroutineContext().isActive) {
                failed(e)
                close(timing, "failed")
            } else {
                unresolved(timing)
            }
        }
    }

    // The number and name of [channel] from the lineup list, which needs no day built, over snow (the old picture is
    // going and the new one is not up: a card over nothing is plain black); nothing is shown when it is not there. A
    // cancel (the lookup ended) stops it before it shows anything.
    private suspend fun showCard(channel: ChannelId) {
        val tag =
            try {
                cardLineup().byId(channel)?.tag()
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
            ) {
                null
            }
        if (tag != null) screen.choose(LiveState.Choosing(tag, overPicture = screen.pictureUp))
    }

    /**
     * [channel] in the lineup. The guide can show a channel the cached lineup does not have yet (one that came back on
     * the air, #299), so a miss on the cached lineup reads it again, and keeps what it read for the presses to come. A
     * lineup that was just read (nothing was cached) is not read twice.
     */
    private suspend fun find(channel: ChannelId): ChannelAiring? {
        val wasCached = cached != null
        val order = lineup()
        val found = order.byId(channel)
        if (found != null || !wasCached) return found
        val fresh = FlipOrder(schedule.airings(clock.now()))
        cached = fresh
        return fresh.byId(channel)
    }

    /**
     * Starts a sitting on [onAir]. The number stays up over snow until that sitting writes its first state. A landing
     * on the channel already playing (a full wrap) tunes nothing and drops the number.
     */
    private fun land(
        onAir: ChannelOnAir?,
        chosen: ChannelAiring,
        timing: FlipTiming,
        direction: FlipDirection? = null,
    ) {
        order = null
        target = null
        if (onAir != null && onAir.channel.id == tuned.playing?.id) {
            screen.wrapBack()
            return
        }
        onAir?.let { tuned.moveTo(it.channel) }
        screen.commit(LiveState.Choosing((onAir?.channel ?: chosen).tag(), overPicture = false))
        start(SitRequest(onAir, timing, direction = direction))
    }

    /** A flip that broke on an unexpected exception: report its class name only, and show the channel again. */
    private fun failed(error: Exception) {
        report(TuneReport.Failed(error.javaClass.logName().ifEmpty { "Unknown" }))
        order = null
        target = null
        screen.drop()
    }

    /** Writes the line of a press that was not acted on, with the label of why and the state on screen (#392). */
    private fun dropped(reason: String) = report(TuneReport.PressDropped(reason, screen.value.javaClass.logName()))

    private fun ChannelAiring.tag() = ChannelTag(number, name, recipeKey)
}

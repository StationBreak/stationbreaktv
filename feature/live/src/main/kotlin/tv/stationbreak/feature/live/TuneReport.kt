// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import android.os.Debug
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import tv.stationbreak.core.playback.AvTimings
import tv.stationbreak.core.playback.FailedAttempt
import tv.stationbreak.core.playback.LoadStats
import tv.stationbreak.core.playback.PlayNote
import tv.stationbreak.core.playback.PlaybackEnd
import tv.stationbreak.core.playback.WarmUse
import tv.stationbreak.feature.live.report.PlaybackReporter
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** Which way a tune was made, for [TuneReport.Tune]. */
enum class TuneKind(
    val label: String,
) {
    /** A cut at a block boundary to a handle resolved ahead. */
    Prepared("prepared"),

    /** A flip to a neighbour channel whose handle was resolved ahead and is played from the position at the commit. */
    Neighbour("neighbour"),

    /** A tune that resolves for itself: tuning in, a cut with no usable handle, a re-anchor. */
    Fresh("fresh"),

    /** A stand-in in place of a dead show. */
    StandIn("standin"),

    /** The second try of a show whose first try failed. */
    Retry("retry"),

    /** A behind play's item ended: what is on now, from a handle resolved ahead on media time (spec 20). */
    CatchUp("catchup"),
}

/**
 * What the live channel measured about a tune (spec 14): numbers and fixed names only, never an id, a title, a URL or
 * a message, so [line] is safe for logcat. The device check reads these lines instead of guessing.
 */
sealed interface TuneReport {
    /** The log line, `SBLIVE` format. */
    fun line(): String

    /**
     * One tune that played. [resolveMs] is 0 for a prepared tune (resolved ahead) and [NOT_SEPARATE] for any other:
     * the controller does not split a fresh tune's resolve from its play, so it is inside [firstFrameMs] and
     * [playingMs]. The audio and video fields at the end run from the play call, not the tune's start: add
     * `playCallMs` to compare them with those. A null time is logged as [NOT_SEPARATE]. A -1 there can also mean the
     * decoder or AudioTrack was reused. [lagMs] is how far behind the schedule the picture started:
     * `(time at playing - block start) - (position tuned - media position at the block start)`.
     */
    data class Tune(
        val kind: TuneKind,
        val resolveMs: Long,
        val firstFrameMs: Long?,
        val playingMs: Long,
        val positionErrorMs: Long?,
        val fallback: String?,
        val lagMs: Long,
        val route: String?,
        val from: String? = null,
        val tracksMs: Long? = null,
        val skippedFrames: Long? = null,
        val loads: LoadStats? = null,
        val av: AvTimings? = null,
        val warm: WarmUse? = null,
        val carriedMs: Long? = null,
        val failedAttempt: FailedAttempt? = null,
        val channel: Int? = null,
    ) : TuneReport {
        override fun line() =
            "tune kind=${kind.label} resolveMs=$resolveMs firstFrameMs=${firstFrameMs ?: NOT_SEPARATE} " +
                "playingMs=$playingMs posErrMs=${positionErrorMs ?: NOT_SEPARATE} fallback=${fallback ?: "none"} " +
                "lagMs=$lagMs from=${from ?: "none"} route=${route ?: "none"} " +
                "tracksMs=${tracksMs ?: NOT_SEPARATE} skippedFrames=${skippedFrames ?: NOT_SEPARATE} " +
                loadFields() + " " + avFields() + warmFields(warm) + carriedFields() + failedFields() +
                channelField(channel)

        /**
         * ` failedContainer=<name> failedLoads=<n> failedOpensKb=<list> failedLoadKb=<n> failedIoMs=<n>` when a direct
         * attempt failed and a transcode played instead: what the failed file cost, as the tune's own `container=` and
         * `opensKb=` describe the fallback. The error code is in `fallback=loadFailed:<code>` (#417).
         */
        private fun failedFields(): String {
            val attempt = failedAttempt ?: return ""
            val tried = attempt.loads
            return " failedContainer=${attempt.container} failedLoads=${tried?.loads ?: NOT_SEPARATE} " +
                "failedOpensKb=${tried?.opensKb ?: NOT_SEPARATE} failedLoadKb=${tried?.loadKb ?: NOT_SEPARATE} " +
                "failedIoMs=${tried?.ioMs ?: NOT_SEPARATE}"
        }

        /** ` carriedMs=<n>` when a carried preference made a second `PlaybackInfo` call; nothing otherwise. */
        private fun carriedFields(): String = carriedMs?.let { " carriedMs=$it" }.orEmpty()

        private fun avFields(): String {
            val a = av ?: AvTimings()
            return "playCallMs=${a.playCallMs} videoDecInitMs=${a.videoDecInitMs} " +
                "videoDecInitDurMs=${a.videoDecInitDurMs} " +
                "audioDecInitMs=${a.audioDecInitMs} audioDecInitDurMs=${a.audioDecInitDurMs} " +
                "audioTrackInitMs=${a.audioTrackInitMs} audioAdvancingMs=${a.audioAdvancingMs} " +
                "audioUnderruns=${if (av == null) NOT_SEPARATE else a.audioUnderruns} readyMs=${a.readyMs}"
        }

        private fun loadFields(): String =
            "loads=${loads?.loads ?: NOT_SEPARATE} loadMs=${loads?.loadMs ?: NOT_SEPARATE} " +
                "maxLoadMs=${loads?.maxLoadMs ?: NOT_SEPARATE} loadKb=${loads?.loadKb ?: NOT_SEPARATE} " +
                "container=${loads?.container ?: "unknown"} opensKb=${loads?.opensKb ?: NOT_SEPARATE} " +
                "ioMs=${loads?.ioMs ?: NOT_SEPARATE} parseMs=${parseMs() ?: NOT_SEPARATE} " +
                "toOpenMs=${loads?.toOpenMs ?: NOT_SEPARATE} betweenMs=${betweenMs() ?: NOT_SEPARATE} " +
                "afterIoMs=${loads?.afterIoMs ?: NOT_SEPARATE}"

        /** The tracks time not spent in the media's opens and reads, never negative; null when either is unknown. */
        private fun parseMs(): Long? = if (tracksMs == null || loads == null) null else maxOf(0, tracksMs - loads.ioMs)

        /**
         * Of [parseMs], the part that is neither before the first open nor after the last byte. Null when the tracks
         * time or the loads are unknown.
         */
        private fun betweenMs(): Long? {
            val tracks = tracksMs
            val media = loads
            return if (tracks == null || media == null) {
                null
            } else {
                maxOf(0, tracks - media.ioMs - media.toOpenMs - media.afterIoMs)
            }
        }
    }

    /**
     * A block boundary cut: [gapMs] from the end of the old block to the new picture, with [resolveMs] as above and
     * [toFirstFrameMs] the tune's own time to its first picture.
     */
    data class Cut(
        val gapMs: Long,
        val resolveMs: Long,
        val toFirstFrameMs: Long?,
    ) : TuneReport {
        override fun line() = "cut gapMs=$gapMs resolveMs=$resolveMs toFirstFrameMs=${toFirstFrameMs ?: NOT_SEPARATE}"
    }

    /**
     * A sitting that broke on an unexpected exception and was started again. [error] is the exception's class name,
     * never its message: a message can hold an id or a path.
     */
    data class Failed(
        val error: String,
    ) : TuneReport {
        override fun line() = "sitting failed error=$error"
    }

    /** A background encode stop threw: [error] is the exception's class name, never its message (#393). */
    data class EncodeStopFailed(
        val error: String,
    ) : TuneReport {
        override fun line() = "encode stop failed error=$error"
    }

    /**
     * One flip, timed from the viewer's last key press (spec 15): [toFirstFrameMs] and [toPlayingMs] include the
     * [settleMs] wait, so they are what the viewer waited. A null time is logged as [NOT_SEPARATE]. [elapsedMs] is
     * the time from the last press to the [outcome], whatever it is: `playing`, `slate`, `standin`, `failed`, or, for a
     * flip that never resolved, `superseded` (a newer commit replaced it) or `abandoned` (the run stopped first).
     * [route], [from] and [fallback] are the first tune's, as in [Tune]. [lookupMs] is the commit's own schedule
     * lookups after the settle, and [handoverMs] the time from the commit being sent to the new sitting's tune
     * starting; [NOT_SEPARATE] when there was none (diagnostics, #392). [via] is written last, and only for a commit
     * made elsewhere than live TV's keys: `guide` for the guide's Select (spec 17), so a device gate can count those
     * apart. A flip's and Menu's line is as it was.
     */
    data class Flip(
        val toFirstFrameMs: Long?,
        val toPlayingMs: Long?,
        val settleMs: Long,
        val elapsedMs: Long,
        val outcome: String,
        val route: String?,
        val fallback: String?,
        val from: String? = null,
        val lookupMs: Long = NOT_SEPARATE,
        val handoverMs: Long = NOT_SEPARATE,
        val via: String? = null,
        val warm: WarmUse? = null,
        val channel: Int? = null,
    ) : TuneReport {
        override fun line() =
            "flip toFirstFrameMs=${toFirstFrameMs ?: NOT_SEPARATE} toPlayingMs=${toPlayingMs ?: NOT_SEPARATE} " +
                "settleMs=$settleMs elapsedMs=$elapsedMs outcome=$outcome${channelField(channel)} " +
                "from=${from ?: "none"} " +
                "route=${route ?: "none"} fallback=${fallback ?: "none"} lookupMs=$lookupMs handoverMs=$handoverMs" +
                warmFields(warm) + via?.let { " via=$it" }.orEmpty()
    }

    /**
     * The memory at a flip, in KiB (spec 24): Java heap in use, its limit, and the native heap allocated. Written with
     * each flip line, so the cost of a held standby shows against the flips.
     */
    data class Memory(
        val javaKb: Long,
        val javaMaxKb: Long,
        val nativeKb: Long,
    ) : TuneReport {
        override fun line() = "mem flip javaKb=$javaKb javaMaxKb=$javaMaxKb nativeKb=$nativeKb"

        companion object {
            private const val KIB = 1_024L

            fun now(): Memory {
                val runtime = Runtime.getRuntime()
                val native = runCatching { Debug.getNativeHeapAllocatedSize() }.getOrDefault(0L)
                return Memory(
                    (runtime.totalMemory() - runtime.freeMemory()) / KIB,
                    runtime.maxMemory() / KIB,
                    native / KIB,
                )
            }
        }
    }

    /**
     * A play that had reached playing failed: [end] holds the reason (a Media3 error code name or `StallTimeout`) and
     * the numbers. Never a message, a URL, an id or a title (#392).
     */
    data class HeldFailed(
        val end: PlaybackEnd.Failed,
    ) : TuneReport {
        override fun line() =
            "held failed reason=${end.errorCode} afterMs=${end.afterMs} posMs=${end.positionMs} " +
                "bufferedMs=${end.bufferedMs} http=${end.httpStatus} stalls=${end.stalls}"
    }

    /** A stall in a play that had reached playing, or the end of one (#392). */
    data class Stalling(
        val note: PlayNote,
    ) : TuneReport {
        override fun line() =
            when (note) {
                is PlayNote.Stall -> {
                    "stall posMs=${note.positionMs} bufferedMs=${note.bufferedMs} afterMs=${note.afterMs}"
                }

                is PlayNote.Resumed -> {
                    "stall resumed ms=${note.ms}"
                }
            }
    }

    /** The channel number on screen changed to [number] (#399): when the viewer sees the number move. */
    data class NumberShown(
        val number: Int,
    ) : TuneReport {
        override fun line() = "number shown n=$number"
    }

    /**
     * A flip or Menu press the live channel did not act on, and why (#392): [reason] is a fixed label, [state] the
     * simple class name of the [LiveState] on screen. A press that is queued or committed has its own flip line.
     */
    data class PressDropped(
        val reason: String,
        val state: String,
        val count: Int? = null,
    ) : TuneReport {
        override fun line() = "press dropped reason=$reason${count?.let { " n=$it" }.orEmpty()} state=$state"
    }

    /**
     * A seek the viewer made while behind (spec 20): [direction] is `back`, `ahead` or `live`; [targetMs] the media
     * position sought; [toPlayingMs] the time from the seek to the player's first `SeekDone` or `Playing` (-1: the play
     * ended first); [route] the play's route, or none when it is not known.
     */
    data class Seek(
        val direction: String,
        val targetMs: Long,
        val toPlayingMs: Long,
        val route: String?,
    ) : TuneReport {
        override fun line() = "seek dir=$direction targetMs=$targetMs toPlayingMs=$toPlayingMs route=${route ?: "none"}"
    }

    /**
     * A pause (spec 20): [heldMs] the time it was held, and [resumeMs] the time from the resume to the next `Playing`
     * (-1: the pause ended with no resume, or no picture followed it).
     */
    data class Pause(
        val heldMs: Long,
        val resumeMs: Long,
    ) : TuneReport {
        override fun line() = "pause heldMs=$heldMs resumeMs=$resumeMs"
    }

    /** A line of the playback reporter (spec 16): `report start|progress|stop|played|error kind=<label>`. */
    data class Reported(
        val text: String,
    ) : TuneReport {
        override fun line() = text
    }

    companion object {
        /** Logged for a time that is not known, or not separate from another. */
        const val NOT_SEPARATE = -1L
    }
}

/** ` ch=<number>` for the channel the line is about (a number, never a name); nothing when it is not known (#417). */
private fun channelField(channel: Int?): String = channel?.let { " ch=$it" }.orEmpty()

/** The warm fields of a tune or flip line: what became of the standby; nothing when the port did not say. */
private fun warmFields(warm: WarmUse?): String =
    warm
        ?.let { " warm=${it.warm} warmReason=${it.reason.label} warmAgeMs=${it.ageMs} warmReadyMs=${it.readyMs}" }
        .orEmpty()

/** How long the notes of a play that has ended may take to arrive. */
private val NOTES_DRAIN = 50.milliseconds

/**
 * Reports [notes] while [body] runs; the notes the play left when it ended are reported too, none after. A result for
 * which [drain] is false means the play goes on (watched by someone else): its notes are not waited for.
 */
internal suspend fun <T> Sitting.watchNotes(
    notes: Flow<PlayNote>,
    reporter: PlaybackReporter?,
    drain: (T) -> Boolean = { true },
    body: suspend () -> T,
): T =
    coroutineScope {
        val job =
            launch {
                notes.collect {
                    report(TuneReport.Stalling(it))
                    // The one collector of the notes also feeds the reporter (single-consumer channel).
                    when (it) {
                        is PlayNote.Stall -> reporter?.stall(it.positionMs.takeIf { pos -> pos >= 0 })
                        is PlayNote.Resumed -> reporter?.resumed()
                    }
                }
            }
        val result = body()
        // The notes flow completes with the play's end; a play that is not over has nothing to wait for.
        if (drain(result)) withTimeoutOrNull(NOTES_DRAIN) { job.join() }
        job.cancel()
        result
    }

/** One record of how the tune went (numbers only), and, for the first tune after a boundary, the cut's gap. */
internal fun Sitting.reportTune(
    what: TuneWhat,
    timings: TuneTimings,
    cutSince: Instant?,
) {
    val block = what.block
    val mediaAtStart = block.positionAt(block.startMs) ?: Duration.ZERO
    val lagMs = (vnowMs() - block.startMs) - (what.position - mediaAtStart).inWholeMilliseconds
    val cached = what.kind == TuneKind.Prepared || what.kind == TuneKind.Neighbour || what.kind == TuneKind.CatchUp
    val resolveMs = if (cached) 0L else TuneReport.NOT_SEPARATE
    report(
        TuneReport.Tune(
            what.kind,
            resolveMs,
            timings.firstFrameMs,
            timings.playingMs,
            timings.positionErrorMs,
            timings.fallback,
            lagMs,
            timings.route,
            timings.from,
            timings.tracksMs,
            timings.skippedFrames,
            timings.loads,
            timings.av,
            timings.warm,
            timings.carriedMs,
            timings.failedAttempt,
            number,
        ),
    )
    if (cutSince != null) {
        val gapMs = (clock.now() - cutSince).inWholeMilliseconds
        report(TuneReport.Cut(gapMs, resolveMs, timings.firstFrameMs))
    }
}

/** The flip's line, once its first tune has played. Times run from the viewer's last key press ([Sitting.flip]). */
internal fun Sitting.reportFlipPlayed(
    kind: TuneKind,
    began: Instant,
    returned: Instant,
    timings: TuneTimings,
) {
    val timing = flip ?: return
    flip = null
    if (!timing.claim()) return
    val waitMs = (began - timing.lastCommandAt).inWholeMilliseconds
    report(
        TuneReport.Flip(
            timings.firstFrameMs?.let { waitMs + it },
            (returned - timing.lastCommandAt).inWholeMilliseconds,
            timing.settleMs,
            (returned - timing.lastCommandAt).inWholeMilliseconds,
            if (kind == TuneKind.StandIn) "standin" else "playing",
            timings.route,
            timings.fallback,
            timings.from,
            timing.lookupMs,
            timing.handoverMs,
            timing.via,
            timings.warm,
            number,
        ),
    )
    report(TuneReport.Memory.now())
}

/** The flip's line when its first block came to a card instead of a picture: [outcome] is `slate` or `failed`. */
internal fun Sitting.reportFlipEnded(outcome: String) {
    val timing = flip ?: return
    flip = null
    if (!timing.claim()) return
    report(timing.ended(outcome, clock.now(), number))
    report(TuneReport.Memory.now())
}

/** The line of a flip with no picture, or none yet: no times but the wait since the last press. */
internal fun FlipTiming.ended(
    outcome: String,
    now: Instant,
    channel: Int? = null,
) = TuneReport.Flip(
    null,
    null,
    settleMs,
    (now - lastCommandAt).inWholeMilliseconds,
    outcome,
    null,
    null,
    null,
    lookupMs,
    handoverMs,
    via,
    channel = channel,
)

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Where the explicit rebuild of the rest of today stands (#1634), for the Lineup changes screen. */
sealed interface RestOfTodayStatus {
    /** Nothing is running. [pending]: the household's changes are not all in today's tail yet. */
    data class Idle(
        val pending: Boolean,
    ) : RestOfTodayStatus

    /** A rebuild is running: the action is not offered again until it ends. */
    data object Running : RestOfTodayStatus
}

/** How a call of [RestOfToday.rebuild] ended. */
enum class RebuildOutcome {
    /** Today's tails were laid out again and saved. */
    Done,

    /** Today is up to date: none of the household's changes is waiting. Nothing was run. */
    NothingToDo,

    /** Another rebuild is running. This call did not queue and did nothing. */
    AlreadyRunning,

    /** There is no lineup yet, so there is no day to rebuild. */
    NoLineup,

    /** The rebuild could not be saved (it is undone, or was never recorded). Asking again may work. */
    Failed,

    /** No signed-in account, or no choice of libraries of its own, so there is nothing to rebuild from. */
    Unavailable,
}

/**
 * The "Rebuild rest of today" action of the Lineup changes screen (#1634, ADR-0025 trigger e): the programmes on air
 * stay pinned and the rest of today is laid out again, so channels that lost titles refill and channels that gained
 * moved titles start airing them today. The household asks for it once it has finished its edits; no edit does it by
 * itself.
 */
interface RestOfToday {
    /** Whether a rebuild is running, and else whether the household's changes wait to be rebuilt into today. */
    val status: StateFlow<RestOfTodayStatus>

    /**
     * Rebuilds the rest of today. A call made while one runs answers [RebuildOutcome.AlreadyRunning] and does not
     * queue; with nothing pending it answers [RebuildOutcome.NothingToDo].
     */
    suspend fun rebuild(): RebuildOutcome
}

/** The selection's one entry that rebuilds the rest of today: under its own lock, as a change of the selection is. */
fun interface TodayRebuild {
    /** Never [RebuildOutcome.NothingToDo] or [RebuildOutcome.AlreadyRunning]: those are [RestOfToday]'s. */
    suspend fun rebuildRestOfToday(): RebuildOutcome
}

/** Lets a rebuild of the rest of today lay the viewer's filler choices in the tails it makes (#1852). */
fun interface TodayFiller {
    /** Runs [rebuild] with the active account's filler choices starting today; its outcome is [rebuild]'s. */
    suspend fun around(rebuild: suspend () -> RebuildOutcome): RebuildOutcome
}

/**
 * [RestOfToday] over the selection's rebuild ([rebuilder]) and [pending]. The overlap guard is a state, not a lock: a
 * second call while one runs is refused (the selection's own lock already makes every change take its turn).
 */
class RestOfTodayService(
    private val rebuilder: TodayRebuild,
    private val pending: RebuildPending,
    scope: CoroutineScope,
    private val filler: TodayFiller = TodayFiller { it() },
) : RestOfToday {
    private val running = MutableStateFlow(false)

    override val status: StateFlow<RestOfTodayStatus> =
        combine(running, pending.pending) { busy, waiting ->
            if (busy) RestOfTodayStatus.Running else RestOfTodayStatus.Idle(waiting)
        }.stateIn(scope, SharingStarted.Eagerly, RestOfTodayStatus.Idle(false))

    override suspend fun rebuild(): RebuildOutcome {
        if (!running.compareAndSet(expect = false, update = true)) return RebuildOutcome.AlreadyRunning
        try {
            return if (pending.pending.value) rebuilt() else RebuildOutcome.NothingToDo
        } finally {
            running.value = false
        }
    }

    // The rebuild itself: what it saw of the household's changes is in today's tail once it is done.
    private suspend fun rebuilt(): RebuildOutcome {
        val mark = pending.mark()
        val outcome = filler.around { rebuilder.rebuildRestOfToday() }
        if (outcome == RebuildOutcome.Done) pending.rebuilt(mark)
        return outcome
    }
}

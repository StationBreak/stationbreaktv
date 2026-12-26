// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.LibraryAccount
import kotlin.time.Clock

/**
 * Whether the household's changes wait to be rebuilt into today's tail (#1634). Two signals, no change to the record:
 * - a change of the household's list seen in this process ([HouseholdOverrideStore.changes]) until the end of the
 *   day that was on air then (the day roll builds the next day with the list) or until a rebuild. One timer per
 *   account holds that end: a later change replaces it, and a rebuild cancels it. When a change is seen before
 *   today's days are built (no end is known) it waits with no timer, so the action stays on offer: the next change
 *   sets the end, and a rebuild clears it;
 * - (#1852) the same for a change of the filler choices ([fillers]): they start at the next day, and a rebuild of
 *   the rest of today lays them in today's tail;
 * - the record holds a household fix (#1611) with a block still ahead, which a restart does not lose: a rebuild
 *   would still change that block.
 * A change that only adds to a channel and was made before a restart shows nothing: the signal is not stored, and a
 * change is seen only while this is alive, so the app builds it at start and not when a screen first asks (#1817).
 */
@Suppress("LongParameterList") // The household, the account, the lineup, the day ends, a scope, a clock and a log.
class RebuildPending(
    store: HouseholdOverrideStore,
    accounts: Flow<LibraryAccount?>,
    service: LineupService,
    private val days: TodayEnds,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val report: (String) -> Unit = {},
    fillers: Flow<LibraryAccount> = emptyFlow(),
) {
    // Per account, the end of the day a change of its list was seen on; the count of changes seen, for [rebuilt].
    private val seen = MutableStateFlow<Map<LibraryAccount, Long>>(emptyMap())
    private val changes = MutableStateFlow(0L)

    // The one timer per account that clears its mark at the end of the day; guarded by itself.
    private val timers = HashMap<LibraryAccount, Job>()

    /** Whether the active account's changes wait: see the class. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val pending: StateFlow<Boolean> =
        accounts
            .flatMapLatest { account ->
                if (account == null) {
                    flowOf(false)
                } else {
                    combine(seen, service.repairs(account)) { marks, record ->
                        account in marks || record.hasHouseholdFixAhead(clock.now().toEpochMilliseconds())
                    }
                }
            }.stateIn(scope, SharingStarted.Eagerly, false)

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { store.changes.collect(::noted) }
        scope.launch(start = CoroutineStart.UNDISPATCHED) { fillers.collect(::noted) }
    }

    /** The count of changes seen now: a rebuild that starts here ends with [rebuilt] of it. */
    fun mark(): Long = changes.value

    /** A rebuild that started at [mark] was saved: the changes it saw are in today's tail, later ones are not. */
    fun rebuilt(mark: Long) {
        if (changes.value != mark) return
        synchronized(timers) {
            timers.values.forEach { it.cancel() }
            timers.clear()
            seen.value = emptyMap()
        }
    }

    private suspend fun noted(account: LibraryAccount) {
        changes.update { it + 1 }
        val now = clock.now().toEpochMilliseconds()
        val end = days.endOfToday(account, now)
        // Numbers and words only (#1817): whether a day on air gave an end, and whether the action is now on offer.
        report(
            "RebuildPending noted end=${if (end == null) {
                "none"
            } else if (end <= now) {
                "passed"
            } else {
                "ahead"
            }}",
        )
        // An end that has passed: the next day is built with the list, so there is nothing to rebuild.
        if (end != null && end <= now) return
        val until = end ?: UNKNOWN_END
        synchronized(timers) {
            timers.remove(account)?.cancel()
            seen.update { it + (account to until) }
            if (end != null) timers[account] = scope.launch { expire(account, until, end - now) }
        }
    }

    private suspend fun expire(
        account: LibraryAccount,
        until: Long,
        after: Long,
    ) {
        delay(after)
        seen.update { if (it[account] == until) it - account else it }
    }

    private companion object {
        // The mark of a change seen with no day on air to read an end from: it waits for a rebuild or the next change.
        const val UNKNOWN_END = Long.MAX_VALUE
    }
}

/** When the days on air now end. */
fun interface TodayEnds {
    /** The earliest end of the days on air at [atMs] for [account], or null when none is on air. */
    suspend fun endOfToday(
        account: LibraryAccount,
        atMs: Long,
    ): Long?
}

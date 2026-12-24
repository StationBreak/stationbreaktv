// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
 *   day that was on air then (the day roll builds the next day with the list) or until a rebuild;
 * - the record holds a household fix (#1611) with a block still ahead, which a restart does not lose: a rebuild
 *   would still change that block.
 * A change that only adds to a channel and was made before a restart shows nothing: the signal is not stored.
 */
class RebuildPending(
    store: HouseholdOverrideStore,
    accounts: Flow<LibraryAccount?>,
    service: LineupService,
    private val days: TodayEnds,
    private val scope: CoroutineScope,
    private val clock: Clock,
) {
    // Per account, the end of the day a change of its list was seen on; the count of changes seen, for [rebuilt].
    private val seen = MutableStateFlow<Map<LibraryAccount, Long>>(emptyMap())
    private val changes = MutableStateFlow(0L)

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
    }

    /** The count of changes seen now: a rebuild that starts here ends with [rebuilt] of it. */
    fun mark(): Long = changes.value

    /** A rebuild that started at [mark] was saved: the changes it saw are in today's tail, later ones are not. */
    fun rebuilt(mark: Long) {
        if (changes.value == mark) seen.value = emptyMap()
    }

    private suspend fun noted(account: LibraryAccount) {
        changes.update { it + 1 }
        val now = clock.now().toEpochMilliseconds()
        // With no day on air there is nothing to rebuild, and the next day is built with the list.
        val until = days.endOfToday(account, now)?.takeIf { it > now } ?: return
        seen.update { it + (account to until) }
        scope.launch {
            delay(until - now)
            seen.update { if (it[account] == until) it - account else it }
        }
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

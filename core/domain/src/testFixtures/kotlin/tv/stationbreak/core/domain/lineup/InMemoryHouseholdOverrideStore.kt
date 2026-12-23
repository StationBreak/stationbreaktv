// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import tv.stationbreak.core.domain.LibraryAccount

/** A [HouseholdOverrideStore] in memory for tests: one list per account, and a switch that makes a write fail. */
class InMemoryHouseholdOverrideStore : HouseholdOverrideStore {
    private val lists = HashMap<LibraryAccount, HouseholdOverrideList>()
    private val saved = MutableSharedFlow<LibraryAccount>(extraBufferCapacity = 16)

    override val changes: Flow<LibraryAccount> get() = saved

    /** Makes the next writes report [OverrideResult.Unavailable] and change nothing. */
    @Volatile var failWrites = false

    override suspend fun load(account: LibraryAccount): HouseholdOverrideList =
        synchronized(lists) { lists[account] ?: HouseholdOverrideList.EMPTY }

    override suspend fun edit(
        account: LibraryAccount,
        change: (HouseholdOverrideList) -> HouseholdOverrideList?,
    ): OverrideResult =
        synchronized(lists) {
            val current = lists[account] ?: HouseholdOverrideList.EMPTY
            val next = change(current)
            when {
                next == null -> {
                    OverrideResult.Refused
                }

                failWrites -> {
                    OverrideResult.Unavailable
                }

                else -> {
                    OverrideResult.Saved.also {
                        lists[account] = next
                        if (next != current) saved.tryEmit(account)
                    }
                }
            }
        }
}

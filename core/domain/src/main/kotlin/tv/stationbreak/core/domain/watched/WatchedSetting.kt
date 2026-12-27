// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import kotlinx.coroutines.flow.Flow
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.ChannelId

/**
 * What the viewer chose for the titles they have already played on each channel (#95). A change applies from the next
 * broadcast-day start ([WatchedChoices]); the day on air is not built again.
 */
interface WatchedSetting {
    /** The account's choices now, and again whenever they change. */
    fun watchedChoices(account: LibraryAccount): Flow<WatchedChoices>

    /** Gives [id] [policy] ([WatchedPolicy.Include] takes the choice away). True when it is stored. */
    suspend fun setWatchedPolicy(
        account: LibraryAccount,
        id: ChannelId,
        policy: WatchedPolicy,
    ): Boolean
}

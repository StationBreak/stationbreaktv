// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.domain.LibraryAccount

/**
 * Where a sync run leaves the titles the signed-in viewer has played (#95), so the day build can read them. The run
 * asks [wantsPlayed] first: an account that sets no watched policy costs the server no listing.
 */
interface PlayedSink {
    /** Whether [account] has a channel whose policy reads the played list. */
    suspend fun wantsPlayed(account: LibraryAccount): Boolean

    /** Keeps [ids] as [account]'s played list and keys the days on it. True when it is stored or already was. */
    suspend fun setPlayed(
        account: LibraryAccount,
        ids: PlayedIds,
    ): Boolean
}

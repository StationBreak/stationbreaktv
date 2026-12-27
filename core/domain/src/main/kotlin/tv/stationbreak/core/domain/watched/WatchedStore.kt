// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.domain.LibraryAccount

/**
 * What a store keeps for the watched policy (#95), beside the lineup file and outside it (so an older build ignores
 * it). Every call has a default that stores nothing, as a store that cannot keep it would answer.
 */
interface WatchedStore {
    /**
     * The viewer's watched policy per channel for [account] (#95), kept beside, but outside, the lineup file:
     * [WatchedChoices.NONE] when there are none or they do not read. Never throws.
     */
    suspend fun watchedChoices(account: LibraryAccount): WatchedChoices = WatchedChoices.NONE

    /** Replaces the account's watched policy in one atomic write. True when it was stored. Never throws. */
    suspend fun saveWatchedChoices(
        account: LibraryAccount,
        choices: WatchedChoices,
    ): Boolean = false

    /**
     * The titles [account]'s viewer has played, as last listed by the server (#95), kept beside, but outside, the
     * lineup file: [PlayedIds.NONE] when none are stored or they do not read. Never throws.
     */
    suspend fun playedIds(account: LibraryAccount): PlayedIds = PlayedIds.NONE

    /** Replaces the account's played titles in one atomic write. True when they were stored. Never throws. */
    suspend fun savePlayedIds(
        account: LibraryAccount,
        played: PlayedIds,
    ): Boolean = false
}

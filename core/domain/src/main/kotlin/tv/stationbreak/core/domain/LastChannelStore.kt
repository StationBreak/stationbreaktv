// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId

/**
 * The channel an account last watched, so launch can reopen it (spec 14). One value per [LibraryAccount]: another
 * account on the same TV has its own. Faults are `null` and `false`, never exceptions, and nothing is logged.
 */
interface LastChannelStore {
    /** The account's last channel, or null when none is saved or the saved value can't be read. */
    suspend fun load(account: LibraryAccount): ChannelId?

    /**
     * The number the account's last channel had when it was saved, so a channel that has since left the lineup can
     * still be given a neighbour (#562). Null when none is saved, or the save was made without one (an older save).
     */
    suspend fun loadNumber(account: LibraryAccount): Int?

    /**
     * The item the account was watching on the last channel, so the next cold start can prepare it while the listings
     * load (#1215). Null when none is saved, or the save was made without one.
     */
    suspend fun loadItem(account: LibraryAccount): ItemId?

    /**
     * Remembers [channel], its [number] and the [item] on it for [account], replacing any earlier one. False when it
     * could not be stored.
     */
    suspend fun save(
        account: LibraryAccount,
        channel: ChannelId,
        number: Int? = null,
        item: ItemId? = null,
    ): Boolean
}

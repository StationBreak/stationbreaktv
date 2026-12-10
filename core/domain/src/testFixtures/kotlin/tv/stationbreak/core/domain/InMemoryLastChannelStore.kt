// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId

/** A [LastChannelStore] in memory for tests. It can be told to fail a save, and never throws for a fault. */
class InMemoryLastChannelStore : LastChannelStore {
    private val channels = mutableMapOf<LibraryAccount, ChannelId>()

    private val numbers = mutableMapOf<LibraryAccount, Int>()

    private val items = mutableMapOf<LibraryAccount, ItemId>()

    var failSave = false

    override suspend fun load(account: LibraryAccount): ChannelId? = channels[account]

    override suspend fun loadNumber(account: LibraryAccount): Int? = numbers[account]

    override suspend fun loadItem(account: LibraryAccount): ItemId? = items[account]

    override suspend fun save(
        account: LibraryAccount,
        channel: ChannelId,
        number: Int?,
        item: ItemId?,
    ): Boolean {
        if (failSave) return false
        channels[account] = channel
        if (number != null) numbers[account] = number else numbers.remove(account)
        if (item != null) items[account] = item else items.remove(account)
        return true
    }
}

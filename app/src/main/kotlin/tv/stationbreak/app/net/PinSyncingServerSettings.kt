// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.net

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tv.stationbreak.core.domain.SelectionStore
import tv.stationbreak.core.domain.ServerKindSelection
import tv.stationbreak.core.domain.ServerRecord
import tv.stationbreak.core.domain.StoredSelection
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.data.net.trust.PinnedHttpClients

/**
 * Keeps the pinned client in step with the stored record (spec 05, Unit 3, Angua (Security)). After every operation the
 * client holds exactly the pin of the record that is **stored**, read back inside one lock, so two operations racing
 * can't leave the client trusting what the disk no longer says. A clear withdraws trust from the client first, whether
 * or not the write reaches disk: trust is withdrawn before it is forgotten. A [load] applies the stored pin, so a
 * caller that reads the settings before it connects has the pin in force by then: launch routing reads them first
 * thing; it also sets the server-kind selection from the record (#1350). The library selection has no bearing on
 * trust. Its writes pass through under the same lock; its reads pass
 * through with no lock at all (spec 26 Part 4, §2), because they are on the tune path and must never wait behind a
 * save, a clear or a pin check. The store below answers them from memory.
 */
@Suppress("TooManyFunctions") // The port's functions, one each, over the one lock.
internal class PinSyncingServerSettings(
    private val stored: SelectionStore,
    private val clients: PinnedHttpClients,
    private val selection: ServerKindSelection = ServerKindSelection(),
) : SelectionStore {
    private val lock = Mutex()

    override suspend fun load(): ServerRecord? = lock.withLock { stored.load().also(::apply) }

    override suspend fun save(record: ServerRecord): Boolean =
        lock.withLock {
            val written = stored.save(record)
            // The record actually stored: after a failed write that is the old one, and the new pin is not trusted.
            apply(stored.load())
            written
        }

    override suspend fun clearPin(): Boolean =
        lock.withLock {
            clients.setPins(emptyMap())
            stored.clearPin()
        }

    override suspend fun loadLibraries(): Set<ItemId>? = stored.loadLibraries()

    override suspend fun clearLibraries(): Boolean = lock.withLock { stored.clearLibraries() }

    override suspend fun loadSelection(): StoredSelection? = stored.loadSelection()

    override suspend fun loadSelectionSeq(): Long? = stored.loadSelectionSeq()

    override suspend fun saveSelection(
        selection: StoredSelection,
        setup: Boolean,
    ): Boolean {
        // A selection write, so it is ordered with the other writes (lock order: PinSyncing, then the file's own).
        return lock.withLock { stored.saveSelection(selection, setup) }
    }

    override suspend fun loadPlayableLibraries(): Set<ItemId>? = stored.loadPlayableLibraries()

    private fun apply(record: ServerRecord?) {
        val pin = record?.pin
        val pins = if (record != null && pin != null) mapOf(record.address to (pin to record.pinKind)) else emptyMap()
        clients.setPins(pins)
        // The stored server type is the adapter the calls before a session go to: a launch, and the server screen
        // opening, read the record first (#1350). No record leaves the selection as it is.
        if (record != null) selection.kind = record.kind
    }

    // A constant: nothing about the record may reach a log through this.
    override fun toString(): String = "PinSyncingServerSettings"
}

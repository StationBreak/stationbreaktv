// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.overrides

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.domain.lineup.HouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.data.settings.accountFileName
import tv.stationbreak.data.settings.server.DiskRecordFile
import tv.stationbreak.data.settings.server.RecordFile
import java.io.File
import java.io.IOException

/**
 * The [HouseholdOverrideStore] (#991) on one JSON file per account in `noBackupFilesDir/overrides`, named by the
 * SHA-256 of `server/user` so no ID is in a path, and replaced atomically as every durable file here is
 * (`DiskRecordFile`: the staged copy, `fd.sync()`, the rename and the directory sync). It is this TV's and never
 * backed up, never the starter catalog, never the repo and never sent to the media server. Sign-out leaves the
 * file: the same account signing in again has its list, and another account has its own.
 *
 * A file is read on first use and then served from memory, so the day build does not read the disk on every
 * snapshot (a read still takes the store's lock and hops to the IO dispatcher). A missing file is the empty list.
 * One that cannot be read (an I/O fault) is the empty list for that read, is not remembered, and is never written
 * over: a change then reports [OverrideResult.Unavailable]. One that was read but is
 * not a document of ours (torn by something else) is the empty list too, and the next change replaces it, since
 * nothing in it can be recovered. One of a newer version (a downgrade) is treated as unreadable: empty, and never
 * written over. A failed write leaves the old file and the old list.
 *
 * The store logs nothing, and what it holds (IDs of titles) never reaches `toString`.
 */
class FileHouseholdOverrideStore internal constructor(
    private val open: (name: String) -> RecordFile,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : HouseholdOverrideStore {
    constructor(context: Context) : this(
        { name -> DiskRecordFile(File(context.noBackupFilesDir, DIR_NAME).resolve(name)) },
    )

    private val saved = MutableSharedFlow<LibraryAccount>(extraBufferCapacity = CHANGES_BUFFER)

    override val changes: Flow<LibraryAccount> get() = saved

    // One writer at a time; a read never sees a list half way into memory.
    private val lock = Mutex()
    private val held = HashMap<String, HouseholdOverrideList>()

    override suspend fun load(account: LibraryAccount): HouseholdOverrideList =
        locked { readOrNull(account) ?: HouseholdOverrideList.EMPTY }

    override suspend fun edit(
        account: LibraryAccount,
        change: (HouseholdOverrideList) -> HouseholdOverrideList?,
    ): OverrideResult =
        locked {
            val current = readOrNull(account)
            val next = current?.let(change)
            when {
                current == null -> OverrideResult.Unavailable
                next == null -> OverrideResult.Refused
                next == current -> OverrideResult.Saved
                else -> write(account, next).also { if (it == OverrideResult.Saved) saved.tryEmit(account) }
            }
        }

    // The list now, from memory once read; null when the file could not be read (and then it is not remembered).
    private fun readOrNull(account: LibraryAccount): HouseholdOverrideList? {
        val name = accountFileName(account)
        return held[name] ?: readFile(name)?.also { held[name] = it }
    }

    // A missing or foreign file is the empty list; null for a fault in reading it, or a file from a newer build.
    private fun readFile(name: String): HouseholdOverrideList? =
        try {
            when (val decoded = open(name).read()?.let(HouseholdOverrideCodec::decode)) {
                null, HouseholdOverrideCodec.Decoded.Foreign -> HouseholdOverrideList.EMPTY
                HouseholdOverrideCodec.Decoded.Newer -> null
                is HouseholdOverrideCodec.Decoded.Readable -> decoded.list
            }
        } catch (_: IOException) {
            null
        }

    private fun write(
        account: LibraryAccount,
        list: HouseholdOverrideList,
    ): OverrideResult {
        val name = accountFileName(account)
        return try {
            open(name).write(HouseholdOverrideCodec.encode(list))
            held[name] = list
            OverrideResult.Saved
        } catch (_: IOException) {
            // The write's outcome may be unknown (it landed, then failed): read the file again next time.
            held.remove(name)
            OverrideResult.Unavailable
        }
    }

    // A constant: nothing about the contents may reach a log through this.
    override fun toString(): String = "FileHouseholdOverrideStore"

    private suspend fun <T> locked(block: () -> T): T = lock.withLock { withContext(io) { block() } }

    private companion object {
        const val DIR_NAME = "overrides"
        const val CHANGES_BUFFER = 16
    }
}

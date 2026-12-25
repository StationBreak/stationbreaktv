// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.lastchannel

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LastChannelStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.data.settings.accountFileName
import tv.stationbreak.data.settings.server.DiskRecordFile
import tv.stationbreak.data.settings.server.RecordFile
import java.io.File
import java.io.IOException

/**
 * The [LastChannelStore] on one small file per account in `noBackupFilesDir/lastchannel`, holding only the channel
 * ID, on a second line its number when the save had one (#562; a file from before has the ID alone), and on a
 * third line the item that was on (#1215; absent when the save had none), replaced
 * atomically (spec 14). The file is named by the SHA-256 of `server/user`, so no server or user ID
 * appears in a path. Sign-out leaves the file: it holds a channel ID and nothing else. A value that is blank or
 * implausibly long reads as absent. Faults come back as `null` or `false`, never as an exception, and the store logs
 * nothing.
 *
 * Cancellation behaves as for `FileServerSettings`: a caller cancelled after its file work has begun still completes
 * it, then sees `CancellationException` instead of the result.
 */
class FileLastChannelStore internal constructor(
    private val open: (name: String) -> RecordFile,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : LastChannelStore {
    constructor(context: Context) : this(
        { name -> DiskRecordFile(File(context.noBackupFilesDir, DIR_NAME).resolve(name)) },
    )

    // One writer at a time, and a read never sees a file mid-rename.
    private val lock = Mutex()

    override suspend fun load(account: LibraryAccount): ChannelId? =
        lines(account)
            ?.first()
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it.length <= MAX_LENGTH }
            ?.let(::ChannelId)

    override suspend fun loadNumber(account: LibraryAccount): Int? = lines(account)?.getOrNull(1)?.trim()?.toIntOrNull()

    override suspend fun loadItem(account: LibraryAccount): ItemId? =
        lines(account)
            ?.getOrNull(2)
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it.length <= MAX_LENGTH }
            ?.let(::ItemId)

    // The file's lines, null when it is absent or unreadable.
    private suspend fun lines(account: LibraryAccount): List<String>? =
        locked {
            try {
                open(accountFileName(account)).read()?.lines()
            } catch (_: IOException) {
                null
            }
        }

    override suspend fun save(
        account: LibraryAccount,
        channel: ChannelId,
        number: Int?,
        item: ItemId?,
    ): Boolean =
        // What [load] would read as absent is not saved: a true here would promise a channel that never comes back.
        isStorable(channel.value) &&
            locked {
                try {
                    open(accountFileName(account)).write(textOf(channel, number, item?.takeIf { isStorable(it.value) }))
                    true
                } catch (_: IOException) {
                    false
                }
            }

    private fun isStorable(id: String) = id.trim().let { it.isNotEmpty() && it.length <= MAX_LENGTH }

    /** The channel, then its number when there is one or an item follows, then the item. */
    private fun textOf(
        channel: ChannelId,
        number: Int?,
        item: ItemId?,
    ): String =
        when {
            number == null && item == null -> channel.value
            item == null -> "${channel.value}\n$number"
            else -> "${channel.value}\n${number ?: ""}\n${item.value}"
        }

    // A constant: nothing about the contents may reach a log through this.
    override fun toString(): String = "FileLastChannelStore"

    private suspend fun <T> locked(block: () -> T): T = lock.withLock { withContext(io) { block() } }

    private companion object {
        const val DIR_NAME = "lastchannel"
        const val MAX_LENGTH = 256
    }
}

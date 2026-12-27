// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.lineup

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.lineup.CopyTag
import tv.stationbreak.core.domain.lineup.LineupStore
import tv.stationbreak.core.domain.lineup.MoveMarkerClock
import tv.stationbreak.core.domain.lineup.StoredBytes
import tv.stationbreak.core.domain.watched.PlayedIds
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.model.CanonicalId
import java.io.File
import java.io.IOException

/**
 * The [LineupStore] on one file per account, `lineup/<server>/<user>.json` under `filesDir`, each replaced
 * atomically (spec 12; see [DiskLineupFiles]). It keeps opaque bytes and knows nothing of their format. A path is
 * built only from IDs that are already canonical (32 lower-case hexadecimal characters), so no account can name a
 * path outside its own file; any other ID gets no file and no access. A file over 1 MiB reads as
 * [StoredBytes.Failed]. A set-aside copy is `<name>.unreadable.<epochMillis>`, never replaced; the newest three are
 * kept. An upgrade copy is `<name>.<tag>.bak` (`v1`, `v2`, `v3`, `v3-to5` and the like, or `repairs-unreadable`): the
 * file's bytes as they stood,
 * written once with the atomic write, never moved or pruned, and removed only by `forget`. Faults never throw: a read
 * fault on an existing file is [StoredBytes.Failed] (only a missing file is [StoredBytes.Absent]), a write fault is
 * `false`, and the store logs nothing.
 *
 * Cancellation behaves as for `FileServerSettings`: a caller cancelled after its file work has begun still completes
 * it, then sees `CancellationException` instead of the result.
 */
@Suppress("TooManyFunctions") // The port's calls and their file helpers, kept beside the one lock.
class FileLineupStore internal constructor(
    private val files: LineupFiles,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : LineupStore {
    constructor(context: Context) : this(DiskLineupFiles(File(context.filesDir, DIR_NAME)))

    // One writer at a time, and a read never sees a file mid-rename.
    private val lock = Mutex()

    override suspend fun load(account: LibraryAccount): StoredBytes {
        val name = nameOf(account) ?: return StoredBytes.Absent
        return locked {
            try {
                files.read(name)?.let { StoredBytes.Present(it) } ?: StoredBytes.Absent
            } catch (_: IOException) {
                // The file is there but won't read: not absent, so nobody rebuilds over it.
                StoredBytes.Failed
            }
        }
    }

    override suspend fun save(
        account: LibraryAccount,
        bytes: ByteArray,
    ): Boolean {
        val name = nameOf(account)
        // Never write what a read would refuse (over the size cap): it would look like a failed file next time.
        if (name == null || bytes.size > LineupFiles.MAX_BYTES) return false
        return locked { attempt { files.write(name, bytes) } }
    }

    override suspend fun setAside(account: LibraryAccount): Boolean {
        val name = nameOf(account) ?: return false
        // Nothing to set aside is a success: the file is already out of the way.
        return locked {
            attempt {
                val copies = asideCopies(name)
                // Later than every copy there, even if the clock went backwards, so the order is the age.
                val stamp = maxOf(nowMillis(), (copies.maxOfOrNull { it.second } ?: -1L) + 1)
                if (files.move(name, "$name$ASIDE.$stamp")) prune(name)
            }
        }
    }

    /**
     * Reads the file again rather than taking the bytes the service already loaded: that is safe because the service
     * calls it under the account's lock, before any save, and this store's own lock keeps a write from landing between
     * the read and the copy, so the bytes are the ones the service decoded.
     */
    override suspend fun keepCopy(
        account: LibraryAccount,
        tag: CopyTag,
    ): Boolean {
        val name = nameOf(account) ?: return false
        val copy = "$name.${tag.value}$BACKUP"
        return locked {
            attempt {
                // Nothing to copy, or the copy is already there (the first one is the one worth keeping): done.
                if (!exists(copy)) files.read(name)?.let { files.write(copy, it) }
            }
        }
    }

    /**
     * The marker is one small file, `<name>.move7`, written with the same atomic writer, holding the instant as decimal
     * text. It is read before it is written, so the first start's instant is the one kept. A file that is not a
     * number, or is a time before this build existed ([MoveMarkerClock.kept]), was written under a wrong clock and is
     * replaced by [nowMs]; one in the future is kept (nothing moves until the clock reaches it). While [nowMs] is
     * before the build date nothing is recorded. Any
     * failure, an unexpected exception included, is no marker (null), never a throw.
     */
    override suspend fun moveMarker(
        account: LibraryAccount,
        nowMs: Long,
    ): Long? {
        val name = nameOf(account) ?: return null
        val path = name + MOVE
        return locked {
            try {
                val held =
                    files
                        .read(path)
                        ?.decodeToString()
                        ?.trim()
                        ?.toLongOrNull()
                when {
                    held != null && MoveMarkerClock.kept(held) -> {
                        held
                    }

                    MoveMarkerClock.canRecord(nowMs) -> {
                        files.write(path, nowMs.toString().encodeToByteArray())
                        nowMs
                    }

                    else -> {
                        null
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

    // The marker of format 6 (`<name>.move`), read only: its floor is the build date of 6, which is before this one's.
    override suspend fun legacyMoveMarker(account: LibraryAccount): Long? {
        val name = nameOf(account) ?: return null
        return locked {
            try {
                files
                    .read(name + MOVE_6)
                    ?.decodeToString()
                    ?.trim()
                    ?.toLongOrNull()
                    ?.takeIf { it >= LEGACY_FLOOR_MS }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

    // The viewer's filler choices (#1821): `<name>.filler`, text, beside the lineup file and outside it.
    override suspend fun fillerChoices(account: LibraryAccount): FillerChoices {
        val name = nameOf(account) ?: return FillerChoices.NONE
        return locked {
            try {
                files.read(name + FILLER)?.decodeToString()?.let(FillerChoices::parse) ?: FillerChoices.NONE
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                FillerChoices.NONE
            }
        }
    }

    override suspend fun saveFillerChoices(
        account: LibraryAccount,
        choices: FillerChoices,
    ): Boolean {
        val name = nameOf(account) ?: return false
        return locked { attempt { files.write(name + FILLER, choices.text().encodeToByteArray()) } }
    }

    // The viewer's watched policy per channel (#95): `<name>.watched`, text, beside the lineup file and outside it.
    override suspend fun watchedChoices(account: LibraryAccount): WatchedChoices =
        readOr(account, WATCHED, WatchedChoices.NONE) { WatchedChoices.parse(it.decodeToString()) }

    override suspend fun saveWatchedChoices(
        account: LibraryAccount,
        choices: WatchedChoices,
    ): Boolean = writeText(account, WATCHED, choices.text())

    // The titles the viewer has played (#95): `<name>.played`, one canonical ID per line.
    override suspend fun playedIds(account: LibraryAccount): PlayedIds =
        readOr(account, PLAYED, PlayedIds.NONE) { PlayedIds.parse(it.decodeToString()) }

    override suspend fun savePlayedIds(
        account: LibraryAccount,
        played: PlayedIds,
    ): Boolean = writeText(account, PLAYED, played.text())

    private suspend fun <T> readOr(
        account: LibraryAccount,
        suffix: String,
        none: T,
        read: (ByteArray) -> T,
    ): T {
        val name = nameOf(account) ?: return none
        return locked {
            try {
                files.read(name + suffix)?.let(read) ?: none
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                none
            }
        }
    }

    private suspend fun writeText(
        account: LibraryAccount,
        suffix: String,
        text: String,
    ): Boolean {
        val name = nameOf(account) ?: return false
        return locked { attempt { files.write(name + suffix, text.encodeToByteArray()) } }
    }

    override suspend fun forget(account: LibraryAccount): Boolean {
        val name = nameOf(account) ?: return false
        // The account's set-aside and upgrade copies go with it: forgetting is the one explicit way to remove them.
        return locked {
            attempt {
                files.delete(name)
                files.delete(name + MOVE)
                files.delete(name + MOVE_6)
                files.delete(name + FILLER)
                files.delete(name + WATCHED)
                files.delete(name + PLAYED)
                asideCopies(name).forEach { files.delete(it.first) }
                upgradeCopies(name).forEach { files.delete(it) }
            }
        }
    }

    // A constant: nothing about the contents may reach a log through this.
    override fun toString(): String = "FileLineupStore"

    // The set-aside copies of [name] as (path, stamp), oldest first.
    private fun asideCopies(name: String): List<Pair<String, Long>> {
        val directory = name.substringBeforeLast('/')
        val prefix = name.substringAfterLast('/') + ASIDE + "."
        return files
            .list(directory)
            .mapNotNull { file ->
                val stamp = if (file.startsWith(prefix)) file.removePrefix(prefix).toLongOrNull() else null
                stamp?.let { "$directory/$file" to it }
            }.sortedBy { it.second }
    }

    // The upgrade copies of [name] (paths): `<name>.<tag>.bak` (or its staged `.bak.new`) for a [CopyTag.parse]d tag.
    private fun upgradeCopies(name: String): List<String> {
        val directory = name.substringBeforeLast('/')
        val prefix = name.substringAfterLast('/') + "."
        return files
            .list(directory)
            .filter { file ->
                val rest = file.removePrefix(prefix).removeSuffix(STAGED)
                file.startsWith(prefix) && rest.endsWith(BACKUP) && CopyTag.parse(rest.removeSuffix(BACKUP)) != null
            }.map { "$directory/$it" }
    }

    // Listed rather than read, so a copy too large to read still counts as there.
    private fun exists(path: String): Boolean {
        val directory = path.substringBeforeLast('/')
        return path.substringAfterLast('/') in files.list(directory)
    }

    // Keeps the newest MAX_ASIDE copies, so the first copy outlasts a few bad refreshes. Best effort: the move is done.
    private fun prune(name: String) {
        asideCopies(name).dropLast(MAX_ASIDE).forEach {
            try {
                files.delete(it.first)
            } catch (_: IOException) {
                // A stale copy that won't go is only disk use.
            }
        }
    }

    // Faults never throw: anything but cancellation (a SecurityException, say) is a failed write too.
    @Suppress("TooGenericExceptionCaught")
    private fun attempt(block: () -> Unit): Boolean =
        try {
            block()
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }

    private suspend fun <T> locked(block: () -> T): T = lock.withLock { withContext(io) { block() } }

    private fun nameOf(account: LibraryAccount): String? {
        val server = CanonicalId.parseCanonicalOrNull(account.server.value)
        val user = CanonicalId.parseCanonicalOrNull(account.user.value)
        return if (server == null || user == null) null else "$server/$user$SUFFIX"
    }

    private companion object {
        const val DIR_NAME = "lineup"
        const val SUFFIX = ".json"
        const val ASIDE = ".unreadable"
        const val BACKUP = ".bak"
        const val STAGED = ".new"

        // `.move7` (ADR-0035): the marker of format 7 is its own file, so a TV that wrote the format 6 marker (`.move`)
        // still moves its channels at the first day boundary after the first start of the build that writes 7.
        const val MOVE = ".move7"
        const val MOVE_6 = ".move"
        const val FILLER = ".filler"
        const val WATCHED = ".watched"
        const val PLAYED = ".played"

        // 2026-12-04T00:00:00Z, the build date of format 6: no first start of that build is earlier.
        const val LEGACY_FLOOR_MS = 1_796_342_400_000L

        // Copies kept per account; the oldest goes when a further one is made.
        const val MAX_ASIDE = 3
    }
}

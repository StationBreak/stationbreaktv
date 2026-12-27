// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.lineup.CopyTag
import tv.stationbreak.core.domain.lineup.LineupStore
import tv.stationbreak.core.domain.lineup.MoveMarkerClock
import tv.stationbreak.core.domain.lineup.StoredBytes
import tv.stationbreak.core.domain.watched.PlayedIds
import tv.stationbreak.core.domain.watched.WatchedChoices

/** A [LineupStore] in memory for tests (ADR-0004). It can be told to fail writes; faults never throw. */
class InMemoryLineupStore : LineupStore {
    private val held = mutableMapOf<LibraryAccount, ByteArray>()
    private val aside = mutableMapOf<LibraryAccount, ByteArray>()
    private val copies = mutableMapOf<Pair<LibraryAccount, CopyTag>, ByteArray>()

    var failWrites = false

    private val markers = mutableMapOf<LibraryAccount, Long>()

    /** The marker held for [account], if any. */
    fun markerOf(account: LibraryAccount): Long? = markers[account]

    /** Sets the marker for [account] as an earlier start would have. */
    fun setMarker(
        account: LibraryAccount,
        ms: Long,
    ) {
        markers[account] = ms
    }

    private val legacyMarkers = mutableMapOf<LibraryAccount, Long>()

    /** Sets the marker the build before format 7 recorded for [account] (ADR-0035). */
    fun setLegacyMarker(
        account: LibraryAccount,
        ms: Long,
    ) {
        legacyMarkers[account] = ms
    }

    override suspend fun legacyMoveMarker(account: LibraryAccount): Long? = legacyMarkers[account]

    override suspend fun moveMarker(
        account: LibraryAccount,
        nowMs: Long,
    ): Long? {
        val held = markers[account]
        return when {
            held != null && MoveMarkerClock.kept(held) -> held
            failWrites || !MoveMarkerClock.canRecord(nowMs) -> null
            else -> nowMs.also { markers[account] = it }
        }
    }

    private val fillers = mutableMapOf<LibraryAccount, FillerChoices>()

    override suspend fun fillerChoices(account: LibraryAccount): FillerChoices = fillers[account] ?: FillerChoices.NONE

    override suspend fun saveFillerChoices(
        account: LibraryAccount,
        choices: FillerChoices,
    ): Boolean {
        if (failWrites) return false
        fillers[account] = choices
        return true
    }

    private val watched = mutableMapOf<LibraryAccount, WatchedChoices>()
    private val played = mutableMapOf<LibraryAccount, PlayedIds>()

    override suspend fun watchedChoices(account: LibraryAccount): WatchedChoices = watched[account] ?: WatchedChoices.NONE

    override suspend fun saveWatchedChoices(
        account: LibraryAccount,
        choices: WatchedChoices,
    ): Boolean {
        if (failWrites) return false
        watched[account] = choices
        return true
    }

    override suspend fun playedIds(account: LibraryAccount): PlayedIds = played[account] ?: PlayedIds.NONE

    override suspend fun savePlayedIds(
        account: LibraryAccount,
        played: PlayedIds,
    ): Boolean {
        if (failWrites) return false
        this.played[account] = played
        return true
    }

    /** Makes a load of an existing lineup come back [StoredBytes.Failed]. */
    var failReads = false

    /** The set-aside copy for [account], if any. */
    fun setAsideCopy(account: LibraryAccount): ByteArray? = aside[account]

    /** The upgrade copy kept for [account] under [tag], if any. */
    fun keptCopy(
        account: LibraryAccount,
        tag: CopyTag,
    ): ByteArray? = copies[account to tag]

    override suspend fun load(account: LibraryAccount): StoredBytes {
        val bytes = held[account] ?: return StoredBytes.Absent
        return if (failReads) StoredBytes.Failed else StoredBytes.Present(bytes.copyOf())
    }

    override suspend fun save(
        account: LibraryAccount,
        bytes: ByteArray,
    ): Boolean {
        if (failWrites) return false
        held[account] = bytes.copyOf()
        return true
    }

    override suspend fun setAside(account: LibraryAccount): Boolean {
        val bytes = held[account] ?: return true
        if (failWrites) return false
        aside[account] = bytes
        held.remove(account)
        return true
    }

    override suspend fun keepCopy(
        account: LibraryAccount,
        tag: CopyTag,
    ): Boolean {
        val bytes = held[account] ?: return true
        if (account to tag in copies) return true
        if (failWrites) return false
        copies[account to tag] = bytes.copyOf()
        return true
    }

    override suspend fun forget(account: LibraryAccount): Boolean {
        if (failWrites) return false
        held.remove(account)
        copies.keys.removeAll { it.first == account }
        markers.remove(account)
        watched.remove(account)
        played.remove(account)
        return true
    }
}

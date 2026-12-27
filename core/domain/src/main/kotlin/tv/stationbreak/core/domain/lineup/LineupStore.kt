// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.filler.FillerChoices
import tv.stationbreak.core.domain.watched.WatchedStore

/**
 * The port to the stored channel lineup, one opaque byte blob per account (spec 12). It knows nothing of the lineup
 * format; the codec reads and writes the bytes. Nothing here throws for a storage fault: a read that can't be answered
 * is [StoredBytes.Failed] (never [StoredBytes.Absent], which means there is no file), and a write reports whether it
 * reached storage. An account whose server or user ID is not in canonical form (32 lower-case hexadecimal characters)
 * has no file: the store refuses it, and the service canonicalises first.
 *
 * This is deliberately not an `AccountCache`: a lineup is user-authored state, and the library cache can be re-synced
 * but a lineup cannot. Session expiry, a server mismatch, an address change and switching accounts never delete one.
 * [forget] is for an explicit user action only.
 */
interface LineupStore : WatchedStore {
    /**
     * The saved bytes for [account], [StoredBytes.Absent] when there is no file, or [StoredBytes.Failed] when a file
     * exists but couldn't be read. Never save over a [StoredBytes.Failed] result.
     */
    suspend fun load(account: LibraryAccount): StoredBytes

    /** Replaces the account's bytes in one atomic write. Returns true when they were stored. */
    suspend fun save(
        account: LibraryAccount,
        bytes: ByteArray,
    ): Boolean

    /**
     * Moves an unreadable lineup out of the way so a rebuild doesn't destroy it. A set-aside copy is never replaced by
     * a later one: the store keeps the last few per account (the first-ever copy survives at least two later ones) and
     * drops the oldest beyond that. True when nothing was left to set aside or the move happened.
     */
    suspend fun setAside(account: LibraryAccount): Boolean

    /**
     * Keeps a copy of the account's file as it stands, for the upgrade to a newer lineup version (or, with the tag
     * `repairs-unreadable`, before a file whose repair record did not read is written without it): the bytes go to a
     * second file named for [tag]: `v1` and `v2` for the upgrade of a version 1 or 2 file to 3, `v3` for the upgrade
     * of 3 to 4, and `v{from}-to{to}` (`v3-to5`, `v4-to5`) for every other pair, and `v<N>-rules6` and `v<N>-rules7`
     * (N the version of the file as it stands) before the first save that holds rules at format 6 (ADR-0034) or 7
     * (ADR-0035). It is written like any save and never moved, so the lineup stays readable whatever happens. A copy
     * already there is left as it is (first write wins), so a `-to` copy kept at a first 3 to 5 save can be months old
     * after a reset back to 3 and a later 3 to 5 save. It is not a set-aside copy: nothing prunes it, and only
     * [forget] removes it. True when the copy exists afterwards or there was no file to copy; false for an account that
     * can have no file, or a write that failed.
     */
    suspend fun keepCopy(
        account: LibraryAccount,
        tag: CopyTag,
    ): Boolean

    /**
     * The account's move marker (ADR-0035, and ADR-0034 for 6): the instant of this TV's first start of the release
     * that writes rules format 7, kept durably next to, but outside, the lineup file (so an older build ignores it).
     * The first call records [nowMs] and returns it; every later call returns that same instant, so it is
     * deterministic across restarts. A stored instant that is not [MoveMarkerClock.kept] (junk, or before the build
     * date) is replaced; one in the future is kept, so nothing moves until the clock reaches it. Null when it cannot
     * be read or written, for an account that can have no file, and while [nowMs] is before the build date (the clock
     * is wrong: nothing is recorded, the next start asks again). Null means no marker: nothing moves, which fails
     * closed. Never throws.
     */
    suspend fun moveMarker(
        account: LibraryAccount,
        nowMs: Long,
    ): Long?

    /**
     * The marker the build before format 7 recorded (ADR-0034, `<name>.move`), read only, never written: null when
     * there is none or it does not read. The service uses it to keep a channel that build had read as 6 on the day of
     * the update at 6 until the marker of 7 (ADR-0035). Never throws.
     */
    suspend fun legacyMoveMarker(account: LibraryAccount): Long? = null

    /**
     * The viewer's filler choices for [account] (#1821), kept next to, but outside, the lineup file (so an older build
     * ignores them): [FillerChoices.NONE] when there are none or they do not read. Never throws.
     */
    suspend fun fillerChoices(account: LibraryAccount): FillerChoices = FillerChoices.NONE

    /** Replaces the account's filler choices in one atomic write. True when they were stored. Never throws. */
    suspend fun saveFillerChoices(
        account: LibraryAccount,
        choices: FillerChoices,
    ): Boolean = false

    /**
     * Deletes the account's lineup and its upgrade copies (and nothing of any other account). True when none remains.
     * Only `LineupService.forget` may call this: the service clears its in-memory lineup first, so a later refresh
     * cannot save the old one back.
     */
    suspend fun forget(account: LibraryAccount): Boolean
}

/**
 * What a move marker may be (ADR-0035): not before the build that first writes format 7 existed ([FLOOR_MS], so a
 * clock that read 1970 at the first start is never recorded). A store keeps a marker at or above the floor as it is,
 * one in the future included: a clock that ran ahead at the first start only delays the move (nothing moves while
 * the clock is behind it, which fails closed), and replacing it could move a day that has aired. It replaces a value
 * that is not a number or is below the floor.
 */
object MoveMarkerClock {
    /** 2026-12-06T00:00:00Z: the day this release was built; no first start is earlier. */
    const val FLOOR_MS: Long = 1_796_515_200_000L

    /** Whether a stored [markerMs] stays as it is. */
    fun kept(markerMs: Long): Boolean = markerMs >= FLOOR_MS

    /** Whether a clock reading of [nowMs] can be recorded as a first start. */
    fun canRecord(nowMs: Long): Boolean = nowMs >= FLOOR_MS
}

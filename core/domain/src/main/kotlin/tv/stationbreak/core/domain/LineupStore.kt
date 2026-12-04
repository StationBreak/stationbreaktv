// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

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
interface LineupStore {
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
     * second file named for [tag]: `v1` and `v2` for the upgrade of a version 1 or 2 file to 3, `v3` for the upgrade of
     * 3 to 4, and `v{from}-to{to}` (`v3-to5`, `v4-to5`) for every other pair. It is written like any save and never
     * moved, so the lineup stays readable whatever happens. A copy already there is left as it is (first write wins),
     * so a `-to` copy kept at a first 3 to 5 save can be months old after a reset back to 3 and a later 3 to 5 save.
     * It is not a set-aside copy: nothing prunes it, and only
     * [forget] removes it. True when the copy exists afterwards or there was no file to copy; false for a tag that is
     * neither `v` and digits (optionally `-to` and digits) nor `repairs-unreadable`, an account that can have no file,
     * or a write that failed.
     */
    suspend fun keepCopy(
        account: LibraryAccount,
        tag: String,
    ): Boolean

    /**
     * The account's move marker (ADR-0034): the instant of the first start of the release that writes rules format 6,
     * kept durably next to, but outside, the lineup file (so an older build ignores it). The first call records
     * [nowMs] and returns it; every later call returns that same instant, so it is deterministic across restarts. Null
     * when it cannot be read or written (no marker: nothing moves, which fails closed), and for an account that can
     * have no file. A store with no place for it keeps the default, null.
     */
    suspend fun moveMarker(
        account: LibraryAccount,
        nowMs: Long,
    ): Long? = null

    /**
     * Deletes the account's lineup and its upgrade copies (and nothing of any other account). True when none remains.
     * Only `LineupService.forget` may call this: the service clears its in-memory lineup first, so a later refresh
     * cannot save the old one back.
     */
    suspend fun forget(account: LibraryAccount): Boolean
}

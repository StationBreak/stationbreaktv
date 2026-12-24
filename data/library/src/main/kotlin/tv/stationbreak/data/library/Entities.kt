// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import tv.stationbreak.core.model.CollectionMemberKind

// The saved library's tables (spec 06, Unit 2). Every row is keyed by server and user (ADR-0002). All times are UTC
// milliseconds. Nothing here can hold a token or a password: the columns are IDs, names, numbers and dates.
//
// Deleting a `library` row deletes everything under it (items, their genres, tags and studios, the checkpoint) through
// the foreign keys, so unticking a library, signing out and a change of account are each one DELETE. SQLite on API 25
// is 3.9: no UPSERT, no window functions, no row values, at most 999 variables in a statement. The DAO sticks to that.

/**
 * One library of one account whose rows the cache keeps (spec 26): a chosen one, one being added, or one held after it
 * was unticked. [fetched] is false from the tick until the sync has read all of it. [heldUntilMs] is set while the
 * library is held: unticked, but its rows kept until that moment (a repair of the days that used it reads them), and
 * null for a library in the chosen set. [addStamp] is set while the library is being added: ticked, but its rows not
 * yet in use, so nothing written to it moves the content generation; null for every other library. Only
 * `LibraryDao.applySelection` writes these two (and a landing or a revert clears the stamp).
 *
 * Schema 11 (spec 26, Part 4) adds the row's lifecycle. [walkedStamp] is the proof that the add walk under that stamp
 * ended: set by `LibraryDao.markAddWalked`, and null whenever [addStamp] is null or changes (a new stamp, a hold, a
 * landing and a revert all clear it). [rewalkPending] marks a chosen library whose unproven add was reverted
 * (`LibraryDao.revertUnproven`): it is read again from the start with no stamp, and the mark goes when that walk ends.
 * [coveredFromMs] is the earliest moment this library's next incremental pass must read from (a hold placed, an add
 * walk's or a rewalk's run), and is cleared by the incremental pass that covered it.
 */
@Entity(tableName = "library", primaryKeys = ["serverId", "userId", "libraryId"])
internal data class LibraryEntity(
    val serverId: String,
    val userId: String,
    val libraryId: String,
    val fetched: Boolean,
    val heldUntilMs: Long? = null,
    val addStamp: Long? = null,
    // No defaultValue on the two nullable columns: ADD COLUMN with no DEFAULT gives a null dflt_value, as Room expects.
    val walkedStamp: Long? = null,
    @ColumnInfo(defaultValue = "0") val rewalkPending: Boolean = false,
    val coveredFromMs: Long? = null,
)

/**
 * One more library that lists an item (spec 26, schema 11): an item row has one owner (`item.libraryId`), and every
 * other library of the account that lists it has a row here. Created in schema 11 and written from Part 4's ownership
 * task on. The primary key's prefix covers the item foreign key, as `item_version`'s and `item_genre`'s do; the
 * library foreign key has its own index. Both cascade, so deleting the item or the library takes the row.
 */
@Entity(
    tableName = "item_also_listed",
    primaryKeys = ["serverId", "userId", "itemId", "libraryId"],
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["serverId", "userId", "itemId"],
            childColumns = ["serverId", "userId", "itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = LibraryEntity::class,
            parentColumns = ["serverId", "userId", "libraryId"],
            childColumns = ["serverId", "userId", "libraryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["serverId", "userId", "libraryId"])],
)
internal data class ItemAlsoListedEntity(
    val serverId: String,
    val userId: String,
    val itemId: String,
    val libraryId: String,
)

/**
 * One video item. [deletedAtMs] is the tombstone: set when the server no longer has the item, cleared if it returns,
 * and the row is purged 30 days after it. The runtime is kept in whole milliseconds, exactly
 * floorDiv(RunTimeTicks, 10000) (rules format v1); it may be null, zero or negative, and then the item is stored
 * but never in a snapshot. [providerIds] are the item's ids at outside databases (spec 26) as one [ProviderIdsCodec]
 * column, `''` for none: an item's ids are no part of any day (the bump list reads a series'), so a change to them
 * alone is stored without a version and moves no content generation (a series' ids differ: [SeriesEntity]). They are
 * never logged.
 */
@Entity(
    tableName = "item",
    primaryKeys = ["serverId", "userId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = LibraryEntity::class,
            parentColumns = ["serverId", "userId", "libraryId"],
            childColumns = ["serverId", "userId", "libraryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices =
        [
            Index(value = ["serverId", "userId", "libraryId"]),
            // The per-account tombstone purge (spec 09, Unit 3).
            Index(value = ["serverId", "userId", "deletedAtMs"]),
            // The episodes that name a series (spec 26, schema 11), for the add's narrower series bump.
            Index(value = ["serverId", "userId", "seriesId"]),
        ],
)
internal data class ItemEntity(
    val serverId: String,
    val userId: String,
    val itemId: String,
    val libraryId: String,
    val kind: String,
    val name: String,
    val parentId: String?,
    val seriesId: String?,
    val seasonId: String? = null,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val runtimeMs: Long?,
    val createdAtMs: Long?,
    val premiereDate: String?,
    val productionYear: Int?,
    val officialRating: String?,
    val deletedAtMs: Long?,
    val seenFromMs: Long,
    val firstSeenMs: Long,
    @ColumnInfo(defaultValue = "") val providerIds: String = "",
    // The server's own series name for an episode: a display fallback only, never part of [sameScheduleFields] (#607).
    val seriesName: String? = null,
) {
    // A name is text a person typed, and provider ids are never logged: neither reaches a log.
    override fun toString(): String = "ItemEntity(serverId=$serverId, userId=$userId, itemId=$itemId, name=<name>)"
}

/**
 * An earlier version of an item's schedule fields (spec 09, Unit 2): the item row as it stood until [supersededAtMs].
 * The item row is always the current version, and each item's versions form contiguous, strictly increasing intervals
 * `[seenFromMs, supersededAtMs)` that end where the next one, or the item row's own `seenFromMs`, begins (Vimes H1).
 * Only the fields the scheduler and the rules read are kept, with [deletedAtMs] too, so a tombstone that was revived
 * stays a tombstone in the version that held it. [genres], [tags] and [studios] are one [VersionCodec] column each
 * (Vimes M1). [studios] (spec 18) defaults to `''`, the empty list, so a version kept before the cache stored studios
 * reads "no studios" and never falls back to the current ones. [name] (spec 23, D8) is the item's name as it stood:
 * stored text a person typed, never logged. A rename is a new version. It is null only for a row the migration to
 * version 9 could not fill, which is none of the rows a version 8 file holds. The foreign key deletes the history with
 * its item: sign-out, unticking a library and the purge of a tombstone (H5).
 */
@Entity(
    tableName = "item_version",
    primaryKeys = ["serverId", "userId", "itemId", "seenFromMs"],
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["serverId", "userId", "itemId"],
            childColumns = ["serverId", "userId", "itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // The purge of versions superseded long ago (spec 09, Unit 3).
    indices = [Index(value = ["serverId", "userId", "supersededAtMs"])],
)
internal data class ItemVersionEntity(
    val serverId: String,
    val userId: String,
    val itemId: String,
    val seenFromMs: Long,
    val supersededAtMs: Long,
    val libraryId: String,
    val kind: String,
    val seriesId: String?,
    val seasonId: String? = null,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val runtimeMs: Long?,
    val createdAtMs: Long?,
    val premiereDate: String?,
    val productionYear: Int?,
    val officialRating: String?,
    val deletedAtMs: Long?,
    val genres: String,
    val tags: String,
    @ColumnInfo(defaultValue = "") val studios: String,
    val name: String?,
) {
    // A name is text a person typed: it never reaches a log.
    override fun toString(): String =
        "ItemVersionEntity(serverId=$serverId, userId=$userId, itemId=$itemId, seenFromMs=$seenFromMs, name=<name>)"
}

/**
 * A series of a selected library (spec 10, Unit 1): the fields a rule reads that its episodes do not carry. [genres],
 * [tags] and [studios] are one [VersionCodec] column each, because nothing queries them in SQL and the evaluator reads
 * whole series; [studios] defaults to `''` as on [ItemVersionEntity]. [officialRating] is kept as the server sent it:
 * null, `""` and `" "` are three values. The row is the current version; [seenFromMs] and [firstSeenMs] work as on
 * [ItemEntity]. Deleting a `library` row deletes its series.
 *
 * A series listed in two ticked libraries has one row: each write flips [libraryId] to the library that wrote it (an
 * unversioned update). Unticking the library that holds the row moves the series to a staying library that an
 * episode of it names, a live one first, then a tombstoned one (`rehomeSharedSeries` in `LibraryDao`), and only then
 * deletes the library's rows, so the cascade takes the series only when no staying library uses it. Items behave the
 * same way (spec 09).
 */
@Entity(
    tableName = "series",
    primaryKeys = ["serverId", "userId", "seriesId"],
    foreignKeys = [
        ForeignKey(
            entity = LibraryEntity::class,
            parentColumns = ["serverId", "userId", "libraryId"],
            childColumns = ["serverId", "userId", "libraryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices =
        [
            // The cascade from library, and the unticking of one.
            Index(value = ["serverId", "userId", "libraryId"]),
            // The per-account tombstone purge.
            Index(value = ["serverId", "userId", "deletedAtMs"]),
        ],
)
internal data class SeriesEntity(
    val serverId: String,
    val userId: String,
    val seriesId: String,
    val libraryId: String,
    val name: String,
    val officialRating: String?,
    val genres: String,
    val tags: String,
    val deletedAtMs: Long?,
    val seenFromMs: Long,
    val firstSeenMs: Long,
    @ColumnInfo(defaultValue = "") val studios: String,
    // The series' ids at outside databases ([ProviderIdsCodec]). The ones the rule engine reads
    // ([ProviderIdKeys.ENGINE]) are versioned (ADR-0029); a change to another key is stored without a version.
    @ColumnInfo(defaultValue = "") val providerIds: String = "",
) {
    // A name is text a person typed, and provider ids are never logged: neither reaches a log.
    override fun toString(): String = "SeriesEntity(serverId=$serverId, userId=$userId, seriesId=$seriesId, name=<name>)"
}

/**
 * An earlier version of a series, with the same rules as [ItemVersionEntity]: the series row as it stood until
 * [supersededAtMs], in contiguous, strictly increasing intervals that end where the next one, or the series row's own
 * `seenFromMs`, begins. Only what a rule reads is kept, with [deletedAtMs], and the series [name] as it stood (spec 23,
 * D8; text a person typed, never logged). The foreign key deletes the history with its series.
 */
@Entity(
    tableName = "series_version",
    primaryKeys = ["serverId", "userId", "seriesId", "seenFromMs"],
    foreignKeys = [
        ForeignKey(
            entity = SeriesEntity::class,
            parentColumns = ["serverId", "userId", "seriesId"],
            childColumns = ["serverId", "userId", "seriesId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // The purge of versions superseded long ago.
    indices = [Index(value = ["serverId", "userId", "supersededAtMs"])],
)
internal data class SeriesVersionEntity(
    val serverId: String,
    val userId: String,
    val seriesId: String,
    val seenFromMs: Long,
    val supersededAtMs: Long,
    val libraryId: String,
    val officialRating: String?,
    val genres: String,
    val tags: String,
    val deletedAtMs: Long?,
    @ColumnInfo(defaultValue = "") val studios: String,
    val name: String?,
    @ColumnInfo(defaultValue = "") val providerIds: String = "",
) {
    // A name is text a person typed, and provider ids are never logged: neither reaches a log.
    override fun toString(): String =
        "SeriesVersionEntity(serverId=$serverId, userId=$userId, seriesId=$seriesId, seenFromMs=$seenFromMs, name=<name>)"
}

/**
 * A collection (a Jellyfin BoxSet) the account can see (spec 10, Unit 2). It belongs to no library, so it has no
 * library foreign key: sign-out and a change of account delete it explicitly. [name] is text a person typed; it is
 * stored for spec 12 and never logged. The row is the current lifecycle version: [deletedAtMs] is the tombstone, and
 * [seenFromMs] and [firstSeenMs] work as on [ItemEntity]. It is inserted only together with its first complete member
 * list, at one stamp, so [firstSeenMs] equals its first members' [CollectionMemberEntity.seenFromMs] (Vimes H2).
 */
@Entity(
    tableName = "collection",
    primaryKeys = ["serverId", "userId", "collectionId"],
    // The per-account tombstone purge.
    indices = [Index(value = ["serverId", "userId", "deletedAtMs"])],
)
internal data class CollectionEntity(
    val serverId: String,
    val userId: String,
    val collectionId: String,
    val name: String,
    val deletedAtMs: Long?,
    val seenFromMs: Long,
    val firstSeenMs: Long,
) {
    // A name is text a person typed: it never reaches a log.
    override fun toString(): String = "CollectionEntity(serverId=$serverId, userId=$userId, collectionId=$collectionId, name=<name>)"
}

/**
 * An earlier lifecycle of a collection, with the rules of [ItemVersionEntity]: the collection row as it stood until
 * [supersededAtMs], in contiguous, strictly increasing intervals that end where the next one, or the collection row's
 * own `seenFromMs`, begins. One is written at every stamp, copying the lifecycle it ends, so a tombstone that was
 * revived stays a tombstone in the version that held it. The members are not copied: see [CollectionMemberEntity].
 * [name] (spec 23, D8, E4) is the collection's name as that lifecycle held it, so a rename is a version too: stored
 * text a person typed, never logged.
 */
@Entity(
    tableName = "collection_version",
    primaryKeys = ["serverId", "userId", "collectionId", "seenFromMs"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["serverId", "userId", "collectionId"],
            childColumns = ["serverId", "userId", "collectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // The purge of versions superseded long ago.
    indices = [Index(value = ["serverId", "userId", "supersededAtMs"])],
)
internal data class CollectionVersionEntity(
    val serverId: String,
    val userId: String,
    val collectionId: String,
    val seenFromMs: Long,
    val supersededAtMs: Long,
    val deletedAtMs: Long?,
    val name: String?,
) {
    // A name is text a person typed: it never reaches a log.
    override fun toString(): String =
        "CollectionVersionEntity(serverId=$serverId, userId=$userId, collectionId=$collectionId, seenFromMs=$seenFromMs, name=<name>)"
}

/**
 * One member of a collection over the time it was held: the interval `[seenFromMs, supersededAtMs)`, open while
 * [supersededAtMs] is null. A change is a removal (the stamp goes in [supersededAtMs]) and an addition (a new row at
 * the same stamp), so a member's history is its rows, and only the changes are stored, however big the collection
 * (Vimes H1). A member whose kind changed is a removal and an addition at one stamp. [memberKind] is `movie`,
 * `episode`, `series` or `season`: nested collections and other types are never stored. At most one row per
 * (collection, member) has a null [supersededAtMs]; Room cannot declare a partial unique index, so the tests assert it
 * after every write.
 */
@Entity(
    tableName = "collection_member",
    primaryKeys = ["serverId", "userId", "collectionId", "memberId", "seenFromMs"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["serverId", "userId", "collectionId"],
            childColumns = ["serverId", "userId", "collectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // The purge of members superseded long ago, and (with memberId) the tombstone cascade, which finds a member's
    // current rows by ID without scanning the account's members.
    indices = [Index(value = ["serverId", "userId", "supersededAtMs", "memberId"])],
)
internal data class CollectionMemberEntity(
    val serverId: String,
    val userId: String,
    val collectionId: String,
    val memberId: String,
    val seenFromMs: Long,
    val memberKind: String,
    val supersededAtMs: Long?,
)

/**
 * Where the collection pass of one account stands (spec 10, Vimes H4, M2): [collectionsSinceMs] is the start of the
 * last whole pass, and [lastRelistMs] the start of the last full re-list. A row of its own, not columns of
 * [AccountStateEntity], because that is written whole with `INSERT OR REPLACE` on every sync and would wipe them. No
 * row, or a null field, means that pass has not completed. Deleted with the rest of the account.
 */
@Entity(tableName = "collection_sync", primaryKeys = ["serverId", "userId"])
internal data class CollectionSyncEntity(
    val serverId: String,
    val userId: String,
    val collectionsSinceMs: Long?,
    val lastRelistMs: Long?,
)

/**
 * What the lineup needs to know about the saved library of one account, kept beside it and deleted with it.
 * [contentGeneration] only goes up: every committed write that changes an item, series or collection row (a member
 * row included) or the chosen libraries bumps it in the same transaction, and so does the first full collection pass,
 * which turns `collectionsSynced` true without a row of content. A write that changes no row, and a rolled-back one, do
 * not (#480). A row deleted with the account's data (a sign-out, another account) or by a cache rebuild is made again
 * at `LibraryDao.ensureMetaRow`: the clock in milliseconds shifted left by ten bits, so the new generation starts
 * above every value the old one reached, as long as the old one gained fewer than 1024 bumps per millisecond it lived.
 * A clock set far back can break that.
 *
 * [failedPasses] counts the collection passes that ended without completing since the last completed one: a pass
 * records that it started ([passRunning]) and that it completed; one that ended some other way adds one, and so does a
 * start that finds the previous pass still marked running (the process died in it). A completed pass sets it to zero.
 *
 * [backfillPending] is set by the migration from version 7 (spec 18): the cache then held no studios, so every item and
 * series must be read again. Only the backfill step that completes that re-read clears it. A row made later, and every
 * row of a new install, starts with it off.
 */
@Entity(tableName = "sync_meta", primaryKeys = ["serverId", "userId"])
internal data class SyncMetaEntity(
    val serverId: String,
    val userId: String,
    val contentGeneration: Long,
    val failedPasses: Int = 0,
    val passRunning: Boolean = false,
    @ColumnInfo(defaultValue = "0") val backfillPending: Boolean = false,
)

/** One genre of an item, at [position] so the server's order is kept. */
@Entity(
    tableName = "item_genre",
    primaryKeys = ["serverId", "userId", "itemId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["serverId", "userId", "itemId"],
            childColumns = ["serverId", "userId", "itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class GenreEntity(
    val serverId: String,
    val userId: String,
    val itemId: String,
    val position: Int,
    val name: String,
)

/** One tag of an item, at [position] so the server's order is kept. */
@Entity(
    tableName = "item_tag",
    primaryKeys = ["serverId", "userId", "itemId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["serverId", "userId", "itemId"],
            childColumns = ["serverId", "userId", "itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class TagEntity(
    val serverId: String,
    val userId: String,
    val itemId: String,
    val position: Int,
    val name: String,
)

/** One studio of an item, at [position] so the server's order is kept (spec 18). */
@Entity(
    tableName = "item_studio",
    primaryKeys = ["serverId", "userId", "itemId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["serverId", "userId", "itemId"],
            childColumns = ["serverId", "userId", "itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class StudioEntity(
    val serverId: String,
    val userId: String,
    val itemId: String,
    val position: Int,
    val name: String,
)

/**
 * Where the sync of one library stands: the next position to ask for, the whole library's count as page one said it,
 * and the run it belongs to. It is written in the same transaction as the page that moved it, so after a crash the
 * items and the checkpoint always agree.
 */
@Entity(
    tableName = "checkpoint",
    primaryKeys = ["serverId", "userId", "libraryId"],
    foreignKeys = [
        ForeignKey(
            entity = LibraryEntity::class,
            parentColumns = ["serverId", "userId", "libraryId"],
            childColumns = ["serverId", "userId", "libraryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class CheckpointEntity(
    val serverId: String,
    val userId: String,
    val libraryId: String,
    val nextStartIndex: Int,
    val totalCount: Int?,
    val syncRun: Long,
)

/** The state of one account's sync, as [STATE_FIRST_RUNNING], [STATE_IDLE] or [STATE_FAILED]. No row: never synced. */
@Entity(tableName = "account_state", primaryKeys = ["serverId", "userId"])
internal data class AccountStateEntity(
    val serverId: String,
    val userId: String,
    val state: Int,
    val total: Int?,
    val failure: Int?,
    val lastSuccessMs: Long?,
) {
    companion object {
        const val STATE_FIRST_RUNNING = 0
        const val STATE_IDLE = 1
        const val STATE_FAILED = 2
    }
}

/**
 * The account signed in now. `useAccount` writes it (and deletes every other account's rows and marker) and `forget`
 * deletes it. Every transaction the sync runs checks it first, so a sync still running after its account signed out, or
 * after another account signed in, can write nothing back (spec 06 task 3.4, Angua M1). Normally one row.
 */
@Entity(tableName = "active_account", primaryKeys = ["serverId", "userId"])
internal data class ActiveAccountEntity(
    val serverId: String,
    val userId: String,
)

/**
 * The stamp of a new current row: now, but always after the stamp it replaces, so the intervals of an item's versions
 * increase strictly and never overlap, whatever the clock does (Vimes H1).
 */
internal fun nextStamp(
    old: ItemEntity,
    nowMs: Long,
): Long = nextStamp(old.seenFromMs, nowMs)

/** The same rule for any row with a stamp: [oldSeenFromMs] is the stamp of the row being replaced. */
internal fun nextStamp(
    oldSeenFromMs: Long,
    nowMs: Long,
): Long = maxOf(nowMs, oldSeenFromMs + 1)

/**
 * True when every field of a series that is versioned is equal: the rating, the ordered genres, the ordered tags, the
 * ordered studios (spec 18), the tombstone, the name (spec 23, D8: a rename is a new version) and the provider ids the
 * rule engine reads ([ProviderIdKeys.ENGINE]; the kid hold's bump list, ADR-0029: a change to them is a new version, a
 * change to any other key is not). The library is not (Vimes L2).
 */
internal fun SeriesEntity.sameVersionedFields(other: SeriesEntity): Boolean =
    officialRating == other.officialRating &&
        genres == other.genres &&
        tags == other.tags &&
        studios == other.studios &&
        deletedAtMs == other.deletedAtMs &&
        name == other.name &&
        ProviderIdsCodec.engineProjection(providerIds) == ProviderIdsCodec.engineProjection(other.providerIds)

/** This row as an earlier version, ending at [supersededAtMs]. */
internal fun SeriesEntity.toVersion(supersededAtMs: Long) =
    SeriesVersionEntity(
        serverId = serverId,
        userId = userId,
        seriesId = seriesId,
        seenFromMs = seenFromMs,
        supersededAtMs = supersededAtMs,
        libraryId = libraryId,
        officialRating = officialRating,
        genres = genres,
        tags = tags,
        deletedAtMs = deletedAtMs,
        studios = studios,
        name = name,
        providerIds = providerIds,
    )

/**
 * True when every field the scheduler and the rules read is equal: the name too (spec 23, D8; a rename is a new
 * version). The parent, the stamps and the tombstone are not.
 */
internal fun ItemEntity.sameScheduleFields(other: ItemEntity): Boolean =
    libraryId == other.libraryId &&
        kind == other.kind &&
        seriesId == other.seriesId &&
        seasonId == other.seasonId &&
        seasonNumber == other.seasonNumber &&
        episodeNumber == other.episodeNumber &&
        runtimeMs == other.runtimeMs &&
        createdAtMs == other.createdAtMs &&
        premiereDate == other.premiereDate &&
        productionYear == other.productionYear &&
        officialRating == other.officialRating &&
        name == other.name

/** This row as an earlier version, ending at [supersededAtMs], with the genres, tags and studios it had. */
internal fun ItemEntity.toVersion(
    supersededAtMs: Long,
    genres: List<String>,
    tags: List<String>,
    studios: List<String>,
) = ItemVersionEntity(
    serverId = serverId,
    userId = userId,
    itemId = itemId,
    seenFromMs = seenFromMs,
    supersededAtMs = supersededAtMs,
    libraryId = libraryId,
    kind = kind,
    seriesId = seriesId,
    seasonId = seasonId,
    seasonNumber = seasonNumber,
    episodeNumber = episodeNumber,
    runtimeMs = runtimeMs,
    createdAtMs = createdAtMs,
    premiereDate = premiereDate,
    productionYear = productionYear,
    officialRating = officialRating,
    deletedAtMs = deletedAtMs,
    genres = VersionCodec.encode(genres),
    tags = VersionCodec.encode(tags),
    studios = VersionCodec.encode(studios),
    name = name,
)

/**
 * The `memberKind` column for a collection member of [kind], or null when the cache does not store that kind: a nested
 * collection is never followed, and anything else (music, photos) is not a rule input (spec 10, Unit 2).
 */
internal fun storedMemberKind(kind: CollectionMemberKind): String? =
    when (kind) {
        CollectionMemberKind.Movie -> MemberKinds.MOVIE
        CollectionMemberKind.Episode -> MemberKinds.EPISODE
        CollectionMemberKind.Series -> MemberKinds.SERIES
        CollectionMemberKind.Season -> MemberKinds.SEASON
        CollectionMemberKind.Collection, CollectionMemberKind.Other -> null
    }

/** The values of `collection_member.memberKind`. */
internal object MemberKinds {
    const val MOVIE = "movie"
    const val EPISODE = "episode"
    const val SERIES = "series"
    const val SEASON = "season"

    /** The shared constant for a stored [column], so a read of thousands of members holds four strings, not more. */
    fun shared(column: String): String =
        when (column) {
            MOVIE -> MOVIE
            EPISODE -> EPISODE
            SERIES -> SERIES
            SEASON -> SEASON
            else -> column
        }
}

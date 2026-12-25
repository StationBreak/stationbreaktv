// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlin.time.Clock

/**
 * The saved library's database. It is a cache: it can be deleted and fetched again. Up to version 6 a schema change
 * dropped and rebuilt it ([LibraryDatabases.builder]); from version 7 on it migrates (spec 18), because a rebuild also
 * drops the signed-in account and a first launch with no server would then show no channels. A file of version 6 or
 * older, or of any version newer than the code (an older APK sideloaded), is still dropped and rebuilt. A migration
 * that does not produce exactly the schema Room expects makes the open throw instead of rebuilding, so each one has a
 * test that runs it on a file made from the exported schema (Migration7To8Test, Migration8To9Test,
 * Migration9To10Test, Migration10To11Test, Migration11To12Test, Migration12To13Test and Migration13To14Test, and the
 * OnDevice twins of those before 14 on the platform SQLite). The
 * schema is versioned
 * and exported to `schemas/`, so a change shows in review; when [VERSION] goes up, the exported file of the new
 * version is committed.
 * Version 2 added `active_account` (the signed-in account, which the sync checks before every write). Version 3 added
 * the premiere date and exact runtimes (spec 09 Unit 1, shipped in a debug build). Version 4 added the item history
 * (`item_version`, `seenFromMs`, `firstSeenMs`; spec 09 Unit 2): a v3 file cannot be amended in place, because Room
 * refuses a changed schema under an unchanged version, so it moves to 4 and the destructive fallback rebuilds it.
 * Version 5 added `series` and `series_version` and the episode `seasonId` (spec 10 Unit 1); debug builds carry version
 * 4, so a schema is never amended after its PR merges. Version 6 added `collection`, `collection_version`,
 * `collection_member` and `collection_sync` (spec 10 Unit 2); version 5 counts as shipped once Unit 1 merged. Version 7
 * added `sync_meta`, the account's content generation for the lineup refresher (spec 12, #309). Version 8 added
 * `item_studio`, the `studios` columns of `item_version`, `series` and `series_version`, and
 * `sync_meta.backfillPending` (spec 18), through [Migration7To8]. Version 9 added `name` to `item_version`,
 * `series_version` and `collection_version` (spec 23, D8), through [Migration8To9]. Version 10 added `providerIds` to
 * `item` and `series`, and `heldUntilMs` and `addStamp` to `library` (spec 26), through [Migration9To10]. Version 11
 * added `walkedStamp`, `rewalkPending` and `coveredFromMs` to `library`, the `item_also_listed` table and the
 * `item(serverId, userId, seriesId)` index (spec 26, Part 4), through [Migration10To11]. Version 12 added the nullable
 * `item.seriesName`, the server's own series name for an episode (#607), through [Migration11To12]. Version 13 added
 * `series_version.providerIds` (ADR-0029), through [Migration12To13]. Version 14 stores series IDs in canonical form
 * (#288), through [Migration13To14].
 */
@Database(
    entities = [
        LibraryEntity::class,
        ItemEntity::class,
        ItemVersionEntity::class,
        SeriesEntity::class,
        SeriesVersionEntity::class,
        CollectionEntity::class,
        CollectionVersionEntity::class,
        CollectionMemberEntity::class,
        CollectionSyncEntity::class,
        SyncMetaEntity::class,
        ItemAlsoListedEntity::class,
        GenreEntity::class,
        TagEntity::class,
        StudioEntity::class,
        CheckpointEntity::class,
        AccountStateEntity::class,
        ActiveAccountEntity::class,
    ],
    version = LibraryDatabase.VERSION,
    exportSchema = true,
)
internal abstract class LibraryDatabase : RoomDatabase() {
    abstract fun dao(): LibraryDao

    abstract fun itemHistoryDao(): ItemHistoryDao

    abstract fun seriesDao(): SeriesDao

    abstract fun collectionDao(): CollectionDao

    abstract fun cacheTransactionDao(): CacheTransactionDao

    companion object {
        const val VERSION = 14
    }
}

/**
 * Overwrites freed pages with zeros, so a deleted library's titles are not left in the database file (Angua review).
 * `secure_delete` needs SQLite 3.6.18, and API 25 has 3.9.
 *
 * After a destructive rebuild the old pages are still in the database file until the write-ahead log is checkpointed,
 * so it is checkpointed and truncated at once. That has to wait for `onOpen`: the rebuild runs in a transaction.
 */
private class SecureDeleteCallback : RoomDatabase.Callback() {
    private var rebuilt = false

    override fun onDestructiveMigration(connection: SQLiteConnection) {
        rebuilt = true
    }

    override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA secure_delete = ON")
        if (rebuilt) connection.prepare("PRAGMA wal_checkpoint(TRUNCATE)").use { it.step() }
    }
}

internal object LibraryDatabases {
    /**
     * A builder for the database [name] (in the app's `databases` directory), or an in-memory one when [name] is null.
     * A file of version 7 or later migrates; a schema it has no migration for, older or newer, is dropped and rebuilt
     * empty: the cache is fetched again. [clock] seeds the `sync_meta` rows a migration creates, as the repository's
     * clock seeds the ones it creates ([LibraryDao.seedFrom] for both).
     */
    fun builder(
        context: Context,
        name: String?,
        clock: Clock,
    ): RoomDatabase.Builder<LibraryDatabase> {
        val base =
            if (name == null) {
                Room.inMemoryDatabaseBuilder(context, LibraryDatabase::class.java)
            } else {
                Room.databaseBuilder(context, LibraryDatabase::class.java, name)
            }
        // The migrations first: the fallbacks apply only where no migration path exists.
        return base
            .addCallback(SecureDeleteCallback())
            .addMigrations(
                Migration7To8(LibraryDao.seedFrom(clock)),
                Migration8To9(LibraryDao.seedFrom(clock)),
                Migration9To10(LibraryDao.seedFrom(clock)),
                Migration10To11(),
                Migration11To12(),
                Migration12To13(),
                Migration13To14(),
            ).withDestructiveFallbacks()
    }

    /**
     * What the cache does with a schema it has no migration for, older or newer: drop everything and start empty. The
     * order matters: the downgrade call also sets "a migration is required", which the other call then clears.
     * Reversed, an upgrade from an older schema fails to open instead of being dropped and rebuilt (found by
     * CacheRebuildTest when the schema first moved to version 2). Generic, so a test can give a stand-in database of
     * another version exactly these settings.
     */
    fun <T : RoomDatabase> RoomDatabase.Builder<T>.withDestructiveFallbacks(): RoomDatabase.Builder<T> =
        fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .fallbackToDestructiveMigration(dropAllTables = true)
}

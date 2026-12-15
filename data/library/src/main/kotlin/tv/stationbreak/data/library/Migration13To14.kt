// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Version 13 to 14 (#288): a series ID is stored in canonical form (32 lower-case hex characters, no hyphens), in
 * `series.seriesId`, `series_version.seriesId`, `item.seriesId` and `item_version.seriesId`, so a lookup binds one
 * spelling instead of five. The schema does not change; only rows do. A value that is not a GUID is left as it is.
 *
 * A series stored under two spellings (the server once spelled one series two ways) keeps one row: the canonical
 * one when there is one, else whichever the rename reaches first. The other row and its versions are deleted,
 * because a lookup finds only the canonical ID and the next sync rewrites the survivor from the server. Such a twin
 * is a duplicate no write makes today, so the content generation is not moved for it. A braced ID is not a server
 * spelling (an [tv.stationbreak.core.model.ItemId] has no braces), so the migration does not unwrap it. A version
 * row left without its series is deleted, which no write can produce but a deferred foreign-key check would fail
 * on. No backfill is set, and for every other row the content generation does not move, as no schedule field
 * changes. There is no way down: a downgrade drops and rebuilds the cache ([LibraryDatabases]).
 */
internal class Migration13To14 : Migration(FROM, TO) {
    override fun migrate(connection: SQLiteConnection) {
        for (sql in STATEMENTS) connection.execSQL(sql)
    }

    companion object {
        private const val FROM = 13
        private const val TO = 14

        // The canonical spelling of a column, and the test that it is a GUID in another spelling.
        private fun canon(column: String) = "lower(replace($column, '-', ''))"

        private fun rewritable(column: String) =
            "$column <> ${canon(column)} AND length(${canon(column)}) = 32 AND " +
                "${canon(column)} NOT GLOB '*[^0-9a-f]*'"

        private const val SAME_SERIES =
            "p.serverId = series_version.serverId AND p.userId = series_version.userId"

        /** The statements, in order. */
        val STATEMENTS: List<String> =
            listOf(
                // The version rows name their series: the keys move together, so the check waits for the commit.
                "PRAGMA defer_foreign_keys = ON",
                "UPDATE OR IGNORE `series` SET `seriesId` = ${canon("`seriesId`")} WHERE ${rewritable("`seriesId`")}",
                // A series row still in another spelling now has a canonical twin: it and its versions go.
                "DELETE FROM `series_version` WHERE ${rewritable("`seriesId`")} AND EXISTS " +
                    "(SELECT 1 FROM `series` p WHERE $SAME_SERIES AND p.seriesId = series_version.seriesId)",
                "DELETE FROM `series` WHERE ${rewritable("`seriesId`")}",
                "UPDATE OR IGNORE `series_version` SET `seriesId` = ${canon("`seriesId`")} " +
                    "WHERE ${rewritable("`seriesId`")}",
                "DELETE FROM `series_version` WHERE NOT EXISTS (SELECT 1 FROM `series` p WHERE $SAME_SERIES " +
                    "AND p.seriesId = series_version.seriesId)",
                "UPDATE `item` SET `seriesId` = ${canon("`seriesId`")} WHERE ${rewritable("`seriesId`")}",
                "UPDATE `item_version` SET `seriesId` = ${canon("`seriesId`")} WHERE ${rewritable("`seriesId`")}",
            )
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * #288: version 13 to 14 writes series IDs in canonical form in `series`, `series_version`, `item` and
 * `item_version`. A file made from the committed `13.json` is opened through the builder the app uses.
 */
class Migration13To14Test {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = FakeClock()
    private val alice = "'server-1', 'alice'"
    private val dashed = "0123ABCD-4567-89EF-0123-456789ABCDEF"
    private val canonical = "0123abcd456789ef0123456789abcdef"

    private fun SQLiteConnection.series(id: String) {
        execSQL(
            "INSERT INTO series (serverId, userId, seriesId, libraryId, name, officialRating, genres, tags, " +
                "deletedAtMs, seenFromMs, firstSeenMs, studios, providerIds) VALUES ($alice, '$id', " +
                "'${SHOWS.value}', 'A Show', 'TV-Y7', '', '', NULL, 3000, 1000, '', '')",
        )
        execSQL(
            "INSERT INTO series_version (serverId, userId, seriesId, seenFromMs, supersededAtMs, libraryId, " +
                "officialRating, genres, tags, deletedAtMs, studios, name, providerIds) VALUES ($alice, '$id', " +
                "1000, 3000, '${SHOWS.value}', 'TV-Y', '', '', NULL, '', 'A Show', '')",
        )
    }

    private fun SQLiteConnection.episode(
        id: String,
        seriesId: String,
    ) {
        execSQL(
            "INSERT INTO item (serverId, userId, itemId, libraryId, kind, name, seriesId, seenFromMs, firstSeenMs, " +
                "providerIds) VALUES ($alice, '$id', '${SHOWS.value}', 'Episode', 'E', '$seriesId', 1000, 1000, '')",
        )
    }

    private fun SQLiteConnection.fill() {
        execSQL("INSERT INTO active_account VALUES ($alice)")
        execSQL("INSERT INTO account_state VALUES ($alice, 1, 7, NULL, 1699990000000)")
        execSQL("INSERT INTO library (serverId, userId, libraryId, fetched) VALUES ($alice, '${SHOWS.value}', 1)")
        execSQL("INSERT INTO sync_meta VALUES ($alice, 1234567, 0, 0, 0)")
        series(dashed)
        series("not-a-guid")
        episode("e1", dashed)
        episode("e2", "not-a-guid")
        execSQL(
            "INSERT INTO item_version (serverId, userId, itemId, seenFromMs, supersededAtMs, libraryId, kind, " +
                "seriesId, genres, tags) VALUES ($alice, 'e1', 1000, 2000, '${SHOWS.value}', 'Episode', " +
                "'$dashed', '', '')",
        )
    }

    private fun migrate(file: File) =
        TestLibraries.onDisk(folder.root, name = file.name, clock = clock, signedIn = emptyList()).also {
            runBlocking { it.dao.activeAccounts() }
        }

    private fun dump(
        file: File,
        sql: String,
    ): List<String?> {
        val connection = BundledSQLiteDriver().open(file.path)
        try {
            return connection.prepare(sql).use { st ->
                buildList {
                    while (st.step()) add(if (st.isNull(0)) null else st.getText(0))
                }
            }
        } finally {
            connection.close()
        }
    }

    @Test
    fun aDashedUpperCaseSeriesIdBecomesCanonicalEverywhereItIsStored() {
        val file = File(folder.root, "thirteen.db")
        SchemaFile.create(file, 13) { it.fill() }

        migrate(file).close()

        assertEquals(
            listOf(canonical, "not-a-guid"),
            dump(file, "SELECT seriesId FROM series ORDER BY seriesId"),
        )
        assertEquals(
            "the version rows follow their series",
            listOf(canonical, "not-a-guid"),
            dump(file, "SELECT seriesId FROM series_version ORDER BY seriesId"),
        )
        assertEquals(listOf(canonical, "not-a-guid"), dump(file, "SELECT seriesId FROM item ORDER BY itemId"))
        assertEquals(listOf("${LibraryDatabase.VERSION}"), dump(file, "PRAGMA user_version"))
        assertEquals("no foreign key is broken", emptyList<String?>(), dump(file, "PRAGMA foreign_key_check"))
        assertEquals(
            "item_version follows",
            listOf(canonical),
            dump(file, "SELECT DISTINCT seriesId FROM item_version WHERE seriesId LIKE '0123%'"),
        )
    }

    @Test
    fun aSeriesStoredUnderTwoSpellingsKeepsTheCanonicalRowAndItsOwnVersionsOnly() {
        val file = File(folder.root, "twins.db")
        SchemaFile.create(file, 13) {
            it.fill()
            it.series(canonical)
            // The twin has a version of its own at another time; the dashed row's version must not move onto it.
            it.execSQL(
                "UPDATE series_version SET seenFromMs = 500, supersededAtMs = 1000 WHERE seriesId = '$canonical'",
            )
        }

        migrate(file).close()

        assertEquals(listOf(canonical, "not-a-guid"), dump(file, "SELECT seriesId FROM series ORDER BY seriesId"))
        assertEquals(
            "only the canonical row's own version is left",
            listOf("$canonical|500", "not-a-guid|1000"),
            dump(file, "SELECT seriesId || '|' || seenFromMs FROM series_version ORDER BY seriesId"),
        )
    }

    @Test
    fun twoNonCanonicalSpellingsOfOneSeriesLeaveOneCanonicalRowWithItsOwnVersions() {
        val file = File(folder.root, "two-spellings.db")
        SchemaFile.create(file, 13) {
            it.fill()
            it.series(dashed.lowercase())
        }

        migrate(file).close()

        assertEquals(listOf(canonical, "not-a-guid"), dump(file, "SELECT seriesId FROM series ORDER BY seriesId"))
        assertEquals(
            "one version each, none left over",
            listOf(canonical, "not-a-guid"),
            dump(file, "SELECT seriesId FROM series_version ORDER BY seriesId"),
        )
        assertEquals(emptyList<String?>(), dump(file, "PRAGMA foreign_key_check"))
    }

    @Test
    fun aVersionWhoseSeriesIsMissingIsDeleted() {
        val file = File(folder.root, "orphan.db")
        SchemaFile.create(file, 13) {
            it.fill()
            it.execSQL("DELETE FROM series WHERE seriesId = 'not-a-guid'")
        }

        migrate(file).close()

        assertEquals(listOf(canonical), dump(file, "SELECT seriesId FROM series_version"))
        assertEquals(emptyList<String?>(), dump(file, "PRAGMA foreign_key_check"))
    }
}

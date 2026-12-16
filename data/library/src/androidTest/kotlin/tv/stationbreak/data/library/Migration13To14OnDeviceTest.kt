// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * #288: version 13 to 14 on the platform SQLite of the API 25 emulator. Room's `MigrationTestHelper` makes the file
 * from the committed `13.json`, runs [Migration13To14] and checks the result against `14.json`. A dashed upper-case
 * series ID becomes canonical in every table that stores it, a series stored under two spellings keeps the canonical
 * row with its own versions only, and `PRAGMA foreign_key_check` finds nothing. `Migration13To14Test` runs the rest on
 * the JVM. Generated placeholder data only.
 */
@RunWith(AndroidJUnit4::class)
class Migration13To14OnDeviceTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LibraryDatabase::class.java)

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = RoomLibraryRepository.DATABASE_NAME
    private val keys = "'device-test-server', 'device-test-user'"
    private val library = "3333333333333333333333333333333a"
    private val dashed = "0123ABCD-4567-89EF-0123-456789ABCDEF"
    private val canonical = "0123abcd456789ef0123456789abcdef"

    @Before
    fun clean() {
        context.deleteDatabase(name)
    }

    @After
    fun remove() {
        context.deleteDatabase(name)
    }

    private fun SupportSQLiteDatabase.series(id: String) {
        execSQL(
            "INSERT INTO series (serverId, userId, seriesId, libraryId, name, officialRating, genres, tags, " +
                "deletedAtMs, seenFromMs, firstSeenMs, studios, providerIds) VALUES ($keys, '$id', " +
                "'$library', 'A Show', 'TV-Y7', '', '', NULL, 3000, 1000, '', '')",
        )
        execSQL(
            "INSERT INTO series_version (serverId, userId, seriesId, seenFromMs, supersededAtMs, libraryId, " +
                "officialRating, genres, tags, deletedAtMs, studios, name, providerIds) VALUES ($keys, '$id', " +
                "1000, 3000, '$library', 'TV-Y', '', '', NULL, '', 'A Show', '')",
        )
    }

    private fun SupportSQLiteDatabase.fill() {
        execSQL("INSERT INTO active_account VALUES ($keys)")
        execSQL("INSERT INTO account_state VALUES ($keys, 1, 7, NULL, 1699990000000)")
        execSQL("INSERT INTO library (serverId, userId, libraryId, fetched) VALUES ($keys, '$library', 1)")
        execSQL("INSERT INTO sync_meta VALUES ($keys, 1234567, 0, 0, 0)")
        series(dashed)
        series("not-a-guid")
        execSQL(
            "INSERT INTO item (serverId, userId, itemId, libraryId, kind, name, seriesId, seenFromMs, firstSeenMs, " +
                "providerIds) VALUES ($keys, 'e1', '$library', 'Episode', 'E', '$dashed', 1000, 1000, '')",
        )
        execSQL(
            "INSERT INTO item_version (serverId, userId, itemId, seenFromMs, supersededAtMs, libraryId, kind, " +
                "seriesId, genres, tags) VALUES ($keys, 'e1', 1000, 2000, '$library', 'Episode', '$dashed', '', '')",
        )
    }

    private fun SupportSQLiteDatabase.strings(sql: String): List<String?> =
        query(sql).use { cursor ->
            val values = ArrayList<String?>()
            while (cursor.moveToNext()) values += if (cursor.isNull(0)) null else cursor.getString(0)
            values
        }

    private fun migrate(prepare: SupportSQLiteDatabase.() -> Unit): SupportSQLiteDatabase {
        helper.createDatabase(name, 13).apply {
            prepare()
            close()
        }
        // runMigrationsAndValidate compares the migrated schema with 14.json, unknown tables and columns included.
        return helper.runMigrationsAndValidate(name, 14, true, Migration13To14())
    }

    @Test
    fun aDashedUpperCaseSeriesIdBecomesCanonicalEverywhereItIsStored_andNoForeignKeyIsBroken() {
        val migrated = migrate { fill() }

        assertEquals(
            listOf<String?>(canonical, "not-a-guid"),
            migrated.strings("SELECT seriesId FROM series ORDER BY seriesId"),
        )
        assertEquals(
            listOf<String?>(canonical, "not-a-guid"),
            migrated.strings("SELECT seriesId FROM series_version ORDER BY seriesId"),
        )
        assertEquals(listOf<String?>(canonical), migrated.strings("SELECT seriesId FROM item"))
        assertEquals(listOf<String?>(canonical), migrated.strings("SELECT seriesId FROM item_version"))
        assertEquals(emptyList<String?>(), migrated.strings("PRAGMA foreign_key_check"))
        migrated.close()
    }

    @Test
    fun aSeriesStoredUnderTwoSpellingsKeepsTheCanonicalRowAndItsOwnVersionsOnly() {
        val migrated =
            migrate {
                fill()
                series(canonical)
                // The twin has a version of its own at another time; the dashed row's version must not move onto it.
                execSQL(
                    "UPDATE series_version SET seenFromMs = 500, supersededAtMs = 1000 WHERE seriesId = '$canonical'",
                )
            }

        assertEquals(
            listOf<String?>(canonical, "not-a-guid"),
            migrated.strings("SELECT seriesId FROM series ORDER BY seriesId"),
        )
        assertEquals(
            listOf<String?>("$canonical|500", "not-a-guid|1000"),
            migrated.strings("SELECT seriesId || '|' || seenFromMs FROM series_version ORDER BY seriesId"),
        )
        assertEquals(emptyList<String?>(), migrated.strings("PRAGMA foreign_key_check"))
        migrated.close()
    }
}

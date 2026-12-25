// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import android.content.Context
import android.content.ContextWrapper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import java.io.File
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The accounts and libraries every test uses. Placeholder IDs only. */
internal val ALICE = LibraryAccount(ServerId("server-1"), UserId("alice"))
internal val BOB = LibraryAccount(ServerId("server-1"), UserId("bob"))
internal val ALICE_ON_ANOTHER_SERVER = LibraryAccount(ServerId("server-2"), UserId("alice"))

// Library IDs are canonical, as Jellyfin's are: an item in any other library is not schedulable (spec 10, Unit 3).
internal val MOVIES = ItemId(hexId(0xB001))
internal val SHOWS = ItemId(hexId(0xB002))

/** Where Room runs its queries in tests: a real thread pool, as in the app. */
@Suppress("InjectDispatcher") // A test helper: nothing to inject into.
internal val TEST_QUERY_CONTEXT: kotlin.coroutines.CoroutineContext = Dispatchers.IO

/** A moment well after the test items were created. */
internal val EPOCH: Instant = Instant.fromEpochMilliseconds(1_700_000_000_000)

/** The stored items of [libraries] that are live, usable and created before [createdBefore], in ID order. */
internal suspend fun RoomLibraryRepository.liveItems(
    account: LibraryAccount,
    libraries: Set<ItemId>,
    createdBefore: Instant,
): List<MediaItem> =
    stored(account)
        .filter { it.library in libraries && it.deletedAt == null }
        .map { it.item }
        .filter { item ->
            val created = item.dateCreated
            val runtime = item.runtime
            created != null && created < createdBefore && runtime != null && runtime.isPositive()
        }.sortedBy { it.id.value }

/** A clock a test moves by hand (the item stamps, the tombstone times and the last-success time read it). */
internal class FakeClock(
    var instant: Instant = EPOCH,
) : Clock {
    override fun now(): Instant = instant

    /** Moves the clock forward by [ms] milliseconds. */
    fun stepMs(ms: Long) {
        instant = Instant.fromEpochMilliseconds(instant.toEpochMilliseconds() + ms)
    }

    /** Moves the clock back by [ms] milliseconds: a device whose clock was set back. */
    fun rewindMs(ms: Long) = stepMs(-ms)

    /** Sets the clock to [ms] milliseconds since 1970. */
    fun atMs(ms: Long) {
        instant = Instant.fromEpochMilliseconds(ms)
    }

    val nowMs: Long get() = instant.toEpochMilliseconds()
}

/** A usable item: created a minute before [EPOCH], 90 minutes long. */
internal fun item(
    id: String,
    created: Instant? = EPOCH - 1.minutes,
    runtime: kotlin.time.Duration? = 90.minutes,
) = MediaItem(ItemId(id), "Name of $id", ItemKind.Movie, runtime, MOVIES, dateCreated = created)

/**
 * A Context for Room on the JVM: the stubbed android.jar answers with defaults, and database files go under [dir]. The
 * tests use no real Android framework (Robolectric is not in the build); the app's real SQLite is exercised by the
 * instrumented test on the emulator.
 */
internal class TestContext(
    private val dir: File,
) : ContextWrapper(null) {
    override fun getDatabasePath(name: String): File = File(dir, name)

    override fun getApplicationContext(): Context = this
}

/** The schema Room exported at build time (`schemas/`, committed so a change shows in review). */
internal object SchemaFile {
    /** Unit tests run in the module's directory. */
    val file = File("schemas/tv.stationbreak.data.library.LibraryDatabase/${LibraryDatabase.VERSION}.json")

    fun text(): String = file.readText()

    fun columnNames(): List<String> = valuesOf("columnName")

    fun tableNames(): List<String> = valuesOf("tableName")

    private fun valuesOf(key: String): List<String> {
        val pattern = Regex("\"$key\":\\s*\"([^\"]+)\"")
        return pattern.findAll(text()).map { it.groupValues[1] }.toList()
    }

    /**
     * Creates the database of the committed schema [version] in [file], as that version's app left it: its CREATE
     * statements, its identity hash and `user_version`. [fill] then writes rows through the open connection.
     */
    fun create(
        file: File,
        version: Int,
        fill: (SQLiteConnection) -> Unit,
    ) {
        val text = File("schemas/tv.stationbreak.data.library.LibraryDatabase/$version.json").readText()
        check(text.contains("\"version\": $version")) { "$version.json is not version $version" }
        val hash = Regex("\"identityHash\":\\s*\"([0-9a-f]+)\"").find(text)!!.groupValues[1]
        val connection = BundledSQLiteDriver().open(file.path)
        try {
            var table = ""
            Regex("\"(tableName|createSql)\":\\s*\"([^\"]*)\"").findAll(text).forEach { match ->
                val (key, value) = match.destructured
                if (key == "tableName") {
                    table = value
                } else {
                    connection.execSQL(value.replace("\${TABLE_NAME}", table))
                }
            }
            val master = "room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"
            connection.execSQL("CREATE TABLE IF NOT EXISTS $master")
            connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$hash')")
            fill(connection)
            connection.execSQL("PRAGMA user_version = $version")
        } finally {
            connection.close()
        }
    }
}

/**
 * A [SyncControl] that counts the cancellations, and can look at the rows at the moment of each one, to prove the
 * unique sync work is cancelled before sign-in or sign-out touches them.
 */
internal class RecordingSyncControl : SyncControl {
    var cancels = 0
    val rowsWhenCancelled = mutableListOf<RowCounts>()
    private var reader: (() -> RowCounts)? = null

    fun watch(read: () -> RowCounts) {
        reader = read
    }

    override fun cancelFirstSync() {
        cancels++
        reader?.let { rowsWhenCancelled += it() }
    }
}

/** Room on the JVM, over the bundled SQLite driver (test only). */
internal object TestLibraries {
    /** The accounts the tests sign in unless a test says otherwise (several at once, which the app never does). */
    val STANDARD_ACCOUNTS = listOf(ALICE, BOB, ALICE_ON_ANOTHER_SERVER)

    /**
     * A database that lives in memory and is gone when closed. [signedIn] are marked as signed-in accounts without
     * clearing each other, so a test can hold several accounts' rows; pass none to start from nobody signed in.
     */
    fun inMemory(
        clock: Clock = FakeClock(),
        sync: SyncControl = SyncControl.None,
        signedIn: List<LibraryAccount> = STANDARD_ACCOUNTS,
        retention: HistoryRetention = HistoryRetention(),
        report: (String) -> Unit = {},
    ): RoomLibraryRepository {
        val repository = RoomLibraryRepository.testing(builder(null, null, clock), clock, sync, retention, report)
        return signedIn(repository, signedIn)
    }

    /**
     * [inMemory], with its database too, for a test that must write a row the code itself can no longer write (raw SQL
     * through `useWriterConnection`: the JVM tests run Room over a driver, which has no `openHelper`).
     */
    fun inMemoryWithDatabase(
        clock: Clock = FakeClock(),
        signedIn: List<LibraryAccount> = STANDARD_ACCOUNTS,
    ): Pair<RoomLibraryRepository, LibraryDatabase> {
        val database = builder(null, null, clock).build()
        return signedIn(RoomLibraryRepository(database, clock), signedIn) to database
    }

    /** A database file named [name] under [dir]; opening the same name again reads what the last open stored. */
    fun onDisk(
        dir: File,
        name: String = "library-test.db",
        clock: Clock = FakeClock(),
        signedIn: List<LibraryAccount> = STANDARD_ACCOUNTS,
    ): RoomLibraryRepository = signedIn(RoomLibraryRepository.testing(builder(dir, name, clock), clock), signedIn)

    /** Marks [accounts] as signed in (idempotent), without the clearing that `useAccount` does. */
    fun signedIn(
        repository: RoomLibraryRepository,
        accounts: List<LibraryAccount>,
    ): RoomLibraryRepository {
        runBlocking {
            accounts.forEach { repository.dao.insertActive(ActiveAccountEntity(it.server.value, it.user.value)) }
        }
        return repository
    }

    private fun builder(
        dir: File?,
        name: String?,
        clock: Clock,
    ) = LibraryDatabases
        .builder(TestContext(dir ?: File(System.getProperty("java.io.tmpdir"))), name, clock)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(TEST_QUERY_CONTEXT)
}

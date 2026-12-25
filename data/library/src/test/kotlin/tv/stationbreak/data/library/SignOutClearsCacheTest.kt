// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session

/**
 * Spec 06 task 2.12, end to end: the real [SessionRepository] over the real database. Signing out clears the
 * signed-out account's saved library, and signing in as another user or on another server clears the old one. It lives
 * here, not in `app`, because this is where Room runs on the JVM; `app` only binds the same two classes.
 */
class SignOutClearsCacheTest {
    private val repository = TestLibraries.inMemory()
    private val server = FakeMediaServer()
    private val store = InMemorySecretStore()
    private val sessions = SessionRepository(store, server, repository)
    private val address = ServerAddress(Scheme.Https, "jellyfin.example", 443)

    @After
    fun close() = repository.close()

    private fun session(account: tv.stationbreak.core.domain.LibraryAccount) =
        Session(
            account.user,
            AccessToken("fake-token-for-${account.user.value}"),
            ServerInfo("Home", account.server, ServerVersion(12, 2, 0)),
            address,
            null,
            false,
        )

    private suspend fun fillFor(account: tv.stationbreak.core.domain.LibraryAccount) {
        repository.applySelection(account, setOf(MOVIES), nowMs = 0)
        repository.writePage(
            account,
            MOVIES,
            stamp = null,
            rewalk = false,
            listOf(item("one").copy(genres = listOf("g"))),
            1,
            1,
            run = 1,
        )
        // A genre-only edit keeps the old row as a version, so there is history for the sign-out to clear (Vimes H5).
        repository.writePage(
            account,
            MOVIES,
            stamp = null,
            rewalk = false,
            listOf(item("one").copy(genres = listOf("h"))),
            1,
            1,
            run = 2,
        )
        // Series and a series version too (spec 10): a rating edit keeps the old row as a version.
        repository.applySelection(account, setOf(MOVIES, SHOWS), nowMs = 0)
        repository.upsertSeries(
            account,
            SHOWS,
            stamp = null,
            rewalk = false,
            listOf(series("s1", rating = "A"), series("s2")),
        )
        repository.upsertSeries(account, SHOWS, stamp = null, rewalk = false, listOf(series("s1", rating = "B")))
        // Collections too (spec 10): a member change keeps the old lifecycle as a version, and a pass leaves its row.
        repository.writeCollection(account, ItemId("box01"), "n", movies("a", "b"))
        repository.writeCollection(account, ItemId("box01"), "n", movies("b"))
        repository.recordCollectionPass(account, EPOCH, relisted = true)
    }

    @Test
    fun signingOutClearsTheSignedOutUsersLibrary() =
        runBlocking {
            sessions.save(session(ALICE))
            fillFor(ALICE)
            assertEquals("the test needs a version to clear", 1, repository.rowCounts().versions)
            val counts = repository.rowCounts()
            assertEquals("and two series with a version", 2 to 1, counts.series to counts.seriesVersions)
            assertEquals(
                "and a collection with a version, two member rows and a sync row",
                listOf(1, 1, 2, 1),
                listOf(counts.collections, counts.collectionVersions, counts.collectionMembers, counts.collectionSyncs),
            )

            sessions.signOut(session(ALICE))

            assertEquals(RowCounts.NONE, repository.rowCounts())
            assertEquals(emptyList<ItemVersionEntity>(), repository.versions(ALICE))
        }

    @Test
    fun signingOutOneUserLeavesAnotherUsersLibraryAlone() =
        runBlocking {
            fillFor(ALICE)
            fillFor(BOB)

            sessions.signOut(session(ALICE))

            assertEquals(emptyList<ItemVersionEntity>(), repository.versions(ALICE))
            assertEquals("Bob keeps his history", 1, repository.versions(BOB).size)
            assertEquals(emptyList<SeriesEntity>(), repository.currentSeries(ALICE))
            assertEquals(emptyList<SeriesVersionEntity>(), repository.seriesVersions(ALICE))
            assertEquals("Bob keeps his series", 2, repository.currentSeries(BOB).size)
            assertEquals("and their history", 1, repository.seriesVersions(BOB).size)

            assertEquals(emptyList<MediaItem>(), repository.liveItems(ALICE, setOf(MOVIES), EPOCH))
            assertEquals(1, repository.liveItems(BOB, setOf(MOVIES), EPOCH).size)
        }

    @Test
    fun signingInAsAnotherUserClearsTheLastUsersLibrary() =
        runBlocking {
            sessions.save(session(ALICE))
            fillFor(ALICE)
            assertEquals(1, repository.rowCounts().versions)

            sessions.save(session(BOB))

            assertEquals(RowCounts.NONE, repository.rowCounts())
        }

    @Test
    fun signingInOnAnotherServerClearsTheLibrary() =
        runBlocking {
            sessions.save(session(ALICE))
            fillFor(ALICE)

            sessions.save(session(ALICE_ON_ANOTHER_SERVER))

            assertEquals(RowCounts.NONE, repository.rowCounts())
        }

    @Test
    fun signingInAgainAsTheSameUserKeepsTheLibrary() =
        runBlocking {
            sessions.save(session(ALICE))
            fillFor(ALICE)

            // A session that expired and was signed in again is the same account: its saved library is still good.
            sessions.save(session(ALICE))

            assertEquals(1, repository.liveItems(ALICE, setOf(MOVIES), EPOCH).size)
        }

    @Test
    fun theSessionTheCacheSawNeverReachedTheDatabase() =
        runBlocking {
            sessions.save(session(ALICE))
            fillFor(ALICE)

            // The token is in the secret store only; the cache's schema has no place for it (AccountIsolationTest).
            assertEquals(true, store.snapshot().values.any { it.contains("fake-token-for-alice") })
            assertEquals(
                emptyList<String>(),
                SchemaFile.columnNames().filter { it.contains("token", ignoreCase = true) },
            )
        }
}

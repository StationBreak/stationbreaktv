// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.watched.PlayedIds
import tv.stationbreak.core.domain.watched.PlayedSink
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemIdPage
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId

/** The played-list step of a run (#95): lists what the viewer played, only for an account that reads it. */
class PlayedStepTest {
    private val server = FakeMediaServer()
    private val kept = mutableListOf<PlayedIds>()
    private var wants = true
    private val lines = mutableListOf<String>()
    private val sink =
        object : PlayedSink {
            override suspend fun wantsPlayed(account: LibraryAccount) = wants

            override suspend fun setPlayed(
                account: LibraryAccount,
                ids: PlayedIds,
            ): Boolean = kept.add(ids)
        }
    private val step = PlayedStep(server, sink, { lines += it })
    private val movies = Library(ItemId("a".repeat(32)), "Movies", LibraryKind.Movies)
    private val other = Library(ItemId("b".repeat(32)), "Other", LibraryKind.Movies)
    private val listed: ServerResult<List<Library>> = ServerResult.Success(listOf(movies, other))
    private val one = ItemId("1".repeat(32))
    private val two = ItemId("2".repeat(32))
    private val three = ItemId("3".repeat(32))

    private fun session(kind: ServerKind = ServerKind.Jellyfin): Session {
        val info = ServerInfo("Home", ServerId("s"), ServerVersion(12, 2, 0), kind)
        return Session(
            UserId("u"),
            AccessToken("fake-token"),
            info,
            ServerAddress(Scheme.Https, "jellyfin.example", 443),
            null,
            false,
        )
    }

    private val account = LibraryAccount(ServerId("s"), UserId("u"))

    private fun run(
        session: Session = session(),
        playing: Set<ItemId> = setOf(movies.id),
        found: ServerResult<List<Library>>? = listed,
    ) = runBlocking { step.step(session, account, playing, found) }

    @Test
    fun theViewersPlayedTitlesOfTheChosenLibrariesAreKept() {
        server.playedItemIdsResult = ServerResult.Success(ItemIdPage(0, 2, listOf(one, two)))

        assertTrue(run())

        assertEquals(PlayedIds.of(listOf(CanonicalId.parse(one.value), CanonicalId.parse(two.value))), kept.single())
        assertEquals(listOf(movies), server.playedItemIdsCalls.map { it.first }.distinct())
    }

    @Test
    fun theListIsReadPageByPageWithTheTotalFromTheFirstPageOnly() {
        server.playedItemIdsPages += ServerResult.Success(ItemIdPage(0, 3, listOf(one, two)))
        server.playedItemIdsPages += ServerResult.Success(ItemIdPage(2, null, listOf(three)))

        assertTrue(run())

        assertEquals(listOf(0, 2), server.playedItemIdsCalls.map { it.second })
        assertEquals(3, kept.single().size)
    }

    @Test
    fun aPageThatFailsAfterAGoodOneKeepsNothing() {
        server.playedItemIdsPages += ServerResult.Success(ItemIdPage(0, 3, listOf(one, two)))
        server.playedItemIdsPages += ServerResult.Failure(MediaServerError.Unknown())

        assertFalse(run())

        assertTrue(kept.isEmpty())
        assertTrue("PlayedFailed" in lines)
    }

    @Test
    fun anIdThatDoesNotReadIsCountedInTheReport() {
        server.playedItemIdsResult = ServerResult.Success(ItemIdPage(0, 2, listOf(one, ItemId("short-id"))))

        assertTrue(run())

        assertEquals(1, kept.single().size)
        assertTrue("PlayedUnreadable count=1" in lines)
    }

    @Test
    fun anAccountWithNoPolicyCostsTheServerNothing() {
        wants = false

        assertFalse(run())

        assertTrue(server.playedItemIdsCalls.isEmpty())
        assertTrue(kept.isEmpty())
    }

    @Test
    fun aFailedPageKeepsTheLastListAsItWas() {
        server.playedItemIdsResult = ServerResult.Failure(MediaServerError.Unknown())

        assertFalse(run())

        assertTrue(kept.isEmpty())
    }

    @Test
    fun aListingThatFailedOrWasNeverMadeLeavesTheStoredListAlone() {
        assertFalse(run(found = ServerResult.Failure(MediaServerError.Unknown())))
        assertFalse(run(found = null))

        assertTrue(kept.isEmpty())
        assertTrue(server.playedItemIdsCalls.isEmpty())
        assertEquals(listOf("PlayedSkipped reason=NoListing", "PlayedSkipped reason=NoListing"), lines)
    }

    @Test
    fun plexIsLeftOutUntilItsFilterIsChecked() {
        assertFalse(run(session(ServerKind.Plex)))

        assertTrue(server.playedItemIdsCalls.isEmpty())
    }
}

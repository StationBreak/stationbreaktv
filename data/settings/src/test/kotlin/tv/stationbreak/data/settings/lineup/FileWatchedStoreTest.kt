// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.settings.lineup

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.watched.PlayedIds
import tv.stationbreak.core.domain.watched.WatchedChoices
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import java.io.IOException
import java.util.concurrent.Executor

/** The watched policy and the played titles (#95) behind the store port: per account, outside the lineup file. */
class FileWatchedStoreTest {
    private class MemoryFiles : LineupFiles {
        val held = linkedMapOf<String, ByteArray>()
        var failWrites = false
        var failReads = false

        override fun read(name: String): ByteArray? {
            if (failReads) throw IOException("unreadable")
            return held[name]
        }

        override fun write(
            name: String,
            bytes: ByteArray,
        ) {
            if (failWrites) throw IOException("disk full")
            held[name] = bytes
        }

        override fun move(
            from: String,
            to: String,
        ): Boolean = false

        override fun delete(name: String) {
            held.remove(name)
        }

        override fun list(directory: String): List<String> = emptyList()
    }

    private val files = MemoryFiles()
    private val store = FileLineupStore(files, Executor(Runnable::run).asCoroutineDispatcher())
    private val one = LibraryAccount(ServerId("a".repeat(ID_LENGTH)), UserId("1".repeat(ID_LENGTH)))
    private val two = LibraryAccount(ServerId("a".repeat(ID_LENGTH)), UserId("2".repeat(ID_LENGTH)))
    private val choices = WatchedChoices.NONE.with(ChannelId("starter:a"), WatchedPolicy.Skip, 5L)
    private val played = PlayedIds.of(listOf(CanonicalId.parse("0123456789abcdef0123456789abcdef")))

    @Test
    fun watchedChoicesAndPlayedIdsAreKeptPerAccountAndForgottenWithIt() =
        runBlocking {
            assertEquals(WatchedChoices.NONE, store.watchedChoices(one))
            assertEquals(PlayedIds.NONE, store.playedIds(one))
            assertTrue(store.saveWatchedChoices(one, choices))
            assertTrue(store.savePlayedIds(one, played))

            assertEquals(choices, store.watchedChoices(one))
            assertEquals(played, store.playedIds(one))
            assertEquals(WatchedChoices.NONE, store.watchedChoices(two))
            assertEquals(PlayedIds.NONE, store.playedIds(two))
            store.forget(one)
            assertEquals(WatchedChoices.NONE, store.watchedChoices(one))
            assertEquals(PlayedIds.NONE, store.playedIds(one))
        }

    @Test
    fun watchedChoicesAndPlayedIdsThatCannotBeWrittenOrReadAreNone() =
        runBlocking {
            files.failWrites = true
            assertFalse(store.saveWatchedChoices(one, choices))
            assertFalse(store.savePlayedIds(one, played))
            files.failWrites = false
            store.saveWatchedChoices(one, choices)
            store.savePlayedIds(one, played)
            files.failReads = true

            assertEquals(WatchedChoices.NONE, store.watchedChoices(one))
            assertEquals(PlayedIds.NONE, store.playedIds(one))
        }

    private companion object {
        const val ID_LENGTH = 32
    }
}

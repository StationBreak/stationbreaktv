// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.DayStore
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.InMemoryServerSettings
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.LineupService
import tv.stationbreak.core.domain.lineup.PersistedDays
import tv.stationbreak.core.domain.lineup.SetupOutcome
import tv.stationbreak.core.domain.lineup.SharedSnapshots
import tv.stationbreak.core.domain.lineup.StoredBytes
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * #1416: the account cache the session repository is told about on sign-out includes the built days the schedule source
 * holds in memory. Dropping the in-memory days from the provider leaves a signed-out account's days in memory.
 */
class LibraryModuleWiringTest {
    private val account =
        LibraryAccount(
            ServerId("a0a0a0a0a0a0a0a0a0a0a0a0a0a0a0a0"),
            UserId("b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0"),
        )
    private val libraryId = CanonicalId.parse("c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0")
    private val libraries = setOf(ItemId(libraryId.value))
    private val noon = Instant.parse("2026-10-19T12:00:00Z")
    private val stored = InMemoryLibraryRepository()
    private val generationReads = AtomicInteger()

    // A build reads the library's generation before it reads anything; a read served from what is held does not.
    private val library: LibraryRepository =
        object : LibraryRepository by stored {
            override suspend fun contentGeneration(account: LibraryAccount): Long {
                generationReads.incrementAndGet()
                return stored.contentGeneration(account)
            }
        }

    // Reads and writes nothing; it only has to be there for the provider's third cache.
    private val days =
        object : DayStore {
            override suspend fun read(
                account: LibraryAccount,
                name: String,
            ) = StoredBytes.Absent

            override suspend fun write(
                account: LibraryAccount,
                name: String,
                bytes: ByteArray,
            ) = false

            override suspend fun names(account: LibraryAccount) = emptyList<String>()

            override suspend fun delete(
                account: LibraryAccount,
                name: String,
            ) = true

            override suspend fun useAccount(account: LibraryAccount) = Unit

            override suspend fun forget(account: LibraryAccount) = Unit
        }

    private fun movie(n: Int) =
        RuleItem(
            item =
                ScheduleItem(
                    CanonicalId.parse(n.toString(16).padStart(32, '0')),
                    ScheduleItemKind.Movie,
                    7_200_000L,
                    1_767_225_600_000L,
                    null,
                    null,
                    2000,
                    null,
                    null,
                    null,
                ),
            libraryId = libraryId,
            seasonId = null,
            officialRating = "PG",
            genres = listOf("Comedy"),
            tags = emptyList(),
        )

    @Test
    fun aSignOutThroughTheProvidedCache_dropsTheDaysTheProvidedSourceHolds() =
        runBlocking {
            stored.useAccount(account)
            stored.setCollectionsSynced(account, true)
            stored.seedRule(account, *(1..60).map(::movie).toTypedArray())
            val service = LineupService(InMemoryLineupStore(), library, Clock.System, { 0 }, {})
            assertEquals(SetupOutcome.Applied, service.chooseAtSetup(account, libraries, on = false))
            val memory = LibraryModule.inMemoryDays()
            val source =
                LineupModule.builtInScheduleSource(
                    PersistedDays.disabled(),
                    service,
                    library,
                    InMemoryServerSettings(initialLibraries = libraries),
                    SharedSnapshots(CoroutineScope(SupervisorJob())),
                    memory,
                )

            source.airings(noon)
            val built = generationReads.get()
            source.airings(noon)
            assertEquals("the second read is served from what is held", built, generationReads.get())

            LibraryModule.accountCache(library, memory, days).forget(account)
            // Signed in again: the library, forgotten with the account, names it active once more.
            stored.useAccount(account)
            source.airings(noon)

            assertTrue("the days were held no longer, and are built again", generationReads.get() > built)
        }
}

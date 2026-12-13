// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.DayStore
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.StoredBytes
import tv.stationbreak.core.domain.lineup.BuiltInScheduleSource
import tv.stationbreak.core.domain.lineup.DayBuild
import tv.stationbreak.core.domain.lineup.InMemoryDays
import tv.stationbreak.core.domain.lineup.LineupService
import tv.stationbreak.core.domain.lineup.SavedSelection
import tv.stationbreak.core.domain.lineup.SetupOutcome
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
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
    private val library = InMemoryLibraryRepository()
    private val builds = mutableListOf<DayBuild>()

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
    fun aSignOutThroughTheProvidedCache_dropsTheSourcesHeldDays() =
        runBlocking {
            library.useAccount(account)
            library.setCollectionsSynced(account, true)
            library.seedRule(account, *(1..60).map(::movie).toTypedArray())
            val service = LineupService(InMemoryLineupStore(), library, Clock.System, { 0 }, {})
            val chosen = SavedSelection(libraries, 0L, libraries, 0L)
            val source = BuiltInScheduleSource(service, library, built = { builds += it }) { chosen }
            assertEquals(SetupOutcome.Applied, service.chooseAtSetup(account, libraries, on = false))

            source.airings(noon)
            source.airings(noon)
            assertEquals("the second read is served from what is held", 1, builds.size)

            LibraryModule.accountCache(library, InMemoryDays().also { it.held(source) }, days).forget(account)
            // Signed in again: the library, forgotten with the account, names it active once more.
            library.useAccount(account)
            source.airings(noon)

            assertEquals("the days were held no longer, and are built again", 2, builds.size)
        }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.InMemoryLineupStore
import tv.stationbreak.core.domain.InMemoryServerSettings
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.HouseholdOverlay
import tv.stationbreak.core.domain.lineup.InMemoryHouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.LineupService
import tv.stationbreak.core.domain.lineup.PersistedDays
import tv.stationbreak.core.domain.lineup.ScheduleBuild
import tv.stationbreak.core.domain.lineup.SetupOutcome
import tv.stationbreak.core.domain.lineup.SharedSnapshots
import tv.stationbreak.core.domain.lineup.repair.RepairOutcome
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.MediaItem
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * #1611: the repairer the app builds reads the household's own list. Without it a hide would wait for the next day in
 * silence, as nothing else needs the list there.
 */
class HouseholdRepairWiringTest {
    private val account =
        LibraryAccount(
            ServerId("a0a0a0a0a0a0a0a0a0a0a0a0a0a0a0a0"),
            UserId("b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0"),
        )
    private val libraryId = CanonicalId.parse("c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0")
    private val libraries = setOf(ItemId(libraryId.value))
    private val noon = Instant.parse("2026-10-19T12:00:00Z")
    private val clock =
        object : Clock {
            override fun now(): Instant = noon
        }
    private val stored = InMemoryLibraryRepository()
    private val overrides = InMemoryHouseholdOverrideStore()
    private val library = HouseholdOverlay(stored, overrides)

    private fun movie(n: Int): RuleItem {
        val id = CanonicalId.parse(n.toString(16).padStart(32, '0'))
        val added = 1_767_225_600_000L
        val item = ScheduleItem(id, ScheduleItemKind.Movie, 7_200_000L, added, null, null, 2000, null, null, null)
        return RuleItem(item, libraryId, null, "PG", listOf("Comedy"), emptyList())
    }

    @Test
    fun aHide_reachesTodayThroughTheAppsOwnRepairer() =
        runBlocking {
            stored.useAccount(account)
            stored.setCollectionsSynced(account, true)
            for (movie in (1..60).map(::movie)) {
                stored.seedRule(account, movie)
                val row = MediaItem(ItemId(movie.item.id.value), "Synthetic", ItemKind.Movie, null, null)
                stored.seed(account, ItemId(libraryId.value), row)
            }
            val service = LineupService(InMemoryLineupStore(), library, clock, { 0 }, {})
            assertEquals(SetupOutcome.Applied, service.chooseAtSetup(account, libraries, on = false))
            val settings = InMemoryServerSettings(initialLibraries = libraries)
            val shared = SharedSnapshots(CoroutineScope(SupervisorJob()))
            val memory = LibraryModule.inMemoryDays()
            val source =
                LineupModule.builtInScheduleSource(
                    PersistedDays.disabled(),
                    service,
                    library,
                    settings,
                    shared,
                    memory,
                )
            val repairer = LineupModule.repairerOf(service, source, library, settings, overrides)

            suspend fun ahead(): List<CanonicalId> {
                val window = source.schedule(noon, noon + 12.hours, ScheduleBuild.AsNeeded)
                val blocks = checkNotNull(window).rows.flatMap { it.blocks }
                return blocks.mapNotNull { (it.airing as? Airing.Program)?.itemId }
            }
            val hidden = ahead().firstOrNull()
            assertNotNull("something airs", hidden)

            overrides.hide(account, checkNotNull(hidden))
            assertTrue("the day on air is not built again", hidden in ahead())
            val outcome = repairer.repairLost(account, noon.toEpochMilliseconds())

            assertTrue("$outcome", outcome is RepairOutcome.Saved && outcome.result > 0)
            assertTrue("it is out of the rest of today", hidden !in ahead())
        }
}

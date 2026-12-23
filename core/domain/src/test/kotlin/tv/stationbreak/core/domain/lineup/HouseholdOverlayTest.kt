// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.InMemoryLibraryRepository
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.HouseholdPlacement
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.RuleSeries
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A household's list reaches what the lineup reads from the library, and moves the key the days are built under. */
class HouseholdOverlayTest {
    private val mine = LibraryAccount(ServerId("server"), UserId("mine"))
    private val theirs = LibraryAccount(ServerId("server"), UserId("theirs"))
    private val libraryId = id(0xA0)
    private val libraries = setOf(ItemId(libraryId.value))
    private val cutoff = Instant.fromEpochMilliseconds(1_000)
    private val show = id(0x50)
    private val movie = id(1)
    private val episode = id(10)

    private val base = InMemoryLibraryRepository()
    private val store = InMemoryHouseholdOverrideStore()
    private val overlay = HouseholdOverlay(base, store)

    init {
        for (account in listOf(mine, theirs)) {
            base.seedRule(account, entry(movie, null, "PG-13"), entry(episode, show, "PG"), entry(id(11), show, "PG"))
            base.seedSeries(account, RuleSeries(show, "PG", emptyList(), emptyList()))
        }
    }

    private fun id(n: Int): CanonicalId = CanonicalId.parse(n.toString(16).padStart(32, '0'))

    private fun entry(
        id: CanonicalId,
        seriesId: CanonicalId?,
        rating: String,
    ) = RuleItem(
        item =
            ScheduleItem(
                id = id,
                kind = if (seriesId == null) ScheduleItemKind.Movie else ScheduleItemKind.Episode,
                runtimeMs = 1_800_000L,
                createdAtMs = 0L,
                deletedAtMs = null,
                premiereDate = null,
                productionYear = null,
                seriesId = seriesId,
                seasonNumber = null,
                episodeNumber = null,
            ),
        libraryId = libraryId,
        seasonId = null,
        officialRating = rating,
        genres = emptyList(),
        tags = emptyList(),
    )

    private fun ids(account: LibraryAccount): List<CanonicalId> =
        runBlocking { overlay.ruleSnapshot(account, libraries, cutoff).items.map { it.item.id } }

    @Test
    fun withNoListEverythingIsTheLibrarys() =
        runBlocking {
            assertEquals(base.contentGeneration(mine), overlay.contentGeneration(mine))
            assertEquals(base.ruleSnapshot(mine, libraries, cutoff), overlay.ruleSnapshot(mine, libraries, cutoff))
        }

    @Test
    fun aHideReachesTheSnapshotsTheBatchAndTheScheduleItems() =
        runBlocking {
            store.hide(mine, show)
            assertEquals(listOf(movie), ids(mine))
            assertEquals(
                listOf(movie),
                overlay
                    .ruleSnapshots(mine, listOf(libraries), cutoff)
                    .single()
                    .items
                    .map { it.item.id },
            )
            assertEquals(listOf(movie), overlay.scheduleItems(mine, libraries, cutoff).map { it.id })
        }

    @Test
    fun aRepairsRecordCannotBringAHiddenItemBack() =
        runBlocking {
            store.hide(mine, episode)
            val got = overlay.scheduleItemsOf(mine, setOf(movie, episode, id(11)), cutoff.toEpochMilliseconds())
            assertEquals(listOf(movie, id(11)), got.map { it.id })
            store.hide(mine, show)
            val again = overlay.scheduleItemsOf(mine, setOf(movie, episode, id(11)), 1_000)
            assertEquals(listOf(movie), again.map { it.id })
        }

    @Test
    fun aHiddenItemIsInNoSnapshotOrRecordEvenWhenTheRecordNamesIt() =
        runBlocking {
            store.hide(mine, movie)
            val record = setOf(movie, episode, id(11))
            assertTrue(movie !in overlay.scheduleItemsOf(mine, record, 1_000).map { it.id })
            assertTrue(movie !in overlay.scheduleItems(mine, libraries, cutoff).map { it.id })
            assertTrue(movie !in ids(mine))
            assertTrue(
                movie !in
                    overlay
                        .ruleSnapshots(mine, listOf(libraries), cutoff)
                        .single()
                        .items
                        .map { it.item.id },
            )
        }

    @Test
    fun aPlacementIsOnTheItemsTheLineupReads() =
        runBlocking {
            store.moveToBand(mine, show, NumberBand.Adults)
            store.moveToBand(mine, movie, NumberBand.Kids)
            val items = overlay.ruleSnapshot(mine, libraries, cutoff).items
            val placements = items.associate { it.item.id to it.placement }
            assertEquals(HouseholdPlacement.Kids, placements[movie])
            assertEquals(HouseholdPlacement.Adults, placements[episode])
        }

    @Test
    fun twoAccountsHoldTheirOwn() =
        runBlocking {
            store.hide(mine, movie)
            assertEquals(listOf(episode, id(11)), ids(mine))
            assertEquals(listOf(movie, episode, id(11)), ids(theirs))
            assertEquals(base.contentGeneration(theirs), overlay.contentGeneration(theirs))
        }

    @Test
    fun theGenerationMovesWithEveryChangeAndComesBackWithTheUndo() =
        runBlocking {
            val raw = base.contentGeneration(mine)
            store.hide(mine, movie)
            val hidden = overlay.contentGeneration(mine)
            store.moveToBand(mine, show, NumberBand.Teens)
            val both = overlay.contentGeneration(mine)
            assertEquals(3, setOf(raw, hidden, both).size)
            store.undo(mine, OverrideEntry(show, TitleOverride.Place(HouseholdPlacement.Teens)))
            assertEquals(hidden, overlay.contentGeneration(mine))
            store.unhide(mine, movie)
            assertEquals(raw, overlay.contentGeneration(mine))
        }

    @Test
    fun theGenerationAlsoMovesWhenTheLibraryDoes() =
        runBlocking {
            store.hide(mine, movie)
            val before = overlay.contentGeneration(mine)
            base.noteContentChange(mine)
            assertNotEquals(before, overlay.contentGeneration(mine))
        }

    @Test
    fun theGenerationDoesNotDependOnTheOrderOfTheChanges() =
        runBlocking {
            store.hide(mine, movie)
            store.moveToBand(mine, show, NumberBand.Kids)
            val other = InMemoryHouseholdOverrideStore()
            other.moveToBand(mine, show, NumberBand.Kids)
            other.hide(mine, movie)
            assertEquals(overlay.contentGeneration(mine), HouseholdOverlay(base, other).contentGeneration(mine))
            assertTrue(store.load(mine) == other.load(mine))
        }
}

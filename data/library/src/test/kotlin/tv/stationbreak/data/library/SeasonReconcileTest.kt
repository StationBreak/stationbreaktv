// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.CollectionCallKind
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.SyncFailure
import tv.stationbreak.core.model.CollectionMember
import tv.stationbreak.core.model.CollectionMemberKind
import tv.stationbreak.core.model.ItemId

/**
 * #291: a deleted season is never tombstoned, so the member-deletion cascade cannot remove it from a collection. The
 * season reconcile of every collection pass lists the server's season IDs and ends the member rows of the seasons that
 * are gone, under the listing guards of the BoxSet reconcile: an empty listing is suspect, and only what two reads both
 * lack is removed.
 */
class SeasonReconcileTest {
    private val rig = CollectionRig()
    private val repository get() = rig.repository
    private val kept = season(900)
    private val deleted = season(901)

    @After
    fun close() = repository.close()

    private fun season(n: Int) = CollectionMember(ItemId(hexId(n)), CollectionMemberKind.Season)

    // Two BoxSets that both hold the film 1 and both seasons, saved and read once, then aged past the cursor.
    private suspend fun seed() {
        rig.serve(1, *rig.movies(1), kept, deleted)
        rig.serve(2, *rig.movies(1), deleted)
        assertEquals(SyncOutcome.Completed, rig.run().outcome)
        rig.age()
        rig.clock.stepMs(60_000)
    }

    private fun seasonCalls() = rig.server.collectionCalls.count { it.kind == CollectionCallKind.Seasons }

    @Test
    fun aSeasonTheServerNoLongerHasLeavesEveryCollectionOnAnIncrementalPass() =
        runBlocking {
            seed()
            rig.source.seasons = listOf(kept.id)

            val result = rig.run()

            assertEquals(SyncOutcome.Completed, result.outcome)
            assertEquals(false, result.summary.relisted)
            assertEquals(1, result.summary.seasonsEnded)
            assertEquals(listOf(hexId(1), kept.id.value), rig.current(1).sorted())
            assertEquals(listOf(hexId(1)), rig.current(2))
            repository.assertMemberIntervalsSound(ALICE)
        }

    @Test
    fun seasonsTheServerStillHasAreLeftAlone() =
        runBlocking {
            seed()

            val result = rig.run()

            assertEquals(0, result.summary.seasonsEnded)
            assertEquals(3, rig.current(1).size)
            assertEquals(2, rig.current(2).size)
        }

    @Test
    fun anEmptySeasonListingWhileSeasonMembersAreStoredIsSkippedAndDoesNotHoldBackThePass() =
        runBlocking {
            seed()
            val before = repository.collectionMembers(ALICE)
            rig.source.seasons = emptyList()

            val result = rig.run()

            assertEquals(SyncOutcome.Completed, result.outcome)
            assertEquals(1, result.summary.seasonsSkipped)
            assertEquals(before, repository.collectionMembers(ALICE))
        }

    @Test
    fun aSeasonMissingFromOnlyTheFirstReadIsKept() =
        runBlocking {
            seed()
            rig.source.seasons = listOf(kept.id)
            // The second read of the listing (the confirmation) has the season again: the first read was a shift.
            rig.server.respondToCollections = { call ->
                if (call.kind == CollectionCallKind.Seasons && seasonCalls() == 2) {
                    rig.source.seasons = listOf(kept.id, deleted.id)
                }
                null
            }
            val before = repository.collectionMembers(ALICE)

            val result = rig.run()

            assertEquals(SyncOutcome.Completed, result.outcome)
            assertEquals(0, result.summary.seasonsEnded)
            assertEquals(before, repository.collectionMembers(ALICE))
        }

    @Test
    fun aFailedSeasonListingIsSkippedAndChangesNothing() =
        runBlocking {
            seed()
            val before = repository.collectionMembers(ALICE)
            rig.source.seasons = listOf(kept.id)
            rig.server.respondToCollections = { call ->
                MediaServerError.Unknown().takeIf { call.kind == CollectionCallKind.Seasons }
            }

            val result = rig.run()

            assertEquals(SyncOutcome.Completed, result.outcome)
            assertEquals(1, result.summary.seasonsSkipped)
            assertEquals(before, repository.collectionMembers(ALICE))
        }

    @Test
    fun anExpiredSessionOnTheSeasonListingStopsThePass() =
        runBlocking {
            seed()
            rig.server.respondToCollections = { call ->
                MediaServerError.SessionExpired().takeIf { call.kind == CollectionCallKind.Seasons }
            }

            assertEquals(SyncOutcome.Failed(SyncFailure.SessionExpired), rig.run().outcome)
        }

    @Test
    fun serverIdsInAnotherSpellingMatchTheStoredOnesAndOverManyPages() =
        runBlocking {
            val paged = CollectionRig(pageSize = 1)
            paged.serve(1, *paged.movies(1), kept, deleted)
            assertEquals(SyncOutcome.Completed, paged.run().outcome)
            paged.age()
            paged.clock.stepMs(60_000)
            val hex = kept.id.value
            val dashed = listOf(0..7, 8..11, 12..15, 16..19, 20..31).joinToString("-") { hex.slice(it) }
            paged.source.seasons = listOf(ItemId(dashed.uppercase()), ItemId("not-an-id"))

            val result = paged.run()

            assertEquals(1, result.summary.seasonsEnded)
            assertEquals(listOf(hexId(1), kept.id.value), paged.current(1).sorted())
        }

    @Test
    fun noSeasonListingIsAskedForWhenNoSeasonIsAMember() =
        runBlocking {
            rig.serve(1, *rig.movies(1))
            assertEquals(SyncOutcome.Completed, rig.run().outcome)

            assertEquals(0, seasonCalls())
        }
}

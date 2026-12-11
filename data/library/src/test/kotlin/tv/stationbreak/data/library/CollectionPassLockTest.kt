// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.CollectionCallKind

/**
 * #319: a collection pass that waited for [RoomLibraryRepository.collectionPassLock] checks, once it holds it, that its
 * account is still the signed-in one and that no other pass completed since it queued.
 */
class CollectionPassLockTest {
    private val rig = CollectionRig()
    private val repository get() = rig.repository

    @After
    fun close() = repository.close()

    private fun listings() = rig.server.collectionCalls.size

    @Test
    fun aPassQueuedForAnAccountThatWasSwitchedAwayDoesNotRun() =
        runBlocking {
            rig.serve(1, *rig.movies(10))
            repository.collectionPassLock.lock()
            val waiting = async(start = CoroutineStart.UNDISPATCHED) { rig.run() }
            repository.useAccount(BOB)
            repository.collectionPassLock.unlock()

            assertEquals(SyncOutcome.Cancelled, waiting.await().outcome)
            assertEquals(0, listings())
        }

    @Test
    fun aWaitingPassSkipsWhenAnotherCompletedAfterItQueued() =
        runBlocking {
            rig.serve(1, *rig.movies(10))
            repository.collectionPassLock.lock()
            val both = List(2) { async(start = CoroutineStart.UNDISPATCHED) { rig.run() } }
            repository.collectionPassLock.unlock()

            assertEquals(listOf(SyncOutcome.Completed, SyncOutcome.Completed), both.awaitAll().map { it.outcome })
            // Each pass that runs starts with one listing read; the skipped one made none.
            val listings = rig.server.collectionCalls.count { it.kind == CollectionCallKind.Listing }
            assertEquals(1, listings)
        }

    @Test
    fun aWaitingPassStillRunsWhenOnlyAPassThatWasAlreadyRunningCompleted() =
        runBlocking {
            rig.serve(1, *rig.movies(10))
            val passes = repository.passCounts(ALICE)
            repository.collectionPassLock.lock()
            passes.began.set(1) // A pass is running, begun before the waiter queues...
            val waiting = async(start = CoroutineStart.UNDISPATCHED) { rig.run() }
            passes.completed.set(1) // ...and completes while it waits.
            repository.collectionPassLock.unlock()

            assertEquals(SyncOutcome.Completed, waiting.await().outcome)
            assertEquals(1, rig.server.collectionCalls.count { it.kind == CollectionCallKind.Listing })
        }
}

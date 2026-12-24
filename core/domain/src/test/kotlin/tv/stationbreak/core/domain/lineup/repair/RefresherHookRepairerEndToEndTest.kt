// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.LineupEvent
import tv.stationbreak.core.domain.lineup.LineupRefresher
import tv.stationbreak.core.domain.lineup.NO_CHANGES
import tv.stationbreak.core.domain.lineup.ScheduleBuild
import tv.stationbreak.core.domain.lineup.SyncActivity
import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.model.CanonicalId
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The chain a household sees (spec 26, #651): an item leaves the library, a sync run ends, the real refresher runs its
 * real after-sync hook, the real repairer records the fix, and the lineup's block for that item is filled while what is
 * on air stays. Built as the app builds it (`LineupModule.lineupRefresher`), in virtual time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class RefresherHookRepairerEndToEndTest : RepairTestBase() {
    private val writing = MutableStateFlow(false)
    private val reports = mutableListOf<LineupEvent>()

    // The lost block's item is in the library until a test takes it out. The source and the repairer work on the
    // test's clock, so the chain runs in virtual time.
    private fun TestScope.world(): Rig = lostRigOn(StandardTestDispatcher(testScheduler))

    private fun TestScope.refresher(
        rig: Rig,
        library: LibraryRepository = rig.library,
    ): LineupRefresher {
        val hook = LostRepairHook(rig.repairer::repairLost, { atMs }, { reports += it })
        return LineupRefresher(
            rig.service,
            library,
            { setOf(libA) },
            SyncActivity { writing },
            NO_CHANGES,
            BACKOFF_MS,
            afterSync = hook::invoke,
            report = { reports += it },
        )
    }

    private fun TestScope.runEnds() {
        writing.value = true
        runCurrent()
        writing.value = false
        runCurrent()
    }

    // The rig's own reads block the thread (`runBlocking`), which a source on the test's clock cannot serve: these
    // suspend instead.
    private suspend fun Rig.recorded(): TodayRepairs = assertNotNull(service.loaded(ACCOUNT)).repairs

    private suspend fun Rig.window(): List<AiringBlock> {
        val from = Instant.fromEpochMilliseconds(noonMs)
        val until = Instant.fromEpochMilliseconds(noonMs + 4 * hour)
        val schedule = assertNotNull(source.schedule(from, until, ScheduleBuild.AsNeeded))
        return schedule.rows.first { it.channel.id == laughs.id }.blocks
    }

    // The ids the lineup airs across the lost block's slot, as the guide reads them (blocks are cut at the hour).
    private suspend fun Rig.airedInLostSlot(): List<CanonicalId> =
        window()
            .filter { it.startMs >= lostSlotStart && it.endMs <= lostSlotEnd }
            .mapNotNull { (it.airing as? Airing.Program)?.itemId }

    private suspend fun Rig.onAirNow(): AiringBlock {
        val shown = assertNotNull(source.onAir(laughs.id, Instant.fromEpochMilliseconds(atMs), 2))
        return shown.now
    }

    private suspend fun fixedWith(rig: Rig) {
        val fix = rig.recorded().fixes.single()
        assertTrue(fix.isOfTheLostBlock())
        assertEquals(
            listOf(KeptBlock(lostSlotStart, lostSlotEnd, KeptContent.Program(admittedLong.item.id, 0))),
            fix.pieces,
        )
        assertEquals(listOf(admittedLong.item.id), rig.airedInLostSlot())
    }

    @Test
    fun anItemLeaves_aRunEnds_theHookRepairs_theBlockIsFilled_andTheOnAirIsUnchanged() =
        runTest {
            val rig = world()
            val shownBefore = rig.onAirNow()
            assertEquals(pinned.item.id, assertIs<Airing.Program>(shownBefore.airing).itemId)
            refresher(rig).start(backgroundScope)
            runCurrent()
            assertTrue(rig.recorded().fixes.isEmpty(), "nothing is lost yet: the start check fixes nothing")

            rig.gone(lost.item.id)
            assertTrue(lost.item.id in rig.airedInLostSlot(), "the gone item still holds its block, unfilled")
            runEnds()

            fixedWith(rig)
            assertEquals(shownBefore, rig.onAirNow(), "what is on air is unchanged")
            val cold = rig.restarted(lineupOf(laughs))
            val coldNow = assertNotNull(cold.onAir(laughs.id, lostSlotStart + 1)).now
            assertEquals(admittedLong.item.id, assertIs<Airing.Program>(coldNow.airing).itemId, "read from the record")
            assertEquals(emptyList(), reports, "nothing was reported")
        }

    @Test
    fun aTriggerSourceFailsAndIsListenedToAgain_theRunsEndStillLeadsToExactlyOneRepair() =
        runTest {
            val rig = world()
            val shownBefore = rig.onAirNow()
            val passes = FailsOnceLater(rig.library)
            refresher(rig, passes).start(backgroundScope)
            advanceTimeBy(FAIL_AFTER_MS + 1)
            runCurrent()
            assertTrue(LineupEvent.RefreshFailed in reports, "the source failed and waits to be listened to again")

            rig.gone(lost.item.id)
            runEnds()
            fixedWith(rig)
            val recorded = rig.recorded()

            advanceTimeBy(BACKOFF_MS + 1)
            runCurrent()

            assertEquals(1, passes.listening.get(), "the failed source is listened to again")
            assertEquals(recorded, rig.recorded(), "listening again repaired nothing more")
            assertEquals(shownBefore, rig.onAirNow())
        }

    @Test
    fun aSecondRunEndWithNothingNew_changesNothing() =
        runTest {
            val rig = world()
            refresher(rig).start(backgroundScope)
            runCurrent()
            rig.gone(lost.item.id)
            runEnds()
            fixedWith(rig)
            val recorded = rig.recorded()
            val shown = rig.onAirNow()
            val blocks = rig.window()

            runEnds()

            assertEquals(recorded, rig.recorded(), "no second fix; the seq and the record stay")
            assertEquals(1, rig.recorded().fixes.size)
            assertEquals(blocks, rig.window())
            assertEquals(shown, rig.onAirNow())
        }

    // A library whose first collection-pass flow fails a little after it is collected; later ones are the real one.
    private class FailsOnceLater(
        private val inner: LibraryRepository,
    ) : LibraryRepository by inner {
        private val collected = AtomicInteger()

        /** How many collections of the real flow are open now. */
        val listening = AtomicInteger()

        override fun collectionPassCompleted(account: LibraryAccount): Flow<Instant?> =
            flow {
                if (collected.getAndIncrement() == 0) {
                    delay(FAIL_AFTER_MS)
                    error("the trigger flow failed")
                }
                listening.incrementAndGet()
                try {
                    inner.collectionPassCompleted(account).collect { emit(it) }
                } finally {
                    listening.decrementAndGet()
                }
            }
    }

    private companion object {
        const val BACKOFF_MS = 400L
        const val FAIL_AFTER_MS = 80L
    }
}

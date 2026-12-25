// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.report

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.feature.live.finishReporting
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class PlaybackReporterLifecycleTest {
    @Test
    fun `a leave then a visit to another airing sends Stopped for the first then Playing for the second`() =
        runTest {
            val rig = Rig(this)
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(31_000)
            rig.reporter.leave()
            rig.at(32_000)
            rig.visit(1, "b", block = 1)
            rig.at(32_000)
            assertEquals(listOf("userdata", "start", "stopped", "userdata", "start"), rig.kinds())
            assertEquals("a", rig.calls[2].item)
            assertEquals("b", rig.calls[4].item)
        }

    @Test
    fun `a leave sends Stopped at once`() =
        runTest {
            val rig = Rig(this)
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(31_000)
            rig.reporter.leave()
            rig.at(31_000)
            assertEquals(Call("stopped", 31_000, "a", 0, failed = true), rig.calls.last())
        }

    @Test
    fun `closeAndJoin sends the final Stopped even when the scope is cancelled right after`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val rig = Rig(this, scope = scope)
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(31_000)
            launch {
                rig.reporter.closeAndJoin()
                scope.cancel()
            }
            runCurrent()
            assertEquals("stopped", rig.kinds().last())
        }

    @Test
    fun `closeAndJoin cuts a hung call at its limit`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val rig = Rig(this, scope = scope)
            rig.server.stopHangs = true
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(31_000)
            val job =
                launch {
                    rig.reporter.closeAndJoin(limit = 1.seconds)
                    scope.cancel()
                }
            rig.at(31_999)
            assertFalse(job.isCompleted)
            rig.at(32_000)
            assertTrue(job.isCompleted)
        }

    @Test
    fun `a call that throws is logged and the next tick still reports`() =
        runTest {
            val rig = Rig(this)
            rig.server.userDataThrows = true
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(30_000)
            rig.server.userDataThrows = false
            rig.at(60_000)
            assertTrue(rig.lines.contains("report error kind=exception"))
            assertEquals(Call("start", 60_000, "a", 0), rig.calls.single { it.kind == "start" })
        }

    @Test
    fun `dwell is what is left of startAfter since the sitting first played`() {
        val ledger = WatchLedger(ReportingConfig())
        val t0 = Instant.fromEpochMilliseconds(0)
        ledger.sittingStarted(1)
        ledger.sittingPlaying(1, t0)
        assertEquals(30.seconds, ledger.dwell(1, t0))
        assertEquals(10.seconds, ledger.dwell(1, t0 + 20.seconds))
        assertEquals(0.seconds, ledger.dwell(1, t0 + 30.seconds))
        assertEquals(0.seconds, ledger.dwell(1, t0 + 90.seconds))
        assertEquals(30.seconds, ledger.dwell(2, t0 + 90.seconds))
    }

    @Test
    fun `a slow tune does not eat the dwell`() =
        runTest {
            val rig = Rig(this)
            rig.reporter.sittingStarted(1)
            rig.at(8_000) // the tune takes 8 s before the first frame
            rig.visit(1, "a")
            rig.at(37_000)
            assertTrue("the dwell counts from the first frame, not the tune", rig.calls.isEmpty())
            rig.at(38_000)
            assertEquals(listOf("userdata", "start"), rig.kinds())
        }

    @Test
    fun `Stopped for the old run is sent before Playing for the new run even when the old Stopped hangs`() =
        runTest {
            val oldScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val old = Rig(this, scope = oldScope)
            old.server.stopHangs = true
            old.reporter.sittingStarted(1)
            old.visit(1, "a")
            old.at(31_000)
            launch {
                old.reporter.closeAndJoin()
                oldScope.cancel()
            }
            // The viewer comes straight back: a new run on the same server, its first frame right away.
            val newer = PlaybackReporter(backgroundScope, old.server, SESSION, old.clock, ReportingConfig()) {}
            newer.sittingStarted(1)
            newer.visit(1, key("b"), target("b"), 0)
            old.at(31_000 + 31_000)
            val kinds = old.calls.map { it.kind to it.item }
            assertTrue(kinds.indexOf("stopped" to "a") in 0 until kinds.indexOf("start" to "b"))
        }

    @Test
    fun `closeAndJoin leaves the reporter scope for the caller to cancel, which stops its worker for good`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val rig = Rig(this, scope = scope)
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(31_000)
            finishReporting(rig.reporter, scope)
            assertTrue("not cancelled before the drain", scope.isActive)
            rig.at(31_000)
            assertFalse("cancelled after the drain", scope.isActive)
            assertEquals("stopped", rig.kinds().last())
        }

    @Test
    fun `a hung final Stopped still is cut by the drain limit and the reporter scope is cancelled`() =
        runTest {
            val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val rig = Rig(this, scope = scope)
            rig.server.stopHangs = true
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(31_000)
            finishReporting(rig.reporter, scope)
            rig.at(31_000 + 15_000)
            assertFalse(scope.isActive)
        }

    @Test
    fun `entering a later block of a channel drops its earlier blocks`() {
        val ledger = WatchLedger(ReportingConfig())
        val t0 = Instant.fromEpochMilliseconds(0)
        ledger.enter(AiringKey(ChannelId("c1"), 0, ItemId("a")), t0, 0)
        ledger.enter(AiringKey(ChannelId("c2"), 0, ItemId("a")), t0, 0)
        assertEquals(2, ledger.size)
        ledger.enter(AiringKey(ChannelId("c1"), 1, ItemId("b")), t0, 0)
        assertEquals(2, ledger.size)
        assertEquals(0.seconds, ledger.watched(AiringKey(ChannelId("c1"), 0, ItemId("a")), t0))
    }

    @Test
    fun `the ledger never holds more than its cap`() {
        val ledger = WatchLedger(ReportingConfig())
        val t0 = Instant.fromEpochMilliseconds(0)
        repeat(WatchLedger.MAX_ENTRIES + 50) { ledger.enter(AiringKey(ChannelId("c$it"), 0, ItemId("a")), t0, 0) }
        assertEquals(WatchLedger.MAX_ENTRIES, ledger.size)
    }

    @Test
    fun `a late leave of an earlier visit does not end the visit that took its place`() =
        runTest {
            val rig = Rig(this)
            rig.reporter.sittingStarted(1)
            val first = rig.visit(1, "a")
            rig.at(31_000)
            rig.reporter.sittingStarted(2)
            rig.visit(2, "b")
            rig.at(32_000)
            // The first visit's own leave, arriving after the second began: nothing of the second ends.
            rig.reporter.leave(first)
            rig.at(33_000)
            assertEquals(1, rig.calls.count { it.kind == "stopped" && it.item == "a" })
            assertEquals(0, rig.calls.count { it.kind == "stopped" && it.item == "b" })
        }

    @Test
    fun `a leave with its own visit ends it`() =
        runTest {
            val rig = Rig(this)
            rig.reporter.sittingStarted(1)
            val visit = rig.visit(1, "a")
            rig.at(31_000)
            rig.reporter.leave(visit)
            rig.at(32_000)
            assertEquals(1, rig.calls.count { it.kind == "stopped" && it.item == "a" })
        }

    @Test
    fun `a run that comes straight back reports Stopped of the old run before Playing of the new one`() =
        runTest {
            val oldScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val rig = Rig(this, scope = oldScope)
            rig.server.stopHangs = true
            rig.reporter.sittingStarted(1)
            rig.visit(1, "a")
            rig.at(31_000)
            // Leave live TV with a hung server, and come straight back with a new run on the same server.
            finishReporting(rig.reporter, oldScope)
            val next = PlaybackReporter(backgroundScope, rig.server, SESSION, rig.clock) {}
            next.sittingStarted(1)
            next.visit(1, key("b"), target("b"), 0)
            rig.at(31_000 + 15_000 + 30_000)
            val kinds = rig.calls.filter { it.kind == "stopped" || it.kind == "start" }.map { it.kind + it.item }
            assertEquals(listOf("starta", "stoppeda", "startb"), kinds)
        }
}

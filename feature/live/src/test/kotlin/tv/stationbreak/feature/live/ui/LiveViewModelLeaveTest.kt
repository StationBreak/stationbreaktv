// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH9
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.domain.selection.FakeLibraryChoices
import tv.stationbreak.core.domain.tracks.InMemoryTrackChoiceStore
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlayMethod
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.playback.PlaybackResolver
import tv.stationbreak.core.playback.VideoPlayerFactory
import tv.stationbreak.core.playback.WarmConfig
import tv.stationbreak.core.playback.WarmSwitches
import tv.stationbreak.feature.live.DisplayOutput
import tv.stationbreak.feature.live.FlipDirection
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveTimings
import tv.stationbreak.feature.live.RecentFlips
import tv.stationbreak.feature.live.ReportFacts
import tv.stationbreak.feature.live.Rig
import tv.stationbreak.feature.live.report.RecordingServer
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The ViewModel's way out of a sitting (#431), as the screen drives it: a sitting reported as playing, then [leave].
 * Exactly one Stopped goes out, the sitting ends without cancelling whoever ran it, and a sitting after it reports
 * afresh.
 */
class LiveViewModelLeaveTest {
    private val facts = ReportFacts(MediaSourceId("src"), PlaySessionId("ps"), PlayMethod.DirectPlay, 50.minutes)

    private class Setup(
        val r: Rig,
        val server: RecordingServer,
        val vm: LiveViewModel,
    )

    private suspend fun TestScope.setup(recent: RecentFlips = RecentFlips()): Setup {
        val server = RecordingServer({ currentTime })
        val r = Rig(this, startMin = 10, server = server)
        r.schedule.channel(CH7, 7, listOf(program(0, 60, 1), program(60, 120, 2)))
        r.tune.reportFacts = facts
        r.sessions.save(r.session)
        r.library.useAccount(r.account)
        r.schedule.channel(CH9, 9, listOf(program(0, 60, 3), program(60, 120, 4)))
        r.channels.publish(CH7 to 7, CH9 to 9)
        val vm =
            LiveViewModel(
                r.schedule,
                r.lastChannel,
                r.sessions,
                r.library,
                r.channels,
                r.clock,
                ControllerTunerFactory(
                    PlaybackResolver(server) { error("not resolved here") },
                    server,
                    WarmConfig(),
                    WarmSwitches.None,
                    InMemoryTrackChoiceStore(),
                ),
                VideoPlayerFactory { _, _ -> error("the test makes its own players") },
                server,
                r.details,
                LiveTimings(),
                FakeLibraryChoices(null),
                DisplayOutput.Present,
                r.firstLineup,
                FakeKidsLock(),
                FakeProEntitlement(),
                recent = recent,
            )
        return Setup(r, server, vm)
    }

    private suspend fun Setup.sit(player: RecordingPlayer) = vm.sit({ player }, null, { _, _ -> r.tune }, { 0L }) {}

    // One flip on the running sitting, so its log (what RecentFlips reads) holds an entry.
    private fun TestScope.flip(
        s: Setup,
        sittings: Int = 1,
    ) {
        // Sittings read one command queue in turn: a press and its release go to each of them.
        repeat(sittings) { s.vm.send(LiveCommand.Flip(FlipDirection.Up)) }
        repeat(sittings) { s.vm.send(LiveCommand.FlipReleased) }
        advanceTimeBy(2.seconds)
        runCurrent()
    }

    private fun RecordingServer.count(kind: String) = calls.count { it.kind == kind }

    @Test
    fun leaveSendsOneStoppedAndEndsTheSittingWithoutCancellingItsCaller() =
        runTest {
            val s = setup()
            val player = RecordingPlayer()
            var returned = false
            val caller =
                backgroundScope.launch {
                    s.sit(player)
                    returned = true
                }
            advanceTimeBy(45.seconds)
            runCurrent()
            assertEquals(1, s.server.count("start"))

            s.vm.leave()
            runCurrent()

            assertEquals(1, s.server.count("stopped"))
            // Attached to no surface (a JVM test has none), then stopped, detached and released once.
            assertEquals(listOf("attach(null)", "stop", "attach(null)", "release"), player.log)
            assertTrue("sit returns after the leave", returned)
            assertFalse("the caller's job is not cancelled", caller.isCancelled)
            advanceTimeBy(60.seconds)
            runCurrent()
            assertEquals(1, s.server.count("stopped"))
        }

    @Test
    fun theRecentFlipsAreOfTheRunningSittingAndGoWhenItEnds() =
        runTest {
            val recent = RecentFlips()
            val s = setup(recent)
            assertTrue(recent.flips.isEmpty())
            backgroundScope.launch { s.sit(RecordingPlayer()) }
            advanceTimeBy(45.seconds)
            runCurrent()
            flip(s)
            assertTrue("the running sitting's flips are shown", recent.flips.isNotEmpty())

            s.vm.leave()
            runCurrent()
            assertTrue("none once the sitting has ended", recent.flips.isEmpty())
        }

    @Test
    fun anOlderSittingsEndDoesNotClearANewerOnesRecentFlips() =
        runTest {
            val recent = RecentFlips()
            val s = setup(recent)
            val older = backgroundScope.launch { s.sit(RecordingPlayer()) }
            advanceTimeBy(45.seconds)
            runCurrent()
            backgroundScope.launch { s.sit(RecordingPlayer()) }
            advanceTimeBy(45.seconds)
            runCurrent()
            flip(s, sittings = 2)
            assertTrue("the newer sitting has a flip", recent.flips.isNotEmpty())

            older.cancel()
            runCurrent()

            assertTrue("the newer sitting's flips stay", recent.flips.isNotEmpty())
        }

    @Test
    fun aSittingAfterALeaveReportsOneNewStart() =
        runTest {
            val s = setup()
            backgroundScope.launch { s.sit(RecordingPlayer()) }
            advanceTimeBy(45.seconds)
            runCurrent()
            s.vm.leave()
            runCurrent()

            backgroundScope.launch { s.sit(RecordingPlayer()) }
            advanceTimeBy(29.seconds)
            runCurrent()
            assertEquals(1, s.server.count("start"))
            advanceTimeBy(2.seconds)
            runCurrent()
            assertEquals(2, s.server.count("start"))
            assertEquals(1, s.server.count("stopped"))
        }

    @Test
    fun theVideoShapeIsKeptAcrossAFlipAndANewSittingUntilANewSizeArrives() =
        runTest {
            val s = setup()
            assertNull(s.vm.videoAspect.value)
            val first = RecordingPlayer()
            backgroundScope.launch { s.sit(first) }
            advanceTimeBy(45.seconds)
            runCurrent()
            first.aspect.value = FOUR_THREE
            runCurrent()
            assertEquals(FOUR_THREE, s.vm.videoAspect.value)

            // A flip or a stop: the player has no news, the screen keeps the shape.
            first.aspect.value = null
            runCurrent()
            assertEquals(FOUR_THREE, s.vm.videoAspect.value)

            // The next sitting's player starts without a size; still the last shape, until its own arrives.
            s.vm.leave()
            runCurrent()
            val second = RecordingPlayer()
            backgroundScope.launch { s.sit(second) }
            advanceTimeBy(45.seconds)
            runCurrent()
            assertEquals(FOUR_THREE, s.vm.videoAspect.value)
            second.aspect.value = SCOPE
            runCurrent()
            assertEquals(SCOPE, s.vm.videoAspect.value)
        }

    private companion object {
        const val FOUR_THREE = 4f / 3f
        const val SCOPE = 2.39f
    }
}

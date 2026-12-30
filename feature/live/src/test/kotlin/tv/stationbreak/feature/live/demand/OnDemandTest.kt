// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.demand

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.hours.AudienceLevel
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.itemOf
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlayMethod
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.playback.PlaybackEnd
import tv.stationbreak.core.playback.TrackSwitch
import tv.stationbreak.feature.live.Call
import tv.stationbreak.feature.live.FakeTune
import tv.stationbreak.feature.live.FlipDirection
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.ReportFacts
import tv.stationbreak.feature.live.Rig
import tv.stationbreak.feature.live.SeekDirection
import tv.stationbreak.feature.live.SwitchFixtures.SPANISH
import tv.stationbreak.feature.live.SwitchFixtures.facts
import tv.stationbreak.feature.live.TrackSelection
import tv.stationbreak.feature.live.TuneOutcome
import tv.stationbreak.feature.live.report.RecordingServer
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The On Demand engine (#1918): from the start, off the schedule, Pro only, real-position reporting. */
class OnDemandTest {
    private class Fixture(
        val r: Rig,
        val server: RecordingServer,
        val onDemand: OnDemand,
    ) {
        val control get() = checkNotNull(r.tune.controlOf(itemOf(1)))

        val tunes get() = r.tune.calls.filterIsInstance<Call.Tune>()

        val kinds get() = server.calls.map { it.kind }
    }

    private val facts = ReportFacts(MediaSourceId("src"), PlaySessionId("ps"), PlayMethod.DirectPlay, 50.minutes)

    /** CH7 with item 1 from minute 0 to 60 and item 2 to 120; it is minute 10 on the clock. */
    private suspend fun TestScope.fixture(
        pro: Boolean = true,
        gate: OnDemandGate = OnDemandGate { null },
        signedIn: Boolean = true,
    ): Fixture {
        val server = RecordingServer({ currentTime })
        val r = Rig(this, startMin = 10, server = server)
        r.tune.reportFacts = facts
        r.schedule.channel(CH7, 7, listOf(program(0, 60, 1), program(60, 120, 2)))
        if (signedIn) r.sessions.save(r.session)
        val entitlement = FakeProEntitlement(pro)
        val engine =
            OnDemand(backgroundScope, r.tune, r.sessions, r.schedule, entitlement, gate, r.clock, server)
        return Fixture(r, server, engine)
    }

    private suspend fun Fixture.start(playing: Int = 1) {
        assertNull(onDemand.play(PlayNow(itemOf(playing), CH7)))
        r.scope.runCurrent()
    }

    private fun Fixture.press(command: LiveCommand) {
        onDemand.handle(command)
        r.scope.runCurrent()
    }

    @Test
    fun anItemPlaysFromItsBeginningNotTheLiveOffset() =
        runTest {
            val f = fixture()
            f.start()
            assertEquals(1, f.tunes.size)
            assertEquals(0.seconds, f.tunes.single().start)
            val playing = f.onDemand.state.value as OnDemandState.Playing
            assertEquals(itemOf(1), playing.item)
            assertEquals(0L, playing.positionMs)
        }

    @Test
    fun theScheduleIsTheSameAfterwards() =
        runTest {
            val f = fixture()
            val at = f.r.clock.now()
            val before = f.r.schedule.onAir(CH7, at, 3)
            f.start()
            testScheduler.advanceTimeBy(5.minutes.inWholeMilliseconds)
            f.r.scope.runCurrent()
            f.onDemand.leave()
            assertEquals(before, f.r.schedule.onAir(CH7, at, 3))
        }

    @Test
    fun anItemThatAiredEarlierPlaysToo() =
        runTest {
            val f = fixture()
            f.r.schedule.channel(CH7, 7, listOf(program(0, 5, 1), program(5, 120, 2)))
            f.start()
            assertEquals(itemOf(1), f.tunes.single().item)
        }

    @Test
    fun withoutProNothingStarts() =
        runTest {
            val f = fixture(pro = false)
            assertEquals(Refusal.NeedsPro, f.onDemand.play(PlayNow(itemOf(1), CH7)))
            assertTrue(
                f.r.tune.calls
                    .isEmpty(),
            )
            assertEquals(OnDemandState.Off, f.onDemand.state.value)
        }

    @Test
    fun theGateCanRefuse() =
        runTest {
            val f = fixture(gate = { Refusal.NotAllowed })
            assertEquals(Refusal.NotAllowed, f.onDemand.play(PlayNow(itemOf(1), CH7)))
            assertTrue(
                f.r.tune.calls
                    .isEmpty(),
            )
        }

    @Test
    fun nobodySignedInRefuses() =
        runTest {
            val f = fixture(signedIn = false)
            assertEquals(Refusal.SignedOut, f.onDemand.play(PlayNow(itemOf(1), CH7)))
            assertTrue(
                f.r.tune.calls
                    .isEmpty(),
            )
        }

    @Test
    fun theRealPositionIsReportedAndTheResumePointSavedOnLeaving() =
        runTest {
            val f = fixture()
            f.start()
            testScheduler.advanceTimeBy(95.seconds.inWholeMilliseconds)
            f.r.scope.runCurrent()
            f.onDemand.leave()
            assertEquals(listOf("start", "progress", "progress", "progress", "stopped"), f.kinds)
            assertEquals(listOf(0L, 30_000L, 60_000L, 90_000L, 95_000L), f.server.calls.map { it.posMs })
            assertEquals(OnDemandState.Off, f.onDemand.state.value)
            assertTrue(
                f.r.tune.calls
                    .any { it is Call.Stop },
            )
        }

    @Test
    fun channelKeysDoNothingInOnDemand() =
        runTest {
            val f = fixture()
            f.start()
            f.press(LiveCommand.Flip(FlipDirection.Up))
            f.press(LiveCommand.FlipReleased)
            f.press(LiveCommand.Previous)
            assertEquals(1, f.r.tune.calls.size)
            assertTrue(f.onDemand.state.value is OnDemandState.Playing)
        }

    @Test
    fun pickingAChannelLeavesAndSavesTheResumePointButLeavesThePictureToTheLiveTune() =
        runTest {
            val f = fixture()
            f.start()
            testScheduler.advanceTimeBy(40.seconds.inWholeMilliseconds)
            f.r.scope.runCurrent()
            f.press(LiveCommand.Tune(CH7))
            assertEquals(OnDemandState.Off, f.onDemand.state.value)
            assertEquals(listOf("start", "progress", "stopped"), f.kinds)
            assertEquals(
                40_000L,
                f.server.calls
                    .last()
                    .posMs,
            )
            assertTrue(
                f.r.tune.calls
                    .none { it is Call.Stop },
            )
        }

    @Test
    fun pauseResumeAndStepsActOnThePicture() =
        runTest {
            val f = fixture()
            f.start()
            testScheduler.advanceTimeBy(60.seconds.inWholeMilliseconds)
            f.r.scope.runCurrent()
            f.press(LiveCommand.PlayPause)
            assertEquals(true, (f.onDemand.state.value as OnDemandState.Playing).paused)
            f.press(LiveCommand.Play)
            f.press(LiveCommand.Seek(SeekDirection.Back))
            f.press(LiveCommand.Seek(SeekDirection.Ahead))
            assertEquals(listOf("pause", "resume", "seek:50000", "seek:80000"), f.control.calls)
            assertEquals(80_000L, (f.onDemand.state.value as OnDemandState.Playing).positionMs)
        }

    @Test
    fun playingToTheEndSaysWhatTheChannelAirsAndDoesNotTuneIt() =
        runTest {
            val f = fixture()
            f.r.tune.script(itemOf(1), f.r.tune.playsThenEnds(5.minutes, PlaybackEnd.Ended))
            f.start()
            testScheduler.advanceTimeBy(5.minutes.inWholeMilliseconds)
            f.r.scope.runCurrent()
            val ended = f.onDemand.state.value as OnDemandState.Ended
            assertEquals(itemOf(1), ended.item)
            val next = checkNotNull(ended.next)
            assertEquals(7, next.number)
            assertEquals(program(0, 60, 1).startMs, next.onNow.startMs)
            assertEquals(program(60, 120, 2).startMs, next.next?.startMs)
            assertEquals("never dropped into the channel", 1, f.r.tune.calls.size)
            assertEquals(
                50.minutes.inWholeMilliseconds,
                f.server.calls
                    .last()
                    .posMs,
            )
            assertEquals("stopped", f.kinds.last())
        }

    @Test
    fun anItemWithNoChannelEndsWithNoNext() =
        runTest {
            val f = fixture()
            f.r.tune.script(itemOf(1), f.r.tune.playsThenEnds(1.minutes, PlaybackEnd.Ended))
            assertNull(f.onDemand.play(PlayNow(itemOf(1))))
            testScheduler.advanceTimeBy(1.minutes.inWholeMilliseconds)
            f.r.scope.runCurrent()
            assertEquals(OnDemandState.Ended(itemOf(1), null), f.onDemand.state.value)
        }

    @Test
    fun aBrokenPlayFailsAndIsReportedAsFailed() =
        runTest {
            val f = fixture()
            f.r.tune.script(itemOf(1), f.r.tune.playsThenEnds(1.minutes, PlaybackEnd.Failed("boom")))
            f.start()
            testScheduler.advanceTimeBy(1.minutes.inWholeMilliseconds)
            f.r.scope.runCurrent()
            assertEquals(OnDemandState.Failed(itemOf(1)), f.onDemand.state.value)
            assertTrue(
                f.server.calls
                    .last()
                    .failed,
            )
        }

    @Test
    fun aBurstOfKeysCannotPushOutTheLeave() =
        runTest {
            val f = fixture()
            f.start()
            repeat(40) { f.onDemand.handle(LiveCommand.Seek(SeekDirection.Ahead)) }
            f.onDemand.leave()
            assertEquals("stopped", f.kinds.last())
            assertEquals(OnDemandState.Off, f.onDemand.state.value)
        }

    @Test
    fun aDeadTuneFails() =
        runTest {
            val f = fixture()
            f.r.tune.script(itemOf(1), FakeTune.dead())
            f.start()
            assertEquals(OnDemandState.Failed(itemOf(1)), f.onDemand.state.value)
            assertTrue(f.server.calls.isEmpty())
        }

    @Test
    fun leavingWhileStillTuningStopsWithoutAReport() =
        runTest {
            val f = fixture()
            f.r.tune.script(itemOf(1), FakeTune.playsAfter(10.seconds))
            f.start()
            assertEquals(OnDemandState.Starting(itemOf(1)), f.onDemand.state.value)
            f.onDemand.leave()
            assertEquals(OnDemandState.Off, f.onDemand.state.value)
            assertTrue(f.server.calls.isEmpty())
            assertTrue(
                f.r.tune.calls
                    .any { it is Call.Stop },
            )
        }

    @Test
    fun playingAnotherItemSavesTheFirstOnesPlaceAndDoesNotStopThePicture() =
        runTest {
            val f = fixture()
            f.start()
            testScheduler.advanceTimeBy(20.seconds.inWholeMilliseconds)
            f.r.scope.runCurrent()
            f.start(playing = 2)
            assertEquals(listOf(itemOf(1), itemOf(2)), f.tunes.map { it.item })
            assertEquals(
                itemOf(1).value,
                f.server.calls
                    .single { it.kind == "stopped" }
                    .item,
            )
            assertTrue(
                f.r.tune.calls
                    .none { it is Call.Stop },
            )
        }

    @Test
    fun anAudioChoiceSwitchesInPlaceAsOnLive() =
        runTest {
            val f = fixture()
            f.r.tune.script(
                itemOf(1),
                { (FakeTune.plays() as TuneOutcome.Playing).copy(facts = facts()) },
            )
            f.start()
            f.press(LiveCommand.Choose(TrackSelection.Audio(SPANISH.index)))
            assertEquals(listOf(TrackSwitch(audio = SPANISH.pick)), f.control.switches)
            assertEquals(1, f.tunes.size)
            val playing = f.onDemand.state.value as OnDemandState.Playing
            assertEquals(SPANISH.index, playing.facts?.audioIndex)
        }

    @Test
    fun anAudienceThatIsNotAdultRefuses() =
        runTest {
            val adult = AudienceGate(flowOf(AudienceLevel.Adult))
            val kids = AudienceGate(flowOf(AudienceLevel.Kids))
            assertNull(adult.check(itemOf(1)))
            assertEquals(Refusal.NotAllowed, kids.check(itemOf(1)))
        }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH9
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.itemOf
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.domain.ondemand.OnDemandHandoff
import tv.stationbreak.core.domain.ondemand.OnDemandPlay
import tv.stationbreak.core.domain.selection.FakeLibraryChoices
import tv.stationbreak.core.domain.tracks.InMemoryTrackChoiceStore
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlayMethod
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.playback.PlaybackResolver
import tv.stationbreak.core.playback.VideoPlayerFactory
import tv.stationbreak.core.playback.WarmConfig
import tv.stationbreak.core.playback.WarmSwitches
import tv.stationbreak.feature.live.Call
import tv.stationbreak.feature.live.DisplayOutput
import tv.stationbreak.feature.live.LiveCommand
import tv.stationbreak.feature.live.LiveState
import tv.stationbreak.feature.live.LiveTimings
import tv.stationbreak.feature.live.ReportFacts
import tv.stationbreak.feature.live.Rig
import tv.stationbreak.feature.live.demand.OnDemandState
import tv.stationbreak.feature.live.demand.PlayNow
import tv.stationbreak.feature.live.demand.Refusal
import tv.stationbreak.feature.live.report.RecordingServer
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** On Demand over the live screen (#1920): the live channel steps aside for the item and comes back after it. */
class LiveViewModelOnDemandTest {
    private val facts = ReportFacts(MediaSourceId("src"), PlaySessionId("ps"), PlayMethod.DirectPlay, 50.minutes)

    private class Setup(
        val r: Rig,
        val vm: LiveViewModel,
        val handoff: OnDemandHandoff,
        val kids: FakeKidsLock,
    )

    private suspend fun TestScope.setup(pro: Boolean = true): Setup {
        val server = RecordingServer({ currentTime })
        val r = Rig(this, startMin = 10, server = server)
        val handoff = OnDemandHandoff()
        val kids = FakeKidsLock()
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
                kids,
                FakeProEntitlement(pro),
                handoff = handoff,
            )
        return Setup(r, vm, handoff, kids)
    }

    private fun TestScope.sitting(s: Setup) {
        backgroundScope.launch { s.vm.sit({ RecordingPlayer() }, null, { _, _ -> s.r.tune }, { 0L }) {} }
        advanceTimeBy(5.seconds)
        runCurrent()
    }

    private fun Setup.tunes() = r.tune.calls.filterIsInstance<Call.Tune>()

    @Test
    fun anItemPlaysOverTheChannelFromWhereTheViewerResumes() =
        runTest {
            val s = setup()
            sitting(s)
            s.vm.playOnDemand(PlayNow(itemOf(2), CH7, from = 20.minutes))
            runCurrent()
            val playing = s.vm.onDemand.value as OnDemandState.Playing
            assertEquals(itemOf(2), playing.item)
            assertEquals(20.minutes.inWholeMilliseconds, playing.positionMs)
            assertEquals(20.minutes, s.tunes().last().start)
        }

    @Test
    fun leavingBringsTheChannelBack() =
        runTest {
            val s = setup()
            sitting(s)
            s.vm.playOnDemand(PlayNow(itemOf(2), CH7))
            runCurrent()
            s.vm.leaveOnDemand()
            advanceTimeBy(5.seconds)
            runCurrent()
            assertEquals(OnDemandState.Off, s.vm.onDemand.value)
            assertEquals(itemOf(1), s.tunes().last().item)
        }

    @Test
    fun aViewerWithoutProReachesTheChannelWithinSecondsOfStarting() =
        runTest {
            // #2003: the live channel must not wait on anything On Demand holds, for a viewer without Pro or with.
            val s = setup(pro = false)
            sitting(s)
            assertTrue("the screen left Starting", s.vm.state.value != LiveState.Starting)
            assertEquals(itemOf(1), s.tunes().first().item)
            assertEquals(OnDemandState.Off, s.vm.onDemand.value)
        }

    @Test
    fun aViewerWithoutProIsRefusedAndKeepsTheChannel() =
        runTest {
            val s = setup(pro = false)
            sitting(s)
            val before = s.tunes().size
            val seen = mutableListOf<Refusal>()
            backgroundScope.launch { s.vm.onDemandRefusals.collect { seen += it } }
            runCurrent()
            s.vm.playOnDemand(PlayNow(itemOf(2), CH7))
            advanceTimeBy(5.seconds)
            runCurrent()
            assertEquals(listOf(Refusal.NeedsPro), seen)
            assertEquals(OnDemandState.Off, s.vm.onDemand.value)
            assertEquals(before, s.tunes().size)
        }

    @Test
    fun whatTheBrowseAsksForPlaysOnceLiveIsUp() =
        runTest {
            val s = setup()
            // Asked before the screen runs: it waits.
            s.handoff.play(OnDemandPlay(itemOf(2), "Two", CH7, 20.minutes))
            sitting(s)
            val playing = s.vm.onDemand.value as OnDemandState.Playing
            assertEquals(itemOf(2), playing.item)
            assertEquals(20.minutes.inWholeMilliseconds, playing.positionMs)
        }

    @Test
    fun theBannerNamesTheLastItemPicked() =
        runTest {
            val s = setup()
            sitting(s)
            s.handoff.play(OnDemandPlay(itemOf(2), "Two", CH7, 20.minutes))
            runCurrent()
            s.handoff.play(OnDemandPlay(itemOf(3), "Three", CH7, 0.minutes))
            runCurrent()
            assertEquals(
                "Three",
                s.vm.demandAbout.value
                    ?.title,
            )
        }

    @Test
    fun familyModeRefusesAndKeepsTheChannel() =
        runTest {
            val s = setup()
            sitting(s)
            s.kids.lock()
            val before = s.tunes().size
            val seen = mutableListOf<Refusal>()
            backgroundScope.launch { s.vm.onDemandRefusals.collect { seen += it } }
            runCurrent()
            s.vm.playOnDemand(PlayNow(itemOf(2), CH7))
            advanceTimeBy(5.seconds)
            runCurrent()
            assertEquals(listOf(Refusal.NotAllowed), seen)
            assertEquals(before, s.tunes().size)
        }

    @Test
    fun aTuneLeavesOnDemandAndLandsOnItsChannel() =
        runTest {
            val s = setup()
            sitting(s)
            s.vm.playOnDemand(PlayNow(itemOf(2), CH7))
            runCurrent()
            s.vm.send(LiveCommand.Tune(CH9))
            advanceTimeBy(5.seconds)
            runCurrent()
            assertEquals(OnDemandState.Off, s.vm.onDemand.value)
            assertEquals(itemOf(3), s.tunes().last().item)
        }

    @Test
    fun aLeaveMadeWhileTheChannelPlaysDoesNotEndTheNextItem() =
        runTest {
            val s = setup()
            sitting(s)
            s.vm.leaveOnDemand()
            runCurrent()
            s.vm.playOnDemand(PlayNow(itemOf(2), CH7))
            advanceTimeBy(5.seconds)
            runCurrent()
            assertTrue(s.vm.onDemand.value is OnDemandState.Playing)
        }
}

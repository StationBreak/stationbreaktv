// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.plex

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemoryLibrarySetup
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.InMemoryServerSettings
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ServerChoice
import tv.stationbreak.core.domain.ServerKindSelection
import tv.stationbreak.core.domain.ServerRecord
import tv.stationbreak.core.domain.ServerSettings
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CleartextAcknowledgement
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.feature.onboarding.signin.SignInResult
import tv.stationbreak.feature.onboarding.signin.SignedInHandOff

/** A scripted flow that waits for [gate] before it emits [update], and ignores being cancelled while it waits. */
private class LateFlow(
    private val update: QuickConnectState,
) : Flow<QuickConnectState> {
    val gate = CompletableDeferred<Unit>()

    override suspend fun collect(collector: FlowCollector<QuickConnectState>) {
        withContext(NonCancellable) { gate.await() }
        collector.emit(update)
    }
}

/** A flow that emits [first], then (on a second collection) [again], and never completes. */
private class OpenFlow(
    private val first: QuickConnectState,
) : Flow<QuickConnectState> {
    var again: QuickConnectState? = null
    private var runs = 0

    override suspend fun collect(collector: FlowCollector<QuickConnectState>) {
        collector.emit(if (runs++ == 0) first else checkNotNull(again))
        awaitCancellation()
    }
}

/** The fake, but its Quick Connect is [flow]. */
private class FlowServer(
    val fake: FakeMediaServer,
    private val flow: Flow<QuickConnectState>,
) : MediaServer by fake {
    override fun quickConnect(
        address: ServerAddress,
        acknowledgement: CleartextAcknowledgement?,
    ): Flow<QuickConnectState> = flow
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlexSignInViewModelTest {
    private val server = FakeMediaServer()
    private val selection = ServerKindSelection()
    private val store = InMemorySecretStore()
    private val settings = InMemoryServerSettings()
    private val signedInHandOff = SignedInHandOff()
    private val sessions = SessionRepository(store, server)
    private val address = ServerAddress(Scheme.Https, "plex.example.net", 32400)
    private val info = ServerInfo("Home", ServerId("machine-1"), ServerVersion(1, 41, 3), ServerKind.Plex)
    private val session = Session(UserId("plex-account"), AccessToken("server-token"), info, address, null, false)

    @Before
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun viewModel(port: MediaServer = server) =
        PlexSignInViewModel(port, selection, settings, sessions, signedInHandOff, InMemoryLibrarySetup(settings))

    private fun viewModelWith(store: ServerSettings) =
        PlexSignInViewModel(server, selection, store, sessions, signedInHandOff, InMemoryLibrarySetup(settings))

    private fun script(vararg states: QuickConnectState) {
        server.quickConnectStates = states.toList()
    }

    @Test
    fun startingTurnsTheKindToPlexAndShowsTheCode() {
        script(QuickConnectState.CodeIssued("AB12"), QuickConnectState.Waiting)
        val vm = viewModel()

        vm.start()

        assertEquals(PlexPhase.Code("AB12"), vm.state.value)
        assertEquals(ServerKind.Plex, selection.kind)
    }

    @Test
    fun severalServersShowThePickerAndTheAnswerGoesToThePort() {
        val choices = listOf(ServerChoice(ServerId("a"), "Home"), ServerChoice(ServerId("b"), "Den"))
        script(QuickConnectState.CodeIssued("AB12"), QuickConnectState.ChooseServer(choices))
        val vm = viewModel()
        vm.start()
        assertEquals(PlexPhase.Choose(choices), vm.state.value)

        vm.onChoose(ServerId("b"))

        assertEquals(listOf(ServerId("b")), server.chosenServers)
        assertEquals(PlexPhase.Starting, vm.state.value)
    }

    @Test
    fun anAnswerWhenNoPickerIsShownIsNotSent() {
        script(QuickConnectState.CodeIssued("AB12"))
        val vm = viewModel()
        vm.start()

        vm.onChoose(ServerId("b"))

        assertTrue(server.chosenServers.isEmpty())
    }

    @Test
    fun aSignInIsSavedWithTheServersRecordAndKeepsTheKindPlex() =
        runTest {
            script(QuickConnectState.CodeIssued("AB12"), QuickConnectState.SignedIn(session))
            val vm = viewModel()
            val handed = mutableListOf<SignInResult>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.signedIn.collect { handed += it } }

            vm.start()

            assertEquals(PlexPhase.SignedIn, vm.state.value)
            assertEquals(listOf(session), handed.map { it.session })
            assertEquals(session, signedInHandOff.peek()?.session)
            assertEquals(address, settings.current?.address)
            assertEquals(ServerKind.Plex, settings.current?.kind)
            assertEquals(ServerKind.Plex, selection.kind)
            // Leaving after the sign-in keeps what it saved.
            vm.onLeave()
            assertEquals(ServerKind.Plex, selection.kind)
        }

    @Test
    fun anEmptyPickerIsNoServer() {
        script(QuickConnectState.ChooseServer(emptyList()))
        val vm = viewModel()

        vm.start()

        assertEquals(PlexPhase.NoServer, vm.state.value)
    }

    private fun leaveDuringTheRecordSave(prior: ServerRecord?) {
        val store = InMemoryServerSettings(prior)
        val gate = CompletableDeferred<Unit>()
        val slow =
            object : ServerSettings by store {
                override suspend fun save(record: ServerRecord): Boolean {
                    gate.await()
                    return store.save(record)
                }
            }
        script(QuickConnectState.SignedIn(session))
        val vm = PlexSignInViewModel(server, selection, slow, sessions, signedInHandOff, InMemoryLibrarySetup(store))
        vm.start()

        vm.onLeave()
        gate.complete(Unit)

        // The sign-in finished: the session, its record and the kind agree, and nothing was rolled back.
        assertEquals(PlexPhase.SignedIn, vm.state.value)
        assertTrue(server.revokeCalls.isEmpty())
        assertEquals(session, signedInHandOff.peek()?.session)
        assertEquals(ServerRecord(address, kind = ServerKind.Plex), store.current)
        assertEquals(ServerKind.Plex, selection.kind)
    }

    @Test
    fun leavingWhileTheRecordIsBeingSavedLetsTheSignInFinish() =
        leaveDuringTheRecordSave(ServerRecord(ServerAddress(Scheme.Https, "jellyfin.example.test", 443)))

    @Test
    fun leavingWhileTheRecordSaveFailsPutsTheKindBack() {
        val gate = CompletableDeferred<Unit>()
        val failing =
            object : ServerSettings by settings {
                override suspend fun save(record: ServerRecord): Boolean {
                    gate.await()
                    return false
                }
            }
        script(QuickConnectState.SignedIn(session))
        val vm = viewModelWith(failing)
        vm.start()

        vm.onLeave()
        gate.complete(Unit)

        assertEquals(listOf(session), server.revokeCalls)
        assertNull(signedInHandOff.peek())
        assertEquals(ServerKind.Jellyfin, selection.kind)
    }

    @Test
    fun leavingWhileTheFirstRecordIsBeingSavedLeavesNoStrayRecord() = leaveDuringTheRecordSave(null)

    @Test
    fun aRecordFailureLeavesTryAgainAndCancelWorking() {
        settings.failSave = true
        val open = OpenFlow(QuickConnectState.SignedIn(session))
        val vm = viewModel(FlowServer(server, open))
        vm.start()
        assertTrue(vm.state.value is PlexPhase.Failed)
        settings.failSave = false
        open.again = QuickConnectState.CodeIssued("EF56")

        vm.start()

        assertEquals(PlexPhase.Code("EF56"), vm.state.value)
        vm.onLeave()
        assertEquals(ServerKind.Jellyfin, selection.kind)
    }

    @Test
    fun leavingAfterItEndedPutsTheKindBack() {
        script(QuickConnectState.Expired)
        val vm = viewModel()
        vm.start()

        vm.onLeave()

        assertEquals(ServerKind.Jellyfin, selection.kind)
    }

    @Test
    fun aRecordThatCannotBeSavedSignsTheSessionOutAndFails() {
        settings.failSave = true
        script(QuickConnectState.SignedIn(session))
        val vm = viewModel()

        vm.start()

        assertTrue(vm.state.value is PlexPhase.Failed)
        assertEquals(listOf(session), server.revokeCalls)
        assertNull(signedInHandOff.peek())
    }

    @Test
    fun theWaysItEndsAreShown() {
        val cases =
            mapOf(
                QuickConnectState.Expired to PlexPhase.Expired,
                QuickConnectState.Failed(MediaServerError.NotAMediaServer()) to PlexPhase.NoServer,
            )
        for ((end, expected) in cases) {
            script(QuickConnectState.CodeIssued("AB12"), end)
            val vm = viewModel()
            vm.start()
            assertEquals(expected, vm.state.value)
        }
        script(QuickConnectState.Failed(MediaServerError.Timeout()))
        val vm = viewModel()
        vm.start()
        assertTrue(vm.state.value is PlexPhase.Failed)
        script(QuickConnectState.Denied)
        val denied = viewModel()
        denied.start()
        assertTrue(denied.state.value is PlexPhase.Failed)
    }

    @Test
    fun tryingAgainStartsANewFlowAfterItEnded() {
        script(QuickConnectState.Expired)
        val vm = viewModel()
        vm.start()
        assertEquals(PlexPhase.Expired, vm.state.value)
        script(QuickConnectState.CodeIssued("CD34"))

        vm.start()

        assertEquals(PlexPhase.Code("CD34"), vm.state.value)
        assertEquals(2, server.quickConnectCalls.size)
    }

    @Test
    fun leavingBeforeASignInPutsTheKindBack() {
        script(QuickConnectState.CodeIssued("AB12"))
        val vm = viewModel()
        vm.start()
        assertEquals(ServerKind.Plex, selection.kind)

        vm.onLeave()

        assertEquals(ServerKind.Jellyfin, selection.kind)
    }

    @Test
    fun aSessionThatArrivesAfterLeavingIsSignedOutNotSaved() =
        runTest {
            val late = LateFlow(QuickConnectState.SignedIn(session))
            val vm = viewModel(FlowServer(server, late))
            vm.start()

            vm.onLeave()
            late.gate.complete(Unit)

            assertEquals(listOf(session), server.revokeCalls)
            assertNull(signedInHandOff.peek())
            assertNull(settings.current)
        }
}

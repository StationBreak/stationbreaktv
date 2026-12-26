// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyIsDefined
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.app.di.FirstLineupModule
import tv.stationbreak.app.di.MediaServerModule
import tv.stationbreak.app.di.PlayerModule
import tv.stationbreak.app.nav.AppNavHost
import tv.stationbreak.core.domain.AccountCache
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.InMemoryServerSettings
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.SecretStore
import tv.stationbreak.core.domain.SelectionStore
import tv.stationbreak.core.domain.ServerRecord
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.ServerSettings
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.lineup.FakeFirstLineup
import tv.stationbreak.core.domain.lineup.FirstLineup
import tv.stationbreak.core.domain.lineup.FirstLineupState
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.CertificateEvidence
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.model.StoredSession
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.playback.VideoPlayerFactory
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.channels.ui.ChannelsTags
import tv.stationbreak.feature.guide.ui.GuideTags
import tv.stationbreak.feature.live.ui.LiveTags
import tv.stationbreak.feature.onboarding.firstsync.FirstSyncTags
import tv.stationbreak.feature.onboarding.launch.LaunchTags
import tv.stationbreak.feature.onboarding.libraries.LibrariesTags
import tv.stationbreak.feature.onboarding.libraries.SignedInTags
import tv.stationbreak.feature.onboarding.server.ServerTags
import tv.stationbreak.feature.onboarding.signin.SignInTags
import tv.stationbreak.feature.onboarding.trust.TrustTags
import tv.stationbreak.feature.onboarding.welcome.WelcomeTags
import tv.stationbreak.feature.settings.ui.SettingsTags
import javax.inject.Singleton
import kotlin.time.Clock

/** A scripted server whose restore can be held open, to see the app while launch routing is still working. */
private class ScriptedServer(
    val fake: FakeMediaServer = FakeMediaServer(),
) : MediaServer by fake {
    var resumeGate: CompletableDeferred<Unit>? = null

    override suspend fun resume(stored: StoredSession): ServerResult<Session> {
        resumeGate?.await()
        return fake.resume(stored)
    }
}

/** One scripted world for the whole graph, shared with the test through this holder. */
private object Launched {
    val server = ScriptedServer()
    val store = InMemorySecretStore()
    var settings = InMemoryServerSettings()
}

/**
 * Launch routing and the end of onboarding, on API 25 under the real Hilt graph (the adapter, the Keystore and the
 * settings file swapped for fakes), driven with real key events (spec 05, Unit 4): every route the app can open on, a
 * progress screen while the restore runs and no flash of onboarding, the library picker's Done, Back to "Signed in as"
 * with Continue and Switch user, and the live screen with Back leaving the app.
 */
@HiltAndroidTest
@UninstallModules(MediaServerModule::class, PlayerModule::class, FirstLineupModule::class)
@RunWith(AndroidJUnit4::class)
@Suppress("TooManyFunctions", "LargeClass") // One function per route and behaviour.
class LaunchNavigationTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    // The selection's resume, as the app's start runs it: where this test's app starts, after its seeds (spec 26).
    @get:Rule(order = 1)
    val selection = SelectionResumeRule(atStart = false)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    /** Nested, so it applies to this test only. */
    @Module
    @InstallIn(SingletonComponent::class)
    object LaunchedModule {
        @Provides
        @Singleton
        fun mediaServer(): MediaServer = Launched.server

        @Provides
        @Singleton
        fun secretStore(): SecretStore = Launched.store

        @Provides
        @Singleton
        fun serverSettings(): ServerSettings = Launched.settings

        @Provides
        fun selectionStore(): SelectionStore = Launched.settings

        @Provides
        @Singleton
        fun sessions(
            store: SecretStore,
            server: MediaServer,
            library: AccountCache,
        ): SessionRepository = SessionRepository(store, server, library)

        // The live screen is in the graph: its clock, and a player that does nothing (no real HTTP client here).
        @Provides
        fun clock(): Clock = Clock.System

        @Provides
        fun players(): VideoPlayerFactory = LiveTestBindings.players

        // No refresher runs under HiltTestApplication, so nothing plans the first lineup from the sync: it is scripted
        // as the refresher leaves it for this empty library, settled with nothing on the air.
        @Provides
        fun firstLineup(): FirstLineup = FakeFirstLineup(FirstLineupState.Settled)
    }

    private val info = ServerInfo("Home Server", ServerId("srv1"), ServerVersion(12, 2, 0))
    private val https = ServerAddress(Scheme.Https, "jellyfin.example.test", 443)
    private val session = Session(UserId("user1"), AccessToken("dummy-token-0001"), info, https, null, false)
    private val movies = Library(ItemId("movies"), "Movies", LibraryKind.Movies)
    private val shows = Library(ItemId("shows"), "Shows", LibraryKind.TvShows)
    private val spki = SpkiPin(ByteArray(SpkiPin.SIZE) { 4 })
    private val selfSigned = CertificateEvidence(spki, selfSigned = true, notBeforeMillis = 0L, notAfterMillis = 1_000L)

    @Before
    fun script() {
        Launched.settings = InMemoryServerSettings()
        Launched.server.resumeGate = null
        with(Launched.server.fake) {
            resumeResult = ServerResult.Success(session)
            connectResult = ServerResult.Success(ResolvedServer(https, info))
            trustResult = ServerResult.Success(ResolvedServer(https, info))
            librariesResult = ServerResult.Success(listOf(movies))
            signInResult = ServerResult.Failure(MediaServerError.Unknown())
            revokeResult = ServerResult.Success(Unit)
            withEmptyLibraries()
            connectCalls.clear()
            resumeCalls.clear()
            revokeCalls.clear()
            trustCalls.clear()
            librariesCalls.clear()
        }
        runBlocking {
            Launched.store
                .snapshot()
                .keys
                .forEach { Launched.store.clear(it) }
        }
        Launched.store.writtenKeys.clear()
        hilt.inject()
        // The library cache outlives each test on the device: no account an earlier test signed in stays active.
        forgetTheActiveAccounts()
    }

    // A session an earlier run stored, as its sign-in did: the account is the active one in the library cache.
    private fun storeSession() = signInAsTheAppDoes(Launched.store, Launched.server, session)

    // A TV set up in an earlier run: signed in, the choice its setup stored, and the first sync the worker ran to its
    // end. Called before the test scripts the server's answers for the run under test.
    private fun setUpEarlier() {
        storeSession()
        Launched.settings = choiceOf(ServerRecord(https), setOf(movies.id), session.account())
        runTheFirstSyncAsTheWorkerDoes(Launched.settings, Launched.store, Launched.server)
    }

    // [coldLaunch] is a new activity's opening; the other tests start on launch routing itself, with none over it.
    private fun launchApp(coldLaunch: Boolean = false) {
        selection.resume()
        compose.setContent { StationBreakTheme { AppNavHost(coldLaunch) } }
        compose.waitForIdle()
    }

    private fun press(keyCode: Int) {
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
        compose.waitForIdle()
    }

    private fun awaitFocused(tag: String) {
        compose.awaitFocusedForKeys(tag, TIMEOUT_MS)
    }

    /** A key goes to the node that should have focus by then, never to whatever focus has reached so far. */
    private fun press(
        keyCode: Int,
        expectedFocus: String,
    ) {
        awaitFocused(expectedFocus)
        press(keyCode)
    }

    // Waits for [tag]; on a timeout says which of the screen's notes are showing instead.
    private fun awaitShown(tag: String) {
        try {
            compose.waitUntil(SHORT_WAIT_MS) { count(tag) > 0 }
        } catch (timeout: ComposeTimeoutException) {
            val notes = listOf(ChannelsTags.GETTING_READY, ChannelsTags.NOT_EDITABLE, ChannelsTags.MESSAGE)
            val shown = notes.filter { count(it) > 0 }
            throw AssertionError("$tag never showed; the screen shows: $shown", timeout)
        }
    }

    // The screen's focus is set when its lineup arrives, a moment after the screen is up. A timeout says what was on
    // screen, so a failure explains itself.
    private fun awaitSelected(tag: String) {
        try {
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasTestTag(tag) and isSelected()).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: ComposeTimeoutException) {
            val selected =
                compose.onAllNodes(isSelected()).fetchSemanticsNodes().map {
                    it.config.getOrNull(SemanticsProperties.TestTag) ?: "(untagged)"
                }
            val tagged = compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size
            throw AssertionError("$tag was never selected: $tagged node(s) with that tag; selected: $selected", timeout)
        }
    }

    private fun count(tag: String): Int = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun awaitExists(tag: String) {
        compose.waitUntil(TIMEOUT_MS) { count(tag) > 0 }
    }

    /**
     * Back walks out one step at a time (#475): from live TV it opens the guide, focused on the playing channel; from
     * there it opens the menu sheet on Channels (#756); from the sheet Back opened it leaves the app.
     */
    private fun assertBackOpensTheGuideThenLeavesTheApp() {
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitExists(GuideTags.SCREEN)
        assertFalse("the first Back only opens the guide", compose.activity.isFinishing)
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) {
            runCatching { compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected() }.isSuccess
        }
        assertFalse("the second Back only opens the menu sheet", compose.activity.isFinishing)
        assertBackLeavesTheApp()
    }

    /**
     * Exit is the sheet's last row: Down twice from Channels, and Select leaves the app, as Back from the guide did
     * before the menu moved behind the Menu button (#756).
     */
    private fun assertExitRowLeavesTheApp() {
        // The activity goes away, so nothing below may touch the compose rule again once Select is sent.
        val activity = compose.activity
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.waitUntil(TIMEOUT_MS) {
            runCatching { compose.onNodeWithTag(GuideTags.EXIT_BUTTON).assertIsSelected() }.isSuccess
        }
        assertFalse("reaching Exit did not leave", activity.isFinishing)
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        // The activity the rule holds is not reliably the one that finishes (CI showed it DESTROYED with isFinishing
        // false, and a real TV finishes within 16 ms of the key), so the check is what a viewer sees: our app is no
        // longer the foreground app.
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while (!appIsGone() && System.currentTimeMillis() < deadline) {
            // The Exit event reaches the activity through a compose effect, and the rule's clock only moves when the
            // test touches it (a real TV has no test clock: finish() ran 16 ms after the key). The activity may be
            // gone by now, which the rule reports by throwing.
            runCatching { compose.waitForIdle() }
            Thread.sleep(POLL_MS)
        }
        if (!appIsGone()) fail("Select on Exit should leave the app. ${describeScreenAfterSelect(activity)}")
    }

    // The shell here has no pipe, so the whole dump comes back and is filtered in code. No resumed line at all is not
    // an answer, so it is not counted as gone.
    private fun appIsGone(): Boolean {
        val resumed = resumedLine() ?: return false
        return !resumed.contains(APP_PACKAGE)
    }

    private fun resumedLine(): String? = dumpLines().firstOrNull { it.contains("mResumedActivity") }?.trim()

    // Diagnostic for a failure seen only on CI's emulator: what the screen and the activity looked like after Select.
    private fun describeScreenAfterSelect(activity: android.app.Activity): String {
        val state =
            "finishing=${activity.isFinishing} destroyed=${activity.isDestroyed} " +
                "hasWindowFocus=${activity.hasWindowFocus()}"
        val tree =
            runCatching {
                compose.onAllNodes(isSelected()).fetchSemanticsNodes().map {
                    it.config.getOrNull(SemanticsProperties.TestTag) ?: "(untagged)"
                }
            }.getOrElse { "unreadable: $it" }
        val sheet = runCatching { count(GuideTags.MENU_SHEET) }.getOrElse { -1 }
        val empty = runCatching { count(GuideTags.EMPTY) }.getOrElse { -1 }
        val window =
            "lifecycle=${(activity as androidx.lifecycle.LifecycleOwner).lifecycle.currentState} " +
                "attached=${activity.window.decorView.isAttachedToWindow} " +
                "visible=${activity.window.decorView.visibility} taskRoot=${activity.isTaskRoot} " +
                "children=${(activity.window.decorView as android.view.ViewGroup).childCount}"
        val screen = "selected=$tree; sheets=$sheet; emptyGuide=$empty"
        return "$state; $window; $screen; resumed=${resumedLine()}; stack=${stackLines()}"
    }

    private fun dumpLines(): List<String> =
        runCatching {
            val pipe =
                InstrumentationRegistry
                    .getInstrumentation()
                    .uiAutomation
                    .executeShellCommand("dumpsys activity activities")
            android.os.ParcelFileDescriptor
                .AutoCloseInputStream(pipe)
                .use { it.readBytes().decodeToString() }
                .lines()
        }.getOrElse { listOf("unreadable: $it") }

    private fun stackLines(): String =
        dumpLines()
            .map { it.trim() }
            .filter { it.contains("Hist #") || it.contains("TaskRecord{") || it.contains("mFocusedActivity") }
            .take(SHELL_LINES)
            .joinToString(" | ")

    private fun assertBackLeavesTheApp() {
        // The activity goes away, so nothing below may touch the compose rule again.
        val activity = compose.activity
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while (!activity.isFinishing && System.currentTimeMillis() < deadline) Thread.sleep(POLL_MS)
        assertTrue("Back should leave the app", activity.isFinishing)
    }

    // Routes

    private fun openingIsUp(): Boolean =
        compose
            .onAllNodes(hasContentDescription("StationBreak"))
            .fetchSemanticsNodes()
            .isNotEmpty()

    private fun awaitOpeningGone() {
        compose.waitUntil(TIMEOUT_MS) { !openingIsUp() }
    }

    @Test
    fun aColdLaunchShowsTheOpeningUntilAKeyThenOpensWelcomeAndBackLeavesTheApp() {
        launchApp(coldLaunch = true)
        // The opening is over everything, and says the name once. The progress screen is not drawn beneath it.
        compose.onNode(hasContentDescription("StationBreak")).assertExists()
        compose.onNodeWithTag(LaunchTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithText("Get started").assertDoesNotExist()
        // Any key skips it (here a D-pad press); with nothing stored the app is ready, so Welcome follows at once.
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        awaitFocused(WelcomeTags.GET_STARTED)
        awaitOpeningGone()
        // The opening is not in the back stack: Back leaves the app.
        assertBackLeavesTheApp()
    }

    @Test
    fun aColdLaunchWithAStoredSetupOpensTheLiveScreenBeneathTheOpening() {
        setUpEarlier()
        launchApp(coldLaunch = true)
        compose.onNode(hasContentDescription("StationBreak")).assertExists()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitExists(LiveTags.NO_CHANNELS)
        awaitOpeningGone()
        assertEquals(0, count(LaunchTags.PROGRESS))
        assertBackOpensTheGuideThenLeavesTheApp()
    }

    @Test
    fun aColdLaunchWithAnUnavailableServerHandsOverAtOnceToTheErrorWithRetry() {
        setUpEarlier()
        Launched.server.fake.resumeResult = ServerResult.Failure(MediaServerError.Timeout())
        launchApp(coldLaunch = true)
        // No key and no wait for the name: a problem is shown as soon as routing has it.
        awaitFocused(LaunchTags.RETRY)
        awaitOpeningGone()
        Launched.server.fake.resumeResult = ServerResult.Success(session)
        press(KeyEvent.KEYCODE_DPAD_CENTER, LaunchTags.RETRY)
        awaitExists(LiveTags.NO_CHANNELS)
    }

    @Test
    fun backOnTheOpeningBeforeRoutingIsReadyIsHeldAndTheAppStays() {
        setUpEarlier()
        val gate = CompletableDeferred<Unit>()
        Launched.server.resumeGate = gate
        launchApp(coldLaunch = true)
        compose.onNode(hasContentDescription("StationBreak")).assertExists()
        try {
            compose.awaitWindowFocus()
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            // Give a leaving Back time to finish the activity before saying it did not (#1084).
            Thread.sleep(BACK_SETTLE_MS)
            compose.waitForIdle()
            assertFalse("Back is held until routing has a destination (#1084)", compose.activity.isFinishing)
            assertTrue("the opening is still up", openingIsUp())
        } finally {
            gate.complete(Unit)
        }
    }

    @Test
    fun theOpeningHandsOverOnItsOwnOnceTheNameIsInAndRoutingIsReady() {
        // Test time is the frame clock's: hold it, then move it past the 2.6 s the name takes to come in.
        compose.mainClock.autoAdvance = false
        launchApp(coldLaunch = true)
        var advanced = 0L
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while (openingIsUp() && System.currentTimeMillis() < deadline) {
            compose.mainClock.advanceTimeBy(STEP_MS)
            advanced += STEP_MS
            Thread.sleep(POLL_MS)
        }
        assertFalse("the opening should have handed over without a key", openingIsUp())
        // An emulator with animations off has reduced motion: then the still frame stays about a second instead.
        val reduced =
            Settings.Global.getFloat(
                InstrumentationRegistry.getInstrumentation().targetContext.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        val nameIn = if (reduced) REDUCED_DWELL_MS else NAME_IN_MS
        assertTrue("not before the name is fully in: advanced $advanced ms", advanced >= nameIn)
        compose.mainClock.autoAdvance = true
        awaitFocused(WelcomeTags.GET_STARTED)
    }

    @Test
    fun noStoredServerOpensWelcomeWithGetStartedFocusedAndBackLeavesTheApp() {
        launchApp()
        awaitFocused(WelcomeTags.GET_STARTED)
        compose.onNodeWithTag(LaunchTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithText("Welcome to StationBreak").assertExists()
        compose.onNodeWithText("Your library, on the air.").assertExists()
        compose.onNodeWithText("Get started").assertExists()
        assertEquals(0, count(ServerTags.FIELD))
        assertTrue(
            Launched.server.fake.connectCalls
                .isEmpty(),
        )
        // Nothing is beneath Welcome.
        assertBackLeavesTheApp()
    }

    @Test
    fun getStartedOpensTheServerScreenWithStepOneAndBackReturnsToWelcome() {
        launchApp()
        press(KeyEvent.KEYCODE_DPAD_CENTER, WelcomeTags.GET_STARTED)

        awaitFocused(ServerTags.FIELD)
        compose.onNode(hasText("Step 1 of 3") and keyIsDefined(SemanticsProperties.Heading)).assertExists()
        compose.onNodeWithTag(WelcomeTags.SCREEN).assertDoesNotExist()

        press(KeyEvent.KEYCODE_BACK)

        awaitFocused(WelcomeTags.GET_STARTED)
        assertEquals(0, count(ServerTags.FIELD))
    }

    @Test
    fun aDoubleGetStartedLeavesOneServerScreenAndBackReturnsToWelcome() {
        launchApp()
        awaitFocused(WelcomeTags.GET_STARTED)
        compose.awaitWindowFocus()
        // Two Selects back to back, before the first navigation has settled.
        repeat(2) { InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER) }
        awaitFocused(ServerTags.FIELD)
        press(KeyEvent.KEYCODE_BACK)

        awaitFocused(WelcomeTags.GET_STARTED)
        assertEquals(0, count(ServerTags.FIELD))
    }

    @Test
    fun aStoredHttpAddressThatNeedsConfirmingOpensTheServerScreenWithoutMarkers() {
        Launched.settings = InMemoryServerSettings(ServerRecord(ServerAddress(Scheme.Http, "nas.example.test", 8096)))
        launchApp()

        awaitFocused(ServerTags.FIELD)
        compose.onNodeWithTag(WelcomeTags.SCREEN).assertDoesNotExist()
        compose.onNode(hasText("Step", substring = true)).assertDoesNotExist()
    }

    @Test
    fun aRestoredSessionWithAChoiceOpensTheLiveScreenAndBackLeavesThroughTheGuide() {
        setUpEarlier()
        launchApp()

        awaitExists(LiveTags.NO_CHANNELS)
        assertEquals(0, count(ServerTags.FIELD))
        assertBackOpensTheGuideThenLeavesTheApp()
    }

    @Test
    fun channelManagementOpensFromTheGuideAndBackWalksOutOfIt() {
        setUpEarlier()
        launchApp()
        awaitExists(LiveTags.NO_CHANNELS)

        // Back opens the guide; with no channel on it Back opens the menu sheet, on its Channels row.
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitExists(GuideTags.EMPTY)
        press(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitExists(ChannelsTags.TITLE)

        // Back from the screen shows the guide again, with the sheet on its Channels row.
        press(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) { count(ChannelsTags.TITLE) == 0 }
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        assertFalse("the Back that closed the screen did not leave", compose.activity.isFinishing)

        // Nothing is playing on an empty lineup, so there is no playing cell to go back to, and Back in the sheet Back
        // opened leaves. (The playing-cell step is GuideMenuUiTest's.)
        assertBackLeavesTheApp()
    }

    @Test
    fun theMenuKeyOpensTheGuidesSheetAndBackClosesItWithoutLeaving() {
        setUpEarlier()
        launchApp()
        awaitExists(LiveTags.NO_CHANNELS)
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitExists(GuideTags.EMPTY)
        assertEquals("no sheet before Menu", 0, count(GuideTags.MENU_SHEET))

        press(KeyEvent.KEYCODE_MENU)
        awaitExists(GuideTags.MENU_SHEET)
        awaitSelected(GuideTags.CHANNELS_BUTTON)

        // Back closes a sheet the Menu key opened; it does not leave.
        press(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) { count(GuideTags.MENU_SHEET) == 0 }
        assertFalse("Back in a Menu-opened sheet did not leave", compose.activity.isFinishing)
        awaitExists(GuideTags.EMPTY)

        // Back from the guide opens the sheet, and Back again leaves.
        press(KeyEvent.KEYCODE_BACK)
        awaitExists(GuideTags.MENU_SHEET)
        assertBackLeavesTheApp()
    }

    @Test
    fun theSheetsExitRowLeavesTheApp() {
        setUpEarlier()
        launchApp()
        awaitExists(LiveTags.NO_CHANNELS)
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitExists(GuideTags.EMPTY)
        press(KeyEvent.KEYCODE_MENU)
        awaitSelected(GuideTags.CHANNELS_BUTTON)
        assertExitRowLeavesTheApp()
    }

    @Test
    fun librariesOpenFromTheGuidesSettings_selectTicksARow_andBackWalksOutOfIt() {
        setUpEarlier()
        // The server lists a second library, which the TV has not chosen yet.
        Launched.server.fake.librariesResult = ServerResult.Success(listOf(movies, shows))
        launchApp()
        awaitExists(LiveTags.NO_CHANNELS)

        // Back opens the guide and Back again opens the menu sheet; Down is Settings, and Select opens its sheet.
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitExists(GuideTags.EMPTY)
        press(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag(GuideTags.SETTINGS_BUTTON).assertIsSelected()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitExists(GuideTags.SETTINGS_LIBRARIES)

        // Past Screen fit, 4:3 picture frame, CRT look, Filler between shows, When changing channel, Even out
        // volume, Default version, Family Mode, its Cap row and Hours of operation (a debug build has Pro) is the
        // Libraries row; Select shows the Libraries screen over the guide.
        repeat(ROWS_TO_LIBRARIES) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        compose.onNodeWithTag(GuideTags.SETTINGS_LIBRARIES).assertIsSelected()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitExists(SettingsTags.row(shows.id))
        compose.waitUntil(TIMEOUT_MS) {
            compose.onAllNodes(hasTestTag(SettingsTags.row(shows.id)) and isOff()).fetchSemanticsNodes().isNotEmpty()
        }

        // The rows are in the server's order: Down reaches the second library, and Select ticks it.
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        awaitSelected(SettingsTags.row(shows.id))
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(TIMEOUT_MS) {
            compose.onAllNodes(hasTestTag(SettingsTags.row(shows.id)) and isOn()).fetchSemanticsNodes().isNotEmpty()
        }

        // Back from the screen shows the Settings sheet again, on Libraries.
        press(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) { count(SettingsTags.LIBRARIES) == 0 }
        compose.onNodeWithTag(GuideTags.SETTINGS_LIBRARIES).assertIsSelected()

        // Down is Update library (spec 26, Part 5): Select there starts a sync and leaves the sheet open, on the row.
        // The sync itself is RunnerSyncNowTest's; this does not wait for it.
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag(GuideTags.SETTINGS_SYNC_NOW).assertIsSelected()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithTag(GuideTags.SETTINGS_SYNC_NOW).assertIsSelected()

        // Down reaches Sign out (#336), past Lineup changes (#991) and the Pro row where the build has one (the GitHub
        // build's Support row; the Amazon stand-in has no store, so no row). Select asks first, over the sheet, with
        // the focus on Stay signed in, and Back stays.
        repeat(MAX_ROWS_TO_SIGN_OUT) {
            val there =
                compose
                    .onAllNodes(hasTestTag(GuideTags.SETTINGS_SIGN_OUT) and isSelected())
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            if (!there) press(KeyEvent.KEYCODE_DPAD_DOWN)
        }
        compose.onNodeWithTag(GuideTags.SETTINGS_SIGN_OUT).assertIsSelected()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitSelected(SettingsTags.SIGN_OUT_STAY)
        compose.onNodeWithTag(SettingsTags.SIGN_OUT_CONFIRM).assertIsNotSelected()
        press(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) { count(SettingsTags.SIGN_OUT) == 0 }
        compose.onNodeWithTag(GuideTags.SETTINGS_SIGN_OUT).assertIsSelected()

        // Back from the sheet closes it: the guide again, the menu sheet on its Settings row, and the app stays.
        press(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) { count(GuideTags.SETTINGS_LIBRARIES) == 0 }
        compose.onNodeWithTag(GuideTags.SETTINGS_BUTTON).assertIsSelected()
        assertFalse("the Backs that closed Libraries and Settings did not leave", compose.activity.isFinishing)
    }

    // Here no catalog sync ever completes, so no lineup is published and its access stays Loading (the builder's own
    // opening is the Channels screen's instrumented tests'): the press on New waits, and says so.
    @Test
    fun newChannelFromTheGuideWaitsForTheLineupAndBackWalksOut() {
        setUpEarlier()
        launchApp()
        awaitExists(LiveTags.NO_CHANNELS)
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        awaitExists(GuideTags.EMPTY)
        press(KeyEvent.KEYCODE_BACK)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitExists(ChannelsTags.TITLE)

        // With nothing playing the list starts on New channel; Select on it waits for the lineup and says so, well
        // before the wait gives up.
        awaitSelected(ChannelsTags.NEW_CHANNEL)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitShown(ChannelsTags.GETTING_READY)
        assertEquals("the builder did not open", 0, count(ChannelsTags.BUILDER_SOURCES_STEP))

        // Back leaves the Channels screen for the guide, the sheet still on Channels; the next Back leaves the app.
        press(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) { count(ChannelsTags.TITLE) == 0 }
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        assertFalse("the Back did not leave the app", compose.activity.isFinishing)
        assertBackLeavesTheApp()
    }

    @Test
    fun aRestoredSessionWithNoChoiceOpensTheLibraryPicker() {
        storeSession()
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()

        awaitFocused(LibrariesTags.row("movies"))
        assertEquals(listOf(session), Launched.server.fake.librariesCalls)
    }

    @Test
    fun signedOutOpensSignInWithTheUsernameFocusedAndNoLine() {
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()

        awaitFocused(SignInTags.USERNAME)
        compose.onNodeWithTag(SignInTags.NOTICE).assertDoesNotExist()
        compose.onNodeWithTag(ServerTags.FIELD).assertDoesNotExist()
        // Re-sign-in is not a first run: no step marker.
        compose.onNode(hasText("Step", substring = true)).assertDoesNotExist()
    }

    @Test
    fun aRejectedSessionOpensSignInWithOneLineSayingWhy() {
        storeSession()
        Launched.server.fake.resumeResult = ServerResult.Failure(MediaServerError.SessionExpired())
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()

        awaitFocused(SignInTags.USERNAME)
        compose.onNodeWithTag(SignInTags.NOTICE).assertExists()
        compose.onNodeWithText("The server no longer accepts this sign-in.").assertExists()
        assertTrue(Launched.store.snapshot().isEmpty())
    }

    @Test
    fun backFromSignInThatLaunchOpenedGoesUpToTheServerScreenNotOutOfTheApp() {
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()
        awaitFocused(SignInTags.USERNAME)

        press(KeyEvent.KEYCODE_BACK)

        awaitFocused(ServerTags.FIELD)
        // Never a blank form: the stored address is there to be changed.
        compose.onNodeWithTag(ServerTags.FIELD).assert(hasText(https.baseUrl))
    }

    @Test
    fun anUnavailableServerShowsTheErrorWithRetryAndRetryCarriesOnWhenItIsBack() {
        setUpEarlier()
        Launched.server.fake.resumeResult = ServerResult.Failure(MediaServerError.Timeout())
        launchApp()

        awaitFocused(LaunchTags.RETRY)
        compose.onNodeWithTag(ServerTags.FIELD).assertDoesNotExist()
        assertEquals(setOf(SessionRepository.SESSION_KEY), Launched.store.snapshot().keys)

        Launched.server.fake.resumeResult = ServerResult.Success(session)
        press(KeyEvent.KEYCODE_DPAD_CENTER, LaunchTags.RETRY)

        awaitExists(LiveTags.NO_CHANNELS)
    }

    @Test
    fun aChangedCertificateOpensTheTrustScreenAndTrustingItSignsInAgain() {
        storeSession()
        Launched.server.fake.resumeResult =
            ServerResult.Failure(MediaServerError.TlsCertificateChanged(certificate = selfSigned))
        Launched.settings = InMemoryServerSettings(ServerRecord(https, SpkiPin(ByteArray(SpkiPin.SIZE) { 1 })))
        launchApp()

        awaitFocused(TrustTags.DONT_TRUST)
        press(KeyEvent.KEYCODE_DPAD_RIGHT, TrustTags.DONT_TRUST)
        press(KeyEvent.KEYCODE_DPAD_CENTER, TrustTags.TRUST)

        awaitFocused(SignInTags.USERNAME)
        assertEquals(listOf(https.baseUrl to spki), Launched.server.fake.trustCalls)
        assertTrue("accepting a new certificate drops the session", Launched.store.snapshot().isEmpty())
        assertEquals(ServerRecord(https, spki), Launched.settings.current)
    }

    @Test
    fun dontTrustLeavesTheErrorWithRetryAndTheSessionAlone() {
        storeSession()
        Launched.server.fake.resumeResult =
            ServerResult.Failure(MediaServerError.TlsCertificateChanged(certificate = selfSigned))
        Launched.settings = InMemoryServerSettings(ServerRecord(https, spki))
        launchApp()

        press(KeyEvent.KEYCODE_BACK, TrustTags.DONT_TRUST)

        awaitFocused(LaunchTags.RETRY)
        assertTrue(
            Launched.server.fake.trustCalls
                .isEmpty(),
        )
        assertEquals(setOf(SessionRepository.SESSION_KEY), Launched.store.snapshot().keys)
    }

    @Test
    fun whileTheRestoreRunsOnlyProgressShowsAndOnboardingNeverFlashes() {
        setUpEarlier()
        val gate = CompletableDeferred<Unit>()
        Launched.server.resumeGate = gate
        launchApp()

        awaitExists(LaunchTags.PROGRESS)
        assertEquals(0, count(ServerTags.FIELD))
        assertEquals(0, count(SignInTags.USERNAME))

        gate.complete(Unit)
        awaitExists(LiveTags.NO_CHANNELS)
        assertEquals(0, count(ServerTags.FIELD))
    }

    // The end of onboarding

    @Test
    fun doneSavesTheChoiceOpensTheLiveScreenAndBackLeavesThroughTheGuide() {
        storeSession()
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()
        awaitFocused(LibrariesTags.row("movies"))
        press(KeyEvent.KEYCODE_DPAD_DOWN, LibrariesTags.row("movies"))
        press(KeyEvent.KEYCODE_DPAD_DOWN, LibrariesTags.COLLECTIONS)
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.DONE)

        // Done opens the first sync's screen, and the live screen follows when the sync ends (run as the worker would).
        // The library is empty, so no channel is on the air and Stan has nothing to cheer.
        awaitExists(FirstSyncTags.HEADLINE)
        runTheFirstSyncAsTheWorkerDoes(Launched.settings, Launched.store, Launched.server)
        awaitExists(LiveTags.NO_CHANNELS)
        assertEquals(0, count(FirstSyncTags.DONE))
        assertEquals(setOf(movies.id), Launched.settings.currentLibraries)
        assertBackOpensTheGuideThenLeavesTheApp()
    }

    @Test
    fun backFromThePickerShowsSignedInAsAndContinueReturnsToIt() {
        storeSession()
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()
        awaitFocused(LibrariesTags.row("movies"))

        press(KeyEvent.KEYCODE_BACK)

        awaitFocused(SignedInTags.CONTINUE)
        compose.onNodeWithTag(SignedInTags.HEADLINE).assert(hasText("Signed in to Home Server"))
        assertEquals("Back never signs out", setOf(SessionRepository.SESSION_KEY), Launched.store.snapshot().keys)

        press(KeyEvent.KEYCODE_DPAD_CENTER, SignedInTags.CONTINUE)

        awaitFocused(LibrariesTags.row("movies"))
    }

    @Test
    fun backFromSignedInReturnsToThePickerAndDoesNotLeaveTheApp() {
        storeSession()
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()
        awaitFocused(LibrariesTags.row("movies"))
        press(KeyEvent.KEYCODE_BACK)
        awaitFocused(SignedInTags.CONTINUE)

        press(KeyEvent.KEYCODE_BACK)

        awaitFocused(LibrariesTags.row("movies"))
        assertEquals(0, count(SignedInTags.SCREEN))
        assertFalse("Back popped to the picker; it did not leave", compose.activity.isFinishing)
        assertEquals("Back never signs out", setOf(SessionRepository.SESSION_KEY), Launched.store.snapshot().keys)
    }

    @Test
    fun switchUserSignsOutAndShowsTheSignInFormForTheSameServer() {
        storeSession()
        Launched.settings = InMemoryServerSettings(ServerRecord(https))
        launchApp()
        awaitFocused(LibrariesTags.row("movies"))
        press(KeyEvent.KEYCODE_BACK)
        press(KeyEvent.KEYCODE_DPAD_RIGHT, SignedInTags.CONTINUE)

        press(KeyEvent.KEYCODE_DPAD_CENTER, SignedInTags.SWITCH_USER)

        awaitFocused(SignInTags.USERNAME)
        assertTrue(Launched.store.snapshot().isEmpty())
        assertEquals(listOf(session), Launched.server.fake.revokeCalls)
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L

        // Down presses from Appearance to Libraries: Screen fit, 4:3 picture frame, CRT look, Filler between shows,
        // When changing channel, Even out volume, Default version, Family Mode, its Cap row, Hours of operation (there
        // with Pro, which a debug build has), then it.
        const val ROWS_TO_LIBRARIES = 11

        // Update library to Sign out: Lineup changes, and at most the one Pro row.
        const val MAX_ROWS_TO_SIGN_OUT = 3

        // Short of the Channels screen's ten-second wait for the lineup, so a note it shows is seen before it gives up.
        const val SHORT_WAIT_MS = 3_000L
        const val POLL_MS = 50L
        const val BACK_SETTLE_MS = 1_000L
        const val STEP_MS = 100L
        const val NAME_IN_MS = 2_600L
        const val REDUCED_DWELL_MS = 1_000L
        const val SHELL_LINES = 12
        const val APP_PACKAGE = "tv.stationbreak.app"
    }

    @Test
    fun changeServerOpensTheServerScreenWithTheStoredAddressAndKeepsTheSessionAndPin() {
        storeSession()
        Launched.server.fake.resumeResult = ServerResult.Failure(MediaServerError.Timeout())
        val pin = SpkiPin(ByteArray(SpkiPin.SIZE) { 2 })
        Launched.settings = choiceOf(ServerRecord(https, pin), setOf(movies.id), session.account())
        launchApp()
        awaitFocused(LaunchTags.RETRY)

        press(KeyEvent.KEYCODE_DPAD_RIGHT, LaunchTags.RETRY)
        press(KeyEvent.KEYCODE_DPAD_CENTER, LaunchTags.CHANGE_SERVER)

        awaitFocused(ServerTags.FIELD)
        compose.onNodeWithTag(ServerTags.FIELD).assert(hasText(https.baseUrl))
        compose.onNode(hasText("Step", substring = true)).assertDoesNotExist()
        assertEquals(setOf(SessionRepository.SESSION_KEY), Launched.store.snapshot().keys)
        assertEquals(ServerRecord(https, pin), Launched.settings.current)
    }
}

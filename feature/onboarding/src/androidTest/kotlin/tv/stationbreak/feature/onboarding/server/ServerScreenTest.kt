// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.server

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.printToString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.InMemoryServerSettings
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.model.CertificateEvidence
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.SpkiPin
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.onboarding.assertStepHeading
import tv.stationbreak.feature.onboarding.awaitFocusedForKeys
import tv.stationbreak.feature.onboarding.awaitWindowFocus
import tv.stationbreak.feature.onboarding.signin.SignedInHandOff
import tv.stationbreak.feature.onboarding.trust.CertificateTrust
import tv.stationbreak.feature.onboarding.trust.TrustTags
import tv.stationbreak.feature.onboarding.typeWhenReady

/** A [MediaServer] whose `discover` can be held open. */
private class GatedServer(
    val fake: FakeMediaServer = FakeMediaServer(),
) : MediaServer by fake {
    var gate: CompletableDeferred<ServerResult<ResolvedServer>>? = null

    override suspend fun discover(input: String): ServerResult<ResolvedServer> {
        val held = gate ?: return fake.discover(input)
        fake.discoverCalls += input
        return held.await()
    }
}

/**
 * The server screen's D-pad behaviour on the API 25 emulator, driven with real key events (the way a remote sends
 * them): default focus, focus order, where focus lands after each outcome, the cleartext dialog and Back.
 */
@RunWith(AndroidJUnit4::class)
class ServerScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val server = GatedServer()
    private val info = ServerInfo("Home Server", ServerId("srv1"), ServerVersion(12, 2, 0))
    private val https = ServerAddress(Scheme.Https, "jellyfin.example.test", 443)
    private val continued = mutableListOf<ConnectedServer>()
    private lateinit var viewModel: ServerViewModel

    private fun launch(
        showStep: Boolean = false,
        onSignInWithPlex: (() -> Unit)? = null,
        fontScale: Float = 1f,
    ) {
        val settings = InMemoryServerSettings()
        val sessions = SessionRepository(InMemorySecretStore(), server)
        val certificateTrust = CertificateTrust(server, settings, sessions)
        viewModel = ServerViewModel(server, ServerHandOff(), SignedInHandOff(), settings, certificateTrust, sessions)
        compose.setContent {
            StationBreakTheme {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    val state by viewModel.state.collectAsState()
                    ServerScreen(
                        state = state,
                        onInputChange = viewModel::onInputChange,
                        onTest = viewModel::onTest,
                        onCancel = viewModel::onCancel,
                        onEditAddress = viewModel::onEditAddress,
                        onConfirmCleartext = viewModel::onConfirmCleartext,
                        onDismissCleartext = viewModel::onDismissCleartext,
                        onTrustCertificate = viewModel::onTrustCertificate,
                        onDontTrust = viewModel::onDontTrust,
                        onContinue = { continued += it },
                        showStep = showStep,
                        onSignInWithPlex = onSignInWithPlex,
                    )
                }
            }
        }
        compose.waitForIdle()
        // The field takes focus from an effect after the first frame, and `waitForIdle` does not wait for it. A key
        // sent before it lands moves focus from nowhere to the first focusable, so a test's first Down and Select
        // act on the wrong control (#385: the blank address test once failed with an empty message).
        awaitFocused(ServerTags.FIELD)
    }

    private fun press(keyCode: Int) {
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
        compose.waitForIdle()
    }

    /**
     * A key for [expectedFocus]: wait until it is focused in a window that has input focus. Needed whenever a dialog
     * opens or closes, since a dialog is a window of its own.
     */
    private fun press(
        keyCode: Int,
        expectedFocus: String,
    ) {
        awaitFocused(expectedFocus)
        press(keyCode)
    }

    private fun typeAndTest(text: String = "jellyfin.example.test") {
        compose.runOnIdle { viewModel.onInputChange(text) }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
    }

    private fun found(address: ServerAddress = https) = ServerResult.Success(ResolvedServer(address, info))

    @Test
    fun noSignInWithPlexButtonWhenPlexIsOff() {
        launch()
        compose.onNodeWithTag(ServerTags.SIGN_IN_WITH_PLEX).assertDoesNotExist()
    }

    @Test
    fun signInWithPlexIsOfferedAndSelectOpensIt() {
        var opened = 0
        launch(onSignInWithPlex = { opened++ })

        compose.onNodeWithTag(ServerTags.SIGN_IN_WITH_PLEX).assertExists()
        // Field, Test, then Sign in with Plex beside it.
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_DPAD_CENTER)

        assertEquals(1, opened)
    }

    // #1624: Test has found a Jellyfin or Emby server, so Plex is not offered; another address brings it back.
    @Test
    fun signInWithPlexIsHiddenOnceTestFoundAServerAndBackAfterTheAddressChanges() {
        server.fake.discoverResult = found()
        launch(onSignInWithPlex = {})
        typeAndTest()

        compose.onNodeWithTag(ServerTags.CONTINUE).assertIsFocused()
        compose.onNodeWithTag(ServerTags.SIGN_IN_WITH_PLEX).assertDoesNotExist()

        compose.runOnIdle { viewModel.onInputChange("other.example.test") }
        compose.waitForIdle()
        compose.onNodeWithTag(ServerTags.SIGN_IN_WITH_PLEX).assertExists()
    }

    // Only a found server hides it: while Test is still running, or after it failed, Plex is still the way in.
    @Test
    fun signInWithPlexStaysWhileTestIsRunningAndAfterItFailed() {
        server.gate = CompletableDeferred()
        launch(onSignInWithPlex = {})
        typeAndTest()
        compose.onNodeWithTag(ServerTags.SIGN_IN_WITH_PLEX).assertExists()

        server.gate = null
        server.fake.discoverResult = ServerResult.Failure(MediaServerError.Timeout())
        compose.runOnIdle {
            viewModel.onCancel()
            viewModel.onTest()
        }
        compose.waitForIdle()
        assertTrue(viewModel.state.value.phase is ServerPhase.Failed)
        compose.onNodeWithTag(ServerTags.SIGN_IN_WITH_PLEX).assertExists()
    }

    @Test
    fun withPlexOfferedDownFromTheFieldStillLandsOnTestAndRightReachesPlex() {
        launch(onSignInWithPlex = {})

        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag(ServerTags.TEST).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag(ServerTags.SIGN_IN_WITH_PLEX).assertIsFocused()
    }

    // #1605: Test, Sign in with Plex and an error with its action are all showing; the headline is not pushed off.
    private fun headline() = compose.onNode(hasText("Connect to your", substring = true))

    private fun withPlexAndAnError(fontScale: Float) {
        server.fake.discoverResult = ServerResult.Failure(MediaServerError.NotAMediaServer())
        launch(onSignInWithPlex = {}, fontScale = fontScale)
        typeAndTest()
        compose.onNodeWithTag(ServerTags.ERROR_PANEL).assertExists()
    }

    @Test
    fun theHeadlineIsFullyVisibleWithPlexAndAnErrorShowing() {
        withPlexAndAnError(fontScale = 1f)

        headline().assertIsDisplayed()
        assertTrue(headline().getBoundsInRoot().top >= 0.dp)
        compose.onNodeWithTag(ServerTags.EDIT_ADDRESS).assertIsDisplayed()
    }

    @Test
    fun atALargeFontTheFocusedActionIsVisibleAndTheHeadlineIsNeverCutInHalf() {
        withPlexAndAnError(fontScale = 1.3f)

        compose.onNodeWithTag(ServerTags.EDIT_ADDRESS).assertIsDisplayed()
        // The page may scroll to keep the focused action in view (the issue's allowed outcome), but never leaves the
        // headline cut in half at the top edge.
        val bounds = headline().getBoundsInRoot()
        assertTrue("whole or scrolled clear away, not straddling the top", bounds.top >= 0.dp || bounds.bottom <= 0.dp)
    }

    @Test
    fun theFieldHasFocusAtLaunch() {
        launch()
        compose.onNodeWithTag(ServerTags.FIELD).assertIsFocused()
    }

    @Test
    fun theAddressStartsEmptyWithAnExampleHint() {
        launch()
        compose.onNodeWithTag(ServerTags.FIELD).assert(hasText("For example, 192.168.1.20:8096 or media.example.com"))
    }

    @Test
    fun theHelpLineSaysWhichAddressToUse() {
        launch()
        compose.onNodeWithText("Use the address you open Jellyfin with in a web browser.").assertExists()
    }

    @Test
    fun inTheWelcomeFlowStepOneIsSpokenAsPartOfTheHeadlineAndIsNotAFocusStop() {
        launch(showStep = true)
        compose.assertStepHeading("Step 1 of 3", "Connect to your Jellyfin server")
        compose.onNodeWithTag(ServerTags.FIELD).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_UP)
        compose.onNodeWithTag(ServerTags.FIELD).assertIsFocused()
    }

    @Test
    fun outsideTheWelcomeFlowThereIsNoStepMarker() {
        launch()
        compose.onNodeWithText("Step 1 of 3").assertDoesNotExist()
        compose.onNodeWithText("Connect to your Jellyfin server").assertExists()
    }

    @Test
    fun theFieldIsNamedForAScreenReader() {
        launch()
        compose.onNodeWithTag(ServerTags.FIELD).assert(hasContentDescription("Server address"))
    }

    @Test
    fun theTestingLineAndAnErrorPanelAreLiveRegions() {
        val gate = CompletableDeferred<ServerResult<ResolvedServer>>()
        server.gate = gate
        launch()
        typeAndTest()
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        compose.onNodeWithTag(ServerTags.TESTING).assert(polite)
        gate.complete(ServerResult.Failure(MediaServerError.Timeout()))
        compose.waitForIdle()
        compose.onNodeWithTag(ServerTags.ERROR_PANEL).assert(polite)
    }

    @Test
    fun theTestingLineIsSpokenOnceNotTwice() {
        val gate = CompletableDeferred<ServerResult<ResolvedServer>>()
        server.gate = gate
        launch()
        typeAndTest()
        // Past the spinner's delay, so the spinner is on screen beside the text.
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onAllNodes(hasText("Testing…") or hasContentDescription("Testing the connection")).assertCountEquals(1)
        compose.onAllNodes(hasContentDescription("Testing the connection")).assertCountEquals(0)
        gate.complete(ServerResult.Failure(MediaServerError.Timeout()))
    }

    @Test
    fun downFromTheFieldMovesToTestAndUpComesBack() {
        launch()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag(ServerTags.TEST).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_UP)
        compose.onNodeWithTag(ServerTags.FIELD).assertIsFocused()
    }

    @Test
    fun goOnTheKeyboardRunsTestWithTheTypedAddress() {
        launch()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithTag(ServerTags.FIELD_INPUT).assert(hasImeAction(ImeAction.Go))
        // performTextInput stands in for a remote app's phone keyboard committing text.
        compose.typeWhenReady(ServerTags.FIELD_INPUT, "jellyfin.example.test")
        assertEquals("jellyfin.example.test", viewModel.state.value.input)
        compose.onNodeWithTag(ServerTags.FIELD_INPUT).performImeAction()
        compose.waitForIdle()
        assertEquals(listOf("jellyfin.example.test"), server.fake.discoverCalls)
    }

    @Test
    fun theTipIsPlainTextBelowTheHelpLine() {
        launch()
        compose.onNodeWithTag(ServerTags.TIP).assert(hasText("Tip: you can type with your phone", substring = true))
        compose.onNodeWithTag(ServerTags.TIP).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.RequestFocus))
    }

    @Test
    fun testingMovesFocusToCancelAndCancelWorks() {
        server.gate = CompletableDeferred()
        launch()
        typeAndTest()
        compose.onNodeWithTag(ServerTags.CANCEL).assertIsFocused()
        compose.onNodeWithTag(ServerTags.TEST).assertIsNotEnabled()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithTag(ServerTags.TEST).assertIsFocused()
        assertEquals(ServerPhase.Idle, viewModel.state.value.phase)
    }

    @Test
    fun aSuccessfulTestMovesFocusToContinueAndShowsNameAndVersion() {
        server.fake.discoverResult = found()
        launch()
        typeAndTest()
        compose.onNodeWithTag(ServerTags.CONTINUE).assertIsFocused()
        compose.onNodeWithText("Found Home Server").assertExists()
        compose.onNodeWithText("Jellyfin version 12.2.0").assertExists()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals(1, continued.size)
        assertEquals(https, continued.single().server.address)
    }

    @Test
    fun aNetworkErrorMovesFocusToRetryAndEditAddressIsOnePressAway() {
        server.fake.discoverResult = ServerResult.Failure(MediaServerError.Timeout(listOf("SocketTimeoutException")))
        launch()
        typeAndTest()
        compose.onNodeWithTag(ServerTags.RETRY).assertIsFocused()
        compose.onNodeWithText("Timed out (SocketTimeoutException)").assertExists()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag(ServerTags.EDIT_ADDRESS).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithTag(ServerTags.FIELD).assertIsFocused()
        assertEquals(ServerPhase.Idle, viewModel.state.value.phase)
    }

    @Test
    fun aNotUsableErrorNamesTheVersionAndOffersOneAction() {
        server.fake.discoverResult =
            ServerResult.Failure(MediaServerError.UnsupportedVersion(ServerVersion(10, 11, 8), 12))
        launch()
        typeAndTest()
        compose.onNodeWithTag(ServerTags.EDIT_ADDRESS).assertIsFocused()
        compose
            .onNodeWithText(
                "This Jellyfin server is version 10.11.8. StationBreak needs 12.0 or newer, " +
                    "so the server needs updating.",
            ).assertExists()
        compose.onNodeWithTag(ServerTags.RETRY).assertDoesNotExist()
    }

    @Test
    fun aBlankAddressShowsUnderTheFieldAndSendsNothing() =
        withTreeOnFailure {
            launch()
            // Down moves from the field only once it has focus, and Select hits the Test button only once Down has
            // landed there; without these waits either key can act on the wrong node (#385).
            press(KeyEvent.KEYCODE_DPAD_DOWN, ServerTags.FIELD)
            press(KeyEvent.KEYCODE_DPAD_CENTER, ServerTags.TEST)
            compose.onNodeWithTag(ServerTags.FIELD_ERROR).assertExists()
            compose.onNodeWithText("Type your server", substring = true).assertExists()
            awaitFocused(ServerTags.FIELD)
            assertTrue(server.fake.discoverCalls.isEmpty())
        }

    /**
     * Runs [block]; when it fails, rethrows with the screen's semantics tree (focus included) and how many addresses
     * were sent, because this test once failed with an empty message (#385) and left nothing to go on.
     */
    private fun withTreeOnFailure(block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            val tree = runCatching { compose.onRoot(useUnmergedTree = true).printToString() }.getOrDefault("no tree")
            throw AssertionError(
                "${e.message ?: e::class.java.name}\ndiscover calls: ${server.fake.discoverCalls.size}\n$tree",
                e,
            )
        }
    }

    @Test
    fun aFieldErrorIsALiveRegionAndTheFieldItselfSaysIt() {
        launch()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        compose.onNodeWithTag(ServerTags.FIELD_ERROR).assert(polite)
        compose.onNodeWithTag(ServerTags.FIELD).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
    }

    @Test
    fun testingABlankFieldAgainBringsFocusBackToTheField() {
        launch()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithTag(ServerTags.FIELD).assertIsFocused()
        // The second press produces the same state, so only the click itself can move focus.
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag(ServerTags.TEST).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.onNodeWithTag(ServerTags.FIELD).assertIsFocused()
        assertTrue(server.fake.discoverCalls.isEmpty())
    }

    @Test
    fun continueHandsTheConnectedServerToTheCaller() {
        // Continue goes nowhere yet (task 2.0 adds sign-in); this pins what it hands over.
        server.fake.discoverResult = found()
        launch()
        typeAndTest()
        compose.onNodeWithTag(ServerTags.CONTINUE).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals(listOf(ConnectedServer(ResolvedServer(https, info), acknowledgement = null)), continued)
    }

    @Test
    fun theCleartextDialogFocusesCancelAndBackCancels() {
        server.fake.discoverResult = found(ServerAddress(Scheme.Http, "jellyfin.example.test", 80))
        launch()
        typeAndTest("http://jellyfin.example.test")
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertIsFocused()
        press(KeyEvent.KEYCODE_BACK, ServerTags.CLEARTEXT_CANCEL)
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertDoesNotExist()
        assertEquals(ServerPhase.Idle, viewModel.state.value.phase)
        assertTrue(continued.isEmpty())
    }

    @Test
    fun theCleartextDialogFocusesCancelWhenItOpensOverTheTestingScreen() {
        // The device path: Test takes time, focus sits on the screen's own Cancel while it runs, and the dialog then
        // opens on top of it. Dialog focus must not be left to the focus search from that spot.
        val gate = CompletableDeferred<ServerResult<ResolvedServer>>()
        server.gate = gate
        launch()
        typeAndTest("http://jellyfin.example.test")
        compose.onNodeWithTag(ServerTags.CANCEL).assertIsFocused()
        gate.complete(found(ServerAddress(Scheme.Http, "jellyfin.example.test", 80)))
        compose.waitForIdle()
        Thread.sleep(SETTLE_MILLIS)
        compose.waitForIdle()
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertIsFocused()
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CONFIRM).assertIsNotFocused()
    }

    @Test
    fun theCleartextDialogKeepsFocusOnCancelOnceItHasSettled() {
        // The first frame can be right while the dialog window is still gaining focus; wait it out, then look again.
        server.fake.discoverResult = found(ServerAddress(Scheme.Http, "jellyfin.example.test", 80))
        launch()
        typeAndTest("http://jellyfin.example.test")
        Thread.sleep(SETTLE_MILLIS)
        compose.waitForIdle()
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertIsFocused()
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CONFIRM).assertIsNotFocused()
        // One press right reaches Connect anyway and one left comes back: Cancel really is the left-most stop.
        press(KeyEvent.KEYCODE_DPAD_RIGHT, ServerTags.CLEARTEXT_CANCEL)
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CONFIRM).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_LEFT, ServerTags.CLEARTEXT_CONFIRM)
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertIsFocused()
    }

    @Test
    fun theCleartextDialogFocusesCancelEachTimeItOpens() {
        // Cancel, then Test again from the Test button the dialog took focus from: every opening starts on Cancel.
        server.fake.discoverResult = found(ServerAddress(Scheme.Http, "jellyfin.example.test", 80))
        launch()
        typeAndTest("http://jellyfin.example.test")
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertIsFocused()
        press(KeyEvent.KEYCODE_BACK, ServerTags.CLEARTEXT_CANCEL)
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertDoesNotExist()
        repeat(2) {
            // Closing the dialog puts focus back on Test, in the screen's window: wait for it there first.
            press(KeyEvent.KEYCODE_DPAD_DOWN, ServerTags.TEST)
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            Thread.sleep(SETTLE_MILLIS)
            compose.waitForIdle()
            compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertIsFocused()
            press(KeyEvent.KEYCODE_BACK, ServerTags.CLEARTEXT_CANCEL)
        }
    }

    @Test
    fun theFallbackCleartextDialogHasItsOwnWording() {
        server.fake.discoverResult = found(ServerAddress(Scheme.Http, "192.0.2.10", 8096, viaFallback = true))
        launch()
        typeAndTest("192.0.2.10:8096")
        compose.onNodeWithText("so it tried http", substring = true).assertExists()
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CANCEL).assertIsFocused()
    }

    @Test
    fun confirmingCleartextShowsContinue() {
        server.fake.discoverResult = found(ServerAddress(Scheme.Http, "jellyfin.example.test", 80))
        launch()
        typeAndTest("http://jellyfin.example.test")
        press(KeyEvent.KEYCODE_DPAD_RIGHT, ServerTags.CLEARTEXT_CANCEL)
        compose.onNodeWithTag(ServerTags.CLEARTEXT_CONFIRM).assertIsFocused()
        press(KeyEvent.KEYCODE_DPAD_CENTER, ServerTags.CLEARTEXT_CONFIRM)
        compose.onNodeWithTag(ServerTags.CONTINUE).assertIsFocused()
        compose.onNodeWithTag(ServerTags.NOT_ENCRYPTED).assertExists()
        compose.onNodeWithText("Not encrypted (http)").assertExists()
    }

    @Test
    fun aPlainSuccessDoesNotSayNotEncrypted() {
        server.fake.discoverResult = found()
        launch()
        typeAndTest()
        compose.onNodeWithTag(ServerTags.NOT_ENCRYPTED).assertDoesNotExist()
    }

    // --- the trust screen inside the server screen (spec 05, Unit 3) ---

    private val spki = SpkiPin(ByteArray(SpkiPin.SIZE) { (it + 1).toByte() })
    private val selfSigned =
        CertificateEvidence(spki, selfSigned = true, notBeforeMillis = 1_700_000L, notAfterMillis = 1_800_000L)

    private fun untrusted(certificate: CertificateEvidence = selfSigned) =
        ServerResult.Failure(MediaServerError.TlsUntrusted(certificate = certificate))

    /** The trust screen is a window of its own and a cold emulator is slow to focus it: wait before each key. */
    private fun awaitFocused(tag: String) {
        compose.awaitFocusedForKeys(tag, FOCUS_TIMEOUT_MS)
    }

    @Test
    fun aSelfSignedCertificateOpensTheTrustScreenWithDontTrustFocused() {
        server.fake.discoverResult = untrusted()
        launch()
        typeAndTest()
        awaitFocused(TrustTags.DONT_TRUST)
        compose.onNodeWithTag(TrustTags.SCREEN).assertExists()
        compose.onNodeWithTag(TrustTags.SERVER_ADDRESS).assert(hasText("Server: jellyfin.example.test"))
        assertTrue(server.fake.trustCalls.isEmpty())
    }

    @Test
    fun dontTrustShowsTheNotConnectedNoticeWithTheAddressKeptAndTestFocused() {
        server.fake.discoverResult = untrusted()
        launch()
        typeAndTest()
        awaitFocused(TrustTags.DONT_TRUST)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitFocused(ServerTags.TEST)
        compose.onNodeWithTag(TrustTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithTag(ServerTags.NOT_TRUSTED).assertExists()
        compose.onNodeWithText("Not connected. You didn’t trust this server’s certificate.").assertExists()
        assertEquals("jellyfin.example.test", viewModel.state.value.input)
        assertEquals(ServerPhase.NotTrusted, viewModel.state.value.phase)
        assertTrue(server.fake.trustCalls.isEmpty())
    }

    @Test
    fun theNotConnectedNoticeIsGoneAfterTheNextEditOrTest() {
        server.fake.discoverResult = untrusted()
        launch()
        typeAndTest()
        awaitFocused(TrustTags.DONT_TRUST)
        press(KeyEvent.KEYCODE_BACK)
        awaitFocused(ServerTags.TEST)
        compose.onNodeWithTag(ServerTags.NOT_TRUSTED).assertExists()
        compose.runOnIdle { viewModel.onInputChange("jellyfin.example.test:8921") }
        compose.onNodeWithTag(ServerTags.NOT_TRUSTED).assertDoesNotExist()
    }

    @Test
    fun backOnTheTrustScreenIsDontTrust() {
        server.fake.discoverResult = untrusted()
        launch()
        typeAndTest()
        awaitFocused(TrustTags.DONT_TRUST)
        press(KeyEvent.KEYCODE_BACK)
        awaitFocused(ServerTags.TEST)
        compose.onNodeWithTag(TrustTags.SCREEN).assertDoesNotExist()
        assertEquals(ServerPhase.NotTrusted, viewModel.state.value.phase)
        assertTrue(server.fake.trustCalls.isEmpty())
    }

    @Test
    fun trustingPinsTheCapturedSpkiAndLandsOnContinue() {
        server.fake.discoverResult = untrusted()
        server.fake.trustResult = found()
        launch()
        typeAndTest()
        awaitFocused(TrustTags.DONT_TRUST)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        awaitFocused(TrustTags.TRUST)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitFocused(ServerTags.CONTINUE)
        assertEquals(listOf("jellyfin.example.test" to spki), server.fake.trustCalls)
        compose.onNodeWithTag(TrustTags.SCREEN).assertDoesNotExist()
    }

    @Test
    fun aCaChainedCertificateIsADeadEndWithNoTrustScreen() {
        server.fake.discoverResult = untrusted(selfSigned.copy(selfSigned = false))
        launch()
        typeAndTest()
        compose.onNodeWithTag(TrustTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithTag(ServerTags.ERROR_PANEL).assertExists()
        compose.onNodeWithTag(ServerTags.EDIT_ADDRESS).assertIsFocused()
    }

    @Test
    fun aHandshakeFailureHasNoTrustOption() {
        server.fake.discoverResult = ServerResult.Failure(MediaServerError.TlsHandshakeFailed())
        launch()
        typeAndTest()
        compose.onNodeWithTag(TrustTags.SCREEN).assertDoesNotExist()
        compose.onNodeWithTag(ServerTags.ERROR_PANEL).assertExists()
    }

    @Test
    fun backFromTheRootScreenExitsTheApp() {
        launch()
        press(KeyEvent.KEYCODE_BACK)
        // The activity may already be destroyed by the time we look, so ask the scenario, not the activity.
        val scenario = compose.activityRule.scenario
        val deadline = System.currentTimeMillis() + 5_000
        while (scenario.state != Lifecycle.State.DESTROYED && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
        }
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    private companion object {
        const val FOCUS_TIMEOUT_MS = 10_000L
        const val SETTLE_MILLIS = 1_000L
    }
}

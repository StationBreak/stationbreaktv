// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.libraries

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemoryLibrarySetup
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.InMemoryServerSettings
import tv.stationbreak.core.domain.ServerRecord
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.lineup.FakeCollectionsAtSetup
import tv.stationbreak.core.domain.lineup.FakeHouseholdSetting
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.onboarding.assertStepHeading
import tv.stationbreak.feature.onboarding.awaitFocusedForKeys
import tv.stationbreak.feature.onboarding.signin.SignInResult
import tv.stationbreak.feature.onboarding.signin.SignedInHandOff

/**
 * The library picker's D-pad behaviour on the API 25 emulator, driven with real key events (spec 05, Unit 4): the
 * first row has default focus, Select toggles a row, Done is reached by Down from the last row and is off with a
 * visible reason when nothing is ticked, and Retry has focus after a zero-library answer or a failed Done. Every key
 * waits for the node that should have focus, because a cold emulator lags (and a click would enter touch mode).
 */
private const val LONG_LIST = 40

@RunWith(AndroidJUnit4::class)
@Suppress("TooManyFunctions") // One function per behaviour.
class LibrariesScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val server = FakeMediaServer()
    private val handOff = SignedInHandOff()
    private val https = ServerAddress(Scheme.Https, "jellyfin.example.test", 443)
    private val settings = InMemoryServerSettings(ServerRecord(https))
    private val household = FakeHouseholdSetting()
    private val atSetup = FakeCollectionsAtSetup()
    private val info = ServerInfo("Home Server", ServerId("srv1"), ServerVersion(12, 2, 0))
    private val session = Session(UserId("user1"), AccessToken("dummy-token-0001"), info, https, null, false)

    private val movies = Library(ItemId("movies"), "Movies", LibraryKind.Movies)
    private val shows = Library(ItemId("shows"), "TV Shows", LibraryKind.TvShows)
    private val home = Library(ItemId("home"), "Home Videos", LibraryKind.HomeVideos)
    private val musicVideos = Library(ItemId("mv"), "Music Videos", LibraryKind.MusicVideos)

    private var backs = 0
    private var finished = 0
    private var lost = 0
    private var missing = 0

    private fun launch(
        libraries: List<Library> = listOf(movies, shows, home, musicVideos),
        showStep: Boolean = false,
    ) {
        server.librariesResult = ServerResult.Success(libraries)
        handOff.put(SignInResult(session, persisted = true, username = "sam"))
        val viewModel =
            LibrariesViewModel(
                server,
                SessionRepository(InMemorySecretStore(), server),
                settings,
                InMemoryLibrarySetup(settings),
                household,
                atSetup,
                handOff,
            )
        compose.setContent {
            StationBreakTheme {
                LibrariesRoot(
                    viewModel = viewModel,
                    onBack = { backs++ },
                    onDone = { finished++ },
                    onSessionLost = { lost++ },
                    onMissingSession = { missing++ },
                    showStep = showStep,
                )
            }
        }
        compose.waitForIdle()
    }

    private fun awaitFocused(tag: String) {
        compose.awaitFocusedForKeys(tag, FOCUS_TIMEOUT_MS)
    }

    /** A key goes to the node that should have focus by then, never to whatever focus has reached so far. */
    private fun press(
        keyCode: Int,
        expectedFocus: String,
    ) {
        awaitFocused(expectedFocus)
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
        compose.waitForIdle()
    }

    private fun row(library: Library) = LibrariesTags.row(library.id.value)

    /** Down from the first row to the collections switch. */
    private fun goToCollections() {
        press(KeyEvent.KEYCODE_DPAD_DOWN, row(movies))
        press(KeyEvent.KEYCODE_DPAD_DOWN, row(shows))
        press(KeyEvent.KEYCODE_DPAD_DOWN, row(home))
        press(KeyEvent.KEYCODE_DPAD_DOWN, row(musicVideos))
    }

    /** Down from the first row to Done, through the switch. */
    private fun goToDone() {
        goToCollections()
        press(KeyEvent.KEYCODE_DPAD_DOWN, LibrariesTags.COLLECTIONS)
    }

    @Test
    fun inTheWelcomeFlowStepThreeIsSpokenAsPartOfTheHeadlineAndIsNotAFocusStop() {
        launch(showStep = true)
        compose.assertStepHeading("Step 3 of 3", "Choose your libraries")
        awaitFocused(row(movies))
        press(KeyEvent.KEYCODE_DPAD_UP, row(movies))
        awaitFocused(row(movies))
    }

    @Test
    fun outsideTheWelcomeFlowThereIsNoStepMarker() {
        launch()
        compose.onAllNodesWithText("Step 3 of 3").assertCountEquals(0)
    }

    @Test
    fun aLineAboveContinueSaysWhatHappensNext() {
        launch()
        compose.onNodeWithText("Next, StationBreak builds your channels. This can take a few minutes.").assertExists()
        compose.onNodeWithText("Continue").assertExists()
        compose.onAllNodesWithText("Done").assertCountEquals(0)
    }

    @Test
    fun continueAndTheCollectionsSwitchStayOnScreenWhateverTheListLength() {
        launch(libraries = List(LONG_LIST) { Library(ItemId("lib$it"), "Library $it", LibraryKind.Movies) })
        compose.onNodeWithTag(LibrariesTags.DONE).assertIsDisplayed()
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS).assertIsDisplayed()
    }

    @Test
    fun theFirstRowHasDefaultFocus() {
        launch()
        awaitFocused(row(movies))
    }

    @Test
    fun everyRowStartsTickedExceptHomeVideos() {
        launch()
        awaitFocused(row(movies))
        compose.onNodeWithTag(row(movies)).assertIsOn()
        compose.onNodeWithTag(row(shows)).assertIsOn()
        compose.onNodeWithTag(row(home)).assertIsOff()
        compose.onNodeWithTag(row(musicVideos)).assertIsOn()
    }

    @Test
    fun selectTogglesTheFocusedRowBothWays() {
        launch()
        press(KeyEvent.KEYCODE_DPAD_CENTER, row(movies))
        compose.onNodeWithTag(row(movies)).assertIsOff()
        press(KeyEvent.KEYCODE_DPAD_CENTER, row(movies))
        compose.onNodeWithTag(row(movies)).assertIsOn()
        assertEquals(0, finished)
    }

    @Test
    fun downFromTheLastRowReachesDoneAndUpComesBack() {
        launch()
        goToDone()
        awaitFocused(LibrariesTags.DONE)
        compose.onNodeWithTag(LibrariesTags.DONE).assertIsEnabled()
        press(KeyEvent.KEYCODE_DPAD_UP, LibrariesTags.DONE)
        press(KeyEvent.KEYCODE_DPAD_UP, LibrariesTags.COLLECTIONS)
        awaitFocused(row(musicVideos))
    }

    @Test
    fun theCollectionsSwitchIsOneNodeWithItsStateAndItsTextMerged() {
        launch()
        awaitFocused(row(movies))
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS).assertIsOn()
        val config = compose.onNodeWithTag(LibrariesTags.COLLECTIONS).fetchSemanticsNode().config
        assertEquals(Role.Switch, config[SemanticsProperties.Role])
        compose.onAllNodesWithText("Use my collections", useUnmergedTree = false).assertCountEquals(1)
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS).assertTextContains("Use my collections", substring = true)
        compose
            .onNodeWithTag(LibrariesTags.COLLECTIONS)
            .assertTextContains("Turns your server's collections into channels", substring = true)
    }

    @Test
    fun selectTogglesTheCollectionsSwitchAndFocusOrderIsRowsSwitchContinue() {
        launch()
        goToDone()
        press(KeyEvent.KEYCODE_DPAD_UP, LibrariesTags.DONE)
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.COLLECTIONS)
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS).assertIsOff()
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.COLLECTIONS)
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS).assertIsOn()
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS).assertIsFocused()
    }

    @Test
    fun aReturningAccountWithTheSettingOffStartsOff() {
        household.flag.value = false
        launch()
        awaitFocused(row(movies))
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS).assertIsOff()
    }

    @Test
    fun tomorrowShowsOnlyWhenTheLineupIsFinalisedAndTheSwitchChanged() {
        atSetup.finalised.value = true
        launch()
        goToCollections()
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS_TOMORROW).assertDoesNotExist()
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.COLLECTIONS)
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS_TOMORROW).assertExists()
        compose.onNodeWithText("Takes effect tomorrow.").assertExists()
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.COLLECTIONS)
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS_TOMORROW).assertDoesNotExist()
    }

    @Test
    fun tomorrowNeverShowsForANewAccount() {
        launch()
        goToCollections()
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.COLLECTIONS)
        compose.onNodeWithTag(LibrariesTags.COLLECTIONS_TOMORROW).assertDoesNotExist()
    }

    @Test
    fun doneSavesTheTickedLibrariesAndFinishes() {
        launch()
        goToDone()
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.DONE)
        compose.waitUntil(FOCUS_TIMEOUT_MS) { finished == 1 }
        assertEquals(setOf(movies.id, shows.id, musicVideos.id), settings.currentLibraries)
    }

    @Test
    fun anEmptySelectionTurnsDoneOffAndSaysWhy() {
        launch()
        press(KeyEvent.KEYCODE_DPAD_CENTER, row(movies))
        press(KeyEvent.KEYCODE_DPAD_DOWN, row(movies))
        press(KeyEvent.KEYCODE_DPAD_CENTER, row(shows))
        press(KeyEvent.KEYCODE_DPAD_DOWN, row(shows))
        press(KeyEvent.KEYCODE_DPAD_DOWN, row(home))
        press(KeyEvent.KEYCODE_DPAD_CENTER, row(musicVideos))

        compose.onNodeWithTag(LibrariesTags.REASON).assertExists()
        compose.onNodeWithTag(LibrariesTags.DONE).assertIsNotEnabled()
        assertTrue(settings.savedSelections.isEmpty())
    }

    @Test
    fun theReasonIsNotThereWhileSomethingIsTicked() {
        launch()
        awaitFocused(row(movies))
        compose.onNodeWithTag(LibrariesTags.REASON).assertDoesNotExist()
    }

    @Test
    fun aServerWithNoLibrariesSaysSoAndRetryHasFocus() {
        launch(libraries = emptyList())
        awaitFocused(LibrariesTags.RETRY)
        compose.onNodeWithTag(LibrariesTags.ERROR_PANEL).assertExists()
        compose.onNodeWithTag(LibrariesTags.LIST).assertDoesNotExist()

        server.librariesResult = ServerResult.Success(listOf(movies))
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.RETRY)
        awaitFocused(row(movies))
    }

    @Test
    fun aFailedDoneKeepsTheChoiceAndFocusStaysOnDoneWhichIsTheRetry() {
        launch()
        settings.failSave = true
        goToDone()
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.DONE)
        compose.waitUntil(FOCUS_TIMEOUT_MS) {
            runCatching { compose.onNodeWithTag(LibrariesTags.ERROR_PANEL).assertExists() }.isSuccess
        }
        awaitFocused(LibrariesTags.DONE)
        // No second button: the message points at Done, which is right below it and still on.
        compose.onNodeWithTag(LibrariesTags.RETRY).assertDoesNotExist()
        compose.onNodeWithTag(LibrariesTags.DONE).assertIsEnabled()
        compose.onNodeWithTag(row(movies)).assertIsOn()
        assertEquals(0, finished)

        settings.failSave = false
        press(KeyEvent.KEYCODE_DPAD_CENTER, LibrariesTags.DONE)
        compose.waitUntil(FOCUS_TIMEOUT_MS) { finished == 1 }
    }

    @Test
    fun aLibraryNamedAfterItsKindShowsTheNameOnceAndAnotherShowsBoth() {
        val concerts = Library(ItemId("concerts"), "Concerts", LibraryKind.MusicVideos)
        launch(libraries = listOf(movies, concerts))
        awaitFocused(row(movies))
        compose.onAllNodesWithText("Movies", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithText("Concerts", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithText("Music videos", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun aRowCarriesItsStateAsTheToggleAloneWithNoSecondDescription() {
        launch()
        awaitFocused(row(movies))
        val config = compose.onNodeWithTag(row(movies)).fetchSemanticsNode().config
        assertTrue(!config.contains(androidx.compose.ui.semantics.SemanticsProperties.StateDescription))
    }

    @Test
    fun backIsHandedToTheCallerNotHandledHere() {
        launch()
        press(KeyEvent.KEYCODE_BACK, row(movies))
        compose.waitUntil(FOCUS_TIMEOUT_MS) { backs == 1 }
        assertEquals(0, finished)
    }

    @Test
    fun noSessionHeldHandsBackToLaunchRoutingAndShowsNoPicker() {
        val viewModel =
            LibrariesViewModel(
                server,
                SessionRepository(InMemorySecretStore(), server),
                settings,
                InMemoryLibrarySetup(settings),
                household,
                atSetup,
                handOff,
            )
        compose.setContent {
            StationBreakTheme {
                LibrariesRoot(viewModel, onBack = {}, onDone = {}, onSessionLost = {}, onMissingSession = { missing++ })
            }
        }
        compose.waitUntil(FOCUS_TIMEOUT_MS) { missing == 1 }
        compose.onNodeWithTag(LibrariesTags.LIST).assertDoesNotExist()
    }

    private companion object {
        const val FOCUS_TIMEOUT_MS = 5_000L
    }
}

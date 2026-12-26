// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.FakeSyncNow
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.NO_FLOOR
import tv.stationbreak.core.domain.lineup.ChannelKind
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.ChannelStatus
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.FakeSchedule
import tv.stationbreak.core.domain.lineup.GuideOpening
import tv.stationbreak.core.domain.lineup.PlayKey
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH9
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.domain.selection.ChoiceView
import tv.stationbreak.core.domain.selection.FakeLibraryChoices
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.ui.DefaultVersion
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.feature.guide.GuideMenuEntry
import tv.stationbreak.feature.guide.GuideState
import tv.stationbreak.feature.guide.GuideViewModel
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlin.time.Clock
import kotlin.time.Instant

/** No lineup to watch. */
private object StillLineup : ChannelRepository {
    override fun channels(account: LibraryAccount): Flow<List<ChannelSummary>> = flowOf(emptyList())

    override fun activeChannels(): Flow<List<ChannelSummary>> = flowOf(emptyList())
}

/**
 * The guide with every chosen library gone (spec 26), over the real screen and real key events: the line where the grid
 * goes, the menu row on Settings, and the Settings sheet (#336): its choice rows changed in place, the Libraries slot
 * over the guide, the Update library row below Libraries (Part 5), and the sign-out slot over the sheet.
 */
@RunWith(AndroidJUnit4::class)
class GuideNoLibrariesUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val fake = FakeSchedule()
    private val server = FakeMediaServer()
    private val sessions = SessionRepository(InMemorySecretStore(), server)
    private val pool = Executors.newSingleThreadExecutor()
    private val choices = FakeLibraryChoices(ChoiceView(setOf(ItemId("lib-a")), emptySet(), gone = true))
    private val syncNow = FakeSyncNow()

    // The Even out volume setting the host holds (on by default, as the store is).
    private val levelling = mutableStateOf(true)

    // The Default version setting the host holds (Fastest by default, as the store is).
    private val defaultVersion = mutableStateOf(DefaultVersion.Fastest)
    private lateinit var vm: GuideViewModel

    // The ways out the slots were given, and the keys that got past the guide to its host.
    @Volatile
    private var done: (() -> Unit)? = null

    @Volatile
    private var stayed: (() -> Unit)? = null
    private val hostKeys = CopyOnWriteArrayList<Key>()
    private val guideOpenedAt = System.nanoTime()

    private val clock =
        object : Clock {
            override fun now() = Instant.fromEpochMilliseconds(T0 + 65 * MIN)
        }

    private fun showGone(lineup: ChannelRepository = StillLineup) {
        // The schedule still holds programmes: the guide shows the line all the same.
        fake.channel(CH5, 5, (0L until 600L step 60).map { program(it, it + 60, 200 + (it / 60).toInt()) })
        fake.channel(CH7, 7, (0L until 600L step 30).map { program(it, it + 30, 100 + (it / 30).toInt()) })
        val cache = ProgramDetailsCache(server, sessions, CoroutineScope(SupervisorJob()))
        val work = pool.asCoroutineDispatcher()
        vm =
            GuideViewModel(
                fake,
                cache,
                clock,
                work,
                lineup,
                selection = choices.selection,
                sync = syncNow,
                kids = FakeKidsLock(),
            )
        compose.setContent {
            StationBreakTheme {
                // The host: a key the guide does not keep comes here.
                Box(
                    Modifier
                        .requiredSize(WIDTH_DP.dp, HEIGHT_DP.dp)
                        .onKeyEvent {
                            if (it.type == KeyEventType.KeyDown) hostKeys += it.key
                            false
                        }.focusable(),
                ) {
                    GuideRoot(
                        vm,
                        GuideOpening(CH5, null, guideOpenedAt),
                        pictureHole = HOLE,
                        onTune = {},
                        channels = { _, _, _, _ -> },
                        libraries = { _, onDone -> Slot(onDone) },
                        signOut = { onDone -> SignOutSlot(onDone) },
                        levelling = levelling.value,
                        onLevelling = { enabled, _ -> levelling.value = enabled },
                        defaultVersion = defaultVersion.value,
                        onDefaultVersion = { version, _ -> defaultVersion.value = version },
                    )
                }
            }
        }
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()
        compose.awaitWindowFocus()
    }

    // It never takes the key focus, so the guide keeps it while the slot covers it: the guide must keep every key.
    @Composable
    private fun Slot(onDone: () -> Unit) {
        LaunchedEffect(Unit) { done = onDone }
        Box(Modifier.fillMaxSize().testTag(SLOT))
    }

    // The sign-out question, standing in for feature:settings': it never takes the key focus either.
    @Composable
    private fun SignOutSlot(onDone: () -> Unit) {
        LaunchedEffect(Unit) { stayed = onDone }
        Box(Modifier.fillMaxSize().testTag(SIGN_OUT_SLOT))
    }

    @After
    fun tearDown() {
        if (::vm.isInitialized) compose.runOnUiThread { vm.close() }
        pool.shutdownNow()
    }

    private fun press(keyCode: Int) {
        compose.awaitWindowFocus()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(keyCode)
        compose.waitForIdle()
    }

    private fun awaitSelected(tag: String) {
        compose.waitUntil(TIMEOUT_MS) { runCatching { compose.onNodeWithTag(tag).assertIsSelected() }.isSuccess }
    }

    // The value a choice row says it holds, as a screen reader is told it.
    private fun awaitValue(
        tag: String,
        value: String,
    ) {
        val says = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)
        compose.waitUntil(TIMEOUT_MS) { runCatching { compose.onNodeWithTag(tag).assert(says) }.isSuccess }
    }

    // Select on the menu row's Settings opens the sheet on its hub, on Picture.
    private fun openHub() {
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(TIMEOUT_MS) {
            compose.onAllNodesWithTag(GuideTags.SETTINGS_SHEET).fetchSemanticsNodes().isNotEmpty()
        }
        awaitSelected(GuideTags.settingsCategory(SettingsGroup.Picture))
    }

    // Down the hub to [group] and into it. Every category shows in this guide, so the hub's order is the enum's.
    private fun openCategory(group: SettingsGroup) {
        openHub()
        repeat(group.ordinal) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        enter()
    }

    private fun enter() {
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitForIdle()
    }

    // Back to the hub, on [from], and on to [to]'s rows.
    private fun switchCategory(
        from: SettingsGroup,
        to: SettingsGroup,
    ) {
        press(KeyEvent.KEYCODE_BACK)
        awaitSelected(GuideTags.settingsCategory(from))
        repeat(to.ordinal - from.ordinal) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        enter()
    }

    private fun sheetOpen() = compose.onAllNodesWithTag(GuideTags.SETTINGS_SHEET).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun goneSelection_lineShows_settingsOpensLibraries_slotCoversTheGuide_doneReturnsToThePanel() {
        showGone()

        // The line stands where the grid goes, and the menu row has the focus, on Settings.
        compose.onNodeWithTag(GuideTags.NO_LIBRARIES).assertExists()
        compose.onNodeWithTag(GuideTags.GRID).assertDoesNotExist()
        awaitSelected(GuideTags.SETTINGS_BUTTON)

        // Picture opens on Appearance; Down is its Screen fit row (Safe, the default). Libraries is in Library.
        openCategory(SettingsGroup.Picture)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        awaitSelected(GuideTags.SETTINGS_SCREEN_FIT)
        awaitValue(GuideTags.SETTINGS_SCREEN_FIT, "Safe")
        switchCategory(SettingsGroup.Picture, SettingsGroup.Library)
        awaitSelected(GuideTags.SETTINGS_LIBRARIES)

        // Select draws the slot over the guide, which leaves the semantics tree.
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(TIMEOUT_MS) { done != null }
        compose.onNodeWithTag(SLOT).assertExists()
        compose.onNodeWithTag(GuideTags.SCREEN, useUnmergedTree = true).assertDoesNotExist()

        // Keys while the slot covers the guide: none moves the guide or the sheet, and none gets past the guide.
        hostKeys.clear()
        for (key in listOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        )) {
            press(key)
        }
        assertEquals("keys that got past the guide", emptyList<Key>(), hostKeys.toList())
        assertEquals(GuideMenuEntry.Settings, vm.snapshot.value.menu)
        compose.onNodeWithTag(SLOT).assertExists()

        // The slot's onDone brings the sheet back, still on Libraries, with the line where the grid goes.
        compose.runOnUiThread { done?.invoke() }
        compose.waitForIdle()
        compose.onNodeWithTag(SLOT).assertDoesNotExist()
        awaitSelected(GuideTags.SETTINGS_LIBRARIES)
        compose.onNodeWithTag(GuideTags.NO_LIBRARIES).assertExists()

        // Down is Update library. Select starts one update, the sheet stays open, and the line under the row says it
        // is updating; a held Select starts no other.
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        awaitSelected(GuideTags.SETTINGS_SYNC_NOW)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(TIMEOUT_MS) {
            compose.onAllNodesWithTag(GuideTags.SETTINGS_SYNC_STATUS).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, syncNow.starts)
        awaitSelected(GuideTags.SETTINGS_SYNC_NOW)

        // Up is Libraries again.
        press(KeyEvent.KEYCODE_DPAD_UP)
        awaitSelected(GuideTags.SETTINGS_LIBRARIES)
    }

    // A choice row (#336): Left and Right change its value in place, OK moves it on to the next one, and none of them
    // closes the sheet; the setting the host holds follows. Back closes the sheet.
    @Test
    fun evenOutVolumeRow_changesInPlace_okMovesItOn_andOnlyBackCloses() {
        showGone()
        openCategory(SettingsGroup.Playback)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        awaitSelected(GuideTags.SETTINGS_LEVELLING)
        // On is the default.
        awaitValue(GuideTags.SETTINGS_LEVELLING, "On")
        assertEquals(true, levelling.value)

        press(KeyEvent.KEYCODE_DPAD_LEFT)
        awaitValue(GuideTags.SETTINGS_LEVELLING, "Off")
        assertEquals(false, levelling.value)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        awaitValue(GuideTags.SETTINGS_LEVELLING, "On")
        assertEquals(true, levelling.value)

        // OK flips it, and flips it back: the sheet stays open, on the row.
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitValue(GuideTags.SETTINGS_LEVELLING, "Off")
        assertEquals(false, levelling.value)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitValue(GuideTags.SETTINGS_LEVELLING, "On")
        assertEquals(true, levelling.value)
        assertTrue("OK closed the sheet", sheetOpen())
        awaitSelected(GuideTags.SETTINGS_LEVELLING)

        // Back returns to the hub, and Back again closes it, keeping the value; the menu sheet is back on Settings.
        press(KeyEvent.KEYCODE_BACK)
        awaitSelected(GuideTags.settingsCategory(SettingsGroup.Playback))
        press(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(TIMEOUT_MS) { !sheetOpen() }
        assertEquals(true, levelling.value)
        awaitSelected(GuideTags.SETTINGS_BUTTON)
    }

    // The Default version row (#1824), the one after Even out volume: OK opens its submenu, where Left, Right and OK
    // change the priority in place and the host holds the choice; Back returns to the row, which says what is chosen.
    @Test
    fun defaultVersionRow_opensTheSubmenu_andShowsTheChoice() {
        showGone()
        openCategory(SettingsGroup.Playback)
        repeat(ROWS_TO_DEFAULT_VERSION) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        awaitSelected(GuideTags.SETTINGS_DEFAULT_VERSION)
        awaitValue(GuideTags.SETTINGS_DEFAULT_VERSION, "Fastest")

        press(KeyEvent.KEYCODE_DPAD_CENTER)
        awaitSelected(GuideTags.SETTINGS_VERSION_MODE)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        awaitValue(GuideTags.SETTINGS_VERSION_MODE, "Highest resolution")
        assertEquals(DefaultVersion.Highest, defaultVersion.value)

        press(KeyEvent.KEYCODE_BACK)
        awaitSelected(GuideTags.SETTINGS_DEFAULT_VERSION)
        awaitValue(GuideTags.SETTINGS_DEFAULT_VERSION, "Highest")
        assertTrue("Back closed the sheet", sheetOpen())
    }

    // What a screen reader is told (#336, #1816): one node a row; a category is a button saying its summary, a choice
    // says its value as its state (an On/Off one is a switch), a link and an action are buttons, and only the row under
    // the D-pad is selected. The title is a heading.
    @Test
    fun theSheetsRowsSayWhatTheyAre() {
        showGone()
        openHub()
        val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        val noRole = SemanticsMatcher.keyNotDefined(SemanticsProperties.Role)
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        compose.onNodeWithTag(GuideTags.SETTINGS_TITLE).assert(heading)
        compose
            .onNodeWithTag(GuideTags.settingsCategory(SettingsGroup.Picture))
            .assertContentDescriptionEquals("Picture")
            .assert(button)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Dark · Safe"))
        compose.onNodeWithTag(GuideTags.settingsCategory(SettingsGroup.Playback)).assertIsNotSelected()
        compose.onNodeWithTag(GuideTags.SETTINGS_HINT).assertTextEquals("OK Open   Back Close")

        enter()
        assertRow(GuideTags.SETTINGS_APPEARANCE, "Appearance", "Dark", noRole)
        assertRow(GuideTags.SETTINGS_SCREEN_FIT, "Screen fit", "Safe", noRole)
        compose.onNodeWithTag(GuideTags.SETTINGS_APPEARANCE).assertIsSelected()
        compose.onNodeWithTag(GuideTags.SETTINGS_SCREEN_FIT).assertIsNotSelected()
        compose.onNodeWithTag(GuideTags.SETTINGS_TITLE).assert(heading)
        compose
            .onNodeWithTag(GuideTags.SETTINGS_HINT)
            .assertTextEquals("Left or right Change   OK Next   Back Settings")

        switchCategory(SettingsGroup.Picture, SettingsGroup.Playback)
        assertRow(GuideTags.SETTINGS_CHANNEL_CHANGE, "When changing channel", "Stand-by card", noRole)
        val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        assertRow(GuideTags.SETTINGS_LEVELLING, "Even out volume", "On", switch)
        // A link that also says what is chosen behind it.
        assertRow(GuideTags.SETTINGS_DEFAULT_VERSION, "Default version", "Fastest", button)

        switchCategory(SettingsGroup.Playback, SettingsGroup.Library)
        for ((tag, label) in listOf(
            GuideTags.SETTINGS_LIBRARIES to "Libraries",
            GuideTags.SETTINGS_SYNC_NOW to "Update library",
        )) {
            compose.onNodeWithTag(tag).assertContentDescriptionEquals(label).assert(button)
        }
        compose.onNodeWithTag(GuideTags.SETTINGS_HINT).assertTextEquals("OK Open   Back Settings")
    }

    private fun assertRow(
        tag: String,
        label: String,
        value: String,
        role: SemanticsMatcher,
    ) {
        compose
            .onNodeWithTag(tag)
            .assertContentDescriptionEquals(label)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value))
            .assert(role)
    }

    // One announcing path (#336): the sheet's root is the one live region in it, and says a value change and the
    // Update library line; the line itself is not a live region, so nothing is said twice.
    @Test
    fun theSheetHasOneLiveRegion_andItSaysValuesAndTheUpdateLine() {
        showGone()
        openCategory(SettingsGroup.Picture)
        val live = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

        // Every live-region node in the tree, tagged or not.
        fun liveNodes() = compose.onAllNodes(live, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(1, liveNodes().size)
        assertEquals(GuideTags.SETTINGS_SHEET, liveNodes().single().config.getOrNull(SemanticsProperties.TestTag))
        compose
            .onNodeWithTag(
                GuideTags.SETTINGS_SHEET,
            ).assertContentDescriptionEquals("Appearance, Dark. Dark for a dim room, Light for a bright one.")

        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.waitUntil(TIMEOUT_MS) {
            runCatching {
                compose
                    .onNodeWithTag(
                        GuideTags.SETTINGS_SHEET,
                    ).assertContentDescriptionEquals("Appearance, Light. Dark for a dim room, Light for a bright one.")
            }.isSuccess
        }

        switchCategory(SettingsGroup.Picture, SettingsGroup.Library)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        awaitSelected(GuideTags.SETTINGS_SYNC_NOW)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(TIMEOUT_MS) {
            compose.onAllNodesWithTag(GuideTags.SETTINGS_SYNC_STATUS).fetchSemanticsNodes().isNotEmpty()
        }
        // The explainer follows, with the app's name in it, so this is a substring (an exact match is per item).
        compose
            .onNodeWithTag(GuideTags.SETTINGS_SHEET)
            .assertContentDescriptionContains("Update library, Updating…. Looks for new and changed titles.", true)
        val why = "the Update library line is not a second live region"
        assertEquals(why, 1, liveNodes().size)
    }

    // Sign out (#336) asks first: OK on its row shows the sign-out slot over the sheet, which holds every key, and
    // staying brings the sheet back on Sign out.
    @Test
    fun signOutRow_showsTheQuestionOverTheSheet_andStayingReturnsToIt() {
        showGone()
        // Account has no Pro row in this guide, so it opens on Sign out.
        openCategory(SettingsGroup.Account)
        awaitSelected(GuideTags.SETTINGS_SIGN_OUT)
        compose.onNodeWithTag(GuideTags.SETTINGS_HINT).assertTextEquals("OK Sign out   Back Settings")

        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(TIMEOUT_MS) { stayed != null }
        compose.onNodeWithTag(SIGN_OUT_SLOT).assertExists()

        hostKeys.clear()
        for (key in listOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BACK)) press(key)
        assertEquals("keys that got past the guide", emptyList<Key>(), hostKeys.toList())
        compose.onNodeWithTag(SIGN_OUT_SLOT).assertExists()

        compose.runOnUiThread { stayed?.invoke() }
        compose.waitForIdle()
        compose.onNodeWithTag(SIGN_OUT_SLOT).assertDoesNotExist()
        awaitSelected(GuideTags.SETTINGS_SIGN_OUT)
    }

    private fun summary(
        id: ChannelId,
        number: Int,
    ) = ChannelSummary(
        id,
        number,
        "Test Channel $number",
        ChannelStatus.On,
        ChannelKind.Starter,
        Instant.fromEpochMilliseconds(T0),
        number,
        kid = false,
        optIn = false,
        playKey = PlayKey("test"),
        floor = NO_FLOOR,
    )

    // The Libraries screen hides the guide: a lineup change under it reloads nothing until it closes, then once, and
    // the sheet is left open on Libraries.
    @Test
    fun librariesSlot_pausesTheGuide_andOneReloadFollowsItsClosing() {
        val lineup = MutableStateFlow(listOf(summary(CH5, 5), summary(CH7, 7)))
        showGone(
            object : ChannelRepository {
                override fun channels(account: LibraryAccount): Flow<List<ChannelSummary>> = lineup

                override fun activeChannels(): Flow<List<ChannelSummary>> = lineup
            },
        )
        openCategory(SettingsGroup.Library)
        awaitSelected(GuideTags.SETTINGS_LIBRARIES)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(TIMEOUT_MS) { done != null }
        compose.waitForIdle()

        val reads = fake.scheduleCalls.size
        lineup.value = listOf(summary(CH5, 5), summary(CH7, 7), summary(CH9, 9))
        compose.waitForIdle()
        Thread.sleep(SETTLE_MS)
        assertEquals("the guide read the schedule under the Libraries screen", reads, fake.scheduleCalls.size)

        compose.runOnUiThread { done?.invoke() }
        compose.waitForIdle()
        compose.waitUntil(TIMEOUT_MS) { fake.scheduleCalls.size > reads }
        Thread.sleep(SETTLE_MS)
        assertEquals(
            "one reload after the screen closed",
            1,
            fake.scheduleCalls.size - reads,
        )
        assertEquals(GuideMenuEntry.Settings, vm.snapshot.value.menu)
        awaitSelected(GuideTags.SETTINGS_LIBRARIES)
    }

    private companion object {
        const val SETTLE_MS = 500L
        const val SLOT = "test:librariesSlot"
        const val SIGN_OUT_SLOT = "test:signOutSlot"
        const val WIDTH_DP = 960
        const val HEIGHT_DP = 540
        const val TIMEOUT_MS = 5_000L

        // Down presses in Playback from When changing channel to Default version (past Even out volume).
        const val ROWS_TO_DEFAULT_VERSION = 2
        val HOLE = ScreenLayout.pictureRect(ScreenLayout.safeArea(DpSize(WIDTH_DP.dp, HEIGHT_DP.dp)))
    }
}

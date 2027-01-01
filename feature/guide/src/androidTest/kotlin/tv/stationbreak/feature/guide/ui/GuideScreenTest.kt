// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.KeyEvent.ACTION_DOWN
import android.view.KeyEvent.ACTION_UP
import android.view.KeyEvent.KEYCODE_BACK
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.view.ViewCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.InMemorySecretStore
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.SessionRepository
import tv.stationbreak.core.domain.details.ProgramDetailsCache
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.lineup.ChannelHoldings
import tv.stationbreak.core.domain.lineup.ChannelHoldingsReader
import tv.stationbreak.core.domain.lineup.ChannelRepository
import tv.stationbreak.core.domain.lineup.ChannelSummary
import tv.stationbreak.core.domain.lineup.FakeSchedule
import tv.stationbreak.core.domain.lineup.GuideOpening
import tv.stationbreak.core.domain.lineup.HeldTitle
import tv.stationbreak.core.domain.lineup.HomeShows
import tv.stationbreak.core.domain.lineup.ScheduleBuild
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH5
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH7
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.CH9
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.MIN
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.T0
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.episodeInfo
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.program
import tv.stationbreak.core.domain.lineup.ScheduleFixtures.slate
import tv.stationbreak.core.domain.lineup.ScheduleSource
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.StationBreakTheme
import tv.stationbreak.core.ui.mark.LocalMarkCache
import tv.stationbreak.core.ui.mark.MarkCache
import tv.stationbreak.core.ui.mark.MarkKind
import tv.stationbreak.core.ui.mark.MarkKindKey
import tv.stationbreak.core.ui.mark.MarkLoader
import tv.stationbreak.feature.guide.GuideSnapshot
import tv.stationbreak.feature.guide.GuideState
import tv.stationbreak.feature.guide.GuideViewModel
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant

/** A schedule whose builds can be held back, so the screen can be seen while the guide is still loading. */
private class GatedSchedule(
    val inner: FakeSchedule,
) : ScheduleSource by inner {
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun schedule(
        from: Instant,
        until: Instant,
        build: ScheduleBuild,
    ): ScheduleWindow? {
        if (build == ScheduleBuild.AsNeeded) gate?.await()
        return inner.schedule(from, until, build)
    }
}

/** No lineup to watch: these tests do not open channel management. */
private object NoLineup : ChannelRepository {
    override fun channels(account: LibraryAccount): Flow<List<ChannelSummary>> = flowOf(emptyList())

    override fun activeChannels(): Flow<List<ChannelSummary>> = flowOf(emptyList())
}

/** What the channel box is told each channel holds (#757); a channel it is not told about is off. */
private class ShelfHoldings(
    val held: Map<ChannelId, ChannelHoldings>,
) : ChannelHoldingsReader {
    override suspend fun read(
        id: ChannelId,
        at: Instant,
    ): ChannelHoldings? = held[id]
}

/** Holdings that wait for [open] before they answer, so a test can look at the box before and after they arrive. */
private class GatedHoldings(
    val held: Map<ChannelId, ChannelHoldings>,
) : ChannelHoldingsReader {
    val open = CompletableDeferred<Unit>()

    override suspend fun read(
        id: ChannelId,
        at: Instant,
    ): ChannelHoldings? {
        open.await()
        return held[id]
    }
}

/** The guide on screen (spec 17): focus, the panel, cells of every kind, the info overlay and Back. */
@Suppress("LargeClass") // One function per behaviour of the screen, over one shared rig of fixtures.
@RunWith(AndroidJUnit4::class)
class GuideScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val ch3 = ChannelId("ch-3")
    private val fake = FakeSchedule()
    private val schedule = GatedSchedule(fake)
    private val server = FakeMediaServer()
    private val sessions = SessionRepository(InMemorySecretStore(), server)
    private val tuned = CopyOnWriteArrayList<ChannelId>()
    private val composed = ConcurrentHashMap<String, Int>()
    private var exits = 0

    // The guide's own thread, as Dispatchers.Default would be in the app.
    private val pool = Executors.newSingleThreadExecutor()
    private val work = pool.asCoroutineDispatcher()

    // Where the test's logos load, apart from the guide's thread: a gated load must not hold the guide up.
    private val loadPool = Executors.newSingleThreadExecutor()
    private val loadWork = loadPool.asCoroutineDispatcher()
    private lateinit var vm: GuideViewModel

    // The clock stands at 65 minutes into the test day; the grid starts at the 60-minute half hour.
    // The clock stands at [clockMs], 65 minutes into the test day unless a test moves it.
    @Volatile
    private var clockMs = min(65)

    private val clock =
        object : Clock {
            override fun now() = Instant.fromEpochMilliseconds(clockMs)
        }

    private fun min(m: Long) = T0 + m * MIN

    // The finish of the properties slot a test has shown (#631), once it is composed.
    @Volatile
    private var propertiesDone: ((ChannelId?) -> Unit)? = null

    /** Channel 3 has a 5-minute program (a compact cell), 5 and 7 half hours and hours, 9 a slate after 2.5 hours. */
    private fun lineup() {
        fake.channel(ch3, 3, listOf(program(0, 70, 400), program(70, 75, 401), program(75, 600, 402)))
        fake.channel(CH5, 5, (0L until 600L step 60).map { program(it, it + 60, 200 + (it / 60).toInt()) })
        fake.channel(CH7, 7, (0L until 600L step 30).map { program(it, it + 30, 100 + (it / 30).toInt()) })
        fake.channel(CH9, 9, listOf(program(0, 150, 300), slate(150, 210), program(210, 600, 301)))
    }

    // Whether live TV shows the guide, and when it last opened it; a test changes them to close and open again.
    private val showing = mutableStateOf(true)
    private val openedAt = mutableLongStateOf(1L)

    // What the channel box is told a channel holds; nothing unless a test sets some before showing the guide.
    private var holdings: ChannelHoldingsReader = ChannelHoldingsReader.None

    // The channel logos the guide draws from; null (initials only) unless a test sets one before showing the guide.
    private var marks: MarkCache? = null

    // The device's layout direction; a test sets right-to-left before showing the guide.
    private var direction = LayoutDirection.Ltr

    private fun show(
        current: ChannelId?,
        measure: Boolean = false,
    ) {
        val cache = ProgramDetailsCache(server, sessions, CoroutineScope(SupervisorJob()))
        vm = GuideViewModel(schedule, cache, clock, work, NoLineup, holdings = holdings, kids = FakeKidsLock())
        compose.setContent {
            // Stands in for the activity: a Back that nothing on screen takes leaves live TV.
            BackHandler { exits++ }
            val count = { channel: ChannelId, start: Long -> composed.merge("${channel.value}@$start", 1, Int::plus) }
            CompositionLocalProvider(
                LocalCellComposed provides { channel, start -> count(channel, start) },
                LocalBodyComposed provides { composed.merge(BODY, 1, Int::plus) },
                LocalLayoutDirection provides direction,
                LocalMarkCache provides marks,
            ) {
                StationBreakTheme {
                    // As in the app: live TV's root is focusable and the guide takes the focus from it, so a Back the
                    // guide left alone would be spent moving the focus back out to the root.
                    Box(Modifier.requiredSize(HOST_WIDTH_DP.dp, HOST_HEIGHT_DP.dp).focusable()) {
                        if (showing.value) {
                            GuideRoot(
                                vm,
                                GuideOpening(current, null, openedAt.longValue),
                                pictureHole = HOLE,
                                onTune = { tuned += it },
                                channels = { _, _, _, _ -> },
                                measure = measure,
                                properties = { channel, _, _, _, onDone ->
                                    LaunchedEffect(channel) { propertiesDone = onDone }
                                    Box(Modifier.testTag("$PROPERTIES_SLOT${channel.value}"))
                                },
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun showReady(
        current: ChannelId?,
        measure: Boolean = false,
    ) {
        lineup()
        show(current, measure)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.setOnAccessibilityEventListener(null)
        if (::vm.isInitialized) compose.runOnUiThread { vm.close() }
        pool.shutdownNow()
        loadPool.shutdownNow()
    }

    private fun press(key: Key) {
        compose.onRoot().performKeyInput { pressKey(key) }
        compose.waitForIdle()
    }

    /** Back through the real input path: unconsumed, it reaches the activity's back dispatcher on the release. */
    private fun back() {
        // A key sent before the window has input focus is lost on the slow emulator (#473).
        compose.awaitWindowFocus()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val at = SystemClock.uptimeMillis()
        instrumentation.sendKeySync(KeyEvent(at, at, ACTION_DOWN, KEYCODE_BACK, 0))
        instrumentation.sendKeySync(KeyEvent(at, at + PRESS_MS, ACTION_UP, KEYCODE_BACK, 0))
        compose.waitForIdle()
    }

    private fun cell(
        channel: ChannelId,
        startMin: Long,
    ) = compose.onNodeWithTag(GuideTags.cell(channel, min(startMin)))

    private fun text(tag: String): String =
        compose
            .onNodeWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString("") { it.text }

    @Test
    fun focusStartsOnCurrentNowCell() {
        showReady(CH5)
        cell(CH5, 60).assertIsSelected()
        cell(CH7, 60).assertIsNotSelected()
        // What a screen reader hears, put together only when it is asked for.
        cell(CH5, 60).assertContentDescriptionContains("Test Movie 201, ", substring = true)
        cell(CH5, 60).assertContentDescriptionContains(", on now", substring = true)
        assertEquals("Test Movie 201", text(GuideTags.PANEL_TITLE))
    }

    @Test
    fun theHintRowSaysLeftReachesTheChannelOnTheEarliestCellOnly() {
        showReady(CH7)
        // On the row's earliest cell: OK, the left-arrow hint, Back; Menu is left out, Back opens it.
        assertEquals(
            "OK Watch   ◂ About this channel   Back Open the menu",
            text(GuideTags.HINT),
        )
        press(Key.DirectionRight)
        assertTrue(text(GuideTags.HINT), !text(GuideTags.HINT).contains("◂"))
        press(Key.DirectionLeft)
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).contains("◂ About this channel"))
        // On the channel column itself the way out is Right, and nothing says Left.
        press(Key.DirectionLeft)
        assertTrue(text(GuideTags.HINT), !text(GuideTags.HINT).contains("◂"))
        val hint = text(GuideTags.HINT)
        assertTrue(hint, hint.startsWith("OK About this channel   ▸ Back to programmes"))
    }

    @Test
    fun theChannelTileSitsInTheColumnAndTheTimeColumnsDoNotMove() {
        showReady(CH7)
        val columnLeft = ScreenLayout.safeArea(DpSize(HOST_WIDTH_DP.dp, HOST_HEIGHT_DP.dp)).left
        val first = cell(CH7, 60).getBoundsInRoot()
        // The first cell starts a column's width (168 dp: dial 58, gap 12, bay 88, gap 10) from the column's left edge.
        assertEquals(168f, (first.left - columnLeft).value, 1f)
        // The bay is 88 dp wide, 10 dp short of the cell, and the mark (50 x 28 dp) sits inside it, after the dial.
        val mark = mark(CH7).getBoundsInRoot()
        assertEquals(28f, (mark.bottom - mark.top).value, 1f)
        assertTrue("the mark is after the dial", mark.left >= columnLeft + 70.dp)
        assertTrue("the mark is inside the bay", mark.right <= columnLeft + 158.dp)
        assertTrue("the gap to the cell is clear", first.left - mark.right >= 10.dp)
    }

    @Test
    fun leftFromTheEarliestCellFocusesTheChannelAndRightReturns() {
        showReady(CH5)
        press(Key.DirectionLeft)
        compose.onNodeWithTag(GuideTags.CHANNEL_PANEL).assertExists()
        assertEquals("Test Channel 5", text(GuideTags.CHANNEL_PANEL_NAME))
        // No cell is drawn focused, and the hint says what OK and the way back do.
        cell(CH5, 60).assertIsNotSelected()
        assertTrue(text(GuideTags.HINT).contains("About this channel"))
        assertTrue(text(GuideTags.HINT).contains("Back to programmes"))
        press(Key.DirectionRight)
        compose.onNodeWithTag(GuideTags.CHANNEL_PANEL).assertDoesNotExist()
        cell(CH5, 60).assertIsSelected()
        assertEquals("Test Movie 201", text(GuideTags.PANEL_TITLE))
    }

    @Test
    fun selectOnTheChannelShowsThePropertiesSlotAndItsFinishReturnsToTheChannel() {
        showReady(CH5)
        press(Key.DirectionLeft)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        compose.waitUntil(TIMEOUT_MS) { propertiesDone != null }
        compose.onNodeWithTag("$PROPERTIES_SLOT${CH7.value}").assertExists()
        assertTrue("Select on the channel does not tune", tuned.isEmpty())
        // The sheet is over the guide, which keeps its place and takes its keys back when the slot finishes.
        compose.runOnUiThread { propertiesDone?.invoke(null) }
        compose.waitForIdle()
        compose.onNodeWithTag("$PROPERTIES_SLOT${CH7.value}").assertDoesNotExist()
        compose.onNodeWithTag(GuideTags.CHANNEL_PANEL).assertExists()
        assertEquals("Test Channel 7", text(GuideTags.CHANNEL_PANEL_NAME))
    }

    @Test
    fun wideCellIsAnnouncedOnceWithItsTitleInTheDescriptionOnly() {
        showReady(CH5)
        val node = cell(CH5, 60).fetchSemanticsNode()
        val description = node.config[SemanticsProperties.ContentDescription].joinToString(" ")
        assertEquals("the title once in the description", 1, Regex("Test Movie 201").findAll(description).count())
        // The title Text is still there, unmerged, but the cell's merged tree carries no second node or Text of it.
        assertEquals("title text drawn", "Test Movie 201", text(GuideTags.cellText(CH5, min(60))))
        assertEquals("no child node in the merged tree", 0, node.children.size)
        assertTrue("no Text on the cell", SemanticsProperties.Text !in node.config)
        compose
            .onAllNodesWithText("Test Movie 201")
            .assertCountEquals(1) // the panel's title only, never the cell's
    }

    @Test
    fun anEpisodeCellHasASecondLineAndAMovieCellDoesNot() {
        lineup()
        // Channel 5 opens with a two-hour episode (in view from the 60-minute grid start: 60 min, 480 dp), then movies.
        fake.channel(
            CH5,
            5,
            listOf(program(0, 120, 200, info = episodeInfo(200, "Test Series", 1, 19))) +
                (120L until 600L step 60).map { program(it, it + 60, 200 + (it / 60).toInt()) },
        )
        show(CH5)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()
        // An episode of a known series is titled with the series; the numbers are the second line.
        assertEquals("Test Series", text(GuideTags.cellText(CH5, min(0))))
        assertEquals("S1 E19", text(GuideTags.cellSecondLine(CH5, min(0))))
        // The numbers are no longer in the title, and the merged cell carries the description only.
        assertEquals("Test Movie 202", text(GuideTags.cellText(CH5, min(120))))
        compose.onNodeWithTag(GuideTags.cellSecondLine(CH5, min(120)), useUnmergedTree = true).assertDoesNotExist()
        compose.onAllNodesWithText("S1 E19").assertCountEquals(0)
    }

    @Test
    fun panelAnnouncesWhatChangedNotTheMinuteCountdown() {
        showReady(CH5)
        // The panel is one polite live region: a screen reader reads it again when it changes, so the line and bar
        // that change every minute are kept out of it, while still being there to read.
        val panel = compose.onNodeWithTag(GuideTags.PANEL).fetchSemanticsNode().config
        val announced = panel.getOrElse(SemanticsProperties.Text) { emptyList() }.joinToString(" ") { it.text }
        assertTrue(announced, announced.contains("Test Movie 201"))
        assertTrue(announced, !announced.contains("min left"))
        compose.onNodeWithText("min left", substring = true).assertExists()
    }

    @Test
    fun aRestingFocusSendsNoAccessibilityEvents() {
        // #438: with VoiceView on, a cell the focus rests on was read again every ~6 s. A screen reader reads again
        // what changes, so while nothing is pressed the guide must send it nothing: no content, selection or live
        // region change. A move does send events, which shows the recorder hears the guide.
        showReady(CH5)
        val events = recordAccessibilityEvents()
        press(Key.DirectionDown)
        press(Key.DirectionUp)
        cell(CH5, 60).assertIsSelected()
        // The description's 150 ms rest and the details' 500 ms dwell, with room for the events they send to arrive.
        rest(SETTLE_MS)
        assertTrue("a move sends events", events.isNotEmpty())
        events.clear()

        rest(REST_MS)

        assertEquals(emptyList<String>(), events.toList())
    }

    /**
     * Lets [ms] go by on the screen's clock (its effects, frames and accessibility events run on it) in steps of a
     * frame or so, and as long on the wall clock, which the guide's own thread and the event delivery run on.
     */
    private fun rest(ms: Long) {
        val until = SystemClock.uptimeMillis() + ms
        repeat((ms / REST_STEP_MS).toInt()) {
            compose.mainClock.advanceTimeBy(REST_STEP_MS)
            SystemClock.sleep((until - SystemClock.uptimeMillis()).coerceIn(0, REST_STEP_MS))
        }
        compose.waitForIdle()
    }

    /**
     * The accessibility events the screen sends from now on, as "type changes=content-change-types class", while the
     * test runs. Compose sends them only when a screen reader is on; the test's own instrumentation stands in for one,
     * and Compose is told to send them as it would then.
     */
    private fun recordAccessibilityEvents(): MutableList<String> {
        val events = CopyOnWriteArrayList<String>()
        val app = compose.activity.packageName
        InstrumentationRegistry.getInstrumentation().uiAutomation.setOnAccessibilityEventListener { event ->
            if (event.packageName == app) {
                val type = AccessibilityEvent.eventTypeToString(event.eventType)
                events += "$type changes=${event.contentChangeTypes} ${event.className}"
            }
        }
        compose.runOnUiThread { forceAccessibility(compose.activity.window.decorView) }
        return events
    }

    // Compose's own test switch (internal API, read by reflection): the semantics events go out as with a screen reader
    // on. A Compose update that renames it fails the test here rather than letting it pass without hearing anything.
    private fun forceAccessibility(root: View) {
        val composeView = checkNotNull(findComposeView(root)) { "no AndroidComposeView" }
        val delegate = checkNotNull(ViewCompat.getAccessibilityDelegate(composeView)) { "no accessibility delegate" }
        val flag = delegate.javaClass.declaredFields.first { it.name.startsWith(FORCE_ACCESSIBILITY) }
        flag.isAccessible = true
        flag.setBoolean(delegate, true)
    }

    private fun findComposeView(view: View): View? =
        when {
            view.javaClass.name.endsWith("AndroidComposeView") -> view
            view is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findComposeView(view.getChildAt(it)) }
            else -> null
        }

    @Test
    fun theGuideIsLaidOutLeftToRightInARightToLeftLayoutToo() {
        // Live TV's picture and the guide's hole are top-right whatever the language: the guide's panel must stay
        // top-left beside it, not be mirrored over it.
        direction = LayoutDirection.Rtl
        showReady(CH5)
        val screen = compose.onNodeWithTag(GuideTags.SCREEN).getBoundsInRoot()
        val panel = compose.onNodeWithTag(GuideTags.PANEL).getBoundsInRoot()
        val left = panel.left - screen.left
        val right = panel.right - screen.left
        assertTrue("panel from $left to $right dp", left.value < HOLE.left.value / 2)
        assertTrue("panel from $left to $right dp", right <= HOLE.left)
    }

    @Test
    fun thePanelsContentEnds22DpBeforeTheTube() {
        // The panel's content runs to the panel's right edge, so that edge is the clear space to the Now Playing tube
        // (which does not move: it is ScreenLayout's); the progress bar, which fills the panel's width, ends there too.
        showReady(CH7)
        val screen = compose.onNodeWithTag(GuideTags.SCREEN).getBoundsInRoot()
        val panelRight = compose.onNodeWithTag(GuideTags.PANEL).getBoundsInRoot().right - screen.left
        val progressRight = compose.onNodeWithTag(GuideTags.PANEL_PROGRESS).getBoundsInRoot().right - screen.left

        val tubeLeft = ScreenLayout.tubeOf(HOLE).left
        assertEquals("panel right to the tube", 22f, (tubeLeft - panelRight).value, 0.5f)
        assertEquals("progress bar right to the tube", 22f, (tubeLeft - progressRight).value, 0.5f)
    }

    @Test
    fun theNowPlayingTubeSitsInTheSafeAreasTopRightCornerAtItsNativeSize() {
        showReady(CH5)
        val screen = compose.onNodeWithTag(GuideTags.SCREEN).getBoundsInRoot()
        val tube = compose.onNodeWithTag(GuideTags.TUBE).getBoundsInRoot()
        val expected = ScreenLayout.pictureTube(DpSize(HOST_WIDTH_DP.dp, HOST_HEIGHT_DP.dp))
        assertEquals("tube left", expected.left.value, (tube.left - screen.left).value, 0.5f)
        assertEquals("tube top", expected.top.value, (tube.top - screen.top).value, 0.5f)
        assertEquals("tube width", 343f, tube.width.value, 0.5f)
        assertEquals("tube height", 208f, tube.height.value, 0.5f)
    }

    @Test
    fun dpadMovesFocusAndPanelFollows() {
        showReady(CH7)
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).startsWith("OK Watch"))
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).endsWith("Back Open the menu"))
        press(Key.DirectionRight)
        cell(CH7, 90).assertIsSelected()
        cell(CH7, 60).assertIsNotSelected()
        assertEquals("Test Movie 103", text(GuideTags.PANEL_TITLE))
        // A later cell: OK opens its dialog, and the hint says so.
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).startsWith("OK Options"))
        press(Key.DirectionUp)
        cell(CH5, 60).assertIsSelected()
        assertEquals("Test Movie 201", text(GuideTags.PANEL_TITLE))
        // Off the playing channel (7): Back goes back to it before it exits.
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).contains("Back To what's playing"))
    }

    @Test
    fun backAwayFromThePlayingCellReturnsToItAndThenOpensTheMenuSheetAndTheNextBackExits() {
        showReady(CH7)
        cell(CH7, 60).assertIsSelected()
        // Away: down two rows and right, the grid scrolled to the right.
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        repeat(3) { press(Key.DirectionRight) }
        cell(CH7, 60).assertIsNotSelected()
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).contains("Back To what's playing"))
        back()
        cell(CH7, 60).assertIsSelected()
        assertEquals("Test Movie 102", text(GuideTags.PANEL_TITLE))
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).contains("Back Open the menu"))
        assertEquals(0, exits)
        // On the playing cell: the next Back opens the menu sheet, whose Back leaves live TV.
        back()
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        assertEquals("Back Exit live TV", text(GuideTags.HINT))
        assertEquals(0, exits)
        back()
        assertEquals(1, exits)
    }

    @Test
    fun upOnTheFirstChannelWrapsToTheLastAndBackWalksOut() {
        showReady(CH5)
        compose.awaitWindowFocus()
        cell(CH5, 60).assertIsSelected()
        press(Key.DirectionUp)
        cell(ch3, 0).assertIsSelected()
        // Up on the first channel (3) goes round to the last (9), as Down from the last goes round to the first.
        press(Key.DirectionUp)
        cell(CH9, 0).assertIsSelected()
        assertEquals("Test Movie 300", text(GuideTags.PANEL_TITLE))
        compose.onNodeWithTag(GuideTags.MENU_SHEET).assertDoesNotExist()
        press(Key.DirectionDown)
        cell(ch3, 0).assertIsSelected()
        // Back goes to the playing channel, then opens the menu sheet, then leaves.
        back()
        cell(CH5, 60).assertIsSelected()
        back()
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        assertEquals(0, exits)
        back()
        assertEquals(1, exits)
    }

    @Test
    fun backOnTheOpeningCellOpensTheMenuSheetAndTheNextExits() {
        showReady(CH5)
        back()
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        assertEquals(0, exits)
        back()
        assertEquals(1, exits)
    }

    @Test
    fun backWithNoPlayingChannelOnTheGridOpensTheMenuSheetAndSaysSo() {
        // The guide opens on the first row, which is not what is playing: nothing to go back to but the menu.
        showReady(null)
        press(Key.DirectionRight)
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).contains("Back Open the menu"))
        back()
        compose.onNodeWithTag(GuideTags.CHANNELS_BUTTON).assertIsSelected()
        assertEquals(0, exits)
        back()
        assertEquals(1, exits)
    }

    /** Waits until the screen shows [color] in the middle half of [tag]'s cell; fails with [what] if it never does. */
    private fun awaitPixels(
        what: String,
        tag: String,
        color: Color,
    ) {
        compose.waitUntil(what, TIMEOUT_MS) { pixelsNear(tag, color) > 0 }
    }

    /** How many pixels in the middle half of [tag]'s cell are within a small distance of [color]. */
    private fun pixelsNear(
        tag: String,
        color: Color,
    ): Int {
        // captureToImage needs PixelCopy of a window (API 26+), so read the screen, as the trust screen's tests do. A
        // node's bounds in its window plus the window's own place on the screen are screen pixels.
        val bounds = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
        val origin =
            IntArray(2).also {
                compose.activity.window.decorView
                    .getLocationOnScreen(it)
            }
        val screen = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val left = origin[0] + bounds.left.toInt()
        val top = origin[1] + bounds.top.toInt()
        val image = Bitmap.createBitmap(screen, left, top, bounds.width.toInt(), bounds.height.toInt())
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        val target = color.toArgb()

        fun near(
            a: Int,
            shift: Int,
        ) = abs(((a shr shift) and 0xFF) - ((target shr shift) and 0xFF)) <= PIXEL_SLACK
        var count = 0
        for (y in image.height / 4 until image.height * 3 / 4) {
            for (x in image.width / 4 until image.width * 3 / 4) {
                val pixel = pixels[y * image.width + x]
                if (near(pixel, 16) && near(pixel, 8) && near(pixel, 0)) count++
            }
        }
        return count
    }

    @Test
    fun compactCellIsBlankAndNamesItsTitleInThePanelOnly() {
        showReady(ch3)
        val short = GuideTags.cell(ch3, min(70))
        // Five minutes is too narrow for a title: nothing is written in the cell, focused or not, not even a "\u2026",
        // and nothing floats over its neighbours. A screen reader hears the cell's description, which carries the full
        // title; the panel names it when it is focused.
        compose.onNodeWithTag(GuideTags.cellText(ch3, min(70)), useUnmergedTree = true).assertDoesNotExist()
        compose.onAllNodesWithText("\u2026", useUnmergedTree = true).assertCountEquals(0)
        cell(ch3, 70).assertContentDescriptionContains("Test Movie 401, ", substring = true)
        // The text colour has an alpha: what is on screen is it composited over the card, over the page.
        val dark = GuideTheme.Dark.look
        val seen = dark.programmeText.compositeOver(dark.card.compositeOver(dark.page))
        // The set's focus fill is translucent: what is on screen is it over the card, over the page.
        val focusSeen = dark.focusFill.compositeOver(dark.card.compositeOver(dark.page))
        // Positive control first: the screen can lag the idle composition by a frame, so wait until the card is on
        // it. Then a blank cell is not a scan of a screen that has not been drawn yet.
        awaitPixels("the card is drawn", short, dark.card.compositeOver(dark.page))
        assertEquals("no text drawn in the cell", 0, pixelsNear(short, seen))
        assertEquals("no focus fill in an unfocused cell", 0, pixelsNear(short, focusSeen))
        press(Key.DirectionRight)
        cell(ch3, 70).assertIsSelected()
        compose.onNodeWithTag(GuideTags.cellText(ch3, min(70)), useUnmergedTree = true).assertDoesNotExist()
        awaitPixels("the focus fill is drawn", short, focusSeen)
        assertEquals("no text drawn on the focus fill", 0, pixelsNear(short, dark.focusText))
        assertEquals("Test Movie 401", text(GuideTags.PANEL_TITLE))
        compose.onAllNodesWithText("Test Movie 401", useUnmergedTree = true).assertCountEquals(1)
        cell(ch3, 70).assertContentDescriptionContains("Test Movie 401, ", substring = true)
        // The neighbour it used to float over is still there to read, with its title.
        assertEquals("Test Movie 402", text(GuideTags.cellText(ch3, min(75))))
    }

    // Far right on channel 7, then the guide closed: what a reopen must not come back to.
    private fun scrollFarRight() {
        repeat(6) { press(Key.DirectionRight) }
        cell(CH7, 240).assertIsSelected()
    }

    private fun assertFreshOpen() {
        compose.waitUntil(TIMEOUT_MS) {
            vm.snapshot.value.focus
                ?.cellStartMs == min(60)
        }
        compose.waitForIdle()
        cell(CH7, 60).assertIsSelected()
        assertEquals(min(60), (vm.snapshot.value.state as GuideState.Ready).viewportStartMs)
    }

    @Test
    fun reopeningAfterAGuideKeyCloseStartsFresh() {
        // As on the device: the measured build, the guide closed (the Guide key) and opened again (Back) later. Nothing
        // here goes by the clock, so the reopen follows at once.
        showReady(CH7, measure = true)
        scrollFarRight()
        compose.runOnIdle { showing.value = false }
        compose.waitForIdle()
        compose.runOnIdle {
            openedAt.longValue = 2L
            showing.value = true
        }
        assertFreshOpen()
    }

    @Test
    fun aCloseAndReopenInOneFrameStartsFresh() {
        // Live TV closed and opened the guide between two frames: the slot never left the screen, but this is a new
        // opening (a new open time), and it must open afresh.
        showReady(CH7)
        scrollFarRight()
        compose.runOnIdle { openedAt.longValue = 2L }
        assertFreshOpen()
    }

    @Test
    fun slateReadsOffAirUntil() {
        showReady(CH9)
        press(Key.DirectionRight)
        cell(CH9, 150).assertIsSelected()
        val slate = text(GuideTags.cellText(CH9, min(150)))
        assertEquals("OFF THE AIR", slate)
        assertTrue(text(GuideTags.PANEL_TITLE).startsWith("Off the air until "))
        // Nothing to watch or read about: the hint says what Back does (here, back to the playing channel) and Menu.
        assertEquals("Back To what's playing   Menu Open the menu", text(GuideTags.HINT))
    }

    @Test
    fun selectOnNowCellAsksToTuneItsChannel() {
        showReady(CH7)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        compose.waitUntil(TIMEOUT_MS) { tuned.isNotEmpty() }
        assertEquals(listOf(CH9), tuned.toList())
    }

    @Test
    fun selectOnALaterProgramAsksBeforeItTunes() {
        showReady(CH7)
        press(Key.DirectionRight)
        assertEquals("Test Movie 103", text(GuideTags.PANEL_TITLE))
        // The hint says what OK will do on a program that has not begun.
        assertTrue(text(GuideTags.HINT), text(GuideTags.HINT).startsWith("OK Options"))

        press(Key.DirectionCenter)

        // SPEC Q21: the dialog is over the guide, at x 116 to 556 dp, and nothing has tuned.
        compose.onNodeWithTag(GuideTags.PROGRAMME_DIALOG).assertExists()
        compose.onNodeWithTag(GuideTags.programmeRow(0)).assertIsSelected()
        compose.onNodeWithTag(GuideTags.programmeRow(1)).assertIsNotSelected()
        assertTrue("nothing tunes until a row is chosen", tuned.isEmpty())

        // Back closes it and the guide is as it was.
        press(Key.Back)
        compose.onNodeWithTag(GuideTags.PROGRAMME_DIALOG).assertDoesNotExist()
        cell(CH7, 90).assertIsSelected()
        assertTrue(tuned.isEmpty())

        // Watch channel tunes the channel.
        press(Key.DirectionCenter)
        press(Key.DirectionCenter)
        compose.waitUntil(TIMEOUT_MS) { tuned.isNotEmpty() }
        assertEquals(listOf(CH7), tuned.toList())
    }

    @Test
    fun cancelInTheProgrammeDialogClosesItAndTunesNothing() {
        showReady(CH7)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        compose.onNodeWithTag(GuideTags.programmeRow(1)).assertIsSelected()

        press(Key.DirectionCenter)

        compose.onNodeWithTag(GuideTags.PROGRAMME_DIALOG).assertDoesNotExist()
        assertTrue(tuned.isEmpty())
        cell(CH7, 90).assertIsSelected()
    }

    @Test
    fun theProgrammeDialogStaysLeftOfTheNowPlayingTube() {
        showReady(CH7)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)

        val card = compose.onNodeWithTag(GuideTags.programmeRow(0)).getBoundsInRoot()
        val tube = compose.onNodeWithTag(GuideTags.TUBE, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("row ${card.right} clears the tube ${tube.left}", card.right.value < tube.left.value)
    }

    @Test
    fun focusMoveRecomposesOnlyTwoCells() {
        showReady(CH7)
        composed.clear()
        press(Key.DirectionRight)
        cell(CH7, 90).assertIsSelected()
        // Not the grid's body either (BODY would be in the map): the move changed the focus, not the frame.
        // The cell that lost the focus and the one that took it; no row and no other cell.
        assertEquals(mapOf("${CH7.value}@${min(60)}" to 1, "${CH7.value}@${min(90)}" to 1), composed.toMap())
    }

    @Test
    fun aMoveRecomposesTheTwoCellsThePanelAndTheHintOnly() {
        showReady(CH7)
        // Right (a later cell: the hint changes to Options), then Down (on to channel 9, still in the window:
        // no row moves).
        for ((key, to) in listOf(Key.DirectionRight to cell(CH7, 90), Key.DirectionDown to cell(CH9, 0))) {
            val traced = traceComposition { press(key) }
            to.assertIsSelected()
            Log.i(LOG_TAG, "$key: $traced")
            // Something composed (the cells at least): if the compiler's markers change shape, this fails, rather than
            // the filtered checks below passing on nothing.
            assertTrue("no composition was traced", traced.all.isNotEmpty())
            val roots = traced.guideRoots
            // Each cell recomposes on its own (it reads only whether it is focused), and nothing over or around the
            // cells does: not their row, the channel column, the clock strip, the now line or the grid.
            assertEquals("$key: $roots", 2, roots.count { it == "ui.GuideCellView" })
            val others = roots.filterNot { it == "ui.GuideCellView" || it.startsWith("ui.DetailsPanel") }
            assertTrue("$key: $roots", others.all { it.startsWith("ui.HintRow") })
            // The menu sheet is not composed while it is closed, and a move on the grid never touches it.
            assertTrue("$key: $roots", roots.none { it.startsWith("ui.GuideMenu") || it.startsWith("ui.MenuRow") })
        }
    }

    /**
     * Every text on screen by node, its tag (or its text) and the paragraphs it is laid out in now; none for a text
     * that has never been measured (a title in a cell with no room for one).
     */
    private fun laidOut(): Map<Int, Pair<String, Any?>> =
        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .associate { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                val text = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.joinToString("")
                val name = node.config.getOrElse(SemanticsProperties.TestTag) { text }
                node.id to (name to layouts.singleOrNull()?.multiParagraph)
            }

    @Test
    fun aFocusMoveDoesNotLayOutTheCellsTextsAgain() {
        showReady(CH7)
        for (key in listOf(Key.DirectionRight, Key.DirectionDown)) {
            val before = laidOut()
            press(key)
            val after = laidOut()
            // Laid out again: new paragraphs for a text that was there before (one that changed, or one re-measured).
            val again =
                after
                    .filter { (id, now) -> before[id]?.let { it.second !== now.second } == true }
                    .values
                    .map { it.first }
            Log.i(LOG_TAG, "$key: ${again.size} of ${after.size} texts laid out again: $again")
            // The two cells whose focus changed only change colour: that is drawn, not laid out. The panel and the hint
            // say something else, and are laid out again for it.
            assertEquals("$key: $again", emptyList<String>(), again.filter { it.startsWith(CELL_TEXT) })
        }
    }

    @Test
    fun aCellPagedOutOfViewDoesNotLayItsTitleOut() {
        showReady(CH7)
        // Channel 9's first program (0 to 150 minutes) shows its title from 60 to 150 on the two-hour page (60 to 180);
        // a page to 180 leaves none of it in view, so it is compact there and its title is not measured at all (not
        // measured to no width). Channel 7's cells at 90, 120 and 150 are still on the first page;
        // the one at 180 pages.
        repeat(3) { press(Key.DirectionRight) }
        val title = laidOut().entries.single { it.value.first == GuideTags.cellText(CH9, min(0)) }.key
        val paragraphs = laidOut().getValue(title).second
        assertNotNull("laid out while in view", paragraphs)
        assertEquals(min(60), (vm.snapshot.value.state as GuideState.Ready).viewportStartMs)
        press(Key.DirectionRight)
        assertEquals(min(180), (vm.snapshot.value.state as GuideState.Ready).viewportStartMs)
        assertTrue("laid out again", laidOut().getValue(title).second === paragraphs)
    }

    @Test
    fun horizontalPageRecomposesNoCells() {
        showReady(CH7)
        // 60 -> 90 -> 120 -> 150 stay on the first page (60 to 180); the cell at 180 starts past it,
        // so that move pages.
        repeat(3) { press(Key.DirectionRight) }
        cell(CH7, 150).assertIsSelected()
        assertEquals(min(60), (vm.snapshot.value.state as GuideState.Ready).viewportStartMs)
        composed.clear()

        press(Key.DirectionRight)

        assertEquals(min(180), (vm.snapshot.value.state as GuideState.Ready).viewportStartMs)
        cell(CH7, 180).assertIsSelected()
        // Only the two cells whose focus changed; every other cell of every row kept its composition, and none was
        // brought into it: the page moved the rows in the layout phase. Not the grid's body either: a page is the same
        // grid frame.
        assertEquals(mapOf("${CH7.value}@${min(150)}" to 1, "${CH7.value}@${min(180)}" to 1), composed.toMap())
    }

    /** Logos known to [known], each decoded only once [release] is counted down: the test says when one "arrives". */
    private class GatedLoader(
        private val known: Set<String>,
        private val release: CountDownLatch,
        val asked: MutableList<String>,
    ) : MarkLoader {
        override fun keys(): Set<String> = known

        override fun load(key: String): ImageBitmap? {
            asked += key
            release.await(LOAD_TIMEOUT_S, TimeUnit.SECONDS)
            return TestBitmap
        }
    }

    // The keys the loader was asked to load, in order.
    private val asked = CopyOnWriteArrayList<String>()

    private fun markCache(
        release: CountDownLatch,
        vararg known: String,
    ) = MarkCache(GatedLoader(known.toSet(), release, asked), CoroutineScope(SupervisorJob()), loadWork)

    private fun mark(channel: ChannelId) = compose.onNodeWithTag(GuideTags.channelMark(channel))

    private fun markShows(
        channel: ChannelId,
        kind: MarkKind,
    ) = mark(channel).fetchSemanticsNode().config.getOrNull(MarkKindKey) == kind

    @Test
    fun aStarterWithALogoDrawsItAfterItArrives() {
        val release = CountDownLatch(1)
        marks = markCache(release, "little-farm")
        fake.channel(CH5, 5, (0L until 600L step 60).map { program(it, it + 60, 200) }, recipeKey = "little-farm")
        show(CH5)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()
        mark(CH5).assert(SemanticsMatcher.expectValue(MarkKindKey, MarkKind.Initials))

        release.countDown()

        compose.waitUntil(TIMEOUT_MS) { markShows(CH5, MarkKind.Logo) }
        mark(CH5).assert(SemanticsMatcher.expectValue(MarkKindKey, MarkKind.Logo))
    }

    @Test
    fun aCustomChannelKeepsItsInitials() {
        val release = CountDownLatch(1)
        marks = markCache(release, "little-farm")
        fake.channel(CH5, 5, (0L until 600L step 60).map { program(it, it + 60, 200) })
        show(CH5)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        release.countDown()
        compose.waitForIdle()
        assertEquals("no logo is asked for a custom channel", emptyList<String>(), asked.toList())
        mark(CH5).assert(SemanticsMatcher.expectValue(MarkKindKey, MarkKind.Initials))
    }

    @Test
    fun aStarterWhoseKeyHasNoFileKeepsItsInitials() {
        val release = CountDownLatch(1)
        marks = markCache(release, "little-farm")
        fake.channel(CH5, 5, (0L until 600L step 60).map { program(it, it + 60, 200) }, recipeKey = "no-such-logo")
        show(CH5)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        release.countDown()
        compose.waitForIdle()
        assertEquals("a key with no file is never loaded", emptyList<String>(), asked.toList())
        mark(CH5).assert(SemanticsMatcher.expectValue(MarkKindKey, MarkKind.Initials))
    }

    @Test
    fun theDialDrawsTheNumbersAndTheGridDoesNotDrawThemOrTheName() {
        val wide = ChannelId("ch-123")
        fake.channel(wide, 123, (0L until 600L step 30).map { program(it, it + 30, 600) })
        show(wide)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()

        // The dial has the numbers (it draws them, so a screen reader hears them in the panel, once), and the mark sits
        // after it inside the column; no number text is in the grid.
        compose.onNodeWithTag(GuideTags.DIAL).assertExists()
        val mark = mark(wide).getBoundsInRoot()
        val columnLeft = ScreenLayout.safeArea(DpSize(HOST_WIDTH_DP.dp, HOST_HEIGHT_DP.dp)).left
        assertTrue("the mark is inside the column", mark.right <= columnLeft + ChannelColumnWidth)
        compose.onAllNodes(hasText("123") and hasAnyAncestor(hasTestTag(GuideTags.GRID))).assertCountEquals(0)
        // The panel says the channel's name (with its number); the grid does not draw it.
        compose
            .onAllNodes(hasText("Test Channel 123", substring = true) and hasAnyAncestor(hasTestTag(GuideTags.GRID)))
            .assertCountEquals(0)
    }

    // The vertical centre, in dp of the window, of the amber pixels inside [box] (the dial's focus pill), from the
    // window's drawing (captureToImage needs API 26).
    private fun amberCentreDp(box: androidx.compose.ui.unit.DpRect): Float {
        val density = compose.density.density
        var top = Int.MAX_VALUE
        var bottom = Int.MIN_VALUE
        compose.runOnUiThread {
            val view = compose.activity.window.decorView
            val config = android.graphics.Bitmap.Config.ARGB_8888
            val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, config)
            view.draw(android.graphics.Canvas(bitmap))
            val x0 = (box.left.value * density).toInt()
            val x1 = (box.right.value * density).toInt()
            for (y in (box.top.value * density).toInt()..(box.bottom.value * density).toInt()) {
                if ((x0 until x1).any { isAmber(bitmap.getPixel(it, y)) }) {
                    top = minOf(top, y)
                    bottom = maxOf(bottom, y)
                }
            }
        }
        assertTrue("no amber pill in the dial", top <= bottom)
        return (top + bottom) / 2f / density
    }

    // Where the amber pixels are, as runs of dp from the top of [box].
    private fun amberRunsDp(box: androidx.compose.ui.unit.DpRect): List<String> {
        val density = compose.density.density
        val ys = mutableListOf<Int>()
        compose.runOnUiThread {
            val view = compose.activity.window.decorView
            val config = android.graphics.Bitmap.Config.ARGB_8888
            val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, config)
            view.draw(android.graphics.Canvas(bitmap))
            val x0 = (box.left.value * density).toInt()
            val x1 = (box.right.value * density).toInt()
            for (y in (box.top.value * density).toInt()..(box.bottom.value * density).toInt()) {
                if ((x0 until x1).any { isAmber(bitmap.getPixel(it, y)) }) ys += y
            }
        }
        val runs = mutableListOf<String>()
        var start = -1
        var prev = -1
        for (y in ys + Int.MAX_VALUE) {
            if (start >= 0 && y != prev + 1) {
                runs += "${((start / density) - box.top.value).toInt()}-${((prev / density) - box.top.value).toInt()}"
                start = -1
            }
            if (start < 0 && y != Int.MAX_VALUE) start = y
            prev = y
        }
        return runs
    }

    private fun isAmber(pixel: Int): Boolean {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return r > 230 && g in 150..210 && b < 100
    }

    @Test
    fun theFocusedRowSitsOnTheDialsCentreAtTheFirstAMiddleAndTheLastChannel() {
        lineup()
        listOf(11, 13, 15).forEach { n ->
            fake.channel(ChannelId("ch-$n"), n, (0L until 600L step 60).map { program(it, it + 60, 500 + n) })
        }
        show(ch3)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()

        fun assertCentred(channel: ChannelId) {
            val focus = checkNotNull(vm.snapshot.value.focus)
            assertEquals(channel, focus.channel)
            val tag = GuideTags.cell(channel, focus.cellStartMs)
            compose.waitUntil(TIMEOUT_MS) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
            val row = compose.onNodeWithTag(tag).getBoundsInRoot()
            val dial = compose.onNodeWithTag(GuideTags.DIAL).getBoundsInRoot()
            // The pill sits on the dial's middle slot, at the centre of the dial.
            val pill = (dial.top.value + dial.bottom.value) / 2
            val rowCentre = (row.top.value + row.bottom.value) / 2
            assertEquals("the row of $channel", pill, rowCentre, 1.5f)
            // And it is drawn there: the amber pill's own pixels, not where the layout says it would be.
            val drawn = amberCentreDp(dial)
            val state = vm.snapshot.value.state as GuideState.Ready
            val seen =
                "first ${state.firstVisibleRow} of ${state.model.rows.size}, dial top ${dial.top.value}, " +
                    "amber rows ${amberRunsDp(dial)}"
            assertEquals("the drawn pill of $channel ($seen)", rowCentre, drawn, 1.5f)
        }
        assertCentred(ch3)
        repeat(3) { press(Key.DirectionDown) }
        compose.waitForIdle()
        assertCentred(CH9)
        val lastChannel = ChannelId("ch-15")
        repeat(LINEUP_LENGTH) {
            if (vm.snapshot.value.focus
                    ?.channel != lastChannel
            ) {
                press(Key.DirectionDown)
            }
        }
        compose.waitForIdle()
        assertEquals(
            lastChannel,
            vm.snapshot.value.focus
                ?.channel,
        )
        assertCentred(lastChannel)
    }

    @Test
    fun minuteTickRecomposesOnlyChangedCells() {
        // Ten seconds before 66 minutes, when channel 2's first program ends and its second begins.
        clockMs = min(65) + 50_000
        lineup()
        val ch2 = ChannelId("ch-2")
        fake.channel(ch2, 2, listOf(program(0, 66, 500), program(66, 600, 501)))
        // Five rows, all in view. Open on channel 2 as before, so its cells are the ones in the focused row.
        show(ch2)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()
        val before = (vm.snapshot.value.state as GuideState.Ready).model
        composed.clear()

        // The tick due at 66 minutes reads the clock past it and rebuilds the model.
        clockMs = min(66) + 5_000
        compose.waitUntil(TICK_TIMEOUT_MS) { (vm.snapshot.value.state as GuideState.Ready).nowMs == clockMs }
        compose.waitForIdle()

        val after = (vm.snapshot.value.state as GuideState.Ready).model
        assertTrue("the tick rebuilt the model", after !== before)
        assertTrue("the rebuilt frame reached the grid", (composed[BODY] ?: 0) > 0)
        // The rebuilt model and its cells are equal to the old ones, so the grid and its cells skip by equality; only
        // the two whose on-now state flipped (read from the clock) compose again, and both do.
        val flipped = setOf("${ch2.value}@${min(0)}", "${ch2.value}@${min(66)}")
        val cells = composed.keys.filter { it != BODY }
        assertEquals(flipped, cells.toSet())
    }

    @Test
    fun aFillInThatChangesOneRowRecomposesOnlyThatRowsCells() {
        // Rows of one long program are the same before and after the fill-in; only channel 7's grows past 3 hours.
        fake.channel(ch3, 3, listOf(program(0, 600, 400)))
        fake.channel(CH5, 5, listOf(program(0, 600, 200)))
        fake.channel(CH7, 7, (0L until 600L step 30).map { program(it, it + 30, 100 + (it / 30).toInt()) })
        fake.channel(CH9, 9, listOf(program(0, 600, 300)))
        fake.cachedUntilMs = min(180)
        schedule.gate = CompletableDeferred()
        show(CH5)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()
        composed.clear()

        schedule.gate?.complete(Unit)
        compose.waitUntil(TIMEOUT_MS) { (vm.snapshot.value.state as GuideState.Ready).model.complete }
        compose.waitForIdle()

        val cells = composed.keys.filter { it != BODY }
        assertTrue("the grown row composed its new cells", cells.isNotEmpty())
        assertTrue("only channel 7's cells: $cells", cells.all { it.startsWith("${CH7.value}@") })
    }

    @Test
    fun loadingAndEmptyStates() {
        // Nothing built yet, and the build held back: the guide says it is loading, with the way out shown.
        fake.nothingCached = true
        schedule.gate = CompletableDeferred()
        lineup()
        show(CH7)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state == GuideState.Loading }
        compose.waitForIdle()
        compose.onNodeWithTag(GuideTags.LOADING).assertExists()
        schedule.gate?.complete(Unit)
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value.state is GuideState.Ready }
        compose.waitForIdle()
        compose.onNodeWithTag(GuideTags.LOADING).assertDoesNotExist()
        cell(CH7, 60).assertIsSelected()

        // Nobody signed in: nothing to show, said plainly.
        compose.runOnUiThread { vm.close() }
        fake.signedOut = true
        compose.runOnUiThread { vm.open(CH7) }
        compose.waitUntil(TIMEOUT_MS) { vm.snapshot.value == GuideSnapshot(GuideState.Empty, null) }
        compose.waitForIdle()
        compose.onNodeWithTag(GuideTags.EMPTY).assertExists()
        compose.onNodeWithTag(GuideTags.GRID).assertDoesNotExist()
    }

    private fun title(
        n: Int,
        anchor: Boolean = false,
    ) = HeldTitle(CanonicalId.parse(n.toString(16).padStart(32, '0')), "Show $n", n * 3_600_000L, anchor)

    // A shelf telling [channel] it holds [hours] hours of [titles] titles.
    private fun shelf(
        channel: ChannelId,
        hours: Long,
        titles: Int,
        homes: HomeShows,
        top: List<HeldTitle> = emptyList(),
    ) = ShelfHoldings(mapOf(channel to ChannelHoldings(hours * 3_600_000L, titles, homes, top, Long.MAX_VALUE)))

    private fun fontSizeOf(tag: String): Float {
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts
            .single()
            .layoutInput.style.fontSize.value
    }

    private fun lineCountOf(tag: String): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts.single().lineCount
    }

    private fun awaitHoldings() {
        compose.waitUntil(TIMEOUT_MS) {
            compose
                .onAllNodesWithTag(GuideTags.CHANNEL_PANEL_HOURS, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun theChannelBoxShowsHoursTitlesAndTheShowsThatLiveThere() {
        val homes = listOf(title(1, anchor = true), title(2), title(3), title(4), title(5), title(6))
        holdings =
            shelf(CH5, 412, 37, HomeShows.Known(37, homes))
        showReady(CH5)

        press(Key.DirectionLeft)
        awaitHoldings()

        assertEquals("412 hours of programmes (about 17 days) · 37 titles", text(GuideTags.CHANNEL_PANEL_HOURS))
        assertEquals("Home to:", text(GuideTags.CHANNEL_PANEL_LIST_LABEL))
        assertEquals("Show 1, Show 2, Show 3, Show 4, Show 5, Show 6 + 31 more", text(GuideTags.CHANNEL_PANEL_LIST))
        assertEquals("Test Channel 5", text(GuideTags.CHANNEL_PANEL_NAME))
        // 11 sp for the hours and the label, 13 sp for the titles; nothing under 10 sp.
        assertEquals(11f, fontSizeOf(GuideTags.CHANNEL_PANEL_HOURS), 0f)
        assertEquals(11f, fontSizeOf(GuideTags.CHANNEL_PANEL_LIST_LABEL), 0f)
        assertEquals(13f, fontSizeOf(GuideTags.CHANNEL_PANEL_LIST), 0f)
        assertTrue(lineCountOf(GuideTags.CHANNEL_PANEL_LIST) <= 2)
    }

    @Test
    fun aChannelWithNoHomesIsMostlyItsBiggestTitlesAndUnderTwoDaysShowsNoDays() {
        val top = (1..6).map { title(it) }
        holdings = shelf(CH7, 40, 9, HomeShows.Known(0, emptyList()), top)
        showReady(CH7)

        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        awaitHoldings()

        assertEquals("40 hours of programmes · 9 titles", text(GuideTags.CHANNEL_PANEL_HOURS))
        assertEquals("Mostly:", text(GuideTags.CHANNEL_PANEL_LIST_LABEL))
        assertEquals("Show 1, Show 2, Show 3, Show 4, Show 5, Show 6 + 3 more", text(GuideTags.CHANNEL_PANEL_LIST))
    }

    @Test
    fun theListNeverRunsPastTwoLines() {
        val long = (1..6).map { title(it).copy(name = "A Very Long Show Name $it Of The Night") }
        holdings = shelf(CH5, 50, 90, HomeShows.Known(90, long))
        showReady(CH5)

        press(Key.DirectionLeft)
        awaitHoldings()

        assertEquals(2, lineCountOf(GuideTags.CHANNEL_PANEL_LIST))
    }

    @Test
    fun aChannelWhoseHomesAreUnknownShowsTheHoursLineAndNoList() {
        holdings = shelf(CH5, 412, 37, HomeShows.Unknown, listOf(title(1)))
        showReady(CH5)

        press(Key.DirectionLeft)
        awaitHoldings()

        assertEquals("412 hours of programmes (about 17 days) · 37 titles", text(GuideTags.CHANNEL_PANEL_HOURS))
        compose.onAllNodesWithTag(GuideTags.CHANNEL_PANEL_LIST_LABEL, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithTag(GuideTags.CHANNEL_PANEL_LIST, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun aChannelThatIsOffShowsItsNameAndNoHoldings() {
        holdings = ShelfHoldings(emptyMap())
        showReady(CH5)

        press(Key.DirectionLeft)
        compose.waitForIdle()
        Thread.sleep(REST_AFTER_MS)
        compose.waitForIdle()

        assertEquals("Test Channel 5", text(GuideTags.CHANNEL_PANEL_NAME))
        compose.onAllNodesWithTag(GuideTags.CHANNEL_PANEL_HOURS, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithTag(GuideTags.CHANNEL_PANEL_LIST, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun theHoldingsGoWhenTheFocusLeavesTheColumn() {
        holdings = shelf(CH5, 5, 1, HomeShows.Known(1, listOf(title(1))))
        showReady(CH5)
        press(Key.DirectionLeft)
        awaitHoldings()

        press(Key.DirectionRight)

        compose.onNodeWithTag(GuideTags.CHANNEL_PANEL).assertDoesNotExist()
        press(Key.DirectionLeft)
        compose.onAllNodesWithTag(GuideTags.CHANNEL_PANEL_HOURS, useUnmergedTree = true).assertCountEquals(0)
    }

    private fun nameTop() =
        compose
            .onNodeWithTag(GuideTags.CHANNEL_PANEL_NAME, useUnmergedTree = true)
            .getBoundsInRoot()
            .top

    @Test
    fun theNameStaysPutWhenTheHoldingsArriveAndOnAChannelWithNone() {
        val gate = GatedHoldings(shelf(CH5, 412, 37, HomeShows.Known(1, listOf(title(1)))).held)
        holdings = gate
        showReady(CH5)

        press(Key.DirectionLeft)
        compose.waitForIdle()
        Thread.sleep(REST_AFTER_MS)
        compose.waitForIdle()
        compose.onAllNodesWithTag(GuideTags.CHANNEL_PANEL_HOURS, useUnmergedTree = true).assertCountEquals(0)
        val before = nameTop()

        gate.open.complete(Unit)
        awaitHoldings()
        assertEquals("the name does not move when the holdings arrive", before, nameTop())

        // Channel 7 holds nothing in this lineup: the box has no holdings lines and the name is where it was.
        press(Key.DirectionDown)
        compose.waitForIdle()
        Thread.sleep(REST_AFTER_MS)
        compose.waitForIdle()
        assertEquals("Test Channel 7", text(GuideTags.CHANNEL_PANEL_NAME))
        compose.onAllNodesWithTag(GuideTags.CHANNEL_PANEL_HOURS, useUnmergedTree = true).assertCountEquals(0)
        assertEquals("a channel with no holdings puts its name in the same place", before, nameTop())
    }

    private companion object {
        const val REST_AFTER_MS = 600L
        const val LOAD_TIMEOUT_S = 10L

        // A 64 x 64 stand-in for a decoded logo; the guide only draws it.
        val TestBitmap: ImageBitmap = ImageBitmap(64, 64)

        // A 1080p TV at xhdpi. Cell widths scale with the screen, so a smaller emulator (CI's default profile) would
        // make the focused cell compact; the screen is hosted at this size whatever the device is.
        const val LINEUP_LENGTH = 7
        const val HOST_WIDTH_DP = 960
        const val HOST_HEIGHT_DP = 540

        // Where live TV lays its picture on that screen, as it tells the guide.
        val HOLE = ScreenLayout.pictureRect(DpSize(HOST_WIDTH_DP.dp, HOST_HEIGHT_DP.dp))
        const val TIMEOUT_MS = 5_000L
        const val PROPERTIES_SLOT = "test:properties:"
        const val PRESS_MS = 50L
        const val BODY = "body"
        const val LOG_TAG = "GuideScreenTest"

        // Tight: an unfocused cell's fill (Cream at 8% over dark) is within 24 of Ink; a looser scan counted it.
        const val PIXEL_SLACK = 8
        const val CELL_TEXT = "guide:cellText:"
        const val TICK_TIMEOUT_MS = 20_000L

        // Two of the ~6 s cycles seen on the device (#438), and the deferrals after a move.
        const val REST_MS = 13_000L
        const val SETTLE_MS = 1_500L
        const val REST_STEP_MS = 100L
        const val FORCE_ACCESSIBILITY = "accessibilityForceEnabledForTesting"
    }
}

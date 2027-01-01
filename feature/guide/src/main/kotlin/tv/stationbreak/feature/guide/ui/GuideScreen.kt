// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SnapshotMutationPolicy
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import tv.stationbreak.core.domain.SyncNowState
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.HintPairGap
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.LocalScreenFit
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.ScreenFit
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.SetKeyHint
import tv.stationbreak.core.ui.TubeKind
import tv.stationbreak.core.ui.TubeVideoFrame
import tv.stationbreak.core.ui.chip.ChipMark
import tv.stationbreak.core.ui.spokenHint
import tv.stationbreak.feature.guide.CellDetails
import tv.stationbreak.feature.guide.CellKind
import tv.stationbreak.feature.guide.GUIDE_VIEWPORT_SPAN
import tv.stationbreak.feature.guide.GUIDE_VISIBLE_ROWS
import tv.stationbreak.feature.guide.GuideFocus
import tv.stationbreak.feature.guide.GuideSnapshot
import tv.stationbreak.feature.guide.GuideState
import tv.stationbreak.feature.guide.R
import tv.stationbreak.feature.guide.indexOf
import tv.stationbreak.feature.guide.isAwayFrom
import tv.stationbreak.feature.guide.leftGoesToChannel
import kotlin.math.abs
import kotlin.math.ceil
import tv.stationbreak.core.ui.R as UiR

// The guide's layout in dp (the guide UX notes, on a 960 x 540 dp screen with a 5% safe area).
internal val ChannelColumnWidth = DialWidth + DialGap + BayWidth + ChannelTileGap

/**
 * The band the visible rows share; each row is an equal part of it, so the grid body keeps its height. Five rows at
 * the spec's 84 px pitch (SPEC 4.1) are 210 dp; each row is 42 dp, the cell's 4.5 dp inset above and below being the
 * gap, so a cell is 33 dp tall.
 */
internal val RowsBandHeight: Dp = 210.dp
internal val RowHeight: Dp = RowsBandHeight / GUIDE_VISIBLE_ROWS
internal val ClockHeight = 20.dp
internal val TopGap = 11.dp
internal val HintGap = 12.dp
internal val HintHeight = 33.dp

// The clear space between the info panel and the Now Playing tube (SPEC §4.1, 44 px): the panel is narrowed by it, the
// tube does not move.
private val PanelGap = 22.dp

// How far (dp) the hole may sit from the tube's corner of the screen: rounding, not placement.
private const val CORNER_SLACK = 0.5f

// The farthest a time is placed from the origin: a backstop only. Compose cannot lay out a width past 2^18 px, so a
// cell years long would throw; a day is 9,360 dp on a 960 dp screen, so 60,000 dp (6+ days) is beyond anything drawn.
internal val MaxGridWidth = 60_000.dp

/**
 * Where the guide's parts go on a screen, from the shared safe area and the [hole] live TV laid its picture in (screen
 * dp): the panel takes the band from the safe area's left edge to the hole, as tall as the hole reaches down, and the
 * clock strip and the grid start below it. Live owns where the picture is; the guide only lays out around it. Times
 * become widths at [viewportWidth] per [GUIDE_VIEWPORT_SPAN]: about 6.5 dp a minute (780 dp over 120 minutes) on a 960
 * dp-wide screen. The hole is taken to be in the screen's top-right corner, where `ScreenLayout.pictureRect` puts
 * it (one elsewhere keeps its size and is moved there), and the guide is laid out left to right whatever the layout
 * direction, as that corner and its hole are.
 */
@Immutable
internal class GuideGeometry(
    screen: DpSize,
    hole: DpRect,
    fit: ScreenFit = ScreenFit.Safe,
) {
    val safe: DpRect = ScreenLayout.safeArea(screen, fit)

    /**
     * Where the deck (the clock strip, the rows and the footer) ends: the safe area's right edge, or the tube's (the
     * bleed margin in from the screen) where that is nearer. 912 dp on Safe and 920 on Edge, so the rows, their
     * backings and the time header all end together, and nothing runs on past it.
     */
    val deckRight: Dp = minOf(safe.right, screen.width - ScreenLayout.BLEED_X)

    // The panel takes the band left of the Now Playing tube and the grid starts below it, so the tube is taken as
    // sitting in the screen's top-right corner, at the bleed margin, where live puts it (`ScreenLayout.pictureRect`),
    // with the size it was given. One that sits elsewhere (say the guide slot gains padding) is moved there and noted,
    // not refused (#442). A screen too narrow to leave the panel any room gives a panel of no width.
    // (The tube is the one the picture hole sits in.)
    val tube: DpRect = ScreenLayout.tubeOf(hole)

    /** Where the tube stands: the screen's top-right corner at the bleed margin (`ScreenLayout.pictureTube`). */
    val corner: DpRect = ScreenLayout.pictureTube(screen)

    private val inCorner: Boolean =
        abs(tube.top.value - corner.top.value) <= CORNER_SLACK &&
            abs(tube.right.value - corner.right.value) <= CORNER_SLACK

    init {
        // Host tests have no Log, hence runCatching.
        if (!inCorner) runCatching { Log.w("SBGUIDE", "picture hole not in the safe area's corner; moved there") }
    }

    val panelWidth: Dp = (corner.left - safe.left - PanelGap).coerceAtLeast(0.dp)
    val topHeight: Dp = tube.bottom - tube.top
    val viewportWidth: Dp = deckRight - safe.left - ChannelColumnWidth
    val spanMs: Long = GUIDE_VIEWPORT_SPAN.inWholeMilliseconds

    /** How wide [ms] of time is on the grid. */
    fun widthOf(ms: Long): Dp {
        val width = viewportWidth * (ms.toFloat() / spanMs)
        if (width.value !in -MaxGridWidth.value..MaxGridWidth.value) {
            // Loud, not silent: a time this far out is a bug upstream (#429). No times or titles in the line. Host
            // tests have no Log, hence runCatching.
            runCatching { Log.w("SBGUIDE", "grid width out of range; clamped") }
        }
        return width.coerceIn(-MaxGridWidth, MaxGridWidth)
    }

    /** The time a break must last to be drawn [CompactBelow] wide or wider: a shorter one is not a focus stop. */
    val narrowBreakBelowMs: Long = ceil(CompactBelow.value / viewportWidth.value * spanMs).toLong()
}

/**
 * The guide: the details [panel] top-left, the picture's place top-right, the clock strip above the time columns, the
 * grid of [snapshot] below, and the hint row. The grid reads [snapshot] as one value, so a model and a focus from
 * different moments are never drawn together; each cell reads only whether it is the focused one, so a move recomposes
 * the two cells it touched and the panel. The [panel] holds the details of the focused cell once the focus has stayed
 * on it, and is null until then. While [settings] is open its sheet is drawn over the guide with [settingsValues] and
 * [syncNow].
 */
@Suppress("LongParameterList", "LongMethod") // The guide's flows, the overlay, the channel and the picture's hole.
@Composable
internal fun GuideScreen(
    snapshot: StateFlow<GuideSnapshot>,
    panel: StateFlow<CellDetails?>,
    current: ChannelId?,
    pictureHole: DpRect,
    settings: SettingsPanel? = null,
    settingsValues: SettingsValues = SettingsValues(),
    modifier: Modifier = Modifier,
    syncNow: SyncNowState = SyncNowState.Idle,
    channelBox: ChannelBoxReaders = ChannelBoxReaders(),
    onNarrowBreakBelow: (Long) -> Unit = {},
    firstVisitNote: Boolean = false,
    chipMarks: Flow<Map<String, ChipMark>> = emptyFlow(),
    onDemand: OnDemandEntry = OnDemandEntry.Hidden,
) {
    val shown = snapshot.collectAsStateWithLifecycle()
    // The snapshot is read inside the parts that draw it, never here, so this level does not recompose on a move.
    // No cell is focused while the focus is on the menu row, whatever cell it will return to.
    // Nor while it is on the channel column, whose own cell is outlined instead.
    val focusOf: () -> GuideFocus? =
        remember(shown) { { shown.value.let { if (it.menu != null || it.onChannel) null else it.focus } } }
    val channelFocusOf: () -> ChannelId? =
        remember(shown) {
            {
                shown.value
                    .takeIf { it.onChannel && it.menu == null }
                    ?.focus
                    ?.channel
            }
        }
    // The panel's variant, read as a state of its own so a move on the grid does not recompose this level.
    val onChannel by remember(shown) { derivedStateOf { shown.value.onChannel } }
    val noLibraries by remember(shown) { derivedStateOf { shown.value.noLibraries } }
    val filling by remember(shown) { derivedStateOf { shown.value.filling } }
    // The clock and the viewport as states of their own, so reading them is invalidated only when they change.
    val now = remember(shown) { derivedStateOf { (shown.value.state as? GuideState.Ready)?.nowMs } }
    val viewport =
        remember(shown) { derivedStateOf { (shown.value.state as? GuideState.Ready)?.viewportStartMs ?: 0L } }
    val nowOf: () -> Long? = remember(now) { { now.value } }
    val viewportOf: () -> Long = remember(viewport) { { viewport.value } }
    val stateOf: () -> GuideState = remember(shown) { { shown.value.state } }
    val snapshotOf: () -> GuideSnapshot = remember(shown) { { shown.value } }
    // Left to right whatever the device's language: the picture's hole is top-right in screen coordinates, and the
    // panel, the clock strip's times and the grid's time axis read from it leftwards and onwards, as on a cable guide.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.fillMaxSize().testTag(GuideTags.SCREEN)) {
            val fit = LocalScreenFit.current
            val geometry =
                remember(maxWidth, maxHeight, pictureHole, fit) {
                    GuideGeometry(DpSize(maxWidth, maxHeight), pictureHole, fit)
                }
            val narrowBreakBelow by rememberUpdatedState(onNarrowBreakBelow)
            LaunchedEffect(geometry) { narrowBreakBelow(geometry.narrowBreakBelowMs) }
            val colors = LocalGuideLook.current
            Box(Modifier.fillMaxSize().drawBehind { ground(pictureHole, colors) })
            // The Now Playing tube: its moulding over live's picture, which shows through the opening (SPEC §4.1).
            val tubeBox = geometry.corner
            TubeVideoFrame(
                TubeKind.Guide,
                day = LocalSetColors.current === SetColors.Day,
                modifier = Modifier.offset(tubeBox.left, tubeBox.top).testTag(GuideTags.TUBE),
            ) {}
            Column(
                Modifier
                    .offset(geometry.safe.left, geometry.corner.top)
                    .width(geometry.deckRight - geometry.safe.left),
            ) {
                // The panel takes the whole band: the description has the lines the menu row used to take (#756). Its
                // text keeps to the safe area's top, which is below the tube's top at the default fit.
                val textTop = (geometry.safe.top - geometry.corner.top).coerceAtLeast(0.dp)
                Spacer(Modifier.height(textTop))
                val panelSize = Modifier.size(geometry.panelWidth, geometry.topHeight - textTop)
                val kind = guidePanelOf(noLibraries, onChannel, firstVisitNote)
                val parts = TopPanelParts(panel, nowOf, snapshotOf, channelBox, chipMarks)
                TopPanel(kind, parts, panelSize, current)
                Spacer(Modifier.height(TopGap))
                GuideBody(
                    stateOf,
                    current,
                    geometry,
                    GridReaders(focusOf, viewportOf, nowOf, channelFocusOf),
                    NoGridWhy(noLibraries, filling),
                )
                Spacer(Modifier.height(HintGap))
                HintRow(snapshotOf, current, geometry.narrowBreakBelowMs, settingsValues.kidsOn, nowOf)
            }
            GuideMenuSheetHost(shown, settings == null, settingsValues.kidsOn, onDemand)
            // The Settings sheet stands where the menu sheet that opened it stood.
            settings?.let {
                GuideSettingsSheet(settingsValues, it.row.orNearest(settingsValues), syncNow, hub = it.hub)
            }
            // The Filler between shows screens (#1884) stand in the sheet's place the same way.
            settings?.filler?.let { GuideFillerSheet(it, settingsValues) }
            // The question before Remove PIN or Turn off Family Mode (#1296) stands over the sheet, as the pad does.
            settings?.question?.let { GuideFamilyQuestion(it) }
            // The Kids Mode PIN pad stands over the sheet, as the sign-out question does.
            settings?.pin?.let { GuideKidsPin(it) }
            // The reset of a forgotten PIN stands in the pad's place.
            settings?.reset?.let { GuideKidsPinReset(it) }
            // The hours screen (#789) stands in the sheet's place the same way.
            settings?.hours?.let { GuideHours(it, settingsValues) }
            // The user guide's QR screen (#1105) stands in the sheet's place the same way.
            if (settings?.guideShown == true) GuideUserGuide()
        }
    }
}

/**
 * The ground of the guide: a diagonal from [GuideColors.pageGradientStart] to [GuideColors.page] across the first 60%,
 * then [GuideColors.page]. The [hole] live TV laid its picture in is left clear. The picture itself stays dark.
 */
internal fun DrawScope.ground(
    hole: DpRect,
    colors: GuideColors,
) {
    val brush =
        Brush.linearGradient(
            0f to colors.pageGradientStart,
            0.6f to colors.page,
            1f to colors.page,
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
    val cleared =
        Path().apply {
            addRect(Rect(hole.left.toPx(), hole.top.toPx(), hole.right.toPx(), hole.bottom.toPx()))
        }
    clipPath(cleared, clipOp = ClipOp.Difference) {
        drawRect(brush)
    }
}

/** What the grid reads from the snapshot on its own, outside composition where it can. */
@Immutable
private class GridReaders(
    val focusOf: () -> GuideFocus?,
    val viewportOf: () -> Long,
    val nowOf: () -> Long?,
    val channelFocusOf: () -> ChannelId?,
)

/**
 * The same grid frame: the same model (by identity, never a deep compare), first row and clock. A focus move and a
 * horizontal page publish a new Ready that is the same frame, so the body is not recomposed for them: the viewport is
 * read on its own, in the layout and draw phases.
 */
private object SameGridFrame : SnapshotMutationPolicy<GuideState> {
    override fun equivalent(
        a: GuideState,
        b: GuideState,
    ): Boolean =
        if (a is GuideState.Ready && b is GuideState.Ready) {
            a.model === b.model &&
                a.firstVisibleRow == b.firstVisibleRow &&
                a.nowMs == b.nowMs
        } else {
            a == b
        }
}

/** Called each time the grid's body composes. Tests count compositions with it; null (the default) in the app. */
internal val LocalBodyComposed = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Why there may be no grid: no libraries (spec 26), or the first library sync still running (#1699). */
private data class NoGridWhy(
    val noLibraries: Boolean,
    val filling: Boolean,
)

/** The clock strip and the grid, or what stands in for them while there is no grid. Reads the state itself. */
@Composable
private fun GuideBody(
    stateOf: () -> GuideState,
    current: ChannelId?,
    geometry: GuideGeometry,
    readers: GridReaders,
    why: NoGridWhy,
) {
    val frame by remember(stateOf) { derivedStateOf(SameGridFrame, stateOf) }
    LocalBodyComposed.current?.invoke()
    val height = ClockHeight + RowHeight * GUIDE_VISIBLE_ROWS
    val state = frame
    val message = guideMessageOf(state, why.noLibraries, why.filling)
    when {
        message != null -> {
            Message(message.text, message.tag, height)
        }

        // An open on its way: nothing yet, so a quick open never flashes a loading line (a slow one says Loading).
        state !is GuideState.Ready -> {
            Spacer(Modifier.height(height))
        }

        else -> {
            GuideGrid(
                state.model,
                state.firstVisibleRow,
                current,
                geometry,
                readers.focusOf,
                readers.viewportOf,
                readers.nowOf,
                readers.channelFocusOf,
                Modifier.height(height),
            )
        }
    }
}

/** A line that stands where the grid goes: its copy and its test tag. */
internal enum class GuideMessage(
    @StringRes val text: Int,
    val tag: String,
) {
    Loading(R.string.guide_loading, GuideTags.LOADING),
    Empty(R.string.guide_empty, GuideTags.EMPTY),

    /** None of this TV's libraries is available (spec 26). */
    NoLibraries(R.string.guide_no_libraries, GuideTags.NO_LIBRARIES),
}

/**
 * The line that stands where the grid goes, or null when the grid (or nothing yet) is drawn: no libraries (spec 26)
 * whatever the schedule still holds, once the guide is open; else Loading or Empty as they are, except that an empty
 * guide says it is loading while the first library sync runs ([filling]: the days are not there yet, #1699).
 */
internal fun guideMessageOf(
    state: GuideState,
    noLibraries: Boolean,
    filling: Boolean = false,
): GuideMessage? =
    when {
        state == GuideState.Closed -> null
        noLibraries -> GuideMessage.NoLibraries
        state == GuideState.Loading -> GuideMessage.Loading
        state == GuideState.Empty -> if (filling) GuideMessage.Loading else GuideMessage.Empty
        else -> null
    }

/** A still line where the grid goes: no spinner, an animation costs frames on the older TV. */
@Composable
private fun Message(
    text: Int,
    tag: String,
    height: Dp,
) {
    Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(text),
            modifier = Modifier.testTag(tag),
            style = uiText(18.sp, FontWeight.Medium),
            color = LocalGuideLook.current.textSecondary,
        )
    }
}

/**
 * Whether Back goes to the menu row: the guide shows a grid or says it is empty, the focus is not on the menu already,
 * and it is not on the grid away from the playing cell (Back goes there first).
 */
private fun GuideSnapshot.isAtPlaying(current: ChannelId?): Boolean =
    (state is GuideState.Ready || state == GuideState.Empty) && menu == null && !isAwayFrom(current)

/** Which hint the focused cell calls for: what OK does on it, as `GuideViewModel.select` does it. */
internal enum class HintKind { Watch, WatchChannel, Properties, BackOnly }

internal fun hintKindOf(
    snapshot: GuideSnapshot,
    kidsOn: Boolean = false,
): HintKind {
    val ready = snapshot.state as? GuideState.Ready
    val located = snapshot.focus?.let { ready?.model?.indexOf(it) }
    // On the menu row OK does what the entry says by itself.
    if (ready == null || located == null || snapshot.menu != null) return HintKind.BackOnly
    val cell = ready.model.rows[located.first].cells[located.second]
    return when {
        // On the channel column OK opens its properties (#631), which Kids Mode keeps shut (#789): nothing to say.
        snapshot.onChannel -> if (kidsOn) HintKind.BackOnly else HintKind.Properties

        cell.startMs <= ready.nowMs && ready.nowMs < cell.endMs -> HintKind.Watch

        cell.kind != CellKind.Program -> HintKind.BackOnly

        // A program that has not begun (or has ended but is still on the grid): OK tunes its channel, to what is on.
        else -> HintKind.WatchChannel
    }
}

/**
 * The keys that matter here, short and following the focus: "OK Watch" on a cell on now (a slate too: OK changes to
 * its channel), "OK Watch channel" on a later program (OK tunes its channel), nothing for OK on a later slate or
 * unavailable cell, and "Back Exit live TV", since leaving from the guide is the one thing no one would guess, which
 * becomes "Back To what's playing"
 * while the focus is off the playing channel's cell and "Back Open the menu" on it. The "Menu Open the menu" pair
 * follows them, except in the menu sheet and where Back already says "Open the menu" (said once, drawn and spoken).
 * Key names sit on the key pill; what they do is secondary. Recomposes only when the kind of the focused cell changes.
 */
@Composable
private fun HintRow(
    snapshotOf: () -> GuideSnapshot,
    current: ChannelId?,
    narrowBelowMs: Long,
    kidsOn: Boolean,
    nowOf: () -> Long?,
) {
    val kind by remember(snapshotOf, kidsOn) { derivedStateOf { hintKindOf(snapshotOf(), kidsOn) } }
    // Away from the playing channel's cell, Back goes there; on it, to the menu row; from the menu row it exits. Read
    // like the kind, so it recomposes only when the answer changes.
    val away by remember(snapshotOf, current) { derivedStateOf { snapshotOf().isAwayFrom(current) } }
    val ok = stringResource(UiR.string.hint_key_ok)
    // On the channel column the way out is back to the programs, by Right or Back (#631).
    val onChannel by remember(snapshotOf) { derivedStateOf { snapshotOf().onChannel } }
    val back = stringResource(if (onChannel) R.string.guide_key_right else UiR.string.hint_key_back)
    val toMenu by remember(snapshotOf, current) { derivedStateOf { snapshotOf().isAtPlaying(current) } }
    val sheet by remember(snapshotOf) { derivedStateOf { snapshotOf().menu != null } }
    val noLibraries by remember(snapshotOf) { derivedStateOf { snapshotOf().noLibraries } }
    val menuKey = stringResource(R.string.guide_key_menu)
    val sheetByBack by remember(snapshotOf) { derivedStateOf { snapshotOf().menuByBack } }
    val backHint = backHintOf(sheet, sheetByBack, noLibraries, onChannel, away, toMenu)
    val exit = stringResource(backHint)
    val hasMenu = showsMenuHint(sheet, backHint)
    val action =
        when (kind) {
            HintKind.Watch -> stringResource(R.string.guide_hint_watch)
            HintKind.WatchChannel -> stringResource(R.string.guide_hint_watch_channel)
            HintKind.Properties -> stringResource(R.string.guide_hint_properties)
            HintKind.BackOnly -> null
        }
    // Left from the row's first stop goes to the channel column (#803): said where it would, and nowhere else.
    val toChannel by remember(snapshotOf, narrowBelowMs, kidsOn) {
        derivedStateOf { !kidsOn && snapshotOf().leftGoesToChannel(narrowBelowMs) }
    }
    val left = stringResource(R.string.guide_key_left)
    val about = stringResource(R.string.guide_hint_properties)
    val openMenu = stringResource(R.string.guide_hint_open_menu)
    // The pairs in display order, drawn and read out (the shared spokenHint) from the same list.
    val pairs =
        listOfNotNull(
            action?.let { KeyHintPair(ok, it, round = true) },
            KeyHintPair(left, about).takeIf { toChannel },
            KeyHintPair(back, exit),
            KeyHintPair(menuKey, openMenu).takeIf { hasMenu },
        )
    val spoken = spokenHint(pairs)
    // Pairs in display order; a rank is how long a pair stays when they do not all fit (0 goes last): Menu goes first,
    // then the Left hint, then OK. The way out (Back) is the one thing no one would guess, so it is never dropped.
    val ranks = hintRanks(hasOk = action != null, hasLeft = toChannel, hasMenu = hasMenu)
    Row(Modifier.height(HintHeight).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HintFlow(
            ranks = ranks,
            gap = HintPairGap,
            modifier =
                Modifier
                    .weight(1f)
                    .testTag(GuideTags.HINT)
                    .clearAndSetSemantics { text = AnnotatedString(spoken) },
        ) {
            for (pair in pairs) SetKeyHint(pair.key, pair.action, pair.round)
        }
        GuideFooterMark(nowOf)
    }
}

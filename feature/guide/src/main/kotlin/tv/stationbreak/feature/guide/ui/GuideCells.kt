// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import android.content.res.Resources
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.PROSE_LINE_HEIGHT
import tv.stationbreak.core.ui.ProgramText
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.feature.guide.GuideCell
import tv.stationbreak.feature.guide.GuideFocus
import tv.stationbreak.feature.guide.R
import java.time.ZoneId

/** Half the gap between cells: 0.5 dp each side leaves the 1 dp the grid shows between cells and between rows. */
internal val CellInset = 0.5.dp

/** Half the gap between rows (SPEC 4.1): a row is 84 px, the cell 66 px and the gap 18 px, so 4.5 dp each side. */
internal val CellInsetY = 4.5.dp
private val MinCellWidth = 20.dp

// An 8-minute cell keeps its title: 780 dp over 120 minutes is 6.5 dp a minute, so it is 52 dp wide; a 7-minute one
// (45.5 dp) and anything shorter, such as a 5-minute filler (32.5 dp), is compact.
internal val CompactBelow = 48.dp

// A cell under 56 dp of inner width writes "•••" in place of a title, focused or not (SPEC 4.1): the details panel
// names the programme. The cell's own inset is 0.5 dp each side.
private val DotsBelow = 56.dp + CellInset * 2

/** A programme's title in its cell, and a run's label ([RunLabelView]). */
internal val CellTitleStyle = uiText(TITLE_SP.sp, FontWeight.Bold)

/** A slate's "OFF THE AIR" and a break's "STATION BREAK" plate. */
private val SlateStyle = uiText(TITLE_SP.sp, FontWeight.Bold)

private val EpisodeFrom = 110.dp
private val TextStart = 12.dp

/**
 * Room after a title that ends inside the viewport, clear of the card's rounded end. The same inset focused or not:
 * the focus fill extends in the draw and does not move the title.
 */
private val TextEnd = 12.dp

/**
 * The width a cell's title (or a run's label) is laid out in between [left] and [right] of a cell [width] wide (from
 * its outer left edge): [placeText]'s room, in dp, [TextStart] in from the left or past the "‹" when [earlier], and
 * [TextEnd] short of the right or of the "›" when [later].
 */
@Suppress("LongParameterList") // The span, the cell it is in, and its two edges.
internal fun textRoom(
    left: Dp,
    right: Dp,
    width: Dp,
    earlier: Boolean,
    later: Boolean,
): Dp {
    val start = (left - CellInset).coerceAtLeast(0.dp) + TextStart + if (earlier) ChevronRoom else 0.dp
    val end = (right - CellInset).coerceAtMost(width - CellInset * 2) - if (later) ChevronRoom else TextEnd
    return end - start
}

private val ChevronInset = 6.dp
private val ChevronStroke = 1.5.dp
private val ProgressHeight = 1.5.dp
private val ChevronSize = 5.dp
private val ChevronRoom = 14.dp

/**
 * Called with a cell's channel and start each time that cell composes. Tests count compositions with it; null (the
 * default) in the app.
 */
internal val LocalCellComposed = staticCompositionLocalOf<((ChannelId, Long) -> Unit)?> { null }

/**
 * Where a cell sits on its row: by time from the grid's [originMs], never from the viewport, so paging the viewport
 * moves the row (one shared offset, in the layout phase) and leaves the cell's composition alone. A cell that began
 * before the origin starts at it.
 */
@Immutable
internal class CellPlace(
    private val startMs: Long,
    private val endMs: Long,
    private val originMs: Long,
    private val geometry: GuideGeometry,
) {
    private val fromMs = maxOf(startMs, originMs)
    private val bleed: Dp = geometry.bleed

    /** The cell's left edge from the origin. */
    val x: Dp = geometry.widthOf(fromMs - originMs)

    /** The cell's width: its length from the origin, at least [MinCellWidth] so a 3-minute cell can be seen. */
    val width: Dp = maxOf(geometry.widthOf(endMs - fromMs), MinCellWidth)

    /**
     * Too narrow for a title: the cell is its fill and nothing else (the gap to the next cell is its divider), and the
     * ring when focused. The details panel names it; nothing is drawn over its neighbours.
     */
    val compact: Boolean = width < CompactBelow

    /** Too short to write its title, which "•••" stands in for: [compact] and the cells up to 56 dp inside. */
    val dots: Boolean = width < DotsBelow

    /**
     * Compact with the viewport at [viewportStartMs]: [compact], or so little of the cell in view (a long program
     * scrolled to a sliver at either edge) that a title would not fit there either. Read while laying out and drawing,
     * so paging composes nothing.
     */
    fun compactIn(viewportStartMs: Long): Boolean {
        val inView = visibleRight(viewportStartMs) - visibleLeft(viewportStartMs)
        return compact || inView < CompactBelow
    }

    /** The viewport's left edge from the cell's, clamped to the cell: where its title starts (sticky title). */
    fun visibleLeft(viewportStartMs: Long): Dp = (viewportLeft(viewportStartMs) - x).coerceIn(0.dp, width)

    /** The viewport's right edge from the cell's, clamped to the cell. */
    fun visibleRight(viewportStartMs: Long): Dp = (viewportRight(viewportStartMs) - x).coerceIn(0.dp, width)

    /** The viewport's left edge on the row, from the origin. */
    fun viewportLeft(viewportStartMs: Long): Dp = geometry.widthOf(viewportStartMs - originMs)

    /** The viewport's right edge on the row, from the origin. */
    fun viewportRight(viewportStartMs: Long): Dp = viewportLeft(viewportStartMs) + geometry.viewportWidth

    /** Whether [nowMs] is inside the cell: the cell airs now. */
    fun airsAt(nowMs: Long): Boolean = nowMs in startMs until endMs

    /** [ms] on the row, from this cell's left edge: where the progress line ends for the time now. */
    fun xAt(ms: Long): Dp = geometry.widthOf(ms - originMs) - x

    /**
     * "‹", drawn at the viewport's left edge when unfocused: the cell runs on before the viewport, that earlier time
     * can be scrolled to (not at the origin), and enough of it is in view for text ([compactIn]). Its title keeps
     * clear of it.
     */
    fun drawsEarlier(viewportStartMs: Long): Boolean =
        !compactIn(viewportStartMs) && viewportStartMs > originMs && startMs < viewportStartMs

    /** "›", drawn at the viewport's right edge when unfocused: the cell runs on after it and is not [compactIn]. */
    fun drawsLater(viewportStartMs: Long): Boolean {
        val viewportEndMs = viewportStartMs + geometry.spanMs
        return !compactIn(viewportStartMs) && endMs > viewportEndMs
    }

    /**
     * What the cell draws over its fill with the viewport at [viewportStartMs], [focused] or not: see [CellMarks]. The
     * focus fill covers the part of the cell that is in view, so a cell cut by either edge of the time columns has a
     * closed end inside them (and so inside the safe area); that edge is the fill's, and its chevron is not drawn.
     */
    fun marks(
        viewportStartMs: Long,
        focused: Boolean,
    ): CellMarks {
        val inner = width - CellInset * 2
        val from = (visibleLeft(viewportStartMs) - CellInset).coerceIn(0.dp, inner)
        // The fill ends at the viewport's right edge, or at the screen's edge for a cell that runs past it, as the
        // cell's surface does; the title and the chevron keep to the viewport ([visibleRight]).
        val fillRight = (viewportRight(viewportStartMs) + bleed - x).coerceIn(0.dp, width)
        val to = (fillRight - CellInset).coerceIn(from, inner)
        return CellMarks(
            ring = if (focused) from..to else null,
            earlier = !focused && drawsEarlier(viewportStartMs),
            later = !focused && drawsLater(viewportStartMs),
        )
    }
}

/**
 * What a cell draws over its fill, in its own coordinates (inside its 1 dp inset): the focus fill's left and right
 * edges when it is focused ([ring]), and the "‹" ([earlier]) and "›" ([later]) chevrons at the viewport's edges.
 */
internal data class CellMarks(
    val ring: ClosedRange<Dp>?,
    val earlier: Boolean,
    val later: Boolean,
)

/**
 * One cell, placed by time from the origin. It reads only whether it is the focused cell (derived from [focusOf] by
 * identity: channel and start), so a focus move recomposes the cell it left and the one it reached, and a horizontal
 * page recomposes none: [viewportOf] is read only while laying out (the sticky title) and drawing (the fill and the
 * chevrons). The card and its focus fill are drawn. A cell does not scale ([CONTENT_SCALE]): a scale would reflow the
 * row. A compact cell writes nothing, focused or not (the details panel names the focused cell), and a cell [inRun] of
 * short programmes writes its title only while focused ([titleShown]): the run's label names the rest.
 */
@Suppress("LongParameterList") // One cell's identity, place, run and the three readers it needs.
@Composable
internal fun GuideCellView(
    channel: ChannelId,
    cell: GuideCell,
    place: CellPlace,
    focusOf: () -> GuideFocus?,
    viewportOf: () -> Long,
    nowOf: () -> Long?,
    playing: Boolean = false,
    inRun: Boolean = false,
) {
    val focused by remember(channel, cell.startMs, focusOf) {
        derivedStateOf { focusOf()?.let { it.channel == channel && it.cellStartMs == cell.startMs } == true }
    }
    LocalCellComposed.current?.invoke(channel, cell.startMs)
    val labels = cellLabels(cell)
    val title = labels.title
    // Read here, in composition, so the cell whose "on now" flips (and only it) composes again and its semantics with
    // it; the description itself is put together only when something asks for the semantics (a screen reader, a
    // test), not in every cell's composition.
    val onNow =
        remember(cell, nowOf) {
            derivedStateOf { nowOf()?.let { cell.startMs <= it && it < cell.endMs } == true }
        }.value
    val resources = LocalResources.current
    val is24h = is24Hour()
    val plate = cell.kind.isPlate()
    val colors = LocalGuideLook.current
    val set = LocalSetColors.current
    val elapsed = set.jadeProgress.copy(alpha = if (set === SetColors.Day) ELAPSED_ALPHA_DAY else ELAPSED_ALPHA_NIGHT)
    // The fill animates. The title does not: its weight stays put, so a focus move recolours it and does not lay it
    // out again.
    val focusAmount by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = guideFocusMotion(),
        label = "guideCellFocus",
    )
    Box(
        Modifier
            .offset(x = place.x)
            .width(place.width)
            .fillMaxHeight()
            .padding(horizontal = CellInset, vertical = CellInsetY)
            .cellLook(
                CellPaint(
                    resting = colors.card,
                    colors = colors,
                    amber = set.focusAmber,
                    elapsed = elapsed,
                    focusAmount = { focusAmount },
                ),
                place,
                viewportOf,
                nowOf.takeIf { !plate },
            ).testTag(GuideTags.cell(channel, cell.startMs))
            // The description carries the title, so the title Text's own semantics are cleared from the merged tree
            // (a screen reader would otherwise read the cell, then the title again). The tag stays outside, so it is
            // kept; the unmerged tree still has the Text node.
            .clearAndSetSemantics {
                selected = focused
                contentDescription = cellDescription(resources, cell, labels.described, onNow, is24h, playing)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (place.dots && !inRun) CellDots(channel, cell.startMs, colors.textSecondary)
        if (titleShown(place.dots, inRun, focused) && title.isNotEmpty()) {
            val slots =
                CellTextSlots(
                    titleTag = Modifier.testTag(GuideTags.cellText(channel, cell.startMs)),
                    secondLineTag = GuideTags.cellSecondLine(channel, cell.startMs),
                    layout = Modifier.stickyText(place, viewportOf),
                )
            CellText(cell, title, place, focused, slots)
        }
    }
}

/**
 * Lays the title out inside the visible part of the cell: from the viewport's left edge for a cell that began before
 * it, and short of its right edge for one that runs past it, leaving room for the chevrons. With too little of the cell
 * in view for a title ([CellPlace.compactIn]) nothing is placed. The viewport is read here, in the measure pass, so
 * paging moves the title without composing anything.
 */
private fun Modifier.stickyText(
    place: CellPlace,
    viewportOf: () -> Long,
): Modifier =
    layout { measurable, constraints ->
        val viewport = viewportOf()
        // Not measured at all: a title measured to no width is still laid out, on every pass.
        if (place.compactIn(viewport)) return@layout layout(constraints.maxWidth, 0) {}
        placeText(
            measurable,
            constraints,
            place.visibleLeft(viewport),
            place.visibleRight(viewport),
            earlier = place.drawsEarlier(viewport),
            later = place.drawsLater(viewport),
        )
    }

/**
 * Places a cell's title (or a run's label) between [left] and [right] (from the cell's outer left edge, so its inset is
 * taken off), [TextStart] in from the left, or past the "‹" when [earlier], and [TextEnd] short of the right, or of
 * the "›" when [later]. In dp that room is [textRoom], which a title and a run's label are measured against.
 */
@Suppress("LongParameterList") // The measure pass's own two, the span and its two edges.
internal fun MeasureScope.placeText(
    measurable: Measurable,
    constraints: Constraints,
    left: Dp,
    right: Dp,
    earlier: Boolean,
    later: Boolean,
): MeasureResult {
    val inset = CellInset.roundToPx()
    val start =
        (left.roundToPx() - inset).coerceAtLeast(0) + (TextStart + if (earlier) ChevronRoom else 0.dp).roundToPx()
    val end =
        (right.roundToPx() - inset).coerceAtMost(constraints.maxWidth) -
            (if (later) ChevronRoom else TextEnd).roundToPx()
    val text = measurable.measure(Constraints(maxWidth = (end - start).coerceAtLeast(0)))
    return layout(constraints.maxWidth, text.height) { text.placeRelative(start, 0) }
}

/** What [CellText] is given by its cell: the title's test tag, the second line's, and the sticky layout. */
private class CellTextSlots(
    val titleTag: Modifier,
    val secondLineTag: String,
    val layout: Modifier,
)

/**
 * The cell's title, a slate's "OFF THE AIR" or a break's "STATION BREAK", and under an episode's title its "S2 E5"
 * when two lines fit ([secondLineOf]). The one or two lines are a block, centred in the cell by the box around it;
 * the sticky layout [modifier] places the block ([CellTextSlots.layout]) and the title alone is tagged.
 */
@Composable
private fun CellText(
    cell: GuideCell,
    title: String,
    place: CellPlace,
    focused: Boolean,
    slots: CellTextSlots,
) {
    val colors = LocalGuideLook.current
    val slate = cell.kind.isPlate()
    val resting = if (slate) colors.textSecondary else colors.programmeText
    val main = if (focused) colors.focusText else resting
    val fontScale = LocalDensity.current.fontScale
    val second = secondLineOf(cell.info, place.width.value, fontScale, RowHeight.value)
    val titleText: @Composable (Modifier) -> Unit = { own ->
        Text(
            text = title,
            modifier = own,
            color = main,
            // One style focused or not: a move recolours the title and does not lay it out again.
            style = if (slate) SlateStyle else CellTitleStyle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (second == null) {
        titleText(slots.titleTag.then(slots.layout))
        return
    }
    Column(slots.layout) {
        titleText(slots.titleTag)
        Text(
            text = second,
            modifier = Modifier.testTag(slots.secondLineTag),
            color = LocalSetColors.current.textMuted72,
            style = SecondLineStyle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun numbersOf(info: ProgramInfo): String? {
    val season = info.seasonNumber
    val episode = info.episodeNumber
    return when {
        season != null && episode != null -> "S$season E$episode"
        episode != null -> "E$episode"
        else -> null
    }
}

private const val TITLE_SP = 13f
private const val SECOND_LINE_SP = 11f

/** The second line of an episode cell: 11 sp SemiBold, in muted text (SPEC §3.6). */
private val SecondLineStyle = uiText(SECOND_LINE_SP.sp, FontWeight.SemiBold)

/**
 * Whether a title line (13 sp) and a second line (11 sp), each [PROSE_LINE_HEIGHT] tall at [fontScale], and the cell's
 * 4.5 dp inset above and below fit in a row [rowHeightDp] high. When they do not, the second line is dropped, not
 * clipped.
 */
internal fun twoLinesFit(
    fontScale: Float,
    rowHeightDp: Float,
): Boolean = (TITLE_SP + SECOND_LINE_SP) * fontScale * PROSE_LINE_HEIGHT + 2 * CellInsetY.value <= rowHeightDp

/**
 * The second line of an episode's cell, "S1 E19" (or "E19"): null for a movie, a slate, an episode with no numbers, a
 * cell narrower than [EpisodeFrom] and a row too short for two lines at [fontScale] ([twoLinesFit]); the cell then
 * draws its title alone, centred.
 */
internal fun secondLineOf(
    info: ProgramInfo?,
    widthDp: Float,
    fontScale: Float,
    rowHeightDp: Float,
): String? =
    info
        ?.takeIf { it.kind == ScheduleItemKind.Episode && widthDp >= EpisodeFrom.value }
        ?.takeIf { twoLinesFit(fontScale, rowHeightDp) }
        ?.let(::numbersOf)

/**
 * "Title, 8:30 – 9:00 PM", and ", on now" for the program airing, then ", playing" when it is on the channel live TV
 * is playing: what a screen reader says about a cell.
 */
@Suppress("LongParameterList") // The cell, its title, its three states and the clock's format.
private fun cellDescription(
    resources: Resources,
    cell: GuideCell,
    title: String,
    onNow: Boolean,
    is24h: Boolean,
    playing: Boolean,
): String {
    val slot = ProgramText.slot(cell.startMs, cell.endMs, ZoneId.systemDefault(), is24h)
    val described = resources.getString(R.string.guide_cell_description, title, slot)
    val now = if (onNow) resources.getString(R.string.guide_cell_on_now, described) else described
    return if (playing && onNow) resources.getString(R.string.guide_cell_playing, now) else now
}

/** The 1.5 dp line along a current program's bottom edge, filled up to [end] (the now-line's x in cell coordinates). */
private fun DrawScope.drawProgress(
    paint: CellPaint,
    end: Float,
    height: Float,
) {
    val colors = paint.colors
    val track = colors.progressTrack
    val fill = colors.progressFill
    val top = size.height - height
    drawRect(track, Offset(0f, top), Size(size.width, height))
    drawRect(fill, Offset(0f, top), Size(end.coerceIn(0f, size.width), height))
}

/** What a cell paints: its resting fill, the theme, and how far the focus fill has grown. */
private class CellPaint(
    val resting: Color,
    val colors: GuideColors,
    val amber: Color,
    val elapsed: Color,
    val focusAmount: () -> Float,
)

/** The jade tint over the elapsed part of the program on now (SPEC §3.6): 9% at night, 10% by day. */
private const val ELAPSED_ALPHA_NIGHT = 0.09f
private const val ELAPSED_ALPHA_DAY = 0.10f

/**
 * The cell's card, drawn. Focus amount 0 is the resting card and 1 is the filled focus, extended in the draw, with
 * no ring. Chevrons mark a program running on past either edge of the viewport, at that edge, unless it is focused;
 * they read [viewportOf] while drawing. A compact cell has no chevrons and no text: its fill alone.
 */
private fun Modifier.cellLook(
    paint: CellPaint,
    place: CellPlace,
    viewportOf: () -> Long,
    nowOf: (() -> Long?)?,
): Modifier =
    drawWithCache {
        val chevron = Stroke(width = ChevronStroke.toPx())
        val progress = ProgressHeight.toPx()
        val edge = ChevronInset.toPx()
        val inset = CellInset.toPx()
        val half = ChevronSize.toPx()
        val middle = size.height / 2
        // Drawn at x = 0 and moved to the viewport's edge as it is drawn.
        val left =
            Path().apply {
                moveTo(edge + half, middle - half)
                lineTo(edge, middle)
                lineTo(edge + half, middle + half)
            }
        val right =
            Path().apply {
                moveTo(-edge - half, middle - half)
                lineTo(-edge, middle)
                lineTo(-edge - half, middle + half)
            }
        onDrawBehind {
            val amount = paint.focusAmount()
            val isFocused = amount > 0f
            drawGuideCard(paint.colors, paint.amber, paint.resting, amount)
            val at = viewportOf()
            val marks = place.marks(at, isFocused)
            val from = place.visibleLeft(at).toPx() - inset
            val to = place.visibleRight(at).toPx() - inset
            val chevronColor = paint.colors.textSupporting
            if (marks.earlier) translate(left = from) { drawPath(left, chevronColor, style = chevron) }
            if (marks.later) translate(left = to) { drawPath(right, chevronColor, style = chevron) }
            nowOf?.invoke()?.takeIf { place.airsAt(it) }?.let { now ->
                val end = place.xAt(now).toPx() - inset
                clipRect(right = end.coerceIn(0f, size.width)) {
                    drawRoundRect(paint.elapsed, cornerRadius = CornerRadius(GuideCardRadius.toPx()))
                }
                drawProgress(paint, end, progress)
            }
        }
    }

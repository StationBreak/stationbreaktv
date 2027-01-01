// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // The dial's own art, in the SPEC 3.5 units; the numbers are named by what they draw.

package tv.stationbreak.feature.guide.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.stationbreak.core.ui.LocalMotionReduced
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.core.ui.jadeRimBrush
import tv.stationbreak.core.ui.setTitle
import tv.stationbreak.feature.guide.GUIDE_VISIBLE_ROWS
import tv.stationbreak.feature.guide.windowRow
import kotlin.math.abs

/** The dial's size, 116 x 412 px (SPEC 3.5), and the rows' 84 px pitch its numbers are laid at. */
internal val DialWidth = 58.dp
internal val DialHeight = 206.dp

/** The clear space between the dial and the logo bays (24 px), and how far the dial starts below the time bar. */
internal val DialGap = 12.dp
internal val DialTop = 2.dp

// The middle slot's centre is the dial's own centre, where the focused row's centre is; the first slot is two rows up.
private val FirstSlotCentre = DialHeight / 2 - RowHeight * (GUIDE_VISIBLE_ROWS / 2)
private val DialRadius = 14.dp
private val RimWidth = 3.dp
private val DrumInset = 5.dp
private val HighlightWidth = 41.dp
private val HighlightHeight = 26.dp
private val HighlightStroke = 1.5.dp
private val PointerWidth = 6.dp
private val PointerHeight = 8.dp
private const val EASE_MS = 150

// The held key: a step this soon after the last one snaps rather than eases (SPEC 4.1).
private const val HELD_WITHIN_MS = 200L

// The butterscotch-amber drum: dark at the ends, light in the middle, so it reads as a barrel.
private val DrumEdge = Color(0xFF8A5A1A)
private val DrumMid = Color(0xFFE3B25E)
private val DrumInk = Color(0xFF4A2F0D)
private val HighlightFill = Color(0xFFF4EFE4)
private val HighlightInk = Color(0xFF0E1F1B)

/**
 * The brass channel dial at the left of the deck (SPEC 3.5): the numbers of the rows from [firstRow] on, one per row
 * slot at the rows' pitch, so each sits on its row's centre. The [focused] slot (a row index, or null when the focus is
 * not on the grid) has a cream box with an amber stroke and a pointer toward its row: the dial's share of the guide's
 * one amber focus. Numbers are never zero-padded. A step of one row eases the drum 150 ms; a held key (steps closer
 * than [HELD_WITHIN_MS]), a wrap and reduced motion snap. [numberOf] gives the number of a row index, null past the
 * ends of the list.
 */
@Composable
internal fun ChannelDial(
    firstRow: Int,
    count: Int,
    numberOf: (Int) -> Int?,
    focused: () -> Int?,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val colors = LocalSetColors.current
    val reduced = LocalMotionReduced.current
    val pitchPx = with(LocalDensity.current) { RowHeight.toPx() }
    val shift = remember { Animatable(0f) }
    val last = remember { longArrayOf(firstRow.toLong(), 0L) }
    val reducedNow by rememberUpdatedState(reduced)
    LaunchedEffect(firstRow) {
        val delta = stepBetween(last[0].toInt(), firstRow, count)
        val now = System.nanoTime() / NANOS_PER_MS
        val held = now - last[1] < HELD_WITHIN_MS
        last[0] = firstRow.toLong()
        last[1] = now
        if (delta == 0) return@LaunchedEffect
        if (abs(delta) != 1 || held || reducedNow) {
            shift.snapTo(0f)
        } else {
            // The rows moved up by [delta] slots at once: start that far down and ease to rest.
            shift.snapTo(delta * pitchPx)
            shift.animateTo(0f, tween(EASE_MS, easing = FastOutSlowInEasing))
        }
    }
    Box(modifier.size(DialWidth, DialHeight).testTag(GuideTags.DIAL).clearAndSetSemantics {}) {
        Canvas(Modifier.size(DialWidth, DialHeight)) {
            drawDial(DialFrame(measurer, firstRow, count, numberOf, focused(), shift.value, colors.focusAmber))
        }
    }
}

private const val NANOS_PER_MS = 1_000_000L

/**
 * How many rows the window moved from [from] to [to] of [count] rows: the shorter way round when the window wraps, so
 * a step from the last channel to the first is one row, not a jump of the whole lineup.
 */
internal fun stepBetween(
    from: Int,
    to: Int,
    count: Int,
): Int {
    val delta = to - from
    if (count < GUIDE_VISIBLE_ROWS) return delta
    val wrapped = delta.mod(count)
    return if (wrapped > count / 2) wrapped - count else wrapped
}

/** What a frame of the dial draws: the numbers of the rows from [firstRow], the focused row, the drum's [shift]. */
@Suppress("LongParameterList") // One frame's plain inputs, read together in the draw phase.
private class DialFrame(
    val measurer: TextMeasurer,
    val firstRow: Int,
    val count: Int,
    val numberOf: (Int) -> Int?,
    val focused: Int?,
    val shift: Float,
    val amber: Color,
)

private fun DrawScope.drawDial(frame: DialFrame) {
    val radius = CornerRadius(DialRadius.toPx())
    val rim = RimWidth.toPx()
    drawRoundRect(brush = jadeRimBrush(size.width, size.height), cornerRadius = radius)
    val drum = DrumInset.toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(DrumEdge, DrumMid, DrumEdge), startY = drum, endY = size.height - drum),
        topLeft = Offset(drum, drum),
        size = Size(size.width - 2 * drum, size.height - 2 * drum),
        cornerRadius = CornerRadius(DialRadius.toPx() - rim),
    )
    val pitch = RowHeight.toPx()
    val centre0 = FirstSlotCentre.toPx()
    clipRect(drum, drum, size.width - drum, size.height - drum) {
        // One slot more each side, so a step has a number to bring in.
        for (slot in -1..GUIDE_VISIBLE_ROWS) {
            val row = windowRow(frame.firstRow, slot, frame.count)
            val number = frame.numberOf(row) ?: continue
            val y = centre0 + slot * pitch + frame.shift
            if (frame.focused != null && frame.focused == row) {
                drawHighlight(frame, number, y)
            } else {
                drawNumber(frame.measurer, number.toString(), Offset(size.width / 2, y), DrumNumber)
            }
        }
    }
}

private fun DrawScope.drawHighlight(
    frame: DialFrame,
    number: Int,
    centreY: Float,
) {
    val width = HighlightWidth.toPx()
    val height = HighlightHeight.toPx()
    val left = (size.width - width) / 2
    val top = centreY - height / 2
    val corner = CornerRadius(5.dp.toPx())
    drawRoundRect(HighlightFill, Offset(left, top), Size(width, height), corner)
    val stroke = HighlightStroke.toPx()
    drawRoundRect(
        frame.amber,
        Offset(left + stroke / 2, top + stroke / 2),
        Size(width - stroke, height - stroke),
        corner,
        style = Stroke(stroke),
    )
    // The pointer on the right edge, toward the row.
    val tip = left + width + PointerWidth.toPx() - 1.dp.toPx()
    val base = left + width - stroke
    val half = PointerHeight.toPx() / 2
    drawPath(
        Path().apply {
            moveTo(base, centreY - half)
            lineTo(tip, centreY)
            lineTo(base, centreY + half)
            close()
        },
        frame.amber,
    )
    drawNumber(frame.measurer, number.toString(), Offset(size.width / 2, centreY), FocusedNumber)
}

/** A number's look: its size, weight and ink. */
private class NumberLook(
    val size: TextUnit,
    val weight: FontWeight,
    val color: Color,
)

private val DrumNumber = NumberLook(14.sp, FontWeight.Bold, DrumInk)
private val FocusedNumber = NumberLook(16.sp, FontWeight.ExtraBold, HighlightInk)

private fun DrawScope.drawNumber(
    measurer: TextMeasurer,
    text: String,
    centre: Offset,
    look: NumberLook,
) {
    val style = setTitle(look.size, look.weight).copy(fontFeatureSettings = SetType.TABULAR, color = look.color)
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = Offset(centre.x - layout.size.width / 2f, centre.y - layout.size.height / 2f))
}

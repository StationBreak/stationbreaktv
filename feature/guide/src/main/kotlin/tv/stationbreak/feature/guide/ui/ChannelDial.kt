// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // The dial's own art, in the SPEC 3.5 units; the numbers are named by what they draw.

package tv.stationbreak.feature.guide.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.graphics.drawscope.withTransform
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
private const val STEP_MS = 160
private const val HELD_SLOT_MS = 90
private const val FADE_MS = 80

// The held key: a step this soon after the last one snaps rather than eases (SPEC 4.1).
private const val HELD_WITHIN_MS = 200L

// The butterscotch-amber drum face, top to middle (mirrored below), at these fractions of the dial's height.
private val FaceStops =
    arrayOf(
        0f to Color(0xFF3E270A),
        0.07f to Color(0xFF6E4714),
        0.20f to Color(0xFFB5843A),
        0.36f to Color(0xFFDCAE5C),
        0.50f to Color(0xFFE3B25E),
    )

// Slots 0, 1 and 2 away from the focus: the drum's curve (SPEC Q20).
private val SlotScaleY = floatArrayOf(1f, 0.80f, 0.64f)
private val SlotScaleX = floatArrayOf(1f, 0.96f, 0.90f)
private val SlotAlpha = floatArrayOf(1f, 0.85f, 0.80f)
private val DrumInk = Color(0xFF4A2F0D)
private val HighlightFill = Color(0xFFF4EFE4)
private val HighlightInk = Color(0xFF0E1F1B)

/**
 * The brass channel dial at the left of the deck (SPEC 3.5): the numbers of the rows from [firstRow] on, one per row
 * slot at the rows' pitch, so each sits on its row's centre. The [focused] slot (a row index, or null when the focus is
 * not on the grid) has a cream box with an amber stroke and a pointer toward its row: the dial's share of the guide's
 * one amber focus. Numbers are never zero-padded. A step of one row rolls the drum 160 ms; a held key (steps closer
 * than [HELD_WITHIN_MS]) rolls it at a steady 90 ms a slot, and reduced motion swaps the numbers with an 80 ms
 * fade. [numberOf] gives the number of a row index, null past the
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
    val fade = remember { Animatable(1f) }
    val last = remember { longArrayOf(firstRow.toLong(), 0L) }
    val reducedNow by rememberUpdatedState(reduced)
    LaunchedEffect(firstRow) {
        val delta = stepBetween(last[0].toInt(), firstRow, count)
        val now = System.nanoTime() / NANOS_PER_MS
        val held = now - last[1] < HELD_WITHIN_MS
        last[0] = firstRow.toLong()
        last[1] = now
        if (delta == 0) return@LaunchedEffect
        if (reducedNow || abs(delta) > 1) {
            // No roll: the numbers change at once, with a short crossfade when motion is reduced.
            shift.snapTo(0f)
            if (reducedNow) {
                fade.snapTo(0f)
                fade.animateTo(1f, tween(FADE_MS, easing = LinearEasing))
            }
        } else {
            // The rows moved up by [delta] slots at once: start that far down and roll to rest. A held key rolls at a
            // steady pace; one step eases (SPEC Q20).
            shift.snapTo(delta * pitchPx)
            if (held) {
                shift.animateTo(0f, tween(HELD_SLOT_MS, easing = LinearEasing))
            } else {
                shift.animateTo(0f, tween(STEP_MS, easing = FastOutSlowInEasing))
            }
        }
    }
    Box(modifier.size(DialWidth, DialHeight).testTag(GuideTags.DIAL).clearAndSetSemantics {}) {
        Canvas(Modifier.size(DialWidth, DialHeight)) {
            val amber = colors.focusAmber
            drawDial(DialFrame(measurer, firstRow, count, numberOf, focused(), shift.value, fade.value, amber))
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
    val fade: Float,
    val amber: Color,
)

@Suppress("SpreadOperator") // The face's nine stops, built per frame by Compose's own vararg API.
private fun DrawScope.drawDial(frame: DialFrame) {
    val radius = CornerRadius(DialRadius.toPx())
    val rim = RimWidth.toPx()
    drawRoundRect(brush = jadeRimBrush(size.width, size.height), cornerRadius = radius)
    val drum = DrumInset.toPx()
    val face = Size(size.width - 2 * drum, size.height - 2 * drum)
    drawRoundRect(
        brush = Brush.verticalGradient(*faceStops(), startY = drum, endY = size.height - drum),
        topLeft = Offset(drum, drum),
        size = face,
        cornerRadius = CornerRadius(DialRadius.toPx() - rim),
    )
    val pitch = RowHeight.toPx()
    val centre0 = FirstSlotCentre.toPx()
    val middle = centre0 + (GUIDE_VISIBLE_ROWS / 2) * pitch
    clipRect(drum, drum, size.width - drum, size.height - drum) {
        drawSides(drum)
        // One slot more each side, so a step has a number to bring in.
        for (slot in -1..GUIDE_VISIBLE_ROWS) {
            val row = windowRow(frame.firstRow, slot, frame.count)
            val y = centre0 + slot * pitch + frame.shift
            if (frame.count >= GUIDE_VISIBLE_ROWS && row == 0 && slot > -1) drawSeam(y - pitch / 2)
            val number = frame.numberOf(row) ?: continue
            val look = drumLook(y, middle, pitch, frame.fade)
            drawNumber(frame.measurer, number.toString(), Offset(size.width / 2, y), look)
        }
        drawSpecular(middle)
        drawLips(drum)
    }
    // The cream pill stays on its slot (the middle one when the window is full); the drum rolls under it.
    val slot = frame.focused?.let { pillSlot(frame.firstRow, it, frame.count) }
    if (slot != null) {
        frame.numberOf(frame.focused)?.let { drawHighlight(frame, it, centre0 + slot * pitch) }
    }
}

/**
 * The slot of the window that starts at [first] where the focused row [focused] is, or null when it is not in view.
 * With five rows or more the window is centred on it, so that is the middle slot; with fewer the window does not move
 * and the pill goes to the row's own place.
 */
internal fun pillSlot(
    first: Int,
    focused: Int,
    count: Int,
): Int? = (0 until minOf(count, GUIDE_VISIBLE_ROWS)).firstOrNull { windowRow(first, it, count) == focused }

private fun faceStops(): Array<Pair<Float, Color>> {
    val below = FaceStops.reversed().drop(1).map { stop -> Pair(1f - stop.first, stop.second) }
    return (FaceStops.toList() + below).toTypedArray()
}

/** The number's look at [y]: scale and alpha fall off with its distance from the [middle] slot, in slots. */
private fun drumLook(
    y: Float,
    middle: Float,
    pitch: Float,
    fade: Float,
): NumberLook {
    val away = (abs(y - middle) / pitch).coerceIn(0f, (SlotAlpha.size - 1).toFloat())
    val low = away.toInt()
    val high = minOf(low + 1, SlotAlpha.size - 1)
    val t = away - low

    fun mix(table: FloatArray) = table[low] + (table[high] - table[low]) * t
    return NumberLook(14.sp, FontWeight.Bold, DrumInk, mix(SlotScaleX), mix(SlotScaleY), mix(SlotAlpha) * fade)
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
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val alpha: Float = 1f,
)

private val FocusedNumber = NumberLook(16.sp, FontWeight.ExtraBold, HighlightInk)

private fun DrawScope.drawNumber(
    measurer: TextMeasurer,
    text: String,
    centre: Offset,
    look: NumberLook,
) {
    val style = setTitle(look.size, look.weight).copy(fontFeatureSettings = SetType.TABULAR, color = look.color)
    val layout = measurer.measure(text, style)
    withTransform({ scale(look.scaleX, look.scaleY, pivot = centre) }) {
        drawText(
            layout,
            topLeft = Offset(centre.x - layout.size.width / 2f, centre.y - layout.size.height / 2f),
            alpha = look.alpha,
        )
    }
}

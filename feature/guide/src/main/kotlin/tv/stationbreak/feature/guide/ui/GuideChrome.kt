// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.LocalMotionReduced
import tv.stationbreak.core.ui.SetFocus

/** The focused card does not grow: focus is a fill change only. [guideFocusBounds] still takes an extent. */
internal val GuideFocusExtendX = 0.dp
internal val GuideFocusExtendY = 0.dp

/** Programme radius: nothing inside the grid is rounder than 2 dp. */
internal val GuideCardRadius = 2.dp

/** Extra inset inside the cell's own 1 dp padding. None: the cells meet at the 1 dp the cell padding leaves. */
internal val GuideCardInset = 0.dp

/** A focused programme does not scale. */
internal const val CONTENT_SCALE = 1f

private const val FOCUS_MOTION_MS = 160

/** 160 ms ease-out, or immediate when the TV's animator scale is off. */
@Composable
internal fun guideFocusMotion(): FiniteAnimationSpec<Float> =
    if (LocalMotionReduced.current) snap() else tween(durationMillis = FOCUS_MOTION_MS, easing = EaseOut)

/** How far a focused card grows, in pixels, and how far along that growth [amount] is (0 at rest, 1 focused). */
internal data class FocusExtent(
    val inset: Float,
    val extendX: Float,
    val extendY: Float,
    val amount: Float,
)

/**
 * Where the card is drawn inside a cell whose draw size is [width] by [height]. At amount 0 the rect is the resting
 * card. At 1 it has grown by the extension on every side, still inside the cell when that extension is no larger than
 * the inset.
 */
internal fun guideFocusBounds(
    width: Float,
    height: Float,
    extent: FocusExtent,
): Rect {
    val ex = extent.extendX * extent.amount
    val ey = extent.extendY * extent.amount
    val left = extent.inset - ex
    val top = extent.inset - ey
    return Rect(
        left = left,
        top = top,
        right = width - extent.inset + ex,
        bottom = height - extent.inset + ey,
    )
}

/**
 * The programme card. [amount] is 0 at rest and 1 when focused. Focus (SPEC §2.5, §3.6) is the set's: the translucent
 * [GuideColors.focusFill] over the resting card, a [SetFocus.OutlineWidth] outline in [amber] drawn inside the card's
 * bounds, and the lamp bar at its left. There is no growth and no shadow; the title weight does not change.
 */
internal fun DrawScope.drawGuideCard(
    colors: GuideColors,
    amber: Color,
    resting: Color,
    amount: Float,
) {
    val bounds =
        guideFocusBounds(
            size.width,
            size.height,
            FocusExtent(
                inset = GuideCardInset.toPx(),
                extendX = GuideFocusExtendX.toPx(),
                extendY = GuideFocusExtendY.toPx(),
                amount = amount,
            ),
        )
    val topLeft = Offset(bounds.left, bounds.top)
    val radius = CornerRadius(GuideCardRadius.toPx())
    drawRoundRect(
        color = lerp(resting, colors.focusFill.compositeOver(resting), amount),
        topLeft = topLeft,
        size = Size(bounds.width, bounds.height),
        cornerRadius = radius,
    )
    if (amount <= 0f) return
    val stroke = SetFocus.OutlineWidth.toPx()
    val color = amber.copy(alpha = amber.alpha * amount)
    drawRoundRect(
        color = color,
        topLeft = topLeft + Offset(stroke / 2, stroke / 2),
        size = Size(bounds.width - stroke, bounds.height - stroke),
        cornerRadius = CornerRadius((radius.x - stroke / 2).coerceAtLeast(0f)),
        style = Stroke(width = stroke),
    )
    val lampHeight = minOf(SetFocus.LampHeight.toPx(), bounds.height - 2 * stroke)
    if (lampHeight > 0f && bounds.width >= LAMP_MIN_WIDTH_DP * density) {
        val lampWidth = SetFocus.LampWidth.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(bounds.left + LAMP_INSET_DP * density, bounds.top + (bounds.height - lampHeight) / 2),
            size = Size(lampWidth, lampHeight),
            cornerRadius = CornerRadius(SetFocus.LampRadius.toPx()),
        )
    }
}

/** The lamp bar's distance from the cell's left edge, and the narrowest cell that has one. */
private const val LAMP_INSET_DP = 3f
private const val LAMP_MIN_WIDTH_DP = 24f

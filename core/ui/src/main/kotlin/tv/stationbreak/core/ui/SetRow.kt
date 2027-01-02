// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.Text

/** The measures of a settings row and its value (SPEC §3.7). */
object SetRow {
    val Radius = 7.dp
    val RestingBorder = 0.75.dp
    val PipSize = 5.dp
    val PipGap = 4.dp
    val ValueGap = 6.dp

    /** White at 2.5%: a resting row's fill. */
    const val RESTING_FILL_ALPHA = 0.025f
}

/**
 * A settings row's box (SPEC §3.7): at rest a white 2.5% fill and a seam border, so there is no amber at all; under the
 * D-pad the [SetColors.focusFill] over it, a 2 dp amber outline inside the bounds and a lamp bar at the left. Drawn
 * from the screen's own state, and nothing scales.
 */
@Composable
fun Modifier.setRowFocus(focused: Boolean): Modifier {
    val colors = LocalSetColors.current
    val shape = RoundedCornerShape(SetRow.Radius)
    val resting = background(Color.White.copy(alpha = SetRow.RESTING_FILL_ALPHA), shape)
    if (!focused) return resting.border(SetRow.RestingBorder, colors.seam, shape)
    return resting
        .background(colors.focusFill, shape)
        .border(SetFocus.OutlineWidth, colors.focusAmber, shape)
        .setLamp(SetFocus.SettingsLampHeight)
}

/** The focus lamp bar: [SetFocus.LampWidth] wide and [height] tall, amber, at the left inside the outline. */
@Composable
fun Modifier.setLamp(height: Dp): Modifier {
    val amber = LocalSetColors.current.focusAmber
    return drawBehind {
        val bar = height.toPx()
        drawRoundRect(
            amber,
            Offset(SetFocus.OutlineWidth.toPx(), (size.height - bar) / 2f),
            Size(SetFocus.LampWidth.toPx(), bar),
            CornerRadius(SetFocus.LampRadius.toPx()),
        )
    }
}

/** The jadeite rim of the live chrome (SPEC §4.5): [width] thick, inside a box with [radius] corners. */
fun Modifier.jadeRim(
    width: Dp,
    radius: Dp,
): Modifier =
    drawBehind {
        val inset = width.toPx() / 2f
        drawRoundRect(
            brush = jadeRimBrush(size.width, size.height),
            topLeft = Offset(inset, inset),
            size = Size(size.width - 2 * inset, size.height - 2 * inset),
            cornerRadius = CornerRadius(radius.toPx()),
            style = Stroke(width.toPx()),
        )
    }

/** A button's border on the live chrome: none at rest, the 2 dp amber outline while it has the focus. */
@Composable
fun setButtonBorder(): ButtonBorder {
    val outline = Border(BorderStroke(SetFocus.OutlineWidth, LocalSetColors.current.focusAmber))
    return ButtonDefaults.border(focusedBorder = outline, pressedBorder = outline)
}

/**
 * A button of the live chrome (SPEC §2.5): [container] at rest and, when focused or pressed, the set's `focusFill`.
 * Use with [setButtonBorder] (the amber outline) and [noFocusScale].
 */
@Composable
fun setButtonColors(container: Color): ButtonColors {
    val colors = LocalSetColors.current
    return ButtonDefaults.colors(
        containerColor = container,
        contentColor = colors.textPrimary,
        focusedContainerColor = colors.focusFill,
        focusedContentColor = colors.textPrimary,
        pressedContainerColor = colors.focusFill,
        pressedContentColor = colors.textPrimary,
    )
}

/** The set's buttons do not grow when focused. */
@Composable
fun noFocusScale(): ButtonScale = ButtonDefaults.scale(focusedScale = 1f)

/** A settings row's label weight: 600, and 800 while it is focused (SPEC §3.7). */
fun setRowWeight(focused: Boolean): FontWeight =
    FontWeight(if (focused) SetFocus.SETTINGS_ROW_FOCUSED_WEIGHT else SetFocus.SETTINGS_ROW_WEIGHT)

/**
 * A value row's right side (SPEC §3.7): `‹ value ›` at 14 sp 700, then a dot for each value. The arrows are
 * [SetColors.textSecondary] and only the focused row's are amber; the active dot is [SetColors.jadeHighlight], amber
 * on the focused row; the others are [SetColors.seam]. [valueModifier] goes on the value's text.
 */
@Composable
@Suppress("LongParameterList")
fun SetValueDots(
    value: String,
    count: Int,
    index: Int,
    focused: Boolean,
    modifier: Modifier = Modifier,
    valueModifier: Modifier = Modifier,
) {
    val colors = LocalSetColors.current
    val accent = if (focused) colors.focusAmber else colors.textSecondary
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(SetRow.ValueGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(ARROW_LEFT, style = setUi(TypeScale.Min, FontWeight.Bold), color = accent, maxLines = 1)
        Text(
            text = value,
            modifier = valueModifier,
            style = setUi(TypeScale.Min, FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
        )
        Text(ARROW_RIGHT, style = setUi(TypeScale.Min, FontWeight.Bold), color = accent, maxLines = 1)
        Row(Modifier, Arrangement.spacedBy(SetRow.PipGap), Alignment.CenterVertically) {
            val active = if (focused) colors.focusAmber else colors.jadeHighlight
            repeat(count) { i ->
                Box(Modifier.size(SetRow.PipSize).background(if (i == index) active else colors.seam, CircleShape))
            }
        }
    }
}

private const val ARROW_LEFT = "‹"
private const val ARROW_RIGHT = "›"

private val ProChipRadius = 3.5.dp
private val ProChipHeight = 16.dp
private val ProChipPadding = 5.dp

/**
 * The "PRO" chip of a row a viewer without Pro cannot use (SPEC Q24): [SetColors.jadeHighlight] text and outline, never
 * amber, also on the focused row.
 */
@Composable
fun SetProChip(
    label: String,
    modifier: Modifier = Modifier,
) {
    val ink = LocalSetColors.current.jadeHighlight
    val shape = RoundedCornerShape(ProChipRadius)
    Box(
        modifier
            .heightIn(min = ProChipHeight)
            .border(1.dp, ink, shape)
            .padding(horizontal = ProChipPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = setUi(TypeScale.Floor, FontWeight.ExtraBold),
            color = ink,
            maxLines = 1,
        )
    }
}

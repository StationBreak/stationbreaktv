// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        .drawBehind {
            val width = SetFocus.LampWidth.toPx()
            val height = SetFocus.SettingsLampHeight.toPx()
            drawRoundRect(
                colors.focusAmber,
                Offset(SetFocus.OutlineWidth.toPx(), (size.height - height) / 2f),
                Size(width, height),
                CornerRadius(SetFocus.LampRadius.toPx()),
            )
        }
}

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

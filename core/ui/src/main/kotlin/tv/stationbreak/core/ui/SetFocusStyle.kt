// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.tv.material3.Border
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ClickableSurfaceBorder
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale

/**
 * Setup buttons and fields in "The set" (SPEC 4.3): [SetColors.fieldFill] with a 2 px [SetColors.fieldBorder] at rest,
 * and the [SetFocus] amber outline with [SetColors.focusFill] when focused. No scale. Use inside [ProvideSetColors].
 */
object SetFocusStyle {
    @Composable
    fun buttonColors(): ButtonColors {
        val colors = LocalSetColors.current
        return ButtonDefaults.colors(
            containerColor = colors.fieldFill,
            contentColor = colors.textPrimary,
            focusedContainerColor = colors.focusFill,
            focusedContentColor = colors.textPrimary,
            pressedContainerColor = colors.focusFill,
            pressedContentColor = colors.textPrimary,
        )
    }

    /** An [emphasis] button (the screen's main action) rests in a 2 dp [SetColors.textPrimary] outline. */
    @Composable
    fun buttonBorder(emphasis: Boolean = false): ButtonBorder {
        val colors = LocalSetColors.current
        val rest = if (emphasis) colors.textPrimary else colors.fieldBorder
        return ButtonDefaults.border(
            border = Border(BorderStroke(if (emphasis) SetFocus.OutlineWidth else SetFocus.RestingBorderWidth, rest)),
            focusedBorder = Border(BorderStroke(SetFocus.OutlineWidth, colors.focusAmber)),
        )
    }

    @Composable
    fun buttonScale(): ButtonScale = ButtonDefaults.scale(focusedScale = SetFocus.SCALE)

    @Composable
    fun surfaceBorder(): ClickableSurfaceBorder {
        val colors = LocalSetColors.current
        return ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(SetFocus.RestingBorderWidth, colors.fieldBorder)),
            focusedBorder = Border(BorderStroke(SetFocus.OutlineWidth, colors.focusAmber)),
        )
    }

    /** A row that takes focus with an outline and does not grow. */
    @Composable
    fun surfaceScale(): ClickableSurfaceScale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
}

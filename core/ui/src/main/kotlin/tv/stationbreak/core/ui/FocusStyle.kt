// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ClickableSurfaceBorder
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.MaterialTheme

/**
 * The setup focus treatment (onboarding, spec 05): colour, not scale. Every resting control has an edge: a 1 dp
 * `borderVariant` line, or a 2 dp cream one for a screen's main button (only focus is orange). A focused
 * button fills orange with ink text; a focused surface (a text field, a collection row) keeps its fill and gets a 4 dp
 * orange ring. Nothing grows, so a focused row never pushes into its neighbour. The guide paints its own
 * focus. `ContrastTest` pins the ring and the label at 3:1 and 4.5:1 or
 * better against what they touch.
 */
object FocusStyle {
    private val RingWidth = 4.dp
    private val EmphasisWidth = 2.dp
    private val RestingWidth = 1.dp

    /** A focused button's scale: none, setup's focus is colour. Public so layout tests measure the real value. */
    @VisibleForTesting
    const val BUTTON_SCALE = 1f

    /**
     * A button's colours: panel at rest, orange with ink text when focused. What tells the main action of a screen
     * from the rest is its border at rest, which is a border, not a colour: see [buttonBorder].
     */
    @Composable
    fun buttonColors(): ButtonColors {
        val colors = MaterialTheme.colorScheme
        return ButtonDefaults.colors(
            containerColor = colors.surfaceVariant,
            contentColor = colors.onSurface,
            focusedContainerColor = colors.primary,
            focusedContentColor = colors.onPrimary,
            pressedContainerColor = colors.primary,
            pressedContentColor = colors.onPrimary,
        )
    }

    @Composable
    fun buttonBorder(emphasis: Boolean = false): ButtonBorder {
        val colors = MaterialTheme.colorScheme
        return ButtonDefaults.border(
            border =
                if (emphasis) {
                    Border(BorderStroke(EmphasisWidth, colors.onSurface))
                } else {
                    Border(BorderStroke(RestingWidth, colors.borderVariant))
                },
            focusedBorder = Border.None,
        )
    }

    @Composable
    fun buttonScale(): ButtonScale = ButtonDefaults.scale(focusedScale = BUTTON_SCALE)

    /**
     * The guide family's action buttons (the live banner's and its pickers'): [container] at rest, the guide's focus
     * fill when focused or pressed. The fill is the whole focus: use it with [chromeButtonBorder] and [buttonScale].
     */
    @Composable
    fun chromeButtonColors(container: Color): ButtonColors {
        val colors = LocalGuideColors.current
        return ButtonDefaults.colors(
            containerColor = container,
            contentColor = colors.textPrimary,
            focusedContainerColor = colors.focusFill,
            focusedContentColor = colors.focusText,
            pressedContainerColor = colors.focusFill,
            pressedContentColor = colors.focusText,
        )
    }

    @Composable
    fun chromeButtonBorder(): ButtonBorder {
        val none = Border.None
        return ButtonDefaults.border(focusedBorder = none, pressedBorder = none)
    }

    @Composable
    fun surfaceBorder(): ClickableSurfaceBorder =
        ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(RestingWidth, MaterialTheme.colorScheme.borderVariant)),
            focusedBorder = Border(BorderStroke(RingWidth, MaterialTheme.colorScheme.border)),
        )

    @Composable
    fun surfaceScale(): ClickableSurfaceScale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The focus treatment of "The set" (SPEC §2.5), beside the legacy [FocusStyle]. Colours come from [SetColors]
 * ([SetColors.focusAmber], [SetColors.focusFill]). No scale. At most one amber focus per screen.
 */
object SetFocus {
    /** The outline, drawn inside the element's bounds, in both appearances. */
    val OutlineWidth: Dp = 2.dp

    /** The glow ring around the outline: 1 px (0.5 dp), drawn at [GLOW_ALPHA_NIGHT] (night) or [GLOW_ALPHA_DAY]. */
    val GlowWidth: Dp = 0.5.dp
    const val GLOW_ALPHA_NIGHT = 0.28f
    const val GLOW_ALPHA_DAY = 0.24f

    /** The lamp bar at the left inside a focused guide cell: 6 × 40 px, radius 3 px. */
    val LampWidth: Dp = 3.dp
    val LampHeight: Dp = 20.dp
    val LampRadius: Dp = 1.5.dp

    /** The settings row lamp bar (6 × 46 px) and the TrackPicker row's (6 × 44 px). */
    val SettingsLampHeight: Dp = 23.dp
    val PickerLampHeight: Dp = 22.dp

    /** A setup button's lamp bar (7 px wide), and the resting border of setup buttons and fields (2 px). */
    val ButtonLampWidth: Dp = 3.5.dp
    val RestingBorderWidth: Dp = 1.dp

    /** Focus never scales. */
    const val SCALE = 1f

    /** Weight steps: held in guide cells, 600 to 800 on settings rows. */
    const val GUIDE_CELL_WEIGHT = 700
    const val SETTINGS_ROW_WEIGHT = 600
    const val SETTINGS_ROW_FOCUSED_WEIGHT = 800
}

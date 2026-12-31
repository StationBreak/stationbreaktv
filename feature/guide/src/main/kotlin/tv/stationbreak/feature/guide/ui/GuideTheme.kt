// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.setLook

/** The guide's own appearance. [decode] is dark for anything that is not the light token, including a missing value. */
internal enum class GuideTheme {
    Dark,
    Light,
    ;

    /** The legacy palette: what the sheets and menus over the guide still read (see [LocalGuideLook]). */
    val colors: GuideColors
        get() = if (this == Light) GuideColors.Light else GuideColors.Dark

    /** The set's palette: night for Dark, day for Light. */
    val set: SetColors
        get() = if (this == Light) SetColors.Day else SetColors.Night

    /** What the guide's own panels and grid are painted from. */
    val look: GuideColors
        get() = if (this == Light) LightLook else DarkLook

    companion object {
        private val DarkLook = setLook(SetColors.Night, GuideColors.Dark)
        private val LightLook = setLook(SetColors.Day, GuideColors.Light)

        fun decode(stored: String?): GuideTheme = if (stored == encode(Light)) Light else Dark

        fun encode(theme: GuideTheme): String = theme.name
    }
}

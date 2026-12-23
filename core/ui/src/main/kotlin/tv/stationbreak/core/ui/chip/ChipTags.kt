// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

/** The test tags of the chip's sheet and button. */
object ChipTags {
    const val SHEET = "chip:sheet"
    const val TITLE = "chip:title"
    const val NOTICE = "chip:notice"
    const val BUTTON = "chip:button"
    const val PIN_DOTS = "chip:pin:dots"

    fun row(index: Int): String = "chip:row:$index"

    fun pinKey(name: String): String = "chip:pin:key:${name.lowercase()}"
}

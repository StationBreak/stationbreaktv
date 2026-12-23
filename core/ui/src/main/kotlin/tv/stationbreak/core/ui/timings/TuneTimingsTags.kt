// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.timings

/** The test tags of the Tune timings screen. */
object TuneTimingsTags {
    const val SHEET = "tune:sheet"
    const val TITLE = "tune:title"
    const val SUMMARY = "tune:summary"
    const val NOTE = "tune:note"
    const val EMPTY = "tune:empty"

    fun row(index: Int): String = "tune:row:$index"
}

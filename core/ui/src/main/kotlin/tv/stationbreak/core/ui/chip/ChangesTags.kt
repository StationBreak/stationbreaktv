// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

/** The test tags of the Lineup changes screen. */
object ChangesTags {
    const val SHEET = "changes:sheet"
    const val TITLE = "changes:title"
    const val NOTICE = "changes:notice"
    const val FROM_PRO = "changes:fromPro"
    const val EMPTY = "changes:empty"

    fun row(index: Int): String = "changes:row:$index"
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui.chip

/** The test tags of the Lineup changes screen. */
object ChangesTags {
    const val SHEET = "changes:sheet"
    const val TITLE = "changes:title"
    const val NOTICE = "changes:notice"
    const val FROM_PRO = "changes:fromPro"
    const val EMPTY = "changes:empty"
    const val HINTS = "changes:hints"
    const val REBUILD = "changes:rebuild"
    const val REBUILD_STATUS = "changes:rebuildStatus"

    fun row(index: Int): String = "changes:row:$index"

    fun name(index: Int): String = "changes:name:$index"

    fun undo(index: Int): String = "changes:undo:$index"

    fun where(
        index: Int,
        line: Int,
    ): String = "changes:where:$index:$line"
}

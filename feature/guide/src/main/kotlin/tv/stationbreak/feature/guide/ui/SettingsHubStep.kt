// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import tv.stationbreak.core.ui.RemoteKey

// The D-pad's moves between the Settings sheet's hub, its categories and the Default version submenu (#1816).

/** The categories with a row to show for [values]. */
internal fun hubCategories(values: SettingsValues): List<SettingsGroup> =
    SettingsGroup.HUB.filter { group -> group.rows.any { it.isShown(values) } }

// A key on the hub, at [category]: Up and Down move and stop at the ends, OK opens the category on its first row, and
// Back closes the sheet. Left and Right do nothing.
internal fun SettingsPanel.hubStep(
    category: SettingsGroup,
    values: SettingsValues,
    key: RemoteKey?,
): SettingsStep {
    val shown = hubCategories(values)
    val at = shown.indexOf(category)

    fun moved(by: Int) = copy(hub = shown[(at + by).coerceIn(0, shown.lastIndex)])
    return when (key) {
        RemoteKey.Back -> leaving()
        RemoteKey.Up -> SettingsStep(moved(-1))
        RemoteKey.Down -> SettingsStep(moved(1))
        RemoteKey.Select -> SettingsStep(copy(hub = null, row = category.rows.first { it.isShown(values) }))
        else -> SettingsStep(this)
    }
}

// Back on the hub: closes the sheet, or, after a change that waits for the next schedule, asks whether to refresh
// today's first (#1852), once for the whole visit.
private fun SettingsPanel.leaving(): SettingsStep =
    if (scheduleDirty) SettingsStep(copy(question = FamilyQuestion(FamilyAsk.RefreshToday))) else SettingsStep(null)

// Back inside a category returns to the hub, on that category; inside the submenu, to the Default version row.
internal fun SettingsPanel.backed(): SettingsStep =
    SettingsStep(if (row.inVersions) copy(row = SettingsRow.DefaultVersion) else copy(hub = row.group))

// Up and Down move between the category's shown rows and stop at the ends.
internal fun SettingsPanel.moved(
    by: Int,
    values: SettingsValues,
): SettingsPanel {
    val rows = row.group.rows.filter { it.isShown(values) }
    val at = rows.indexOf(row).takeIf { it >= 0 } ?: rows.indexOfLast { it.ordinal < row.ordinal }
    return copy(row = rows[(at + by).coerceIn(0, rows.lastIndex)])
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.model.ItemDetails
import tv.stationbreak.core.ui.chip.ChipMark
import tv.stationbreak.core.ui.chip.chipMarkText
import tv.stationbreak.feature.guide.PanelTag
import tv.stationbreak.feature.guide.panelTagsOf

// The household's mark on a program (#991): its own, else its series'.
internal fun markOf(
    info: ProgramInfo?,
    marks: Map<String, ChipMark>,
): ChipMark? = info?.let { marks[it.id.value] ?: it.seriesId?.let { series -> marks[series.value] } }

// The server's tags, then what the household did to the title, in the same plain tag.
@Composable
internal fun tagsWith(
    item: ItemDetails?,
    mark: ChipMark?,
): List<PanelTag> {
    val tagCopy = tagCopy()
    val changed = chipMarkText(mark)
    return remember(item, tagCopy, changed) {
        item?.let { panelTagsOf(it, tagCopy) }.orEmpty() + listOfNotNull(changed?.let { PanelTag.Plain(it) })
    }
}

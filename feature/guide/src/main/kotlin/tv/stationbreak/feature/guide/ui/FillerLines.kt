// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SheetMeasures
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.scrollIntoViewWhen
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.guide.R

private val RingSize = 16.dp
private val RingStroke = 1.5.dp
private val DotSize = 8.dp
private val LineGap = 12.dp
private const val CHEVRON_SP = 20
private val SectionGap = 8.dp

/**
 * What the Playback row Filler between shows says on its right (#1884): the mode, then the library the videos come
 * from, or that none is picked yet.
 */
@Composable
internal fun fillerSummary(values: SettingsValues): String {
    val libraries = values.fillerLibrary
    val name = libraries.chosenName ?: libraries.chosen?.let { stringResource(R.string.guide_filler_library_unlisted) }
    val choice = values.filler
    val content = (choice as? FillerChoice.AfterEvery)?.content
    return when (content) {
        null -> stringResource(R.string.guide_filler_off)
        FillerContent.StationIds -> stringResource(R.string.guide_filler_station_ids)
        FillerContent.Videos -> summaryWith(false, name)
        FillerContent.Both -> summaryWith(true, name)
    }
}

// The summary of a mode that plays videos: with the library's name, or asking for one. The ids are read here, at
// run time: an R field held in a const val is 0 in the built app (#1895).
@Composable
private fun summaryWith(
    withIds: Boolean,
    name: String?,
): String {
    val named = if (withIds) R.string.guide_filler_summary_both else R.string.guide_filler_summary_videos
    val unnamed = if (withIds) R.string.guide_filler_summary_both_pick else R.string.guide_filler_summary_videos_pick
    return if (name != null) stringResource(named, name) else stringResource(unnamed)
}

@Composable
internal fun libraryName(
    pick: LibraryPick,
    libraries: FillerLibraries,
): String =
    when {
        pick.library == null -> stringResource(R.string.guide_filler_library_pick_none)
        else -> libraries.nameOf(pick) ?: stringResource(R.string.guide_filler_library_unlisted)
    }

// The library row's words on the right: the library's name, or the ask to pick one.
@Composable
internal fun libraryEntryWords(libraries: FillerLibraries): String =
    libraries.chosenName
        ?: libraries.chosen?.let { stringResource(R.string.guide_filler_library_unlisted) }
        ?: stringResource(R.string.guide_filler_library_choose)

@Composable
internal fun ModeLines(
    screen: FillerScreen.Modes,
    values: SettingsValues,
) {
    val modes = fillerOptions(values.filler)
    modes.forEachIndexed { i, mode ->
        RadioLine(stringResource(fillerWords(mode)), mode == values.filler, screen.at == i, i)
    }
    if (values.filler.airsVideos) {
        Box(
            Modifier
                .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SectionGap)
                .fillMaxWidth()
                .height(1.dp)
                .background(LocalSetColors.current.seam),
        )
        LibraryEntry(values.fillerLibrary, focused = screen.at == modes.size, index = modes.size)
    }
}

@Composable
internal fun LibraryLines(
    screen: FillerScreen.Libraries,
    values: SettingsValues,
) {
    val libraries = values.fillerLibrary
    val options = libraries.options
    options.forEachIndexed { i, pick ->
        RadioLine(libraryName(pick, libraries), pick == LibraryPick(libraries.chosen), screen.at == i, i)
    }
}

// One radio row (#1884): a ring, filled for the value chosen, and a one-line label; the drawn ring is the D-pad's.
@Composable
private fun RadioLine(
    label: String,
    chosen: Boolean,
    focused: Boolean,
    index: Int,
) {
    val colors = LocalSetColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SettingsRowHeight)
            .scrollIntoViewWhen(focused)
            .testTag("${GuideTags.FILLER_RADIO}:$index")
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.RadioButton
                selected = chosen
                collectionItemInfo = CollectionItemInfo(index, 1, 0, 1)
            }.setRowFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(LineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ringColour = if (chosen) colors.textPrimary else colors.textSecondary
        val ring = Modifier.size(RingSize).border(RingStroke, ringColour, CircleShape)
        Box(ring, contentAlignment = Alignment.Center) {
            val dot = if (focused) colors.focusAmber else colors.jadeHighlight
            if (chosen) Box(Modifier.size(DotSize).background(dot, CircleShape))
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = setUi(TypeScale.Min, setRowWeight(focused)),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// The row that opens the library list: its label, the library chosen (or the ask to choose one) and a chevron.
@Composable
private fun LibraryEntry(
    libraries: FillerLibraries,
    focused: Boolean,
    index: Int,
) {
    val colors = LocalSetColors.current
    val label = stringResource(R.string.guide_settings_filler_library)
    val value = libraryEntryWords(libraries)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SettingsRowHeight)
            .scrollIntoViewWhen(focused)
            .testTag(GuideTags.FILLER_LIBRARY_ENTRY)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                stateDescription = value
                collectionItemInfo = CollectionItemInfo(index, 1, 0, 1)
            }.setRowFocus(focused)
            .padding(horizontal = SheetMeasures.RowTextPadding, vertical = SheetMeasures.RowVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(LineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = setUi(TypeScale.Min, setRowWeight(focused)),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f, fill = false),
            style = setUi(TypeScale.SubLine, FontWeight.Medium),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.guide_settings_chevron),
            style = setUi(CHEVRON_SP.sp, FontWeight.Medium),
            color = if (focused) colors.focusAmber else colors.textSecondary,
            maxLines = 1,
        )
    }
}

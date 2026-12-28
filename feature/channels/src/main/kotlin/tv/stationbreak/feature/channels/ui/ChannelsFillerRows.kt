// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.filler.FillerChoice
import tv.stationbreak.core.domain.filler.FillerContent
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.panelFocus
import tv.stationbreak.core.ui.scrollIntoViewWhen
import tv.stationbreak.feature.channels.ChannelsPanel
import tv.stationbreak.feature.channels.ChannelsUi
import tv.stationbreak.feature.channels.Choice
import tv.stationbreak.feature.channels.FILLER_OPTIONS
import tv.stationbreak.feature.channels.R
import tv.stationbreak.feature.channels.fillerChoiceOf

private val RingSize = 16.dp
private val RingStroke = 1.5.dp
private val DotSize = 8.dp
private val RowPadding = 8.dp

/** The words of the filler [choice] a channel airs (what "Now:" and the row's summary say). */
@Composable
private fun fillerChoiceWords(choice: FillerChoice): String =
    stringResource(
        when ((choice as? FillerChoice.AfterEvery)?.content) {
            null -> R.string.channels_filler_off
            FillerContent.StationIds -> R.string.channels_filler_station_ids
            FillerContent.Videos -> R.string.channels_filler_videos
            FillerContent.Both -> R.string.channels_filler_both
        },
    )

// What the Filler row says on its right (#1884): the channel's own choice, or that it follows all channels, and which.
@Composable
private fun fillerSummary(
    ui: ChannelsUi,
    id: ChannelId?,
): String {
    val own = ui.rows.firstOrNull { it.id == id }?.filler
    return if (own == null && id in ui.rulesFiller) {
        stringResource(R.string.channels_filler_summary_rules)
    } else if (own == null) {
        stringResource(R.string.channels_filler_summary_same, fillerChoiceWords(ui.fillerDefault))
    } else {
        fillerChoiceWords(own)
    }
}

/** The Filler row of the actions panel: its label, what the channel is on and a chevron; OK opens the list. */
@Composable
internal fun FillerLinkRow(
    ui: ChannelsUi,
    focused: Boolean,
    modifier: Modifier,
) {
    val id = ui.panel?.id ?: ui.about
    PickLinkRow(stringResource(R.string.channels_action_filler), fillerSummary(ui, id), focused, modifier)
}

/** A row that opens a list: its [label], the [summary] of what is chosen and a chevron. */
@Composable
internal fun PickLinkRow(
    label: String,
    summary: String,
    focused: Boolean,
    modifier: Modifier,
) {
    Row(
        modifier.clearAndSetSemantics {
            contentDescription = label
            role = Role.Button
            stateDescription = summary
            selected = focused
        },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            summary,
            Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyMedium,
            color = ChannelsPalette.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(R.string.channels_filler_chevron),
            style = MaterialTheme.typography.bodyLarge,
            color = ChannelsPalette.secondary,
        )
    }
}

/** One radio row of the filler list: a ring, filled for what the channel is on, then its words ("Now: Off" first). */
@Composable
internal fun FillerRadioRow(
    choice: Choice,
    ui: ChannelsUi,
    focused: Boolean,
    index: Int,
) {
    val own = ui.rows.firstOrNull { it.id == ui.panel?.id }?.filler
    val now =
        if (choice != Choice.FillerFollows) {
            null
        } else if (ui.panel?.id in ui.rulesFiller) {
            stringResource(R.string.channels_filler_rules_note)
        } else {
            stringResource(R.string.channels_filler_now, fillerChoiceWords(ui.fillerDefault))
        }
    RadioChoiceRow(choice, labelOf(choice, ui.panel), now, choice == fillerChoiceOf(own), RadioSlot(focused, index))
}

/** Where a radio row stands in its list: under the D-pad or not, and its place. */
internal data class RadioSlot(
    val focused: Boolean,
    val index: Int,
)

/** A radio row of a list in the actions panel: a ring, filled when [chosen], then [label] and, right-aligned, [now]. */
@Composable
internal fun RadioChoiceRow(
    choice: Choice,
    label: String,
    now: String?,
    chosen: Boolean,
    slot: RadioSlot,
) {
    val (focused, index) = slot
    Row(
        Modifier
            .fillMaxWidth()
            .scrollIntoViewWhen(focused)
            .panelFocus(focused)
            .padding(horizontal = 12.dp, vertical = RowPadding)
            .testTag(tagOf(choice))
            .clearAndSetSemantics {
                contentDescription = listOfNotNull(label, now).joinToString(", ")
                role = Role.RadioButton
                selected = chosen
                collectionItemInfo = CollectionItemInfo(index, 1, 0, 1)
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ring = Modifier.size(RingSize).border(RingStroke, ChannelsPalette.secondary, CircleShape)
        Box(ring, contentAlignment = Alignment.Center) {
            if (chosen) Box(Modifier.size(DotSize).background(ChannelsPalette.text, CircleShape))
        }
        val style = MaterialTheme.typography.bodyLarge
        Text(label, Modifier.weight(1f), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (now != null) Text(now, style = style, color = ChannelsPalette.secondary, maxLines = 1)
    }
}

/** Under the filler list, when the row under the D-pad (or the one chosen) airs videos: where they come from. */
@Composable
internal fun FillerNote(
    ui: ChannelsUi,
    panel: ChannelsPanel.FillerPick,
) {
    val own = ui.rows.firstOrNull { it.id == panel.id }?.filler
    val focused = FILLER_OPTIONS.getOrNull(ui.choice) ?: Choice.FillerFollows
    val effective = if (focused == Choice.FillerFollows) own ?: ui.fillerDefault else focusedChoice(focused, own)
    val videos = (effective as? FillerChoice.AfterEvery)?.content?.videos == true
    if (!videos) return
    val name = ui.fillerLibraryName
    Text(
        when {
            name != null -> stringResource(R.string.channels_filler_note_named, name)
            ui.fillerLibraryChosen -> stringResource(R.string.channels_filler_note_library)
            else -> stringResource(R.string.channels_filler_note_none)
        },
        Modifier.padding(horizontal = 12.dp, vertical = RowPadding).testTag(ChannelsTags.FILLER_NOTE),
        style = MaterialTheme.typography.bodyMedium,
        color = ChannelsPalette.secondary,
    )
}

// The filler the focused list row would give a channel that has [own] now.
private fun focusedChoice(
    choice: Choice,
    own: FillerChoice?,
): FillerChoice =
    when (choice) {
        Choice.FillerStationIds -> FillerChoice.AfterEvery(1, FillerContent.StationIds)
        Choice.FillerVideos -> FillerChoice.AfterEvery(1, FillerContent.Videos)
        Choice.FillerBoth -> FillerChoice.AfterEvery(1, FillerContent.Both)
        else -> own ?: FillerChoice.Off
    }

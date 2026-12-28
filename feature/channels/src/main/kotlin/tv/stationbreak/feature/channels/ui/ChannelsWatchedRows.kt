// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.watched.WatchedPolicy
import tv.stationbreak.feature.channels.ChannelsUi
import tv.stationbreak.feature.channels.Choice
import tv.stationbreak.feature.channels.R
import tv.stationbreak.feature.channels.watchedChoiceOf

private val NotePadding = 8.dp

/** The Watched row of the actions panel: its label, what the channel does with played titles and a chevron. */
@Composable
internal fun WatchedLinkRow(
    ui: ChannelsUi,
    focused: Boolean,
    modifier: Modifier,
) {
    val id = ui.panel?.id ?: ui.about
    val own = ui.rows.firstOrNull { it.id == id }?.watched ?: WatchedPolicy.Include
    PickLinkRow(
        stringResource(watchedWords(Choice.Watched)),
        stringResource(watchedWords(watchedChoiceOf(own))),
        focused,
        modifier,
    )
}

/** One radio row of the watched list: a ring, filled for what the channel does now, then its words. */
@Composable
internal fun WatchedRadioRow(
    choice: Choice,
    ui: ChannelsUi,
    focused: Boolean,
    index: Int,
) {
    val own = ui.rows.firstOrNull { it.id == ui.panel?.id }?.watched ?: WatchedPolicy.Include
    val label = stringResource(watchedWords(choice))
    RadioChoiceRow(choice, label, null, choice == watchedChoiceOf(own), RadioSlot(focused, index))
}

/** Under the watched list: when a change takes hold. */
@Composable
internal fun WatchedNote() {
    Text(
        stringResource(R.string.channels_watched_note),
        Modifier.padding(horizontal = 12.dp, vertical = NotePadding).testTag(ChannelsTags.WATCHED_NOTE),
        style = MaterialTheme.typography.bodyMedium,
        color = ChannelsPalette.secondary,
    )
}

/** The words of the watched row, or of one of its list's radio rows. */
internal fun watchedWords(choice: Choice): Int =
    when (choice) {
        Choice.WatchedSkip -> R.string.channels_watched_skip
        Choice.WatchedPrefer -> R.string.channels_watched_prefer
        Choice.WatchedInclude -> R.string.channels_watched_include
        else -> R.string.channels_action_watched
    }

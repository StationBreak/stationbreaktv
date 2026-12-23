// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.panelFocus
import tv.stationbreak.feature.channels.R

/** "Use my collections", a switch at the top of the list: its state is read from the semantics, not from the text. */
@Composable
internal fun HouseholdLine(
    on: Boolean,
    changesAtMs: Long?,
    focused: Boolean,
) {
    val state = stringResource(if (on) R.string.channels_switch_on else R.string.channels_switch_off)
    val label = stringResource(R.string.channels_use_my_collections)
    val hint = householdHint(changesAtMs)
    val spoken = householdSpoken(changesAtMs)
    Column(
        Modifier
            .fillMaxWidth()
            .panelFocus(focused)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(ChannelsTags.HOUSEHOLD)
            .clearAndSetSemantics {
                // One announcement: the label and the hint; the state is the toggle's, not read as text.
                contentDescription = spoken
                selected = focused
                role = Role.Switch
                toggleableState = ToggleableState(on)
            },
    ) {
        // The state is the setting's value: at the row's end, in the primary colour, so it is not read as a heading.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(
                state,
                Modifier.testTag(ChannelsTags.HOUSEHOLD_STATE),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = ChannelsPalette.text,
                textAlign = TextAlign.End,
            )
        }
        Text(
            hint,
            style = MaterialTheme.typography.bodyMedium,
            color = ChannelsPalette.secondary,
        )
    }
}

/** The switch's hint, with the time a change starts at (the rules' next day start); empty until that is known. */
@Composable
private fun householdHint(changesAtMs: Long?): String =
    changesAtMs?.let { stringResource(R.string.channels_use_my_collections_hint, clockTimeOf(it)) }.orEmpty()

/** What a screen reader says for the "Use my collections" switch: the label and the hint, never the state. */
@Composable
internal fun householdSpoken(changesAtMs: Long?): String =
    stringResource(
        R.string.spoken_pair,
        stringResource(R.string.channels_use_my_collections),
        householdHint(changesAtMs),
    )

/** The lines that are not switches: New channel above the first group, Reset and Forget after the last. */
@Composable
internal fun NewLine(focused: Boolean) {
    Text(
        stringResource(R.string.builder_new_channel),
        Modifier
            .fillMaxWidth()
            .panelFocus(focused)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(ChannelsTags.NEW_CHANNEL)
            .semantics { selected = focused },
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
internal fun ResetLine(focused: Boolean) {
    Text(
        stringResource(R.string.channels_reset),
        Modifier
            .fillMaxWidth()
            .panelFocus(focused)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(ChannelsTags.RESET)
            .semantics { selected = focused },
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** "Forget this account's channels": the last line, with a hint that says what it removes. */
@Composable
internal fun ForgetLine(focused: Boolean) {
    val spoken = forgetSpoken()
    Column(
        Modifier
            .fillMaxWidth()
            .panelFocus(focused)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(ChannelsTags.FORGET)
            .clearAndSetSemantics {
                // One announcement: the label and the hint.
                contentDescription = spoken
                selected = focused
                role = Role.Button
            },
    ) {
        Text(stringResource(R.string.channels_forget), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.channels_forget_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = ChannelsPalette.secondary,
        )
    }
}

/** What a screen reader says for the Forget line: the label and the hint. */
@Composable
internal fun forgetSpoken(): String =
    stringResource(
        R.string.spoken_pair,
        stringResource(R.string.channels_forget),
        stringResource(R.string.channels_forget_hint),
    )

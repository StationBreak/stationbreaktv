// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.feature.live.LiveCommand

/** Tunes a channel picked over the guide: the guide closes first, so the banner comes up over the full picture. */
@Composable
internal fun rememberTune(
    guiding: (Boolean) -> Unit,
    command: (LiveCommand) -> Unit,
    fromChannels: Boolean,
): (ChannelId) -> Unit =
    remember {
        { channel: ChannelId ->
            guiding(false)
            command(LiveCommand.Tune(channel, fromChannels))
        }
    }

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import tv.stationbreak.core.domain.lineup.FamilyTier
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.ChannelTag
import java.util.Date

/**
 * The station-ID card's words for [channel] and what [upNext] names: the next program and the one after it, with their
 * times in the device's own format. The band is the channel's number band, and the copy is one of three, fixed by the
 * number so a channel words it the same each time. An ident card knows only these two slots, so the slate lists them.
 */
@Composable
internal fun stationIdOf(
    channel: ChannelTag,
    upNext: Banner?,
): StationId {
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    return remember(channel, upNext, format) {
        val first = upNext?.title?.let { StationIdSlot(format.format(Date(upNext.slotStartMs)), it) }
        val second = upNext?.next?.let { StationIdSlot(format.format(Date(it.startMs)), it.title) }
        StationId(
            channelNumber = channel.number.toString(),
            channelName = channel.name,
            markKey = channel.recipeKey,
            band = bandOf(channel.number),
            next = listOfNotNull(first, second),
            copy = StationIdCopy.entries[channel.number % StationIdCopy.entries.size],
        )
    }
}

internal fun bandOf(number: Int): StationIdBand =
    when (FamilyTier.of(number)) {
        FamilyTier.Tots -> StationIdBand.Tots
        FamilyTier.Kids -> StationIdBand.Kids
        FamilyTier.Teens -> StationIdBand.Teens
        null -> StationIdBand.Adults
    }

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.bandOf
import tv.stationbreak.feature.live.Banner
import tv.stationbreak.feature.live.ChannelTag
import java.util.Date

/** [stationIdFor] with the device's own time format. */
@Composable
internal fun stationIdOf(
    channel: ChannelTag,
    upNext: Banner?,
): StationId {
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    return remember(channel, upNext, format) { stationIdFor(channel, upNext) { format.format(Date(it)) } }
}

/**
 * The station-ID card's words for [channel] and what [upNext] names: the next program and the one after it, with their
 * times as [timeOf] writes them. The band is the channel's number band, and the copy is one of three, fixed by the
 * number so a channel words it the same each time. An ident card knows only these two slots, so the slate lists them.
 */
internal fun stationIdFor(
    channel: ChannelTag,
    upNext: Banner?,
    timeOf: (Long) -> String,
): StationId {
    val first = upNext?.title?.let { StationIdSlot(timeOf(upNext.slotStartMs), it) }
    val second = upNext?.next?.let { StationIdSlot(timeOf(it.startMs), it.title) }
    return StationId(
        channelNumber = channel.number.toString(),
        channelName = channel.name,
        markKey = channel.recipeKey,
        band = stationBandOf(channel.number),
        next = listOfNotNull(first, second),
        copy = StationIdCopy.entries[channel.number % StationIdCopy.entries.size],
    )
}

// The band of the number (the shared `NumberBand`, #1100); a number with none reads as Adults.
internal fun stationBandOf(number: Int): StationIdBand =
    when (bandOf(number)) {
        NumberBand.Tots -> StationIdBand.Tots
        NumberBand.Kids -> StationIdBand.Kids
        NumberBand.Teens -> StationIdBand.Teens
        NumberBand.Adults, null -> StationIdBand.Adults
    }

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
import tv.stationbreak.feature.live.LaterPromo
import java.util.Date

/** [stationIdFor] with the device's own time format. */
@Composable
internal fun stationIdOf(
    channel: ChannelTag,
    upNext: Banner?,
    later: LaterPromo?,
    gapEndMs: Long,
): StationId {
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    return remember(channel, upNext, later, gapEndMs, format) {
        stationIdFor(channel, upNext, later, gapEndMs) { format.format(Date(it)) }
    }
}

/**
 * The station-ID card's words for [channel] and what [upNext] names: the next program and the one after it, with their
 * times as [timeOf] writes them. The band is the channel's number band. The next show is worded by the schedule alone:
 * "UP NEXT" when it starts within a minute of the gap's end ([gapEndMs]), else "UP NEXT AT {time}"; it never says
 * "later". [later] is the show promoted after it, when this break promotes one.
 */
internal fun stationIdFor(
    channel: ChannelTag,
    upNext: Banner?,
    later: LaterPromo?,
    gapEndMs: Long,
    timeOf: (Long) -> String,
): StationId {
    val first = upNext?.title?.let { StationIdSlot(timeOf(upNext.slotStartMs), it) }
    val second = upNext?.next?.let { StationIdSlot(timeOf(it.startMs), it.title) }
    val apart = upNext != null && upNext.slotStartMs - gapEndMs > UP_NEXT_NOW_MS
    return StationId(
        channelNumber = channel.number.toString(),
        channelName = channel.name,
        markKey = channel.recipeKey,
        band = stationBandOf(channel.number),
        next = listOfNotNull(first, second),
        lead = if (apart) StationIdLead.UpNextAt else StationIdLead.UpNext,
        later = later?.let { StationIdLater(it.bucket, StationIdSlot(timeOf(it.startMs), it.title)) },
    )
}

private const val UP_NEXT_NOW_MS = 60_000L

// The band of the number (the shared `NumberBand`, #1100); a number with none reads as Adults.
internal fun stationBandOf(number: Int): StationIdBand =
    when (bandOf(number)) {
        NumberBand.Tots -> StationIdBand.Tots
        NumberBand.Kids -> StationIdBand.Kids
        NumberBand.Teens -> StationIdBand.Teens
        NumberBand.Adults, null -> StationIdBand.Adults
    }

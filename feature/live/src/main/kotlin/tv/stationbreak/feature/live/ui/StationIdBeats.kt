// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BroadcastColors
import tv.stationbreak.core.ui.teletype
import tv.stationbreak.feature.live.PromoBucket
import tv.stationbreak.feature.live.R

private const val SWAP_SLIDE_DP = 36f
private const val EXIT_DRIFT_DP = 24f

// What is on next, worded by the schedule. With [swap] the first beat (the next show) gives way in the middle of the
// break to a second (the promoted later show, else who is watching), one over the other; without it one stack shows
// the next show and, beneath it, a promoted show.
@Composable
internal fun NextUp(
    id: StationId,
    frame: () -> IdFrame,
    swap: Boolean,
) {
    if (swap && id.next.isNotEmpty()) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(Modifier.slid(-1f) { frame().first }, horizontalAlignment = Alignment.CenterHorizontally) {
                FirstBeat(id, frame)
            }
            Column(Modifier.slid(1f) { frame().second }, horizontalAlignment = Alignment.CenterHorizontally) {
                SecondBeat(id)
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FirstBeat(id, frame)
            id.later?.let {
                Spacer(Modifier.height(16.dp))
                LaterBeat(it)
            }
        }
    }
}

// The next show: a kicker over the title, or "STAY TUNED" when nothing is on.
@Composable
private fun FirstBeat(
    id: StationId,
    frame: () -> IdFrame,
) {
    val first = id.next.firstOrNull()
    val kicker = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Ground)
    if (first == null) {
        Text(stringResource(R.string.live_id_stay_tuned), style = kicker)
        id.returnsAt?.let { Text(stringResource(R.string.live_id_returns_at, it), style = timeStyle()) }
        return
    }
    when (id.lead) {
        StationIdLead.UpNext -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(true) { frame().dot }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.live_id_up_next), style = kicker)
            }
        }

        StationIdLead.UpNextAt -> {
            Text(stringResource(R.string.live_id_up_next_at, first.time), style = kicker)
        }
    }
    Title(first.title)
}

// The second beat of a break: the promoted later show, or who is watching when there is none.
@Composable
private fun SecondBeat(id: StationId) {
    val later = id.later
    if (later != null) {
        LaterBeat(later)
    } else {
        val kicker = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Ground)
        Text(stringResource(R.string.live_id_eyebrow), style = kicker)
        Title(id.channelName)
    }
}

@Composable
private fun LaterBeat(later: StationIdLater) {
    Text(
        stringResource(R.string.live_id_later_at, stringResource(later.bucket.label()), later.slot.time),
        style = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Ground),
    )
    Title(later.slot.title, LATER_TITLE_SP)
}

// A beat of the swap: opacity follows [progress], sliding [SWAP_SLIDE_DP] toward [side] (-1 left, 1 right) as it goes.
private fun Modifier.slid(
    side: Float,
    progress: () -> Float,
): Modifier =
    graphicsLayer {
        val p = progress()
        alpha = p
        translationX = side * (1f - p) * SWAP_SLIDE_DP * density
    }

// The whole card's last second: it fades and, unless motion is reduced, drifts up as it goes.
internal fun Modifier.leaving(
    frame: () -> IdFrame,
    reduced: Boolean,
): Modifier =
    graphicsLayer {
        val content = frame().content
        alpha = content
        if (!reduced) translationY = -(1f - content) * EXIT_DRIFT_DP * density
    }

/** The words of a promoted show's time of day ("TONIGHT", "THIS AFTERNOON"). */
internal fun PromoBucket.label(): Int =
    when (this) {
        PromoBucket.Morning -> R.string.live_id_bucket_morning
        PromoBucket.Afternoon -> R.string.live_id_bucket_afternoon
        PromoBucket.Tonight -> R.string.live_id_bucket_tonight
        PromoBucket.LateTonight -> R.string.live_id_bucket_late
        PromoBucket.Generic -> R.string.live_id_bucket_later
    }

/** The Teaser's header over the channel name: "TONIGHT ON", "LATER TODAY ON", or "COMING UP ON". */
internal fun PromoBucket.header(): Int =
    when (this) {
        PromoBucket.Tonight -> R.string.live_id_tonight_on
        PromoBucket.Morning, PromoBucket.Afternoon -> R.string.live_id_later_today_on
        PromoBucket.LateTonight, PromoBucket.Generic -> R.string.live_id_coming_up_on
    }

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BandColors
import tv.stationbreak.core.ui.BroadcastColors
import tv.stationbreak.core.ui.guideFigures
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.teletype
import tv.stationbreak.feature.live.R

// The 280 by 2 dp rule in the band's colour: it wipes out from the centre, or fades in when motion is reduced.
@Composable
internal fun BandRule(
    band: StationIdBand,
    progress: () -> Float,
    reduced: Boolean,
) {
    Box(
        Modifier
            .width(ID_RULE_WIDTH)
            .height(2.dp)
            .graphicsLayer {
                val p = progress()
                if (reduced) alpha = p else scaleX = FastOutSlowInEasing.transform(p)
            }.background(band.color()),
    )
}

// What is on next, worded as the channel's copy says: a kicker over the title, or "STAY TUNED" when nothing is.
@Composable
internal fun NextUp(id: StationId) {
    val first = id.next.firstOrNull()
    val kicker = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Ground)
    if (first == null) {
        Text(stringResource(R.string.live_id_stay_tuned), style = kicker)
        id.returnsAt?.let { Text(stringResource(R.string.live_id_returns_at, it), style = timeStyle()) }
    } else {
        when (id.copy) {
            StationIdCopy.JoinUsLater -> {
                Text(stringResource(R.string.live_id_join_us), style = kicker)
                Row(verticalAlignment = Alignment.Bottom) {
                    Title(first.title)
                    Text(" " + stringResource(R.string.live_id_at, first.time), style = timeStyle())
                }
            }

            StationIdCopy.UpNext -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(true)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.live_id_up_next), style = kicker)
                }
                Title(first.title)
            }

            StationIdCopy.UpNextAt -> {
                Text(stringResource(R.string.live_id_up_next_at, first.time), style = kicker)
                Title(first.title)
            }
        }
    }
}

@Composable
internal fun Title(text: String) {
    Text(
        text,
        style = guideText(TITLE_SP.sp, FontWeight.SemiBold).copy(color = BroadcastColors.Cream),
        textAlign = TextAlign.Center,
        maxLines = 2,
    )
}

internal fun timeStyle(): TextStyle = guideFigures(TIME_SP.sp, FontWeight.Medium).copy(color = BroadcastColors.Ground)

@Composable
internal fun Dot(on: Boolean) {
    Box(Modifier.size(DOT_SIZE).background(if (on) BroadcastColors.Accent else Color.Transparent, CircleShape))
}

// A part that comes in: its opacity follows [progress], rising [rise] dp into place and growing from [from] to full.
internal fun Modifier.staged(
    rise: Float = 0f,
    from: Float = 1f,
    progress: () -> Float,
): Modifier =
    graphicsLayer {
        val p = progress()
        alpha = p
        translationY = (1f - p) * rise * density
        val scale = from + (1f - from) * p
        scaleX = scale
        scaleY = scale
    }

internal fun StationIdBand.color(): Color =
    when (this) {
        StationIdBand.Tots -> BandColors.Dark.tots
        StationIdBand.Kids -> BandColors.Dark.kids
        StationIdBand.Teens -> BandColors.Dark.teens
        StationIdBand.Adults -> BandColors.Dark.adults
    }

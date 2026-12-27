// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BroadcastColors
import tv.stationbreak.core.ui.guideFigures
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.teletype
import tv.stationbreak.feature.live.R

/**
 * The look of one station-ID bumper. All four run on the same [IdFrame] clock, so timing, the short intro, reduced
 * motion and the leave are the same for each. Flat broadcast design only: no shadow, glow or poster art.
 */
internal enum class StationIdVariant {
    /** The band rule, mark and name stacked in the middle. */
    Classic,

    /** A band-coloured panel sweeps in with the channel number; the name and what is next sit beside it. */
    SplitCard,

    /** A time-of-day header on the channel, over the next show and the later one. Needs both. */
    Teaser,

    /** A rule frame draws in round the channel number, whose digits arrive one after the other. */
    RuleFrame,
    ;

    companion object {
        /**
         * The variant of [id]: a pure function of its channel number and the first slot's time, so a channel keeps its
         * look for a slot and the choice can be tested. The [Teaser] is left out unless a later show is promoted.
         */
        fun of(id: StationId): StationIdVariant {
            val pool = if (id.next.isNotEmpty() && id.later != null) entries else entries - Teaser
            val seed =
                id.channelNumber.hashCode() * SEED_STEP + (
                    id.next
                        .firstOrNull()
                        ?.time
                        .hashCode()
                )
            return pool[seed.mod(pool.size)]
        }
    }
}

/**
 * How far digit [index] of [count] has come in when the whole lockup is [progress] of the way: each starts a step after
 * the one before and all are in at 1. A pure function, so the stagger can be tested.
 */
internal fun digitIn(
    progress: Float,
    index: Int,
    count: Int,
): Float = (progress * (count + 1) - index).coerceIn(0f, 1f)

@Composable
internal fun BumperContent(
    id: StationId,
    frame: () -> IdFrame,
    reduced: Boolean,
    swap: Boolean,
) {
    when (StationIdVariant.of(id)) {
        StationIdVariant.Classic -> ClassicBumper(id, frame, reduced, swap)
        StationIdVariant.SplitCard -> SplitCardBumper(id, frame, reduced, swap)
        StationIdVariant.Teaser -> TeaserBumper(id, frame, reduced)
        StationIdVariant.RuleFrame -> RuleFrameBumper(id, frame, reduced, swap)
    }
}

@Composable
private fun SplitCardBumper(
    id: StationId,
    frame: () -> IdFrame,
    reduced: Boolean,
    swap: Boolean,
) {
    val rise = if (reduced) 0f else SIDE_RISE_DP
    Row(
        Modifier.fillMaxSize().leaving(frame, reduced),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(PANEL_SHARE).fillMaxHeight(PANEL_HEIGHT), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = frame().rule
                        transformOrigin = PANEL_ORIGIN
                        if (reduced) alpha = p else scaleX = FastOutSlowInEasing.transform(p)
                    }.background(id.band.color(), PanelShape),
            )
            Text(
                id.channelNumber,
                style = guideFigures(NUMBER_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Ink),
                modifier = Modifier.staged(rise = rise) { frame().chip },
            )
        }
        Column(Modifier.weight(1f - PANEL_SHARE).padding(start = SIDE_GAP), verticalArrangement = Arrangement.Center) {
            Text(
                stringResource(R.string.live_id_eyebrow),
                style = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Ground),
                modifier = Modifier.staged { frame().eyebrow },
            )
            Spacer(Modifier.height(10.dp))
            IdMark(id, frame, reduced)
            Spacer(Modifier.height(10.dp))
            Text(
                id.channelName,
                style = guideText(NAME_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
                maxLines = 2,
                modifier = Modifier.staged(rise = rise) { frame().name },
            )
            Spacer(Modifier.height(24.dp))
            Column(Modifier.staged(rise = rise) { frame().kicker }) { NextUp(id, frame, swap) }
        }
    }
}

@Composable
private fun TeaserBumper(
    id: StationId,
    frame: () -> IdFrame,
    reduced: Boolean,
) {
    val rise = if (reduced) 0f else SIDE_RISE_DP
    Column(
        Modifier.fillMaxSize().leaving(frame, reduced),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BandRule(id.band, { frame().rule }, reduced) { frame().traveler }
        Spacer(Modifier.height(16.dp))
        IdMark(id, frame, reduced)
        Spacer(Modifier.height(16.dp))
        val later = requireNotNull(id.later) { "The teaser needs a later show" }
        Text(
            stringResource(later.bucket.header()),
            style = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Ground),
            modifier = Modifier.staged { frame().eyebrow },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            id.channelName,
            style = guideText(NAME_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
            textAlign = TextAlign.Center,
            modifier = Modifier.staged(rise = rise) { frame().name },
        )
        Spacer(Modifier.height(24.dp))
        listOfNotNull(id.next.firstOrNull(), later.slot).forEachIndexed { index, slot ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).staged(rise = rise) { frame().kicker },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Dot(index == 0)
                Spacer(Modifier.width(12.dp))
                Text(
                    slot.title,
                    style = guideText(TITLE_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text(slot.time, style = timeStyle(), textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
private fun RuleFrameBumper(
    id: StationId,
    frame: () -> IdFrame,
    reduced: Boolean,
    swap: Boolean,
) {
    val rise = if (reduced) 0f else SIDE_RISE_DP
    Column(
        Modifier.fillMaxSize().leaving(frame, reduced),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IdMark(id, frame, reduced)
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .graphicsLayer {
                    val p = frame().rule
                    alpha = p
                    val scale = if (reduced) 1f else FRAME_FROM + (1f - FRAME_FROM) * FastOutSlowInEasing.transform(p)
                    scaleX = scale
                    scaleY = scale
                }.border(2.dp, id.band.color(), FrameShape)
                .padding(horizontal = 36.dp, vertical = 12.dp),
        ) {
            id.channelNumber.forEachIndexed { index, digit ->
                Text(
                    digit.toString(),
                    style = guideFigures(NUMBER_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
                    modifier = Modifier.staged(rise = rise) { digitIn(frame().chip, index, id.channelNumber.length) },
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            id.channelName,
            style = guideText(NAME_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
            textAlign = TextAlign.Center,
            modifier = Modifier.staged(rise = rise) { frame().name },
        )
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier.staged(rise = rise) { frame().kicker },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { NextUp(id, frame, swap) }
    }
}

private const val SEED_STEP = 31
private const val PANEL_SHARE = 0.36f
private const val PANEL_HEIGHT = 0.7f
private const val NUMBER_SP = 96
private const val SIDE_RISE_DP = 32f
private const val FRAME_FROM = 0.9f
private val PanelShape = RoundedCornerShape(2.dp)
private val FrameShape = RoundedCornerShape(2.dp)
private val SIDE_GAP = 32.dp
private val PANEL_ORIGIN = TransformOrigin(0f, 0.5f) // The panel sweeps out from its left edge, centred on its height.

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BroadcastColors
import tv.stationbreak.core.ui.BroadcastType
import tv.stationbreak.feature.live.R

/** One slot of the schedule a station-ID card announces: its [time] as the clock reads it, and its [title]. */
internal data class StationIdSlot(
    val time: String,
    val title: String,
)

/**
 * What a station-ID card says (ADR-0037, section 7): the channel's number and name, and what is on next. The caller has
 * worked the strings out (the clock's time zone, the channel's own name), so the card reads no clock and no server.
 */
internal data class StationId(
    val channelNumber: String,
    val channelName: String,
    val next: List<StationIdSlot>,
)

/** The rules of a station-ID card that are not drawing: which card a gap gets and what its countdown says. */
internal object StationIdModel {
    /** A gap this long or longer gets the "COMING UP" slate; a shorter one the bumper. A default, in one place. */
    const val COMING_UP_FROM_MS: Long = 5 * 60_000L

    /** The slots the "COMING UP" slate lists. */
    const val COMING_UP_SLOTS: Int = 3

    private const val MS_PER_SECOND = 1_000L
    private const val SECONDS_PER_MINUTE = 60L
    private const val SECOND_DIGITS = 2

    /** Whether a gap of [gapMs] gets the "COMING UP" slate. */
    fun comingUp(gapMs: Long): Boolean = gapMs >= COMING_UP_FROM_MS

    /** The countdown "M:SS" to [untilMs] from [nowMs], rounded up to the second and never below 0:00. */
    fun countdown(
        nowMs: Long,
        untilMs: Long,
    ): String {
        val seconds = maxOf(0L, (untilMs - nowMs + MS_PER_SECOND - 1) / MS_PER_SECOND)
        val rest = (seconds % SECONDS_PER_MINUTE).toString().padStart(SECOND_DIGITS, '0')
        return "${seconds / SECONDS_PER_MINUTE}:$rest"
    }

    /** How far through the gap `[fromMs, untilMs)` the clock is at [nowMs], 0 to 1; 1 for a gap with no length. */
    fun progress(
        fromMs: Long,
        untilMs: Long,
        nowMs: Long,
    ): Float = if (untilMs <= fromMs) 1f else ((nowMs - fromMs).toFloat() / (untilMs - fromMs)).coerceIn(0f, 1f)
}

internal const val STATION_ID_TAG = "station_id"
internal const val COMING_UP_TAG = "coming_up"

private const val SAFE_CORE_RATIO = 4f / 3f
private const val BUG_ALPHA = 0.55f
private const val BREATH_MS = 2400
private const val BREATH_LOW = 0.82f
private const val EYEBROW_SP = 20
private const val NAME_SP = 44
private const val KICKER_SP = 28
private const val BUG_SP = 14

/**
 * The animated station-ID bumper (ADR-0037, section 7), silent: the eyebrow, the channel's typed name, its number and
 * what is on later, in the flat centred layout inside the 4:3 safe core, with the corner bug. [fourByThree] draws the
 * safe core between black sidebars (the Pro look); the caller puts `CrtOverlay` over it when that look is on.
 */
@Composable
internal fun StationIdBumper(
    id: StationId,
    fourByThree: Boolean,
    modifier: Modifier = Modifier,
) {
    SafeCore(fourByThree, modifier.testTag(STATION_ID_TAG)) {
        val breath by
            rememberInfiniteTransition(label = "station-id").animateFloat(
                initialValue = BREATH_LOW,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(BREATH_MS, easing = LinearEasing), RepeatMode.Reverse),
                label = "breath",
            )
        Column(
            Modifier.fillMaxSize().alpha(breath),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.live_id_eyebrow), style = monoStyle(EYEBROW_SP, BroadcastColors.Muted))
            Spacer(Modifier.height(12.dp))
            Text(id.channelName, style = monoStyle(NAME_SP, BroadcastColors.Cream), textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.live_id_channel, id.channelNumber),
                style = monoStyle(EYEBROW_SP, BroadcastColors.Accent),
            )
            Spacer(Modifier.height(24.dp))
            val first = id.next.firstOrNull()
            Text(
                if (first != null) {
                    stringResource(R.string.live_id_later, first.title, first.time)
                } else {
                    stringResource(R.string.live_id_up_next)
                },
                style = monoStyle(KICKER_SP, BroadcastColors.Ground),
                textAlign = TextAlign.Center,
            )
        }
        CornerBug(Modifier.align(Alignment.BottomEnd))
    }
}

/**
 * The "COMING UP" slate for a longer gap: up to [StationIdModel.COMING_UP_SLOTS] slots of the schedule and a bar that
 * fills toward [untilMs], with "UP NEXT IN M:SS". [nowMs] is read from the caller's clock, so the slate is a pure
 * function of its inputs.
 */
@Composable
@Suppress("LongParameterList") // The card's words, the gap, the clock and the look, one for one.
internal fun ComingUpSlate(
    id: StationId,
    fromMs: Long,
    untilMs: Long,
    nowMs: Long,
    fourByThree: Boolean,
    modifier: Modifier = Modifier,
) {
    SafeCore(fourByThree, modifier.testTag(COMING_UP_TAG)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 48.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.live_id_coming_up), style = monoStyle(NAME_SP, BroadcastColors.Cream))
            Spacer(Modifier.height(20.dp))
            for (slot in id.next.take(StationIdModel.COMING_UP_SLOTS)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Start) {
                    val time = monoStyle(KICKER_SP, BroadcastColors.Accent)
                    Text(slot.time, style = time, modifier = Modifier.padding(end = 24.dp))
                    Text(slot.title, style = monoStyle(KICKER_SP, BroadcastColors.Ground))
                }
            }
            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).background(BroadcastColors.Line)) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(StationIdModel.progress(fromMs, untilMs, nowMs))
                        .background(BroadcastColors.Accent),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.live_id_countdown, StationIdModel.countdown(nowMs, untilMs)),
                style = monoStyle(EYEBROW_SP, BroadcastColors.Muted),
            )
        }
        CornerBug(Modifier.align(Alignment.BottomEnd))
    }
}

/** Black everywhere, with the 4:3 safe core in the middle when [fourByThree] is on, else the whole box. */
@Composable
private fun SafeCore(
    fourByThree: Boolean,
    modifier: Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val core = if (fourByThree) Modifier.fillMaxHeight().aspectRatio(SAFE_CORE_RATIO) else Modifier.fillMaxSize()
        Box(core.background(BroadcastColors.Ink), content = content)
    }
}

@Composable
private fun CornerBug(modifier: Modifier) {
    Text(
        stringResource(R.string.live_id_bug),
        style = monoStyle(BUG_SP, BroadcastColors.Muted.copy(alpha = BUG_ALPHA)),
        modifier = modifier.padding(24.dp),
    )
}

private fun monoStyle(
    sp: Int,
    color: Color,
) = androidx.compose.ui.text.TextStyle(
    fontFamily = BroadcastType.Mono,
    fontWeight = FontWeight.Bold,
    fontSize = sp.sp,
    color = color,
)

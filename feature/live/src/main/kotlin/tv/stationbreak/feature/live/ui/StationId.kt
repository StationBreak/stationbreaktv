// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BroadcastColors
import tv.stationbreak.core.ui.LocalMotionReduced
import tv.stationbreak.core.ui.SlateScaffold
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.rememberSlateBackdrop
import tv.stationbreak.core.ui.screenLift
import tv.stationbreak.core.ui.teletype
import tv.stationbreak.feature.live.PromoBucket
import tv.stationbreak.feature.live.R

/** One slot of the schedule a station-ID card announces: its [time] as the clock reads it, and its [title]. */
internal data class StationIdSlot(
    val time: String,
    val title: String,
)

/** The band a channel's number is in; its colour is the rule under the bumper's eyebrow, and only ever a shape. */
internal enum class StationIdBand { Tots, Kids, Teens, Adults }

/** How the card words the show on next: "UP NEXT" when it follows the break at once, else "UP NEXT AT {time}". */
internal enum class StationIdLead { UpNext, UpNextAt }

/** A show later today the card promotes: when in the day it airs ([bucket], which words it) and its [slot]. */
internal data class StationIdLater(
    val bucket: PromoBucket,
    val slot: StationIdSlot,
)

/**
 * What a station-ID card says (ADR-0037, section 7): the channel's number, name and mark, and what is on next. The
 * caller has worked the strings out (the clock's time zone, the channel's own name), so the card reads no clock and no
 * server. [markKey] is the channel's mark (null: its initials are drawn). [returnsAt] is when the channel is back when
 * nothing is on next.
 */
internal data class StationId(
    val channelNumber: String,
    val channelName: String,
    val markKey: String?,
    val band: StationIdBand,
    val next: List<StationIdSlot>,
    val returnsAt: String? = null,
    val lead: StationIdLead = StationIdLead.UpNext,
    val later: StationIdLater? = null,
) {
    /** The break swaps its beat in the middle only when the second says something the card does not already say. */
    val swapsBeats: Boolean get() = next.isNotEmpty() && later != null
}

/** The rules of a station-ID card that are not drawing: what its countdown and its bar say. */
internal object StationIdModel {
    private const val MS_PER_SECOND = 1_000L
    private const val SECONDS_PER_MINUTE = 60L
    private const val SECOND_DIGITS = 2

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
internal const val STATION_ID_CARD_TAG = "station_id_card"

private const val SAFE_CORE_RATIO = 4f / 3f
private const val SAFE_INNER = 0.9f
private const val BUG_ALPHA = 0.55f
internal const val EYEBROW_SP = 20
internal const val NAME_SP = 44
internal const val TITLE_SP = 36
internal const val TIME_SP = 28
internal const val LATER_TITLE_SP = 28
private const val BUG_SP = 14
private const val NAME_RISE_DP = 32f
private const val KICKER_RISE_DP = 24f
private const val SLATE_RISE_DP = 6f
internal val ID_RULE_WIDTH = 280.dp
internal val DOT_SIZE = 9.dp
private val ChipShape = RoundedCornerShape(2.dp)

/**
 * The animated station-ID bumper (ADR-0037, section 7, Look's locked spec), silent: the band rule wipes out from the
 * centre, then the eyebrow, the channel's mark, its name, its number chip and what is on next come in on one clock
 * ([elapsedMs], read while drawing, so a frame recomposes nothing), and the whole card leaves over the last 1.3 s. It
 * sits on the warm ground inside the 4:3 safe core with the corner bug; [fourByThree] draws that core between black
 * sidebars (the Pro look) and the caller puts `CrtOverlay` over it when that look is on. A gap long enough for the
 * slate is drawn by [StationIdCard] instead, which hands over to it.
 */
@Composable
@Suppress("LongParameterList") // The card's words, the look, the timing and whether the tube frame is drawn.
internal fun StationIdBumper(
    id: StationId,
    fourByThree: Boolean,
    durationMs: Long,
    elapsedMs: () -> Long,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
) {
    val reduced = LocalMotionReduced.current
    val timeline = remember(durationMs, reduced) { StationIdTimeline(durationMs, reduced) }
    val frame = { timeline.at(elapsedMs()) }
    SafeCore(
        fourByThree,
        modifier.testTag(STATION_ID_TAG),
        framed,
        ground = { frame().ground },
        bug = { frame().let { it.bug * it.content } },
    ) {
        BumperContent(id, frame, reduced, timeline.swaps)
    }
}

/**
 * The "COMING UP" slate for a longer gap: up to three slots of the schedule with an orange dot on the first, their
 * times right-aligned, a line that fills toward [untilMs] and "UP NEXT IN M:SS". [nowMs] is the schedule clock, read
 * while drawing and for the countdown, so the slate is a pure function of its inputs.
 */
@Composable
@Suppress("LongParameterList") // The card's words, the gap, the clock and the look, one for one.
internal fun ComingUpSlate(
    id: StationId,
    fromMs: Long,
    untilMs: Long,
    nowMs: () -> Long,
    fourByThree: Boolean,
    modifier: Modifier = Modifier,
) {
    SafeCore(fourByThree, modifier.testTag(COMING_UP_TAG), framed = true) {
        SlateContent(id, fromMs, untilMs, nowMs, Modifier)
    }
}

/**
 * The card of a gap from [fromMs] to [untilMs] on the schedule clock [nowMs]: the bumper for the whole of a short gap,
 * and for a long one (see [StationIdSequence]) the bumper's first 8 s and then the slate, cross-faded on the same
 * ground with the corner bug steady.
 */
@Composable
@Suppress("LongParameterList") // The card's words, the gap, the clock and the look, one for one.
internal fun StationIdCard(
    id: StationId,
    fromMs: Long,
    untilMs: Long,
    nowMs: () -> Long,
    fourByThree: Boolean,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
) {
    val gapMs = untilMs - fromMs
    // The card draws on this clock every frame; the schedule clock alone would leave it on its first frame (#1866).
    val clock = rememberFrameClock(nowMs)
    val elapsed = { clock() - fromMs }
    if (StationIdSequence.hasSlate(gapMs)) {
        val reduced = LocalMotionReduced.current
        val timeline =
            remember(reduced) { StationIdTimeline(StationIdSequence.IDENT_MS, reduced, closing = false) }
        val frame = { timeline.at(elapsed()) }
        SafeCore(fourByThree, modifier.testTag(STATION_ID_CARD_TAG), framed, bug = { frame().bug }) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = StationIdSequence.layersAt(elapsed(), gapMs).ident }
                    .testTag(STATION_ID_TAG),
            ) { BumperContent(id, frame, reduced, timeline.swaps) }
            SlateContent(
                id,
                fromMs,
                untilMs,
                clock,
                Modifier
                    .graphicsLayer {
                        val layers = StationIdSequence.layersAt(elapsed(), gapMs)
                        alpha = layers.slate
                        translationY = if (reduced) 0f else (1f - layers.slateRise) * SLATE_RISE_DP * density
                    }.testTag(COMING_UP_TAG),
            )
        }
    } else {
        Box(modifier.fillMaxSize().testTag(STATION_ID_CARD_TAG)) {
            StationIdBumper(id, fourByThree, gapMs, elapsed, framed = framed)
        }
    }
}

// The classic look: the band rule, the mark and the name stacked in the middle.
@Composable
internal fun ClassicBumper(
    id: StationId,
    frame: () -> IdFrame,
    reduced: Boolean,
    swap: Boolean,
) {
    val nameRise = if (reduced) 0f else NAME_RISE_DP
    Column(
        Modifier.fillMaxSize().leaving(frame, reduced),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BandRule(id.band, { frame().rule }, reduced) { frame().traveler }
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.live_id_eyebrow),
            style = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Ground),
            modifier = Modifier.staged { frame().eyebrow },
        )
        Spacer(Modifier.height(16.dp))
        IdMark(id, frame, reduced)
        Spacer(Modifier.height(16.dp))
        Text(
            id.channelName,
            style = guideText(NAME_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
            textAlign = TextAlign.Center,
            modifier = Modifier.staged(rise = nameRise) { frame().name },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.live_id_channel, id.channelNumber),
            style = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Cream),
            modifier =
                Modifier
                    .staged(rise = nameRise) { frame().chip }
                    .background(BroadcastColors.Panel, ChipShape)
                    .border(1.5.dp, BroadcastColors.Line, ChipShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
        )
        Spacer(Modifier.height(28.dp))
        Column(
            Modifier.staged(rise = if (reduced) 0f else KICKER_RISE_DP) { frame().kicker },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { NextUp(id, frame, swap) }
    }
}

@Composable
private fun SlateContent(
    id: StationId,
    fromMs: Long,
    untilMs: Long,
    nowMs: () -> Long,
    modifier: Modifier,
) {
    val countdown by remember(untilMs) { derivedStateOf { StationIdModel.countdown(nowMs(), untilMs) } }
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.live_id_coming_up),
            style = guideText(NAME_SP.sp, FontWeight.Bold).copy(color = BroadcastColors.Cream),
        )
        Spacer(Modifier.height(20.dp))
        id.next.take(SLATE_SLOTS).forEachIndexed { index, slot ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(BroadcastColors.Line)
                .drawBehind {
                    val share = StationIdModel.progress(fromMs, untilMs, nowMs())
                    drawRect(BroadcastColors.Accent, size = Size(size.width * share, size.height))
                },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.live_id_countdown, countdown),
            style = teletype(EYEBROW_SP.sp).copy(color = BroadcastColors.Muted),
        )
    }
}

/**
 * The ground of a card, with the card's content in the 4:3 safe core and the corner bug at its bottom right. [ground]
 * is how far the ground has gone to ink and [bug] how much of the bug shows, both read while drawing. With
 * [fourByThree] the ground is that core between black sidebars (the Pro look); without it the ground fills the screen
 * and the content keeps to the same core, so 16:9 and 4:3 never clip or reflow.
 */
@Composable
@Suppress("LongParameterList") // The look, the frame, the two animated values and the content.
private fun SafeCore(
    fourByThree: Boolean,
    modifier: Modifier,
    framed: Boolean,
    ground: () -> Float = { 0f },
    bug: () -> Float = { 1f },
    content: @Composable BoxScope.() -> Unit,
) {
    if (fourByThree) {
        Box(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            val core = Modifier.fillMaxHeight().aspectRatio(SAFE_CORE_RATIO).screenLift()
            Box(core, contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = ground() }.background(BroadcastColors.Ink))
                Box(Modifier.fillMaxHeight(SAFE_INNER).aspectRatio(SAFE_CORE_RATIO)) { CoreContent(bug, content) }
            }
        }
    } else if (framed) {
        // The slate tube with the viewer's backdrop; the content fills its opening and the bug sits in its corner.
        SlateScaffold(modifier, backdrop = rememberSlateBackdrop()) { OpeningContent(ground, bug, content) }
    } else {
        // The guide's tube (SPEC Q19): only what the slate's opening holds, with no tube frame, sign-off row or clock.
        Box(modifier.fillMaxSize()) {
            Image(
                painter = painterResource(rememberSlateBackdrop().image(day = false)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            OpeningContent(ground, bug, content)
        }
    }
}

// The ground over the backdrop, and the content and the corner bug inside the opening's padding.
@Composable
private fun BoxScope.OpeningContent(
    ground: () -> Float,
    bug: () -> Float,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = ground() }.background(BroadcastColors.Ink))
    Box(Modifier.fillMaxSize().padding(horizontal = OPENING_PAD, vertical = OPENING_PAD / 2)) {
        CoreContent(bug, content)
    }
}

@Composable
private fun BoxScope.CoreContent(
    bug: () -> Float,
    content: @Composable BoxScope.() -> Unit,
) {
    content()
    Text(
        stringResource(R.string.live_id_bug),
        style = teletype(BUG_SP.sp).copy(color = BroadcastColors.Muted),
        modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { alpha = BUG_ALPHA * bug() },
    )
}

private val OPENING_PAD = 55.dp
private const val SLATE_SLOTS = 3

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
@file:Suppress("MagicNumber") // The copy's positions are the motion study's own, in its 1920 x 1080 stage units.

package tv.stationbreak.feature.live.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BroadcastType
import tv.stationbreak.core.ui.ChannelChangeStyle
import tv.stationbreak.core.ui.LocalScreenFit
import tv.stationbreak.core.ui.ScreenLayout
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.core.ui.SlateLayout
import tv.stationbreak.core.ui.SlateScaffold
import tv.stationbreak.core.ui.TubeKind
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.rememberSlateBackdrop
import tv.stationbreak.core.ui.slateScreen
import tv.stationbreak.core.ui.stan.StanStageLayout
import tv.stationbreak.core.ui.stan.StanStageScope
import tv.stationbreak.core.ui.stan.rememberStanRenderer
import tv.stationbreak.feature.live.LiveState
import java.util.Date

// Where the copy sits, from the motion study's `copy()` (see StanStageLayout): baselines and sizes in stage units.
private const val STAGE_WIDTH = 1920.0
private const val COLUMN_X = 1000.0
private const val DETAIL_X = 1004.0
private const val ONE_LINE_Y = 530.0
private const val TWO_LINE_Y = 408.0
private const val LINE_STEP = 125.0
private const val HEADLINE_SIZE = 128f
private const val RULE_DROP = 48.0
private const val STATUS_DROP = 125.0
private const val STATUS_SIZE = 44f
private const val STATUS_SPACING_EM = 0.04f
private const val STATUS_JOIN = " \u00B7 "
private const val DETAIL_SIZE = 34f
private const val DETAIL_SPACING_EM = 0f

/** The project's text floor: nothing is set smaller, however small the stage is drawn (the guide's corner). */
private val TEXT_FLOOR = TypeScale.LegacyMin
private const val MAX_FONT_SCALE = 1.2f

/**
 * What fills the screen for [state] when it has no picture: Stan's screen for it ([stanSpecOf], the one mapping), or
 * snow when the viewer chose [change] Snow for a change of channel. [full] is false in the guide's corner.
 */
@Composable
internal fun StationGround(
    state: LiveState,
    change: ChannelChangeStyle,
    nowMs: () -> Long,
    full: Boolean = true,
) {
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    val spec = remember(state, change, format) { stanSpecOf(state, change) { format.format(Date(it)) } }
    when {
        spec == null -> Snow()
        full -> SlateScaffold(backdrop = rememberSlateBackdrop(), nowMs = nowMs) { StanScreen(spec, full = true) }
        else -> StanScreen(spec, full = false)
    }
}

/**
 * One of Stan's station screens: the animated stage and, over it, the copy of [spec] laid out as the motion study
 * does (Ranchers line or lines, the wave rule, the teletype status, the grey detail, the standby block counter) and,
 * when [full] (the whole screen, not the guide's corner), the "Station Break" sign-off and the clock at the safe area's
 * bottom corners, where the cable banner sits over them. In the corner only the headline and the status are set: the
 * rest would be tiny, and the floor would make it overlap. [nowMs] is the clock's time.
 *
 * A screen reader is told [StanScreenSpec.spoken] once, politely, when there is one: the plain status, not Stan's
 * line. The copy itself is hidden from it, so that nothing is read twice; the tags stay.
 */
@Composable
internal fun StanScreen(
    spec: StanScreenSpec,
    full: Boolean = true,
) {
    val spoken = spec.spoken?.text()
    val live =
        if (spoken == null) {
            Modifier
        } else {
            Modifier.semantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            }
        }
    val frame = rememberSceneFrame(spec.scene)
    val renderer = LocalStanRenderer.current ?: rememberStanRenderer(StanInk)
    // Only a change of count reaches the art's layer: the tick does not.
    val lit = remember(frame) { derivedStateOf { frame.value.blocks } }
    // Full screen: Stan sits on the slate's backdrop in screen coordinates (the tube crops him), with no ground.
    val place = if (full) Modifier.slateScreen() else Modifier.fillMaxSize()
    Box(place.testTag(spec.tag).then(live)) {
        StanStageLayout(
            frame,
            Modifier.fillMaxSize().graphicsLayer().testTag(LiveTags.STAN_STAGE),
            StanInk,
            renderer,
            withGround = !full,
        ) { StanCopy(spec, lit, full) }
    }
}

@Composable
private fun StanStageScope.StanCopy(
    spec: StanScreenSpec,
    lit: androidx.compose.runtime.State<Int?>,
    full: Boolean,
) {
    val density = LocalDensity.current
    val screen = with(density) { DpSize(transform.width.toDp(), transform.height.toDp()) }
    val safe = ScreenLayout.safeArea(screen, LocalScreenFit.current)
    // The column ends inside the safe area and short of the opening's right edge (`SlateLayout.TextRight`), the nearer.
    val safeRight = transform.stageX(with(density) { minOf(safe.right, SlateLayout.TextRight).toPx() })
    val lines =
        spec.headline
            .text()
            .uppercase()
            .split('\n')
    val columnWidth = (if (full) safeRight else STAGE_WIDTH) - COLUMN_X
    val split = statusSplits(spec.status.text(), spec.statusName, statusStyle(), columnWidth)
    val flow =
        if (full) {
            val opening = openingStageY()
            slateFlow(lines.size, if (split) 2 else 1, spec.detail != null, opening.start, opening.endInclusive)
        } else {
            null
        }
    val top = flow?.headline ?: if (lines.size == 2) TWO_LINE_Y else ONE_LINE_Y
    val last = top + (lines.size - 1) * LINE_STEP
    val ruleY = flow?.rule ?: (last + RULE_DROP)
    Spacer(Modifier.fillMaxSize().stanArt(transform, ruleY.toFloat(), flow?.blocksTop?.toFloat(), lit))
    val fit = headlineFit(lines, columnWidth)
    lines.forEachIndexed { i, line ->
        Text(
            text = line,
            modifier =
                Modifier
                    .atStageBaseline(COLUMN_X, top + i * LINE_STEP, columnWidth)
                    .semantics { hideFromAccessibility() }
                    .testTag(LiveTags.STAN_HEADLINE),
            style = copyStyle(BroadcastType.Voice, HEADLINE_SIZE * fit, FontWeight.Normal),
            color = StanInk.cream,
            maxLines = 1,
            softWrap = false,
        )
    }
    StatusLines(spec, flow?.status ?: (last + STATUS_DROP), columnWidth, split)
    val title = flow?.title
    if (full && title != null) {
        spec.detail?.let {
            CopyLine(
                it.text(),
                title,
                columnWidth,
                LiveTags.STAN_DETAIL,
                copyStyle(SetType.Ui, DETAIL_SIZE, FontWeight.SemiBold, DETAIL_SPACING_EM),
                StanInk.cream,
            )
        }
    }
}

// A teletype line (status or detail) in capitals on one line, cut with an ellipsis rather than set over the next one.
@Suppress("LongParameterList") // Where, how wide, what tag, and how it looks: one line of copy.
@Composable
private fun StanStageScope.CopyLine(
    text: String,
    baseline: Double,
    width: Double,
    tag: String,
    style: TextStyle,
    color: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = text.uppercase(),
        modifier =
            Modifier
                .atStageBaseline(DETAIL_X, baseline, width - (DETAIL_X - COLUMN_X))
                .semantics { hideFromAccessibility() }
                .testTag(tag),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The status line at [baseline]: with a [StanScreenSpec.statusName] it follows the status on the same line, or when it
 * does not fit ([split]) it stands on a second line of its own, in the same style (SPEC Q14).
 */
@Composable
private fun StanStageScope.StatusLines(
    spec: StanScreenSpec,
    baseline: Double,
    columnWidth: Double,
    split: Boolean,
) {
    val style = statusStyle()
    val color = SetColors.Night.statusAmber
    val status = spec.status.text()
    val name = spec.statusName
    val text = if (name == null || split) status else status + STATUS_JOIN + name
    CopyLine(text, baseline, columnWidth, LiveTags.STAN_STATUS, style, color)
    if (split && name != null) {
        CopyLine(name, baseline + FLOW_STATUS_STEP, columnWidth, LiveTags.STAN_STATUS_NAME, style, color)
    }
}

/** The slate tube's opening, top to bottom, as stage y. */
@Composable
private fun StanStageScope.openingStageY(): ClosedFloatingPointRange<Double> {
    val kind = TubeKind.Slate
    val density = LocalDensity.current
    val top = SlateLayout.TubeY + (kind.openingY / TubeKind.PX_PER_DP).dp
    val bottom = top + (kind.openingHeight / TubeKind.PX_PER_DP).dp
    return with(density) { transform.stageY(top.toPx())..transform.stageY(bottom.toPx()) }
}

@Composable
private fun StanStageScope.statusStyle() = copyStyle(SetType.Jost, STATUS_SIZE, FontWeight.Bold, STATUS_SPACING_EM)

/**
 * True when the status and its [name] (joined by [STATUS_JOIN]) do not fit [columnWidth] stage units on one line, so
 * the name goes on a second line of its own (SPEC Q14). False with no name.
 */
@Composable
private fun StanStageScope.statusSplits(
    status: String,
    name: String?,
    style: TextStyle,
    columnWidth: Double,
): Boolean {
    if (name == null) return false
    val measurer: TextMeasurer = rememberTextMeasurer()
    val available = transform.length(columnWidth)
    return remember(status, name, style, available) {
        val joined = (status + STATUS_JOIN + name).uppercase()
        val measured = measurer.measure(joined, style, softWrap = false, maxLines = 1, constraints = Constraints())
        measured.size.width > available
    }
}

/**
 * How much to shrink the headline so its longest line fits [columnWidth] stage units: 1 when it fits. The study's own
 * "WELL, THAT'S" reaches past the safe area's edge at the full size, so the headline is measured, not trusted.
 */
@Composable
private fun StanStageScope.headlineFit(
    lines: List<String>,
    columnWidth: Double,
): Float {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val style = copyStyle(BroadcastType.Voice, HEADLINE_SIZE, FontWeight.Normal)
    val available = transform.length(columnWidth)
    return remember(lines, style, available) {
        val widest =
            lines.maxOf {
                measurer.measure(it, style, softWrap = false, maxLines = 1, constraints = Constraints()).size.width
            }
        if (widest <= available || widest == 0) 1f else available / widest
    }
}

/** A stage font size as the project's text: following the viewer's font scale up to a point, never under the floor. */
@Composable
private fun StanStageScope.copyStyle(
    family: FontFamily,
    units: Float,
    weight: FontWeight,
    spacingEm: Float = 0f,
): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    // stageSp divides the font scale out, so it is put back, held between 1 and MAX_FONT_SCALE.
    val scaled = stageSp(units.toDouble()) * fontScale.coerceIn(1f, MAX_FONT_SCALE)
    val size = if (scaled < TEXT_FLOOR) TEXT_FLOOR else scaled
    return TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size,
        lineHeight = size,
        letterSpacing = size * spacingEm,
    )
}

// A handful of short strings, formatted once when they change: the copy of the array is of no cost.
@Suppress("SpreadOperator")
@Composable
private fun Phrase.text(): String = stringResource(id, *args.toTypedArray())

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlin.math.roundToInt

private const val OVERVIEW_MAX_LINES = 6
private const val OVERVIEW_STEP_LINES = 3
private const val FADE_FRACTION = 0.25f

// In sp, as the text is: the cap and the step then follow the font scale with it.
private val OverviewLineHeight = 20.sp
private val CLOSE_HINT_GAP = 16.dp
private const val DETAIL_GENRES = 2
private const val DETAIL_SEPARATOR = " · "
private const val SKELETON_ALPHA = 0.12f
private const val PANEL_ALPHA = 0.96f
private val PanelRadius = 13.dp
private val PanelShape = RoundedCornerShape(PanelRadius)
private val PanelRim = 1.25.dp
private val PanelBottom = 28.dp
private val SKELETON_WIDTHS = listOf(1f, 0.92f, 0.6f)
private val PanelWidth = 515.dp

/**
 * The program info panel, stateless: the channel, title, episode line and slot always; overview, year, genres and
 * runtime only when present; three still placeholder bars where the overview goes while [loading]. With no details and
 * not loading it simply shows the always-present lines, with nothing error-like. Sits bottom-left at the safe
 * area's left edge, 28 dp up, 515 dp wide (SPEC 4.5): `panel` at 96% with a jadeite rim, 16 sp channel line, 24 sp
 * title, 14 sp body. It holds no focus, so its last line
 * says how to close it. An overview longer than [OVERVIEW_MAX_LINES] lines scrolls in place, fading at the clipped
 * edge, by [overviewScroll], which the caller holds so the remote's Down and Up (the screen's, not the panel's) can
 * move it with [stepOverview]; the whole text stays in the semantics for a screen reader. [chip], when given, is the
 * title chip's button, drawn above the close hint; the screen, not this panel, opens the chip.
 * The caller supplies the already-formatted strings. Read as one unit by a screen reader.
 */
@Suppress("LongParameterList") // Stateless display: one parameter per fact shown, as the spec 17 contract gives them.
@Composable
fun ProgramInfoOverlay(
    channel: String,
    title: String,
    episodeLine: String?,
    slot: String,
    overview: String?,
    year: Int?,
    genres: List<String>,
    runtimeMinutes: Int?,
    loading: Boolean,
    modifier: Modifier = Modifier,
    overviewScroll: ScrollState = rememberScrollState(),
    chip: (@Composable () -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val safe = ScreenLayout.safeArea(DpSize(maxWidth, maxHeight), LocalScreenFit.current)
        val side = safe.left
        val safeWidth = safe.right - safe.left
        val colors = LocalGuideColors.current
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = side, bottom = PanelBottom)
                .width(PanelWidth.coerceAtMost(safeWidth))
                .clip(PanelShape)
                .background(colors.card.copy(alpha = PANEL_ALPHA))
                .jadeRim(PanelRim, PanelRadius)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .semantics(mergeDescendants = true) {
                    // Announced as it opens: the overlay takes no focus, so nothing else would make a reader speak.
                    liveRegion = LiveRegionMode.Polite
                },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = channel,
                style = guideText(TypeScale.LegacyMin, FontWeight.Medium),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = title,
                modifier = Modifier.fillMaxWidth().testTag(ProgramInfoTags.TITLE),
                style = guideHeadline(TypeScale.Title),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            episodeLine?.let {
                Line(it, ProgramInfoTags.EPISODE, TypeScale.LegacyMin, FontWeight.Medium, colors.textPrimary)
            }
            Line(slot, ProgramInfoTags.SLOT)
            detailLine(year, genres, runtimeMinutes)?.let { Line(it, ProgramInfoTags.DETAILS) }
            // 10 dp before the paragraph: the 6 dp between lines plus 4.
            overview?.let {
                Overview(it, overviewScroll)
            }
            if (loading && overview == null) Skeleton()
            // The hide and age-gate chip's button (#991), over the line that says how to close.
            chip?.invoke()
            Row(
                Modifier.fillMaxWidth().testTag(ProgramInfoTags.CLOSE_HINT),
                horizontalArrangement = Arrangement.spacedBy(CLOSE_HINT_GAP),
            ) {
                KeyHint("Back", stringResource(R.string.program_close))
                if (overviewScroll.maxValue > 0) KeyHint("▲▼", stringResource(R.string.program_scroll))
            }
        }
    }
}

@Composable
private fun Overview(
    text: String,
    scroll: ScrollState,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .heightIn(max = LocalDensity.current.overviewMaxHeight())
            .fadeClippedEdges(scroll)
            .verticalScroll(scroll),
    ) {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth().testTag(ProgramInfoTags.OVERVIEW),
            style = guideText(TypeScale.Min, FontWeight.Normal).copy(lineHeight = OverviewLineHeight),
            color = LocalGuideColors.current.textPrimary,
        )
    }
}

@Composable
private fun detailLine(
    year: Int?,
    genres: List<String>,
    runtimeMinutes: Int?,
): String? = detailLineOf(year, genres, runtimeMinutes?.let { stringResource(R.string.program_runtime_minutes, it) })

/**
 * Year, runtime, then the first [DETAIL_GENRES] genres: the line is cut at the panel edge, so the genres give way,
 * never the year or the runtime (#432). Null when there is nothing to say.
 */
internal fun detailLineOf(
    year: Int?,
    genres: List<String>,
    runtime: String?,
): String? {
    val named =
        genres
            .filter { it.isNotBlank() }
            .take(DETAIL_GENRES)
            .joinToString(", ")
            .ifEmpty { null }
    return listOfNotNull(year?.toString(), runtime, named).joinToString(DETAIL_SEPARATOR).ifEmpty { null }
}

@Composable
private fun Line(
    text: String,
    tag: String,
    size: TextUnit = TypeScale.LegacyMin,
    weight: FontWeight = FontWeight.Normal,
    color: Color = LocalGuideColors.current.textSecondary,
) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        style = guideText(size, weight),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Three still bars where the overview goes: the details are on their way. Nothing moves (an animation costs frames on
 * the older TV), and it is simply removed when the fetch ends, whatever the answer.
 */
@Composable
private fun Skeleton() {
    val description = stringResource(R.string.program_details_loading)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag(ProgramInfoTags.LOADING)
            .semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SKELETON_WIDTHS.forEach { fraction ->
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(12.dp)
                    .background(LocalGuideColors.current.textPrimary.copy(alpha = SKELETON_ALPHA)),
            )
        }
    }
}

/** Moves the overview by [OVERVIEW_STEP_LINES] lines, forward (down) or back (up); stops at either end. */
suspend fun ScrollState.stepOverview(
    forward: Boolean,
    density: Density,
) {
    val step = with(density) { OverviewLineHeight.toPx() * OVERVIEW_STEP_LINES }.roundToInt()
    scrollBy((if (forward) step else -step).toFloat())
}

/** Fades the top or bottom [FADE_FRACTION] of the box out where [scroll] has more behind it: the cue to press on. */
private fun Modifier.fadeClippedEdges(scroll: ScrollState): Modifier =
    graphicsLayer {
        // Only a long overview pays for the offscreen layer; a short one is drawn exactly as it was.
        compositingStrategy = if (scroll.maxValue > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }.drawWithContent {
        drawContent()
        val top = if (scroll.canScrollBackward) 0f else 1f
        val bottom = if (scroll.canScrollForward) 0f else 1f
        if (top == 1f && bottom == 1f) return@drawWithContent
        drawRect(
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = top),
                FADE_FRACTION to Color.Black,
                1f - FADE_FRACTION to Color.Black,
                1f to Color.Black.copy(alpha = bottom),
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * One line is converted, then multiplied: font scaling is not linear on newer Android, so six lines' worth of sp is not
 * six converted lines. The height of [OVERVIEW_MAX_LINES] lines of the overview at this density and font scale.
 */
internal fun Density.overviewMaxHeight(): Dp = (OverviewLineHeight.toPx() * OVERVIEW_MAX_LINES).toDp()

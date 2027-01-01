// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

/** How a [LeftSheet] is dressed: the guide family's legacy look, or the set's (SPEC §3.8). */
enum class SheetLook { Legacy, Set }

/** The measures of the set's settings panel (SPEC §3.8), shared by the hub and every settings page. */
object SetSheet {
    /** From the safe edge: 460 dp under Edge, and the text inset starts at the safe edge under Safe. */
    val Width = 446.dp

    /** The dimmed guide behind: opacity 0.24 at brightness 0.42, close to black at this alpha. */
    const val SCRIM_ALPHA = 0.8f

    /** The panel's 2 px right border. */
    val SeamWidth = 1.dp
}

/**
 * A page of the settings (the hub, a category, and the pages they open): a [LeftSheet] in the set's look at the one
 * [SetSheet.Width], so the panel never jumps in width between pages.
 */
@Composable
fun SettingsSheet(
    width: Dp,
    modifier: Modifier = Modifier,
    scrim: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) = LeftSheet(width, modifier, scrim = scrim, look = SheetLook.Set, content = content)

private val PlateRadius = 8.dp
private val PlateRim = 1.25.dp
private val PlatePadding = 10.dp
private val PlateStart = Color(0xFF0E5443)
private val PlateMid = Color(0xFF0A3D30)
private val PlateEnd = Color(0xFF072C22)
private val CapStart = Color(0xFF105A47)
private val CapEnd = Color(0xFF08372B)
private val CapRadius = 4.5.dp
private val CapRim = 1.dp
private val CapPaddingX = 6.5.dp
private val CapPaddingY = 1.5.dp
private val CapLabelGap = 5.dp
private val HintGap = 13.dp

/** The jade plate at the top of a settings page: a small [breadcrumb] over the [title] (Jost 22 sp), jadeite rim. */
@Composable
@Suppress("LongParameterList") // The plate's two lines, a modifier for each part, and how the lines sit in it.
fun SetSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    breadcrumb: String? = null,
    breadcrumbModifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
) {
    val colors = SetColors.Night
    Column(
        modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(PlateStart, PlateMid, PlateEnd)),
                RoundedCornerShape(PlateRadius),
            ).drawBehind {
                drawRoundRect(
                    brush = jadeRimBrush(size.width, size.height),
                    cornerRadius = CornerRadius(PlateRadius.toPx()),
                    style = Stroke(PlateRim.toPx()),
                )
            }.padding(horizontal = PlatePadding, vertical = PlatePadding),
        verticalArrangement = verticalArrangement,
    ) {
        if (breadcrumb != null) {
            Text(
                text = breadcrumb,
                modifier = breadcrumbModifier.clearAndSetSemantics { text = AnnotatedString(breadcrumb) },
                style = setUi(TypeScale.Floor, FontWeight.Bold),
                color = colors.jadeHighlight,
                maxLines = 1,
            )
        }
        Text(
            text = title,
            modifier = titleModifier.semantics { heading() },
            style = SetTitle,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val SetTitle = setTitle(22.sp, FontWeight.Bold)

/**
 * A key cap of the set (SPEC §3.3): cream label on a jade gradient with a jadeite rim. OK is the one [round] cap.
 * Used by the settings panel's footer, and by the guide's own from its layout PR on.
 */
@Composable
fun SetKeyCap(
    label: String,
    modifier: Modifier = Modifier,
    round: Boolean = false,
) {
    val shape = if (round) CircleShape else RoundedCornerShape(CapRadius)
    Text(
        text = label,
        modifier =
            modifier
                .heightIn(min = KEY_CAP_MIN_HEIGHT.dp)
                .background(Brush.verticalGradient(listOf(CapStart, CapEnd)), shape)
                .border(CapRim, Brush.linearGradient(colorStops = JADE_RIM_STOPS), shape)
                .padding(horizontal = CapPaddingX, vertical = CapPaddingY)
                .wrapContentHeight(Alignment.CenterVertically),
        style = setUi(TypeScale.Floor, FontWeight.ExtraBold),
        color = SetColors.Night.textPrimary,
        maxLines = 1,
    )
}

private const val KEY_CAP_MIN_HEIGHT = 18

/**
 * A hint row of the set (SPEC §3.3): [pairs] with jade key caps and 14 sp labels in [SetColors.textSecondary], read
 * out as one line ([spokenHint]).
 */
@Composable
fun SetKeyHintRow(
    pairs: List<KeyHintPair>,
    modifier: Modifier = Modifier,
) {
    val spoken = spokenHint(pairs)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = HintMinHeight)
            .clearAndSetSemantics { text = AnnotatedString(spoken) },
        horizontalArrangement = Arrangement.spacedBy(HintGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (pair in pairs) SetKeyHint(pair.key, pair.action, pair.round)
    }
}

/** One pair of a hint row of the set: a jade [SetKeyCap] and its 14 sp [action]. */
@Composable
fun SetKeyHint(
    key: String,
    action: String,
    round: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SetKeyCap(key, round = round)
        Text(
            text = action,
            modifier = Modifier.padding(start = CapLabelGap),
            style = setUi(TypeScale.Min, FontWeight.Medium),
            color = LocalSetColors.current.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Plus Jakarta Sans text of the set at [size]: [weight] is at least Medium under [TypeScale.Min]. */
fun setUi(
    size: TextUnit,
    weight: FontWeight,
) = guideText(size, if (size < TypeScale.Min) maxOf(weight, FontWeight.Medium) else weight)
    .copy(fontFamily = SetType.Ui)

/** [setUi] with tabular figures: clocks, times, channel numbers and counts. */
fun setFigures(
    size: TextUnit,
    weight: FontWeight,
) = setUi(size, weight).copy(fontFeatureSettings = SetType.TABULAR)

/** Jost text of the set. */
fun setTitle(
    size: TextUnit,
    weight: FontWeight,
) = guideText(size, weight).copy(fontFamily = SetType.Jost)

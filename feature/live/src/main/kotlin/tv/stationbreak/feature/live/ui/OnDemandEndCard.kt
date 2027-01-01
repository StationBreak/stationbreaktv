// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.BroadcastType
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.SetFocusStyle
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.core.ui.SlateLayout
import tv.stationbreak.core.ui.SlateScaffold
import tv.stationbreak.core.ui.TubeKind
import tv.stationbreak.core.ui.rememberSlateBackdrop
import tv.stationbreak.core.ui.remoteKeyOf
import tv.stationbreak.core.ui.stan.StanScene
import tv.stationbreak.feature.live.R

// SPEC Q23: the text column starts at x 501 dp and is one column (Q18) centred on the opening's centre line.
private val COLUMN_X = 501.dp
private val BUTTON_WIDTH = 300.dp
private val BUTTON_HEIGHT = 38.dp
private val MARK_HEIGHT = 32.dp
private val MARK_WIDTH = 57.dp
private val SQUIGGLE_WIDTH = 75.dp
private val SQUIGGLE_HEIGHT = 11.dp
private val BLOCK = 12.dp
private val BLOCK_GAP = 5.dp
private val BLOCK_STROKE = 1.5.dp
private val SQUIGGLE_STROKE = 3.dp
private const val SQUIGGLE_WAVES = 5
private const val HEADLINE_SP = 59
private const val STATUS_SP = 20
private const val LINE_SP = 15
private const val BUTTON_SP = 16
private const val HOLD_SP = 13
private const val STATUS_SPACING_EM = 0.04f

// The lower lip: the column ends at least this far above the opening's lower edge (Q18).
private val LOWER_CLEAR = SlateLayout.TextInset

/**
 * The end card for an On Demand item that played to its end (#1921, SPEC Q23): Stan's slate with "That's a wrap", what
 * is on now and up next on the channel, and two buttons. It holds: nothing here tunes. [onBackToChannel] is the primary
 * button ("Back to the guide" for an item from no channel), [onMore] the secondary one and the Back key.
 */
@Composable
internal fun OnDemandEndCard(
    model: EndCardModel,
    onBackToChannel: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    nowMs: () -> Long = System::currentTimeMillis,
) {
    val spoken = endCardSpoken(model)
    val keys =
        Modifier.onPreviewKeyEvent { event ->
            // Back acts on its release, like everywhere (#1080); its down is ours too, so the activity never sees it.
            if (backActs(event.key, event.type)) onMore()
            remoteKeyOf(event.key) == RemoteKey.Back
        }
    SlateScaffold(modifier.then(keys), backdrop = rememberSlateBackdrop(), nowMs = nowMs) {
        val live = Modifier.semantics { contentDescription = spoken }
        StanSlate(StanScene.Standby, LiveTags.END_CARD, full = true, live) {
            EndCardColumn(model, onBackToChannel, onMore)
        }
    }
}

// One column (SPEC Q18) centred on the opening's centre line, ending 24 dp above its lower edge; when it is taller
// than that allows, the "We'll stay here" line goes first.
@Composable
private fun EndCardColumn(
    model: EndCardModel,
    onBackToChannel: () -> Unit,
    onMore: () -> Unit,
) {
    val kind = TubeKind.Slate
    val top = SlateLayout.TubeY + (kind.openingY / TubeKind.PX_PER_DP).dp
    val height = (kind.openingHeight / TubeKind.PX_PER_DP).dp
    val width = SlateLayout.TextRight - COLUMN_X
    val limit = with(LocalDensity.current) { (height - LOWER_CLEAR * 2).roundToPx() }
    var dropHold by remember(model.upNext) { mutableStateOf(false) }
    Box(Modifier.offset(COLUMN_X, top).size(width, height), contentAlignment = Alignment.CenterStart) {
        Column(Modifier.width(width).onSizeChanged { if (it.height > limit) dropHold = true }) {
            Headline()
            Spacer(Modifier.height(14.dp))
            Status()
            EndCardShows(model)
            Spacer(Modifier.height(18.dp))
            EndCardButtons(model, onBackToChannel, onMore)
            val hold = model.upNext
            if (hold != null && !dropHold) HoldLine(hold)
            Spacer(Modifier.height(11.dp))
            LoaderBlocks(model.litBlocks)
        }
    }
}

@Composable
private fun Headline() {
    val colors = LocalSetColors.current
    Text(
        stringResource(R.string.live_end_headline),
        style = line(BroadcastType.Voice, HEADLINE_SP, FontWeight.Normal),
        color = colors.textPrimary,
        maxLines = 1,
        modifier = Modifier.testTag(LiveTags.END_CARD_HEADLINE),
    )
    Spacer(Modifier.height(12.dp))
    val coral = colors.coralPilot
    Canvas(Modifier.size(SQUIGGLE_WIDTH, SQUIGGLE_HEIGHT)) {
        val step = size.width / SQUIGGLE_WAVES
        val path =
            Path().apply {
                moveTo(0f, size.height / 2)
                repeat(SQUIGGLE_WAVES) { i ->
                    val bend = if (i % 2 == 0) 0f else size.height
                    quadraticTo(step * (i + 0.5f), bend, step * (i + 1), size.height / 2)
                }
            }
        drawPath(path, coral, style = Stroke(SQUIGGLE_STROKE.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun Status() {
    Text(
        stringResource(R.string.live_end_status),
        style = line(SetType.Jost, STATUS_SP, FontWeight.Bold).copy(letterSpacing = (STATUS_SP * STATUS_SPACING_EM).sp),
        color = LocalSetColors.current.statusAmber,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag(LiveTags.END_CARD_STATUS),
    )
}

// The channel's logo beside "On now: {title}", then "Up next: {title} at {time}": what the channel does while the
// viewer was away. An item from no channel has neither.
@Composable
private fun EndCardShows(model: EndCardModel) {
    val colors = LocalSetColors.current
    val onNow = model.onNow ?: return
    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        ChannelMarkBox(model.markKey, model.name.orEmpty(), Modifier.size(MARK_WIDTH, MARK_HEIGHT))
        Spacer(Modifier.width(11.dp))
        Text(
            stringResource(R.string.live_end_on_now, onNow),
            style = line(SetType.Ui, LINE_SP, FontWeight.SemiBold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(LiveTags.END_CARD_ON_NOW),
        )
    }
    model.upNext?.let {
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.live_end_up_next, it.title, clock(it.startMs)),
            style = line(SetType.Ui, LINE_SP, FontWeight.Medium),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(LiveTags.END_CARD_UP_NEXT),
        )
    }
}

@Composable
private fun EndCardButtons(
    model: EndCardModel,
    onBackToChannel: () -> Unit,
    onMore: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }
    val back =
        model.number?.let { stringResource(R.string.live_end_back_to_channel, it) }
            ?: stringResource(R.string.live_end_back_to_guide)
    EndButton(back, onBackToChannel, Modifier.focusRequester(first).testTag(LiveTags.END_CARD_BACK))
    Spacer(Modifier.height(8.dp))
    EndButton(stringResource(R.string.live_end_more), onMore, Modifier.testTag(LiveTags.END_CARD_MORE))
}

@Composable
private fun EndButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Button(
        onClick = onClick,
        modifier = modifier.size(BUTTON_WIDTH, BUTTON_HEIGHT).onFocusChanged { focused = it.isFocused },
        colors = SetFocusStyle.buttonColors(),
        border = SetFocusStyle.buttonBorder(),
        scale = SetFocusStyle.buttonScale(),
    ) {
        Text(label, style = line(SetType.Ui, BUTTON_SP, if (focused) FontWeight.ExtraBold else FontWeight.SemiBold))
    }
}

@Composable
private fun HoldLine(show: EndCardShow) {
    Spacer(Modifier.height(17.dp))
    Text(
        stringResource(R.string.live_end_hold, show.title, clock(show.startMs)),
        style = line(SetType.Ui, HOLD_SP, FontWeight.Medium),
        color = LocalSetColors.current.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag(LiveTags.END_CARD_HOLD),
    )
}

// How far the show on now has gone: seven squares, the first [lit] filled. Steps only, so reduced motion is the same.
@Composable
private fun LoaderBlocks(lit: Int) {
    val colors = LocalSetColors.current
    val width = BLOCK * EndCardModel.BLOCK_COUNT + BLOCK_GAP * (EndCardModel.BLOCK_COUNT - 1)
    Canvas(Modifier.size(width, BLOCK).testTag(LiveTags.END_CARD_BLOCKS)) {
        val side = BLOCK.toPx()
        val stroke = Stroke(BLOCK_STROKE.toPx())
        repeat(EndCardModel.BLOCK_COUNT) { i ->
            val at = Offset(i * (side + BLOCK_GAP.toPx()), 0f)
            if (i < lit) {
                drawRect(colors.jade, at, Size(side, side), style = Fill)
                drawRect(colors.jadeHighlight, at, Size(side, side), style = stroke)
            } else {
                drawRect(colors.textSecondary, at, Size(side, side), style = stroke)
            }
        }
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.ProgramText
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.SetProChip
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.UP_DOWN
import tv.stationbreak.core.ui.remoteKeyToAct
import tv.stationbreak.core.ui.setRowFocus
import tv.stationbreak.core.ui.setRowWeight
import tv.stationbreak.core.ui.setTitle
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.guide.ProgrammeAction
import tv.stationbreak.feature.guide.ProgrammeRequest
import tv.stationbreak.feature.guide.ProgrammeTiming
import tv.stationbreak.feature.guide.R
import tv.stationbreak.feature.guide.programmeActions
import tv.stationbreak.feature.guide.programmeStartFocus
import tv.stationbreak.feature.guide.timingOf
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds

// The card sits in the guide's area left of the Now Playing tube, not centred on the screen, so the tube and its
// caption stay in view (SPEC Q21): x 116 to 556 dp on the 960 x 540 dp canvas.
private val CardStart = 116.dp
private val CardWidth = 440.dp
private val CardRadius = 11.dp
private val CardBorder = 1.5.dp
private val CardPadding = 12.dp
private val HeaderHeight = 62.dp
private val LogoWidth = 64.dp
private val LogoHeight = 36.dp
private val RowInset = 8.dp
private val ActionRowHeight = 46.dp
private val RowGap = 6.dp
private val RowTextInset = 16.dp
private val ProChipGap = 12.dp
private val ListGap = 16.dp
private const val DIM_ALPHA = 0.7f
private const val CARD_SHADOW_DP = 24

/**
 * What the dialog does with a row: the action and the programme it was asked of. Cancel and Back are [onClose]; the
 * others close the dialog too, by the host, once it has done them.
 */
internal typealias ProgrammeChoice = (ProgrammeAction) -> Unit

/**
 * The "Watch this now?" dialog (SPEC Q21) over a dimmed guide: the programme, when it is on, and a list of what can be
 * done with it. [pro] is whether the viewer has Pro; [playNow] whether the host plays On Demand and the viewer can
 * reach it (Pro, or the store is offered so the PRO chip leads to it); [startOver] whether the host can start the
 * programme over in place. Focus starts where [programmeStartFocus] says. Up and Down move (and stop at the ends), OK
 * does the row, Back closes.
 */
@Composable
@Suppress("LongParameterList") // The programme, what the viewer and the host allow, the clock and the two ways out.
internal fun GuideProgrammeDialog(
    request: ProgrammeRequest,
    nowMs: Long,
    pro: Boolean,
    playNow: Boolean,
    startOver: Boolean,
    onChoose: ProgrammeChoice,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timing = timingOf(request.cell, nowMs)
    val actions =
        remember(request, timing, playNow, startOver) { programmeActions(timing, request.held, playNow, startOver) }
    var focus by remember(actions, pro) { mutableIntStateOf(programmeStartFocus(actions, pro)) }
    val keys = remember { FocusRequester() }
    LaunchedEffect(keys) { keys.requestFocus() }
    val colors = LocalSetColors.current
    val shape = RoundedCornerShape(CardRadius)
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = DIM_ALPHA))
            .focusRequester(keys)
            .onPreviewKeyEvent { event ->
                when (remoteKeyToAct(event.key, event.type, event.nativeKeyEvent.repeatCount, UP_DOWN)) {
                    RemoteKey.Up -> focus = (focus - 1).coerceAtLeast(0)
                    RemoteKey.Down -> focus = (focus + 1).coerceAtMost(actions.lastIndex)
                    RemoteKey.Select -> onChoose(actions[focus])
                    RemoteKey.Back -> onClose()
                    else -> Unit
                }
                true
            }.focusable()
            .testTag(GuideTags.PROGRAMME_DIALOG),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(
            Modifier
                .padding(start = CardStart)
                .width(CardWidth)
                .shadow(CARD_SHADOW_DP.dp, shape)
                .background(colors.panel, shape)
                .border(CardBorder, colors.seam, shape)
                .padding(CardPadding),
        ) {
            SetSheetHeader(
                title =
                    if (request.held) request.cell.title.orEmpty() else stringResource(R.string.guide_programme_title),
                modifier = Modifier.heightIn(min = HeaderHeight),
                verticalArrangement = Arrangement.Center,
            )
            Spacer(Modifier.height(CardPadding))
            ProgrammeContext(request, timing, nowMs)
            Spacer(Modifier.height(ListGap))
            actions.forEachIndexed { i, action ->
                if (i > 0) Spacer(Modifier.height(RowGap))
                ActionRow(action, request, pro, i, focus == i)
            }
            Spacer(Modifier.height(RowInset))
        }
    }
}

// The channel's mark, and under the title the facts and when it is on.
@Composable
private fun ProgrammeContext(
    request: ProgrammeRequest,
    timing: ProgrammeTiming,
    nowMs: Long,
) {
    val colors = LocalSetColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LogoBay(request.markKey, request.channelName, LogoWidth, LogoHeight, GuideTags.PROGRAMME_MARK)
        Column(Modifier.padding(start = CardPadding)) {
            Text(
                text = request.cell.title.orEmpty(),
                style = setTitle(18.sp, FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            programmeFacts(request)?.let {
                Text(it, style = setUi(13.sp, FontWeight.Medium), color = colors.textSecondary, maxLines = 1)
            }
            Text(
                text = programmeWhen(request, timing, nowMs),
                style = setUi(13.sp, FontWeight.SemiBold),
                color = colors.jadeHighlight,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun programmeFacts(request: ProgrammeRequest): String? {
    val info = request.cell.info
    val season = info?.seasonNumber
    val number = info?.episodeNumber
    val episode =
        if (season != null && number != null) stringResource(R.string.guide_programme_episode, season, number) else null
    val runtime =
        metaLine(
            year = info?.year?.takeIf { episode == null },
            runtime = (request.cell.endMs - request.cell.startMs).milliseconds,
            genres = emptyList(),
            copy = metaCopy(),
        )
    return listOfNotNull(episode, runtime).joinToString(META_SEPARATOR).ifEmpty { null }
}

@Composable
private fun programmeWhen(
    request: ProgrammeRequest,
    timing: ProgrammeTiming,
    nowMs: Long,
): String {
    val is24h = is24Hour()
    val zone = remember { ZoneId.systemDefault() }
    val start = ProgramText.time(request.cell.startMs, zone, is24h)
    return when (timing) {
        ProgrammeTiming.Later -> {
            stringResource(R.string.guide_programme_when_later, start, request.number)
        }

        ProgrammeTiming.Aired -> {
            stringResource(R.string.guide_programme_when_aired, start, request.number)
        }

        ProgrammeTiming.OnAir -> {
            stringResource(
                R.string.guide_programme_when_on_air,
                request.number,
                programCopy().minutesLeft(ProgramText.minutesUntil(request.cell.endMs, nowMs)),
            )
        }
    }
}

@Composable
private fun ActionRow(
    action: ProgrammeAction,
    request: ProgrammeRequest,
    pro: Boolean,
    index: Int,
    focused: Boolean,
) {
    val colors = LocalSetColors.current
    val label = stringResource(action.label())
    val sub = action.sub(request)
    val chip = action == ProgrammeAction.PlayNow && !pro
    val proName = stringResource(R.string.guide_programme_pro)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = RowInset)
            .heightIn(min = ActionRowHeight)
            .setRowFocus(focused)
            .padding(horizontal = RowTextInset)
            .testTag(GuideTags.programmeRow(index))
            .clearAndSetSemantics {
                contentDescription = listOfNotNull(label, sub, proName.takeIf { chip }).joinToString(". ")
                role = Role.Button
                selected = focused
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = setUi(15.sp, setRowWeight(focused)),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            sub?.let {
                Text(it, style = setUi(12.sp, FontWeight.Medium), color = colors.textSecondary, maxLines = 1)
            }
        }
        if (chip) {
            Spacer(Modifier.width(ProChipGap))
            SetProChip(proName.uppercase())
        }
    }
}

private fun ProgrammeAction.label(): Int =
    when (this) {
        ProgrammeAction.PlayNow -> R.string.guide_programme_play_now
        ProgrammeAction.Watch -> R.string.guide_programme_watch
        ProgrammeAction.WatchChannel -> R.string.guide_programme_watch_channel
        ProgrammeAction.StartOver -> R.string.guide_programme_start_over
        ProgrammeAction.Cancel -> R.string.guide_programme_cancel
    }

@Composable
private fun ProgrammeAction.sub(request: ProgrammeRequest): String? =
    when (this) {
        ProgrammeAction.PlayNow -> {
            stringResource(R.string.guide_programme_play_now_sub)
        }

        ProgrammeAction.Watch -> {
            stringResource(R.string.guide_programme_watch_sub)
        }

        ProgrammeAction.WatchChannel -> {
            stringResource(R.string.guide_programme_watch_channel_sub, request.number)
        }

        ProgrammeAction.StartOver -> {
            stringResource(
                R.string.guide_programme_start_over_sub,
                ProgramText.time(request.cell.startMs, ZoneId.systemDefault(), is24Hour()),
            )
        }

        ProgrammeAction.Cancel -> {
            null
        }
    }

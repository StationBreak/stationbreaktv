// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.KeyHintPair
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.RemoteKey
import tv.stationbreak.core.ui.RightSheet
import tv.stationbreak.core.ui.SetFocusStyle
import tv.stationbreak.core.ui.SetKeyHintRow
import tv.stationbreak.core.ui.SetSheetHeader
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.core.ui.SheetLook
import tv.stationbreak.core.ui.remoteKeyToAct
import tv.stationbreak.feature.ondemand.OnDemandCard
import tv.stationbreak.feature.ondemand.R
import tv.stationbreak.feature.ondemand.TitleSheet
import tv.stationbreak.feature.ondemand.WatchKind
import java.util.Locale
import kotlin.time.Duration

private val SHEET_WIDTH = 364.dp
private val ROW_HEIGHT = 38.dp
private val BAR_HEIGHT = 3.dp
private const val META_SP = 13
private const val BODY_SP = 14
private const val ROW_SP = 16
private const val SECONDS_PER_HOUR = 3600L
private const val SECONDS_PER_MINUTE = 60L

/**
 * A title's sheet over the browse (SPEC Q22): its crumb, name, meta and status, the synopsis, and Play, or Resume and
 * Start from the beginning for one in progress. Back closes it ([onClose]). [onPlay] gets where to start.
 */
@Composable
internal fun OnDemandTitleSheet(
    sheet: TitleSheet,
    onPlay: (OnDemandCard, Duration) -> Unit,
    onClose: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(sheet) { first.requestFocus() }
    val keys =
        Modifier.onPreviewKeyEvent { event ->
            val back = remoteKeyToAct(event.key, event.type, 0) == RemoteKey.Back
            if (back) onClose()
            back
        }
    RightSheet(SHEET_WIDTH, keys.testTag(OnDemandTags.SHEET), look = SheetLook.Set) {
        val channel = sheet.channel
        SetSheetHeader(
            sheet.card.title,
            breadcrumb =
                if (channel == null) {
                    stringResource(R.string.ondemand_crumb)
                } else {
                    stringResource(R.string.ondemand_crumb_channel, channel.number, channel.name.uppercase())
                },
        )
        Meta(sheet)
        StatusLine(sheet)
        sheet.details?.overview?.let { Synopsis(it) }
        Spacer(Modifier.height(12.dp))
        Actions(sheet, onPlay, first)
        channel?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.ondemand_from_channel, it.number, it.name),
                style = tagged(META_SP),
                color = LocalSetColors.current.textSecondary,
                modifier = Modifier.testTag(OnDemandTags.SHEET_CHANNEL),
            )
        }
        Spacer(Modifier.height(12.dp))
        SetKeyHintRow(
            listOf(
                KeyHintPair(
                    stringResource(R.string.ondemand_key_ok),
                    stringResource(R.string.ondemand_hint_play),
                    round = true,
                ),
                KeyHintPair(stringResource(R.string.ondemand_key_back), stringResource(R.string.ondemand_hint_back)),
            ),
        )
    }
}

@Composable
private fun Meta(sheet: TitleSheet) {
    val details = sheet.details ?: return
    val runtime = details.runtime?.inWholeSeconds?.let { runtimeText(it) }
    val parts = listOfNotNull(details.year?.toString(), runtime, details.genres.firstOrNull(), details.officialRating)
    if (parts.isEmpty()) return
    Text(
        parts.joinToString(" · "),
        style = tagged(META_SP),
        color = LocalSetColors.current.textSecondary,
        modifier = Modifier.padding(top = 8.dp).testTag(OnDemandTags.SHEET_META),
    )
}

@Composable
private fun runtimeText(seconds: Long): String {
    val hours = seconds / SECONDS_PER_HOUR
    val minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    return if (hours > 0) {
        stringResource(R.string.ondemand_runtime_hm, hours.toInt(), minutes.toInt())
    } else {
        stringResource(R.string.ondemand_runtime_m, minutes.toInt())
    }
}

@Composable
private fun StatusLine(sheet: TitleSheet) {
    val colors = LocalSetColors.current
    val status = sheet.status
    val line =
        when (status.kind) {
            WatchKind.Unwatched -> {
                return
            }

            WatchKind.Watched -> {
                stringResource(R.string.ondemand_watched)
            }

            WatchKind.InProgress -> {
                status.minutesLeft?.let { stringResource(R.string.ondemand_in_progress_left, it) }
                    ?: stringResource(R.string.ondemand_in_progress)
            }
        }
    Text(
        line,
        style = tagged(BODY_SP, FontWeight.SemiBold),
        color = colors.textPrimary,
        modifier = Modifier.padding(top = 6.dp).testTag(OnDemandTags.SHEET_STATUS),
    )
    if (status.kind == WatchKind.InProgress) {
        Row(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(BAR_HEIGHT)
                .background(colors.seam),
        ) {
            val done = Modifier.weight(status.fraction.coerceAtLeast(MIN_WEIGHT))
            Spacer(done.height(BAR_HEIGHT).background(colors.jadeProgress))
            Spacer(Modifier.weight((1f - status.fraction).coerceAtLeast(MIN_WEIGHT)))
        }
    }
}

private const val MIN_WEIGHT = 0.001f

@Composable
private fun Synopsis(text: String) {
    Text(
        text,
        style = tagged(BODY_SP, FontWeight.Medium),
        color = LocalSetColors.current.textSecondary,
        maxLines = 5,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 10.dp).testTag(OnDemandTags.SHEET_SYNOPSIS),
    )
}

@Composable
private fun Actions(
    sheet: TitleSheet,
    onPlay: (OnDemandCard, Duration) -> Unit,
    first: FocusRequester,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (sheet.status.kind == WatchKind.InProgress) {
            val at = sheet.status.position
            SheetRow(
                stringResource(R.string.ondemand_resume),
                Modifier.focusRequester(first).testTag(OnDemandTags.SHEET_RESUME),
                stringResource(R.string.ondemand_resume_from, clock(at)),
            ) { onPlay(sheet.card, at) }
            SheetRow(stringResource(R.string.ondemand_start_over), Modifier.testTag(OnDemandTags.SHEET_START)) {
                onPlay(sheet.card, Duration.ZERO)
            }
        } else {
            val play = Modifier.focusRequester(first).testTag(OnDemandTags.SHEET_PLAY)
            SheetRow(stringResource(R.string.ondemand_play), play) {
                onPlay(sheet.card, Duration.ZERO)
            }
        }
    }
}

private fun clock(at: Duration): String {
    val total = at.inWholeSeconds
    val hours = total / SECONDS_PER_HOUR
    val minutes = total % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val seconds = total % SECONDS_PER_MINUTE
    return String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
}

@Composable
private fun SheetRow(
    label: String,
    modifier: Modifier,
    trailing: String? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(ROW_HEIGHT),
        colors = SetFocusStyle.buttonColors(),
        border = SetFocusStyle.buttonBorder(),
        scale = SetFocusStyle.buttonScale(),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = tagged(ROW_SP, FontWeight.ExtraBold), modifier = Modifier.weight(1f))
            trailing?.let {
                Text(it, style = tagged(BODY_SP, FontWeight.Medium), color = LocalSetColors.current.textSecondary)
            }
        }
    }
}

private fun tagged(
    sp: Int,
    weight: FontWeight = FontWeight.Medium,
) = androidx.compose.ui.text.TextStyle(
    fontFamily = SetType.Ui,
    fontWeight = weight,
    fontSize =
        androidx.compose.ui.unit
            .TextUnit(sp.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp),
)

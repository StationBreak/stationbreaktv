// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import tv.stationbreak.core.domain.lineup.ChannelKind
import tv.stationbreak.core.domain.lineup.ChannelProperties
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.mark.ChannelMark
import tv.stationbreak.core.ui.mark.LocalMarkCache
import tv.stationbreak.core.ui.mark.markInitialsOf
import tv.stationbreak.core.ui.mark.variantForTint
import tv.stationbreak.feature.channels.ChannelGroup
import tv.stationbreak.feature.channels.ChannelRow
import tv.stationbreak.feature.channels.R
import java.text.DateFormat
import java.util.Date
import tv.stationbreak.core.ui.R as UiR

// The top and the bottom line of the properties sheet: who the channel is, and whether it is on the air.

private const val NAME_SP = 20

@Composable
private fun nameStyle(): TextStyle =
    MaterialTheme.typography.titleMedium.copy(
        fontSize = NAME_SP.sp,
        fontWeight = FontWeight.Bold,
    )

/** The date of a status line, in the viewer's own format. */
internal fun formatDate(epochMs: Long): String = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(epochMs))

@Composable
internal fun Identity(
    row: ChannelRow,
    properties: ChannelProperties?,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        MarkBay(row.markKey, row.name)
        Column {
            val number = row.number?.let { stringResource(R.string.channel_props_number, it) }
            Text(
                number ?: stringResource(R.string.channel_props_unnumbered),
                style = small(),
                color = ChannelsPalette.secondary,
            )
            Text(
                row.name,
                Modifier.testTag(ChannelsTags.ABOUT_NAME),
                style = nameStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Tags(row, properties)
    properties?.personality?.let {
        Text(
            stringResource(R.string.channel_props_personality, it),
            Modifier.testTag(ChannelsTags.ABOUT_PERSONALITY),
            style = small().copy(fontStyle = FontStyle.Italic),
            color = ChannelsPalette.secondary,
        )
    }
}

// The channel's mark as the guide draws it, in the logo bay (SPEC §2.1, #07100E); its initials when it has no logo.
@Composable
private fun MarkBay(
    markKey: String?,
    name: String,
) {
    // The list may not be composed (the sheet over the guide), so the sheet asks for its own channel's logo.
    val marks = LocalMarkCache.current
    val variant = variantForTint(LocalGuideColors.current.markTint)
    LaunchedEffect(markKey, marks, variant) { markKey?.let { marks?.request(listOf(it), variant) } }
    Box(
        Modifier
            .background(LocalSetColors.current.logoBay, RoundedCornerShape(BAY_RADIUS))
            .padding(horizontal = BAY_PADDING_X, vertical = BAY_PADDING_Y),
        contentAlignment = Alignment.Center,
    ) {
        ChannelMark(markKey, markInitialsOf(name), Modifier.testTag(ChannelsTags.ABOUT_MARK))
    }
}

private val BAY_RADIUS = 5.dp
private val BAY_PADDING_X = 6.dp
private val BAY_PADDING_Y = 4.dp

@Composable
private fun Tags(
    row: ChannelRow,
    properties: ChannelProperties?,
) {
    val kind =
        when (row.kind) {
            ChannelKind.Starter -> stringResource(UiR.string.channel_tag_builtin)
            ChannelKind.Custom -> stringResource(UiR.string.channel_tag_custom)
            ChannelKind.Leftovers -> stringResource(UiR.string.channel_tag_leftovers)
            ChannelKind.Unusable, ChannelKind.UnusableCustom -> stringResource(R.string.channels_label_unusable)
        }
    val ceiling = properties?.description?.ceiling ?: properties?.leftoversCeiling
    val kidsTag =
        if (!row.kid) {
            null
        } else if (ceiling == null) {
            stringResource(UiR.string.channel_tag_kids_plain)
        } else {
            stringResource(UiR.string.channel_tag_kids, ceiling)
        }
    val badge = ChannelsPalette.text
    // One line, cut with an ellipsis when it is longer than the sheet: the kind, then the kids tag, heavier.
    val line =
        buildAnnotatedString {
            append(kind.uppercase())
            if (kidsTag != null) {
                append(TAG_GAP)
                withStyle(SpanStyle(color = badge, fontWeight = FontWeight.ExtraBold)) { append(kidsTag.uppercase()) }
            }
        }
    Text(
        line,
        Modifier.testTag(ChannelsTags.ABOUT_TAGS),
        style = small(),
        color = ChannelsPalette.secondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private const val TAG_GAP = "   "

// One line: a dot in the state's colour, the state, and why (the channel list's own words for the reason).
@Composable
internal fun Status(
    row: ChannelRow,
    properties: ChannelProperties?,
    isPro: Boolean,
) {
    val since = properties?.summary?.onSince?.let { formatDate(it.toEpochMilliseconds()) }
    val (state, why) =
        when (row.group) {
            ChannelGroup.On -> {
                val on = since?.let { stringResource(R.string.channel_props_status_on_since, it) }.orEmpty()
                val hidden = row.reason
                on to
                    if (row.gettingReady) {
                        stringResource(R.string.channels_row_getting_ready)
                    } else if (hidden == null) {
                        stringResource(R.string.channel_props_status_showing)
                    } else {
                        stringResource(R.string.channel_props_status_hidden, reasonTextOf(row, hidden))
                    }
            }

            ChannelGroup.Shelf -> {
                stringResource(R.string.channel_props_status_not_on) to
                    row.shelfReason?.let { stringResource(shelfReasonText(it, isPro)) }.orEmpty()
            }

            ChannelGroup.Off -> {
                stringResource(R.string.channel_props_status_off) to
                    stringResource(R.string.channel_props_status_off_why)
            }
        }
    val line = listOf(state, why).filter { it.isNotEmpty() }.joinToString("  ·  ")
    Row(
        Modifier.testTag(ChannelsTags.ABOUT_STATUS).merged(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(line, style = body(), maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.guideFigures
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.PictureLead
import tv.stationbreak.feature.live.R
import java.util.Locale

/** The label's height: the set's 36 dp pill (SPEC 4.5), as the transport strip. */
internal val PictureLabelHeight = 36.dp

/** The pill's gap from the picture's top and start edges. */
internal val PictureLabelInset = 8.dp
private val SidePadding = 16.dp
private val ItemGap = 10.dp
private val MarkWidth = 36.dp
private val MarkHeight = 20.dp
private val LabelSize = TypeScale.LegacyMin

/**
 * What the picture in the guide's corner is (#722), as a pill at its top-left: the channel's mark and number, then the
 * lead and title ("Now playing: ..."), or the channel's name alone. The set's pill (`panel` at 92%, jadeite rim, 36 dp
 * tall, as the transport strip); one line, the title ellipsized. Always the night tokens, as it sits over video. The
 * top edge is clear of the film's own subtitles, which sit along the bottom.
 */
@Composable
internal fun PictureLabelBar(
    label: PictureLabel,
    modifier: Modifier = Modifier,
) {
    ChromeTheme {
        val colors = LocalGuideColors.current
        Row(
            modifier
                .padding(PictureLabelInset)
                .height(PictureLabelHeight)
                .chromeSurface(colors)
                .semantics(mergeDescendants = true) {}
                .testTag(LiveTags.PICTURE_LABEL)
                .padding(horizontal = SidePadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChannelMarkBox(label.recipeKey, label.channelName, Modifier.size(MarkWidth, MarkHeight))
            Spacer(Modifier.width(ItemGap))
            Text(
                text = String.format(Locale.ROOT, "%02d", label.number),
                style = guideFigures(LabelSize, FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.width(ItemGap))
            val lead = label.lead?.let { stringResource(leadText(it)) }
            Text(
                text =
                    buildAnnotatedString {
                        if (lead != null && label.title != null) {
                            withStyle(SpanStyle(color = colors.textSecondary, fontWeight = FontWeight.Normal)) {
                                append(lead)
                                append(' ')
                            }
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
                                append(label.title)
                            }
                        } else {
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
                                append(label.channelName)
                            }
                        }
                    },
                modifier = Modifier.weight(1f, fill = false),
                style = guideText(LabelSize, FontWeight.Normal),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun leadText(lead: PictureLead) =
    when (lead) {
        PictureLead.NowPlaying -> R.string.live_picture_now_playing
        PictureLead.TuningIn -> R.string.live_picture_tuning_in
        PictureLead.UpNext -> R.string.live_picture_up_next
        PictureLead.FillingIn -> R.string.live_picture_filling_in
        PictureLead.SwitchingAudio -> R.string.live_picture_switching_audio
        PictureLead.SwitchingSubtitles -> R.string.live_picture_switching_subtitles
        PictureLead.SwitchingVersion -> R.string.live_picture_switching_version
    }

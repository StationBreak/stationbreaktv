// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.live.PictureLabel
import tv.stationbreak.feature.live.PictureLead
import tv.stationbreak.feature.live.R

/** The caption's scrim: SPEC 4.1's 94 px along the bottom of the Now Playing tube's opening. */
internal val CaptionHeight = 47.dp
private val CaptionInset = 12.dp
private val CaptionBottom = 9.dp
private val BeadSize = 8.dp
private val BeadGap = 8.dp
private val NumberGap = 8.dp
private const val SCRIM_ALPHA = 0.78f
private const val MS_PER_MINUTE = 60_000L

/**
 * The whole minutes left to [endMs] at [nowMs], counted up (53 minutes and a bit is 54), or null once it has ended or
 * is not known.
 */
internal fun minutesLeft(
    endMs: Long?,
    nowMs: Long,
): Int? = endMs?.let { ((it - nowMs + MS_PER_MINUTE - 1) / MS_PER_MINUTE).toInt() }?.takeIf { it > 0 }

/**
 * What the Now Playing tube shows along the bottom of its picture while the guide is open (SPEC 4.1): a coral bead,
 * the channel number, then the programme's title (the channel's name when it has none), in one line over a 94 px
 * scrim, with the minutes left right-aligned in muted cream when the banner knew when the programme ends. Only the
 * title gives way (it ellipsizes); the number and the minutes never do. A state other than playing (tuning in, up
 * next, ...) puts its word before the title. Always the night tokens, as it sits over video.
 */
@Composable
internal fun PictureLabelBar(
    label: PictureLabel,
    nowMs: () -> Long,
    modifier: Modifier = Modifier,
) {
    ChromeTheme {
        val colors = LocalGuideColors.current
        val scrim = SetColors.Night.chassis.copy(SCRIM_ALPHA)
        val left by minutesLeftNow(label.endMs.takeIf { label.lead.showsMinutes() }, nowMs)
        val onDemand = label.lead == PictureLead.OnDemand
        val lead = label.lead?.let(::leadText)?.let { stringResource(it) }
        val named = label.title ?: label.channelName
        val title = if (lead == null) named else stringResource(R.string.live_caption_lead, lead, named)
        val style = guideText(TypeScale.Floor, FontWeight.SemiBold)
        Row(
            modifier
                .fillMaxWidth()
                .height(CaptionHeight)
                .background(Brush.verticalGradient(listOf(Color.Transparent, scrim)))
                .semantics(mergeDescendants = true) {}
                .testTag(LiveTags.PICTURE_LABEL)
                .padding(start = CaptionInset, end = CaptionInset, bottom = CaptionBottom),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(Modifier.padding(bottom = 3.dp).size(BeadSize).background(SetColors.Night.coralPilot, CircleShape))
            Spacer(Modifier.width(BeadGap))
            // An item from no channel has no number (0).
            if (label.number > 0) {
                Text(label.number.toString(), style = style, color = colors.textPrimary, maxLines = 1, softWrap = false)
            }
            if (onDemand) {
                Text(
                    text = stringResource(R.string.live_label_on_demand).uppercase(),
                    modifier = Modifier.padding(start = NumberGap).onDemandChip(),
                    style = setUi(TypeScale.Floor, FontWeight.ExtraBold),
                    color = OnDemandJade,
                    maxLines = 1,
                )
            }
            Text(
                text = title,
                style = style,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = NumberGap),
            )
            left?.let {
                Text(
                    text = stringResource(R.string.live_caption_minutes_left, it),
                    style = style,
                    color = SetColors.Night.textMuted72,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = NumberGap),
                )
            }
        }
    }
}

// The minutes left to [endMs], read again at each whole minute of what is left.
@Composable
private fun minutesLeftNow(
    endMs: Long?,
    nowMs: () -> Long,
): State<Int?> =
    produceState(minutesLeft(endMs, nowMs()), endMs) {
        while (endMs != null) {
            value = minutesLeft(endMs, nowMs())
            val past = (endMs - nowMs()).mod(MS_PER_MINUTE)
            delay(if (past == 0L) MS_PER_MINUTE else past)
        }
    }

private fun leadText(lead: PictureLead): Int? =
    when (lead) {
        PictureLead.NowPlaying, PictureLead.OnDemand -> null
        PictureLead.TuningIn -> R.string.live_picture_tuning_in
        PictureLead.UpNext -> R.string.live_picture_up_next
        PictureLead.FillingIn -> R.string.live_picture_filling_in
        PictureLead.SwitchingAudio -> R.string.live_picture_switching_audio
        PictureLead.SwitchingSubtitles -> R.string.live_picture_switching_subtitles
        PictureLead.SwitchingVersion -> R.string.live_picture_switching_version
    }

// The minutes left are said while the show is playing, on the schedule or from On Demand.
private fun PictureLead?.showsMinutes() = this == PictureLead.NowPlaying || this == PictureLead.OnDemand

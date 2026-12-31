// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.ui.TypeScale

/** The "•••" of a cell too short for a title: a glanceable label, so [TypeScale.Floor]. */
private val DotsStyle = uiText(TypeScale.Floor, FontWeight.Bold)
private const val DOTS = "\u2022\u2022\u2022"

/** The "•••" of a cell too short for a title (SPEC 4.1), centred in it, focused or not: the panel names the cell. */
@Composable
internal fun BoxScope.CellDots(
    channel: ChannelId,
    startMs: Long,
    color: Color,
) = BasicText(
    text = DOTS,
    modifier = Modifier.align(Alignment.Center).testTag(GuideTags.cellDots(channel, startMs)),
    style = DotsStyle.copy(color = color),
    maxLines = 1,
    softWrap = false,
)

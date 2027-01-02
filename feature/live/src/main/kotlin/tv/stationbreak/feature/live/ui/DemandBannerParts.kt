// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.setUi
import tv.stationbreak.feature.live.DemandLine
import tv.stationbreak.feature.live.R
import java.util.Locale

// The pieces of the On Demand banner (#1920, SPEC Q22) that CableBanner draws in place of the schedule's.

internal val OnDemandJade = Color(0xFF8DF3D8)

/** The progress line's fill for an item: jade, the position in the title (SPEC Q22). */
internal val OnDemandProgress = Color(0xFF2BB592)

/** The ON DEMAND chip's outline and padding: 1 dp jade, radius 3 dp, 5 dp by 2 dp. */
internal fun Modifier.onDemandChip(): Modifier =
    border(1.dp, OnDemandJade, RoundedCornerShape(3.dp)).padding(horizontal = 5.dp, vertical = 2.dp)

/** "From channel n · name", where the schedule's "Up next" would be. */
@Composable
internal fun DemandFrom(
    text: String,
    modifier: Modifier,
) {
    Text(
        text = text,
        modifier = modifier.testTag(LiveTags.BANNER_NEXT),
        style = setUi(TypeScale.Min, FontWeight.Normal),
        color = LocalGuideColors.current.textSecondary,
        textAlign = TextAlign.End,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The slot text of an On Demand banner: its year when known, then how far in the viewer is. */
internal fun demandSlot(
    line: DemandLine,
    context: Context,
): String {
    val seconds = line.inMs / MS_PER_SECOND
    val hours = seconds / SECONDS_PER_HOUR
    val minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val clock =
        if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds % SECONDS_PER_MINUTE)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds % SECONDS_PER_MINUTE)
        }
    return listOfNotNull(line.year?.toString(), context.getString(R.string.live_demand_in, clock)).joinToString(" · ")
}

private const val MS_PER_SECOND = 1000L
private const val SECONDS_PER_HOUR = 3600L
private const val SECONDS_PER_MINUTE = 60L

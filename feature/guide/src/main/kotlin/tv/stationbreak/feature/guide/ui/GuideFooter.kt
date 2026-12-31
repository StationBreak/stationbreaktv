// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.core.ui.TypeScale
import tv.stationbreak.core.ui.setUi
import java.util.Date
import tv.stationbreak.core.ui.R as UiR

// The guide's footer, right side (SPEC §3.2): the horizontal wordmark and the clock, 14 sp 700 with tabular figures.
// The wordmark is the brand's lettering and is 20 dp tall; it is the one thing under the 14 sp floor.
private val WordmarkHeight = 20.dp
private val FooterGap = 12.dp

// The vector's own shape, 450 x 115.
private const val WORDMARK_ASPECT = 450f / 115f

/**
 * The brand wordmark and the clock at the footer's right. The clock shows the guide's own time ([nowOf], as the grid's
 * now-line has it), in the device's time format, and is left out until the guide has a time. The wordmark is the
 * brand's picture, so it is named once by the screen and hidden from a screen reader here.
 */
@Composable
internal fun GuideFooterMark(nowOf: () -> Long?) {
    val colors = LocalSetColors.current
    val wordmark =
        if (colors === SetColors.Day) {
            UiR.drawable.wordmark_horizontal_on_cream_s4b
        } else {
            UiR.drawable.wordmark_horizontal_on_ink_s4b
        }
    val context = LocalContext.current
    val format = remember(context) { DateFormat.getTimeFormat(context) }
    Row(horizontalArrangement = Arrangement.spacedBy(FooterGap), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(wordmark),
            contentDescription = null,
            modifier =
                Modifier
                    .height(WordmarkHeight)
                    .aspectRatio(WORDMARK_ASPECT)
                    .testTag(GuideTags.FOOTER_MARK)
                    .clearAndSetSemantics {},
        )
        nowOf()?.let { now ->
            Text(
                text = format.format(Date(now)),
                modifier = Modifier.testTag(GuideTags.FOOTER_CLOCK),
                style = setUi(TypeScale.Min, FontWeight.Bold).copy(fontFeatureSettings = SetType.TABULAR),
                color = colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

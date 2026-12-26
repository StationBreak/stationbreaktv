// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.guideText
import tv.stationbreak.feature.guide.R

/** The still line that stands over the guide's foot when Refresh now (#1852) could not be saved (#1853). */
@Composable
internal fun GuideRefreshFailed() {
    Box(Modifier.fillMaxSize().padding(bottom = 32.dp), contentAlignment = Alignment.BottomCenter) {
        Text(
            text = stringResource(R.string.guide_refresh_failed),
            modifier =
                Modifier
                    .testTag(GuideTags.REFRESH_FAILED)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            style = guideText(18.sp, FontWeight.Medium),
            color = LocalGuideColors.current.textSecondary,
        )
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetType

private val PLACEHOLDER_PAD = 10.dp
private val PROGRESS_HEIGHT = 3.dp
private const val PLACEHOLDER_LINES = 3
private const val PLACEHOLDER_SP = 18

/** A jade bar along the foot of a card, as much of it as the viewer has watched. */
@Composable
internal fun Progress(fraction: Float) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(PROGRESS_HEIGHT)
                .background(LocalSetColors.current.jadeProgress)
                .testTag(OnDemandTags.PROGRESS),
        )
    }
}

/** A card with no poster: the Set's raised panel with the title, so an empty frame never reads as broken. */
@Composable
internal fun Placeholder(title: String) {
    val colors = LocalSetColors.current
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.panelRaised)
            .padding(PLACEHOLDER_PAD)
            .testTag(OnDemandTags.PLACEHOLDER),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title,
            style = TextStyle(fontFamily = SetType.Jost, fontWeight = FontWeight.Bold, fontSize = PLACEHOLDER_SP.sp),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = PLACEHOLDER_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

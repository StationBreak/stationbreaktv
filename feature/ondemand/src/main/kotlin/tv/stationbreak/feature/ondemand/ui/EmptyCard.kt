// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.ondemand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetFocusStyle
import tv.stationbreak.core.ui.SetType
import tv.stationbreak.feature.ondemand.R

private val CARD_RADIUS = 9.dp
private val CARD_PAD = 24.dp
private val BUTTON_HEIGHT = 34.dp
private val BUTTON_GAP = 10.dp
private val LINE_GAP = 6.dp

/** The card for a band or genre with nothing in it (Q26): what to try, and a button for each way out of the filter. */
@Composable
internal fun EmptyCard(
    onBands: () -> Unit,
    onGenres: () -> Unit,
) {
    val colors = LocalSetColors.current
    val shape = RoundedCornerShape(CARD_RADIUS)
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.panel, shape)
            .border(1.dp, colors.seam, shape)
            .padding(CARD_PAD)
            .testTag(OnDemandTags.EMPTY),
    ) {
        Text(
            stringResource(R.string.ondemand_nothing_title),
            style = TextStyle(fontFamily = SetType.Jost, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(LINE_GAP))
        Text(
            stringResource(R.string.ondemand_nothing_hint),
            style = TextStyle(fontFamily = SetType.Ui, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(CARD_PAD))
        Row(horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP), verticalAlignment = Alignment.CenterVertically) {
            EmptyButton(stringResource(R.string.ondemand_show_all_bands), onBands)
            EmptyButton(stringResource(R.string.ondemand_show_all_genres), onGenres)
        }
    }
}

@Composable
private fun EmptyButton(
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalSetColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier.height(BUTTON_HEIGHT).width(BUTTON_WIDTH).testTag(OnDemandTags.EMPTY_BUTTON),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(CARD_RADIUS)),
        colors = ClickableSurfaceDefaults.colors(colors.panelRaised, focusedContainerColor = colors.focusFill),
        scale = SetFocusStyle.surfaceScale(),
        border = SetFocusStyle.surfaceBorder(),
    ) {
        Column(Modifier.fillMaxWidth().height(BUTTON_HEIGHT), verticalArrangement = Arrangement.Center) {
            Text(
                label,
                style = TextStyle(fontFamily = SetType.Ui, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = BUTTON_PAD),
            )
        }
    }
}

private val BUTTON_WIDTH = 150.dp
private val BUTTON_PAD = 12.dp

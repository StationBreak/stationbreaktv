// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The stacked wordmark's height on the launch check and the first sync (SPEC 3.9). */
val StackedWordmarkHeight: Dp = 80.dp

/**
 * The outlined stacked wordmark (SPEC 2.2, 3.9), in the ink or cream version that matches the set's night or day
 * colours in force ([LocalSetColors]). It is an outlined vector, so it never depends on a font loading.
 */
@Composable
fun StackedWordmark(modifier: Modifier = Modifier) {
    val day = LocalSetColors.current === SetColors.Day
    val mark = if (day) R.drawable.wordmark_stacked_on_cream else R.drawable.wordmark_stacked_on_ink
    Image(
        painter = painterResource(mark),
        contentDescription = null,
        modifier = modifier.height(StackedWordmarkHeight),
    )
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * The faces of "The set" (SPEC §2.2): Jost for titles and numbers, Plus Jakarta Sans for UI text. Static files at
 * 400 to 800, because Compose font variations need API 26 and minSdk is 25. Both carry OpenType `tnum`: use
 * [TABULAR] as `fontFeatureSettings` on clocks, dial numbers, times, scores and countdowns.
 */
object SetType {
    val Jost =
        FontFamily(
            Font(R.font.jost_400, FontWeight.Normal),
            Font(R.font.jost_500, FontWeight.Medium),
            Font(R.font.jost_600, FontWeight.SemiBold),
            Font(R.font.jost_700, FontWeight.Bold),
            Font(R.font.jost_800, FontWeight.ExtraBold),
        )

    val Ui =
        FontFamily(
            Font(R.font.plus_jakarta_sans_400, FontWeight.Normal),
            Font(R.font.plus_jakarta_sans_500, FontWeight.Medium),
            Font(R.font.plus_jakarta_sans_600, FontWeight.SemiBold),
            Font(R.font.plus_jakarta_sans_700, FontWeight.Bold),
            Font(R.font.plus_jakarta_sans_800, FontWeight.ExtraBold),
        )

    const val TABULAR = "tnum"
}

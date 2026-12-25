// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit

/**
 * Roboto for body text and Archivo Black for headlines, from the APK only (see `core/ui/FONTS.md`). Static cuts,
 * because variable fonts need API 26. Times and channel numbers are in Space Mono ([BroadcastType.Mono]).
 */
internal object GuideType {
    val Proportional =
        FontFamily(
            Font(R.font.roboto_regular, FontWeight.Normal),
            Font(R.font.roboto_medium, FontWeight.Medium),
            Font(R.font.roboto_bold, FontWeight.Bold),
        )

    val Headline = FontFamily(Font(R.font.archivo_black_regular, FontWeight.Normal))
}

/** Programme names, menu labels and prose. Proportional figures. */
fun guideText(
    size: TextUnit,
    weight: FontWeight,
) = TextStyle(
    fontFamily = GuideType.Proportional,
    fontWeight = weight,
    fontSize = size,
    lineHeight = size,
    platformStyle = NoFontPadding,
)

/** Line height of [guideProse]: 1.2 times the size, so a second line does not sit on the first one's descenders. */
const val PROSE_LINE_HEIGHT = 1.2f

/**
 * [guideText] for text that can wrap onto a second line (a notice, a two-line row): the same face, with a 1.2x line
 * height instead of the single-line chrome's tight one. Single-line labels keep [guideText] so their boxes keep their
 * metrics.
 */
fun guideProse(
    size: TextUnit,
    weight: FontWeight,
) = guideText(size, weight).copy(lineHeight = size * PROSE_LINE_HEIGHT)

/**
 * Times, ranges, the clock and channel numbers, in Space Mono, whose figures are all one width. It ships Regular and
 * Bold: a weight up to Medium draws Regular, SemiBold and up draw Bold.
 */
fun guideFigures(
    size: TextUnit,
    weight: FontWeight,
) = guideText(size, weight).copy(fontFamily = BroadcastType.Mono)

/** A headline: Archivo Black, which has the one heavy weight. */
fun guideHeadline(size: TextUnit) = guideProse(size, FontWeight.Normal).copy(fontFamily = GuideType.Headline)

private val NoFontPadding = PlatformTextStyle(includeFontPadding = false)

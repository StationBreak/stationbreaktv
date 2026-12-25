// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

/** The on-air look of the live channel (snow and the cable banner), taken from the app icon art. */
object BroadcastColors {
    val Ground = BrandColors.Grey
    val Ink = BrandColors.Ink
    val Accent = BrandColors.Orange

    /** Quiet text and rules on [Ink]: the station-ID card's corner bug and its countdown bar track. */
    val Muted = BrandColors.Muted
    val Line = BrandColors.Line

    /** The fill of a chip on [Ink] (the station-ID card's channel number). */
    val Panel = BrandColors.Panel

    /** Banner text on [Ink]. */
    val Cream = BrandColors.Cream
}

/**
 * Space Mono for channel numbers and times, and Ranchers for the brand name and Stan's lines ([Voice]); both SIL
 * OFL 1.1.
 */
object BroadcastType {
    val Mono =
        FontFamily(
            Font(R.font.space_mono_regular, FontWeight.Normal),
            Font(R.font.space_mono_bold, FontWeight.Bold),
        )

    /** Ranchers, the brand face: the name "Station Break" in the marks (DESIGN.md, Marks). */
    val Voice = FontFamily(Font(R.font.ranchers_regular, FontWeight.Normal))
}

/**
 * The teletype (DESIGN.md): Space Mono Bold, tracked 0.13em, for flags such as NOW. A font choice only: the colour
 * comes from the caller, which also sets the text in capitals.
 */
fun teletype(size: TextUnit) =
    TextStyle(
        fontFamily = BroadcastType.Mono,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        lineHeight = size,
        letterSpacing = TELETYPE_TRACKING.em,
    )

private const val TELETYPE_TRACKING = 0.13

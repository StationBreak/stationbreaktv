// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import tv.stationbreak.core.ui.BandColors
import tv.stationbreak.core.ui.LocalGuideColors
import tv.stationbreak.core.ui.LocalSetColors
import tv.stationbreak.core.ui.SetColors
import tv.stationbreak.core.ui.setRowFocus

/** How much of a dimmed (unavailable) row's name shows through; its reason line stays at full strength. */
internal const val DIMMED_ALPHA = 0.7f

private const val SECONDARY_LINE_SP = 16
private const val SECONDARY_LINE_HEIGHT_SP = 24

/**
 * The second line under a channel's name (a reason): the theme's secondary size, 14sp, is under the 10-foot minimum,
 * so 16sp on a 24sp line. The colour is [ChannelsPalette.secondary].
 */
@Composable
internal fun channelsSecondaryLine(): TextStyle =
    MaterialTheme.typography.bodyMedium.copy(fontSize = SECONDARY_LINE_SP.sp, lineHeight = SECONDARY_LINE_HEIGHT_SP.sp)

/**
 * A channel screen's row focus: the set's, a 2 dp amber outline, its fill and the lamp bar ([setRowFocus]), over a
 * resting row of white at 2.5% and a seam border. Amber is for focus only; there is no coral ring.
 */
@Composable
internal fun Modifier.channelsFocus(focused: Boolean): Modifier = setRowFocus(focused)

/**
 * The colours of the channel screens, read from the set ([LocalSetColors]): the chassis for the ground, the set's
 * text colours, and the seam for lines. `ChannelsPaletteTest` checks every pair in [pairs] for both looks against WCAG
 * 4.5:1 (the focus outline 3:1), so the screen and the check cannot drift. The number bands' accents are still the
 * host's ([LocalGuideColors]): they are shapes, never text.
 */
internal object ChannelsPalette {
    val ground: Color @Composable get() = LocalSetColors.current.chassis

    /** Titles, names, panel text, choices and picker digits. The screen's default content colour. */
    val text: Color @Composable get() = LocalSetColors.current.textPrimary

    /** Headings, the read-only note, message lines and reasons. */
    val secondary: Color @Composable get() = LocalSetColors.current.textSecondary

    /** The 1 dp line: the rule above a list group's flag, and the properties sheet's identity rule. */
    val sheetLine: Color @Composable get() = LocalSetColors.current.seam

    /** The number bands' accents: the dot of a band flag and the stripe on a row. Shapes, never text. */
    val band: BandColors @Composable get() = LocalGuideColors.current.band

    /** A dimmed row's name: the text at [DIMMED_ALPHA] of its own strength. */
    val dimmed: Color @Composable get() = dimmed(LocalSetColors.current)

    /** [set]'s text at [DIMMED_ALPHA] of its own alpha, as it lands on its chassis. */
    fun dimmed(set: SetColors): Color {
        val faded = set.textPrimary.copy(alpha = set.textPrimary.alpha * DIMMED_ALPHA)
        return faded.compositeOver(set.chassis)
    }

    /** Every text colour of [set] with the background it is drawn on, named for the failure message. */
    fun pairs(set: SetColors): List<Triple<String, Color, Color>> =
        listOf(
            Triple("text on the chassis", set.textPrimary, set.chassis),
            Triple("secondary on the chassis", set.textSecondary, set.chassis),
            Triple("dimmed row on the chassis", dimmed(set), set.chassis),
            Triple("text on the sheet", set.textPrimary, set.sheetBottom),
            Triple("secondary on the sheet", set.textSecondary, set.sheetBottom),
        )
}

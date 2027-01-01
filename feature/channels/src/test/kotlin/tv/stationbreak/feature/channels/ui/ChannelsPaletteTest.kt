// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.stationbreak.core.ui.GuideColors
import tv.stationbreak.core.ui.SetColors

/** Every colour the channel screens draw, against the chassis or sheet it is drawn on, by the WCAG 2.x formula. */
class ChannelsPaletteTest {
    private val looks = listOf("night" to SetColors.Night, "day" to SetColors.Day)

    private fun ratio(
        a: Color,
        b: Color,
    ): Double {
        // Judged on the composite: a text colour may carry an alpha, a ground never does.
        val (hi, lo) = listOf(a.compositeOver(b).luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun everyTextColourReadsOnItsBackgroundInBothLooks() {
        for ((look, set) in looks) {
            ChannelsPalette.pairs(set).forEach { (what, fg, bg) ->
                val r = ratio(fg, bg)
                assertTrue("$what in $look is $r, needs 4.5", r >= 4.5)
            }
        }
    }

    @Test
    fun theAmberFocusShowsOnTheChassisAndOnTheSheetInBothLooks() {
        for ((look, set) in looks) {
            val onChassis = ratio(set.focusAmber, set.chassis)
            val onSheet = ratio(set.focusAmber, set.sheetBottom)
            assertTrue("amber on the chassis in $look is $onChassis, needs 3", onChassis >= 3.0)
            assertTrue("amber on the sheet in $look is $onSheet, needs 3", onSheet >= 3.0)
        }
    }

    // The band stripe and dot are shapes, drawn from the host's panel colours: 3:1 on the chassis in both looks.
    @Test
    fun theBandAccentsShowOnTheChassisInBothLooks() {
        for ((look, set) in looks) {
            val guide = if (set === SetColors.Night) GuideColors.Dark else GuideColors.Light
            val b = guide.panel.band
            val accents = listOf("tots" to b.tots, "kids" to b.kids, "teens" to b.teens, "adults" to b.adults)
            for ((band, color) in accents) {
                val r = ratio(color, set.chassis)
                assertTrue("$band on the $look chassis is $r, needs 3", r >= 3.0)
            }
        }
    }

    @Test
    fun theDimmedRowIsStillDimmerThanTheRest() {
        for ((look, set) in looks) {
            val dimmed = ratio(ChannelsPalette.dimmed(set), set.chassis)
            assertTrue("dimmed row in $look", dimmed < ratio(set.textPrimary, set.chassis))
        }
    }
}

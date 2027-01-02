// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import androidx.compose.ui.unit.sp

/**
 * The 10-foot type scale (#567). Faces: Archivo Black for headlines ([guideHeadline]), Roboto for body text
 * ([guideText]), Space Mono for times and codes ([guideFigures], [teletype]). Nothing is set under [Floor].
 *
 * "The set" redesign (SPEC §2.2) splits the old minimum in two: [Floor] for glanceable labels of three words or fewer
 * and [Min] for sentences. Screens still on the legacy look keep their 16 sp through [LegacyMin] until their own
 * migration PR moves them to the new tokens; then [LegacyMin] is deleted.
 */
object TypeScale {
    /** Glanceable labels of three words or fewer: key caps, time bar, chips, grid titles. Weight 500 or more. */
    val Floor = 12.sp

    /** Sentences and secondary UI: hint labels, info panel text, settings help and values. */
    val Min = 14.sp

    /** A sub-line under a Set row and the small notes of a page (Q25): weight 500 or more. */
    val SubLine = 13.sp

    /** The 16 sp minimum the not-yet-migrated screens were built on. Goes when the last of them moves. */
    val LegacyMin = 16.sp
    val Body = 18.sp
    val Large = 20.sp
    val Title = 24.sp

    /** A full screen's title. */
    val Screen = 40.sp
}

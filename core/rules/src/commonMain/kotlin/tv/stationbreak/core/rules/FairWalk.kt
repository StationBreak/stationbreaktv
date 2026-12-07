// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

/**
 * Format version 7, the fair curated walk (docs/adr/0035-curated-fair-walk-format-7.md). A `curated` channel in a file
 * that says 7 plays the passes of version 6 with another walk: a group's tab is the fraction of its own runs already
 * played, and a group that cannot keep the repeat gap in a pass has a gap it can keep. A file that says 6 keeps the
 * walk of ADR-0034, frozen.
 *
 * Version 7 is a behaviour version, like 5 and 6: it adds no field, `ChannelRules.requiredVersion` never reports it,
 * and `ChannelRules.writeVersion` keeps a file that says 7 at 7. Once [WRITES_FORMAT_7] is true every new rules is
 * written at 7, and a channel at 1 to 6 that passes the move test ([FormatSevenMove]) moves to 7 once.
 */
object FairWalk {
    /** The first format version that plays `curated` passes with the fair walk. */
    const val FORMAT_VERSION: Int = RulesVocabulary.VERSION_7

    /** True once the writer gate has passed: the app writes every new rules at [FORMAT_VERSION]. */
    const val WRITES_FORMAT_7: Boolean = true
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

/**
 * Format version 6, curated passes (docs/adr/0034-curated-passes-format-6.md). A `curated` channel in a file that
 * says 6 plays passes of its pool when the pass is more than 1.5 epochs long; every other mode, and a short pool, lay
 * out as in version 5.
 *
 * Version 6 is a behaviour version, like 5: it knows the fields of version 5, and `ChannelRules.requiredVersion`
 * never reports it. `ChannelRules.writeVersion` keeps a file that says 6 at 6, and nothing in this build writes 6
 * from a lower version.
 */
object CuratedAcrossDays {
    /** The first format version that plays `curated` in passes. */
    const val FORMAT_VERSION: Int = RulesVocabulary.VERSION_6
}

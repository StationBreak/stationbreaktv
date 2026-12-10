// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

/**
 * Format version 6, curated passes (docs/adr/0034-curated-passes-format-6.md). A `curated` channel in a file that
 * says 6 plays passes of its pool when the pass is more than 1.5 epochs long; every other mode, and a short pool, lay
 * out as in version 5.
 *
 * Version 6 is a behaviour version, like 5: it knows the fields of version 5, and `ChannelRules.requiredVersion`
 * never reports it. `ChannelRules.writeVersion` keeps a file that says 6 at 6. [WRITES_FORMAT_6] was true for the
 * release that wrote 6: every new rules (a new channel, a copy, a resolved starter) was written at 6, and a channel
 * that passed the move test was moved to 6 once. Format 7 (ADR-0035) moved every channel on to 7 after that.
 */
object CuratedAcrossDays {
    /** The first format version that plays `curated` in passes. */
    const val FORMAT_VERSION: Int = RulesVocabulary.VERSION_6

    /**
     * True once the writer gate has passed (ADR-0034, Versioning): the app writes every new rules at [FORMAT_VERSION],
     * whatever the ordering mode. By the owner's decision 7 (Android-first, the ADR-0027 exception) this build writes
     * 6 in the same release that reads and lays out 6; the Roku and Vega OS ports must read 6 before their first
     * release.
     */
    const val WRITES_FORMAT_6: Boolean = true
}

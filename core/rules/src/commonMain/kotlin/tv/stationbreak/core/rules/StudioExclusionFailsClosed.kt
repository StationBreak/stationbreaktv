// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

/**
 * Format version 9, a studio exclusion fails closed (docs/rules-format.md, rule 3; #781). In a file that says 9, a
 * `studio` exclusion also matches an episode whose series ID is set but whose series is not in the snapshot, whatever
 * the episode's own studios are, as a `genre` or `tag` exclusion has since version 1: the series' studios cannot be
 * seen, and an exclusion is a promise of what will not air. A file that says 1 to 8 matches such an episode by its own
 * studios only, as before, so no existing lineup changes.
 *
 * Version 9 keeps everything version 8 does and adds no field. `ChannelRules.requiredVersion` never reports 9;
 * `ChannelRules.writeVersion` writes 9 for new rules that have a `studio` exclusion and keeps the version of a file
 * that already says 9. A file that says 1 to 8 keeps its version when it is written back, so it keeps its behaviour.
 */
object StudioExclusionFailsClosed {
    /** The first format version in which a studio exclusion fails closed. */
    const val FORMAT_VERSION: Int = RulesVocabulary.VERSION_9
}

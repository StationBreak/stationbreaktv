// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The move test of ADR-0034 ("What moves"): whether rules that say 1 to 5 may be rewritten to format 6. A pure yes or
 * no, never an exception and never a part of decoding.
 *
 * Both must hold:
 * - (a) `copy(formatVersion = 6)` builds with nothing dropped: no extra is lost to the version 6 vocabulary
 *   (`requireFreeExtras` passes), and
 * - (b) the rules read again at 6 equal the rules as they are, every field except `formatVersion`; a read at 6 that
 *   fails counts as "not equal". So no dormant field (a v1 `filters`, a v2 `pairUpToMinutes`) becomes live, and a move
 *   changes a day in exactly two ways: the spread day end and studio fold 2.
 *
 * A file that fails keeps its version, is shown as it is, and the read, import and save invariant skips it.
 */
object FormatSixMove {
    /** True when [rules] say 1 to 5 and move to 6 with nothing dropped and nothing made live. */
    fun passes(rules: ChannelRules): Boolean {
        val target = CuratedAcrossDays.FORMAT_VERSION
        val at6 = if (rules.formatVersion >= target) null else builtAt(rules, target)
        // (b): the same file text, read as a version 6 file.
        return at6 != null && readAt(rules, target) == at6
    }

    // (a): the rules at [version] with nothing dropped, or null when an extra would be lost to its vocabulary.
    private fun builtAt(
        rules: ChannelRules,
        version: Int,
    ): ChannelRules? =
        try {
            rules.copy(formatVersion = version)
        } catch (_: IllegalArgumentException) {
            null
        }

    // The rules' own text with `formatVersion` changed to [version], read again: null when it does not read in full.
    private fun readAt(
        rules: ChannelRules,
        version: Int,
    ): ChannelRules? {
        val root = Json.parseToJsonElement(RulesWriter.write(rules)) as JsonObject
        val text = JsonObject(root + ("formatVersion" to JsonPrimitive(version))).toString()
        return (RulesReader.read(text) as? RulesResult.Ok)?.rules
    }
}

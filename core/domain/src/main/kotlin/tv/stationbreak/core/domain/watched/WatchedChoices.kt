// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.model.ChannelId

/** What a channel does with titles the viewer has already played (#95). */
enum class WatchedPolicy {
    /** Played titles air like any other. What a channel does until the viewer says otherwise. */
    Include,

    /** Played titles do not air. */
    Skip,

    /** Played titles air only when too few unplayed ones are left to fill the day. */
    PreferUnwatched,
}

/**
 * A viewer's watched policy per channel (#95), an account setting kept beside the lineup file, not in the rules (so no
 * rules format moves and a rules file never holds what anyone watched). A channel with no entry is
 * [WatchedPolicy.Include]. Immutable. Nothing in it is a title or a name.
 *
 * Each entry applies to the days that start at or after its own `fromMs` (the next broadcast-day start when it was
 * made), so the day on air is not built again under it (ADR-0023) and one channel's change never moves another's.
 */
class WatchedChoices private constructor(
    private val entries: Map<ChannelId, Entry>,
) {
    private class Entry(
        val policy: WatchedPolicy,
        val fromMs: Long,
    )

    val isEmpty: Boolean get() = entries.isEmpty()

    /** The policy the viewer chose for [id], whenever it starts: what a settings row shows. */
    fun chosen(id: ChannelId): WatchedPolicy = entries[id]?.policy ?: WatchedPolicy.Include

    /** The policy of [id] on the day that starts at [dayStartMs]. */
    fun policyOf(
        id: ChannelId,
        dayStartMs: Long,
    ): WatchedPolicy = entries[id]?.takeIf { dayStartMs >= it.fromMs }?.policy ?: WatchedPolicy.Include

    /**
     * This with [policy] on [id], from the day start [fromMs]. [WatchedPolicy.Include] takes the entry away at once:
     * going back to what a channel does by default needs no waiting.
     */
    fun with(
        id: ChannelId,
        policy: WatchedPolicy,
        fromMs: Long,
    ): WatchedChoices {
        val next = if (policy == WatchedPolicy.Include) entries - id else entries + (id to Entry(policy, fromMs))
        return WatchedChoices(next)
    }

    /** The choices as text, one line each: a channel's ID, `=`, its policy, `@` and the day start it applies from. */
    fun text(): String =
        entries.entries.sortedBy { it.key.value }.joinToString("\n") {
            "${it.key.value}=${it.value.policy.name}@${it.value.fromMs}"
        }

    override fun equals(other: Any?): Boolean = other is WatchedChoices && other.text() == text()

    override fun hashCode(): Int = text().hashCode()

    // Ids only: it never shows which channel the viewer gave what.
    override fun toString(): String = "WatchedChoices(size=${entries.size})"

    companion object {
        val NONE = WatchedChoices(emptyMap())

        /** The choices [text] holds; a line that does not read is skipped. */
        fun parse(text: String): WatchedChoices {
            val entries = LinkedHashMap<ChannelId, Entry>()
            for (line in text.lines()) {
                val key = line.substringBefore('=', "").trim()
                val entry = entryOf(line.substringAfter('=', ""))
                if (key.isNotEmpty() && entry != null) entries[ChannelId(key)] = entry
            }
            return WatchedChoices(entries)
        }

        // `Policy@fromMs`; null when it does not read or names Include (which is no entry).
        private fun entryOf(text: String): Entry? {
            val policy = WatchedPolicy.entries.firstOrNull { it.name == text.substringBefore('@').trim() }
            val from = text.substringAfter('@', "").trim().toLongOrNull()
            return if (policy == null || policy == WatchedPolicy.Include || from == null) null else Entry(policy, from)
        }
    }
}

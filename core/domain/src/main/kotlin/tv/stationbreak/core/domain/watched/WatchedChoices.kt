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
 * The choices apply to the days that start at or after [fromMs] (the next broadcast-day start when they were made), so
 * the day on air is not built again under them (ADR-0023); earlier days air what they did.
 */
class WatchedChoices private constructor(
    val channels: Map<ChannelId, WatchedPolicy>,
    val fromMs: Long,
) {
    val isEmpty: Boolean get() = channels.isEmpty()

    /** The policy of [id] on the day that starts at [dayStartMs]. */
    fun policyOf(
        id: ChannelId,
        dayStartMs: Long,
    ): WatchedPolicy = channels[id]?.takeIf { dayStartMs >= fromMs } ?: WatchedPolicy.Include

    /** This with [policy] on [id], from the day start [fromMs]; [WatchedPolicy.Include] takes the entry away. */
    fun with(
        id: ChannelId,
        policy: WatchedPolicy,
        fromMs: Long,
    ): WatchedChoices {
        val next = if (policy == WatchedPolicy.Include) channels - id else channels + (id to policy)
        return WatchedChoices(next, fromMs)
    }

    /** The choices as text, one line each (the first is [fromMs], then a channel's ID, `=` and its policy). */
    fun text(): String =
        if (isEmpty) {
            ""
        } else {
            val lines = channels.entries.sortedBy { it.key.value }.map { "${it.key.value}=${it.value.name}" }
            (listOf("$fromMs") + lines).joinToString("\n")
        }

    override fun equals(other: Any?): Boolean {
        if (other !is WatchedChoices) return false
        return other.channels == channels && other.fromMs == fromMs
    }

    override fun hashCode(): Int = 31 * channels.hashCode() + fromMs.hashCode()

    // Ids only: it never shows which channel the viewer gave what.
    override fun toString(): String = "WatchedChoices(size=${channels.size})"

    companion object {
        val NONE = WatchedChoices(emptyMap(), Long.MIN_VALUE)

        /** The choices [text] holds; none for text that does not read, a line that does not read skipped. */
        fun parse(text: String): WatchedChoices {
            val lines = text.lines().filter { it.isNotBlank() }
            val from = lines.firstOrNull()?.trim()?.toLongOrNull() ?: return NONE
            val channels = LinkedHashMap<ChannelId, WatchedPolicy>()
            for (line in lines.drop(1)) {
                val key = line.substringBefore('=', "").trim()
                val policy = WatchedPolicy.entries.firstOrNull { it.name == line.substringAfter('=', "").trim() }
                if (key.isNotEmpty() && policy != null && policy != WatchedPolicy.Include) {
                    channels[ChannelId(key)] = policy
                }
            }
            return WatchedChoices(channels, from)
        }
    }
}

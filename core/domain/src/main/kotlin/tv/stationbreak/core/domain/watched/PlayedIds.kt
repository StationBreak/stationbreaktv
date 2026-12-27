// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.watched

import tv.stationbreak.core.model.CanonicalId

/**
 * The titles the signed-in viewer has played, as the server last listed them (#95): an account's own list, kept beside
 * the lineup file and never in the library cache, because it is the viewer's and not the library's. Immutable. Ids
 * only, never a name.
 */
class PlayedIds private constructor(
    private val ids: Set<CanonicalId>,
) {
    val size: Int get() = ids.size

    operator fun contains(id: CanonicalId): Boolean = id in ids

    /** The ids as text, one per line in order, so the same list is always the same text. */
    fun text(): String = ids.map { it.value }.sorted().joinToString("\n")

    override fun equals(other: Any?): Boolean = other is PlayedIds && other.ids == ids

    override fun hashCode(): Int = ids.hashCode()

    // A count only: the list says what the viewer watched.
    override fun toString(): String = "PlayedIds(size=$size)"

    companion object {
        val NONE = PlayedIds(emptySet())

        /** The list of [ids]. */
        fun of(ids: Collection<CanonicalId>): PlayedIds = if (ids.isEmpty()) NONE else PlayedIds(ids.toSet())

        /** The list [text] holds; none for empty text, a line that is not an ID skipped. */
        fun parse(text: String): PlayedIds =
            of(text.lineSequence().mapNotNull { runCatching { CanonicalId.parse(it.trim()) }.getOrNull() }.toList())
    }
}

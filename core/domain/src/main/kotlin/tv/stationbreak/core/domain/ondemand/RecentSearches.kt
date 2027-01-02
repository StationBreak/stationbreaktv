// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.ondemand

/**
 * The searches the viewer opened a result from in On Demand (Q26), newest first, kept on this TV. The text is what the
 * viewer typed: it is never logged and never leaves the device.
 */
interface RecentSearches {
    /** The kept searches, newest first, at most [RecentSearchList.MAX]; none if nothing is kept or it is unreadable. */
    suspend fun read(): List<String>

    /** Remembers [query] as the newest; a blank one is not kept. A write that fails is dropped. */
    suspend fun add(query: String)
}

/** The rules for the list of recent searches, in one place for every store. */
object RecentSearchList {
    /** The most searches kept. */
    const val MAX = 6

    /** The longest search kept, in characters. */
    const val MAX_LENGTH = 60

    /** [query] as kept: no control characters, whitespace collapsed, cut at [MAX_LENGTH]; blank if nothing is left. */
    fun clean(query: String): String =
        query
            .filterNot { it.isISOControl() }
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(MAX_LENGTH)
            .trim()

    /** [kept] with [query] first (a same search in any case moves up instead of repeating), cut to [MAX]. */
    fun with(
        kept: List<String>,
        query: String,
    ): List<String> {
        val clean = clean(query)
        if (clean.isEmpty()) return kept.take(MAX)
        return (listOf(clean) + kept.filterNot { it.equals(clean, ignoreCase = true) }).take(MAX)
    }
}

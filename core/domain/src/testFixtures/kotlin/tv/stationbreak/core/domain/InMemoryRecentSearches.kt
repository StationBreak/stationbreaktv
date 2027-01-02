// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain

import tv.stationbreak.core.domain.ondemand.RecentSearchList
import tv.stationbreak.core.domain.ondemand.RecentSearches

/** A [RecentSearches] in memory, for tests. */
class InMemoryRecentSearches(
    var kept: List<String> = emptyList(),
) : RecentSearches {
    override suspend fun read(): List<String> = kept

    override suspend fun add(query: String) {
        kept = RecentSearchList.with(kept, query)
    }
}

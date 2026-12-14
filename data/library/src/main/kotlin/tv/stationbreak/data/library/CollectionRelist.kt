// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * How often the cache lists every collection and re-reads every member list (spec 10, Unit 2, ADR-0015): a safety net
 * for change paths the incremental pass cannot see. A device-only tunable, so it lives here in app config and not in
 * the rules, like [HistoryRetention]. The default is the incremental interval; raising it is allowed only after the
 * member-deletion cascade has shipped and its contract test passes (Vimes M5). Seasons are never tombstoned, so that
 * cascade cannot remove a deleted Season member; every collection pass that reads everything therefore also runs the
 * season reconcile (listing the server's season IDs and ending the member rows of those gone), so the interval does
 * not bound how long a deleted season stays in a collection, except while that listing fails or is suspect and is
 * skipped: then only this re-list removes it (Vimes L3, #291).
 */
data class CollectionRelist(
    val interval: Duration = DEFAULT_INTERVAL,
) {
    init {
        require(interval.isPositive()) { "The re-list interval must be positive" }
    }

    companion object {
        /** The default: 6 h, the periodic job's own interval. */
        val DEFAULT_INTERVAL: Duration = 6.hours
    }
}

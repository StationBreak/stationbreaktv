// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.domain.AccountCache
import tv.stationbreak.core.domain.LibraryAccount

/**
 * The days the app's schedule source holds in memory as an [AccountCache], for the session repository (#1416): a
 * sign-out drops what is held of the account's days ([BuiltInScheduleSource.forget]), as the lineup's delete does, and
 * leaves the lineup itself alone. Signing in needs nothing from it. The source is [held] once it is made; until then
 * nothing is held in memory and a forget has nothing to drop, so telling this never makes the source (or what it
 * reads). Its `forget` does not throw.
 */
class InMemoryDays : AccountCache {
    @Volatile private var source: BuiltInScheduleSource? = null

    /** Called with the source once it is made. */
    fun held(source: BuiltInScheduleSource) {
        this.source = source
    }

    override suspend fun useAccount(account: LibraryAccount) = Unit

    override suspend fun forget(account: LibraryAccount) {
        source?.forget(account)
    }
}

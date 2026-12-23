// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import android.app.Application

/** The Play closed beta has no store to start (#1457): nothing is built, registered or asked until Play Billing (#1458). */
@Suppress("UNUSED_PARAMETER")
internal object StoreStartup {
    fun start(app: Application) = Unit
}

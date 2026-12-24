// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import android.app.Application

/**
 * The Play closed beta has no store to start (#1457): nothing is built or asked until Play Billing (#1458). Not shared
 * with the github flavor's no-op: this one becomes the Billing startup in #1458, and a source set shared by two
 * flavors would need a custom source directory for one empty function.
 */
@Suppress("UNUSED_PARAMETER")
internal object StoreStartup {
    fun start(app: Application) = Unit
}

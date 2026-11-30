// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import android.app.Application

/** The GitHub flavor has no store to start (#99, #1218): nothing is built, registered or asked. */
@Suppress("UNUSED_PARAMETER")
internal object StoreStartup {
    fun start(app: Application) = Unit
}

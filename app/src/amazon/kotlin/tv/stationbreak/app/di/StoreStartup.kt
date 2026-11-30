// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import android.app.Application
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.store.StoreEntitlement

/**
 * What the app does for the store at the top of `Application.onCreate`, before any Activity exists (#1218). The
 * Appstore SDK subscribes to Activity lifecycle events when its listener is registered, and a purchase needs an
 * Activity it has seen resume: registered later (the store used to be built lazily, from a background coroutine), a
 * first Buy on a cold start opened no dialog and never got a reply. Amazon's guide registers in the main Activity's
 * `onCreate` on the main thread; this is earlier and on the same thread. With Pro not on sale the store is
 * [ClosedStore] and nothing happens.
 */
internal object StoreStartup {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface StoreEntryPoint {
        fun store(): StoreEntitlement
    }

    /** Registers the SDK's listener now, on the calling (main) thread. */
    fun start(app: Application) {
        bindNow(EntryPointAccessors.fromApplication(app, StoreEntryPoint::class.java).store())
    }

    /** Registers [store] if it is the Appstore one; the closed store has nothing to register. */
    internal fun bindNow(store: StoreEntitlement) {
        (store as? AmazonStore)?.bind()
    }
}

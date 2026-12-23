// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import tv.stationbreak.core.domain.store.ClosedStore
import tv.stationbreak.core.domain.store.ProOffer
import tv.stationbreak.core.domain.store.StoreEntitlement
import javax.inject.Singleton

/**
 * The Google Play closed beta (#1457) is the plain free app with Pro hidden: the store is never available, so no
 * Pro row, note or purchase screen shows. Play Billing replaces [ClosedStore] in #1458; until then this flavor has no
 * billing code and no Play dependency.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object StoreModule {
    @Provides
    @Singleton
    fun storeEntitlement(): StoreEntitlement = ClosedStore

    /** A store offer, not [ProOffer.Support]: Settings hides the Pro row while the store is unavailable. */
    @Provides
    fun proOffer(): ProOffer = ProOffer.Store
}

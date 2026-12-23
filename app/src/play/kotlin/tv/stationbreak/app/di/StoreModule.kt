// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tv.stationbreak.core.domain.store.ProOffer
import tv.stationbreak.core.domain.store.PurchaseOutcome
import tv.stationbreak.core.domain.store.RestoreOutcome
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

// One stand-in per flavor on purpose: each flavor's store is replaced by its own adapter (Play Billing in #1458).
private object ClosedStore : StoreEntitlement {
    override val verified: StateFlow<Boolean?> = MutableStateFlow(false)

    override suspend fun purchase(): PurchaseOutcome = PurchaseOutcome.Failed

    // Nothing Pro-facing shows until a real adapter reports true.
    override val available: StateFlow<Boolean> = MutableStateFlow(false)

    override val price: StateFlow<String?> = MutableStateFlow(null)

    override suspend fun restore(): RestoreOutcome = RestoreOutcome.Failed
}

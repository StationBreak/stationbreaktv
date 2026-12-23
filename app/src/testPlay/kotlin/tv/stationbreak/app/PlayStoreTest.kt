// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.app.di.StoreModule
import tv.stationbreak.core.domain.store.ProOffer
import tv.stationbreak.core.domain.store.PurchaseOutcome
import tv.stationbreak.core.domain.store.RestoreOutcome

/** #1457: the Play closed beta binds a store that is never available and a Store offer, so Pro stays hidden. */
class PlayStoreTest {
    @Test
    fun theOfferIsTheStoreOneSoSettingsHidesTheProRow() {
        assertEquals(ProOffer.Store, StoreModule.proOffer())
    }

    @Test
    fun theStoreHereIsNeverAvailableAndSellsNothing() =
        runTest {
            val store = StoreModule.storeEntitlement()
            assertEquals(false, store.verified.value)
            assertEquals("no Pro is shown while the store is unavailable", false, store.available.value)
            assertNull(store.price.value)
            assertEquals(PurchaseOutcome.Failed, store.purchase())
            assertEquals(RestoreOutcome.Failed, store.restore())
        }
}

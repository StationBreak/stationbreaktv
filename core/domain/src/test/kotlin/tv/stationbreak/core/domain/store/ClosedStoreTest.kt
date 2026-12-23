// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.store

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClosedStoreTest {
    @Test
    fun `it owns nothing, is never available and has no price`() {
        assertEquals(false, ClosedStore.verified.value)
        assertEquals(false, ClosedStore.available.value)
        assertNull(ClosedStore.price.value)
    }

    @Test
    fun `a purchase or a restore fails`() =
        runTest {
            assertEquals(PurchaseOutcome.Failed, ClosedStore.purchase())
            assertEquals(RestoreOutcome.Failed, ClosedStore.restore())
        }
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.store

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The store of a build that has no working store: nothing owned, `available` false (so nothing Pro-facing shows), and a
 * purchase or restore that fails. The one copy for every flavor that ships without a store adapter: the GitHub build,
 * the Play closed beta (#1457) and the Amazon release while Pro is not on sale.
 */
object ClosedStore : StoreEntitlement {
    override val verified: StateFlow<Boolean?> = MutableStateFlow(false)

    override val available: StateFlow<Boolean> = MutableStateFlow(false)

    override val price: StateFlow<String?> = MutableStateFlow(null)

    override suspend fun purchase(): PurchaseOutcome = PurchaseOutcome.Failed

    override suspend fun restore(): RestoreOutcome = RestoreOutcome.Failed
}

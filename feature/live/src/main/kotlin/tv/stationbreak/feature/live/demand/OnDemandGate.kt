// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.demand

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import tv.stationbreak.core.domain.hours.AudienceLevel
import tv.stationbreak.core.model.ItemId

/** Whether [item] may play in On Demand now: null, or why not. Pro is checked by [OnDemand] itself. */
fun interface OnDemandGate {
    suspend fun check(item: ItemId): Refusal?
}

/**
 * The Family Mode rule of #301: nothing starts while the effective audience ([audience], ADR-0033) is anything but
 * [AudienceLevel.Adult], that is while the Kids lock or a parent's period applies. An unlocked PIN gives Adult
 * again. A title's own rating and the household's hide list are for the list that offers titles (#1920).
 */
class AudienceGate(
    private val audience: Flow<AudienceLevel>,
) : OnDemandGate {
    override suspend fun check(item: ItemId): Refusal? {
        val level = audience.first()
        return Refusal.NotAllowed.takeIf { level != AudienceLevel.Adult }
    }
}

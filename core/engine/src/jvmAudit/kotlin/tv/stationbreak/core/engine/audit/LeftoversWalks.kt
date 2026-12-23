// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.audit

import tv.stationbreak.core.engine.PoolPolicy
import tv.stationbreak.core.engine.lineup.ChannelCeilings
import tv.stationbreak.core.engine.lineup.ChannelSource
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.engine.lineup.KidStatus
import tv.stationbreak.core.engine.lineup.LeftoversStep
import tv.stationbreak.core.engine.lineup.LeftoversWalk
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.startsAfter
import tv.stationbreak.core.model.CanonicalId

/**
 * The leftovers channels of [planned] as the day build walks them (`LineupDays.leftoversWalk`): ceilinged first, then
 * by number and ID, off the shelf; one that starts on a later day claims nothing and is no step; a hidden one is a step
 * that does not air. [withheld] is what no leftovers channel may air. [policyOverride] is [HouseholdViews]'.
 */
internal fun leftoversWalkOf(
    planned: PlannedLineup,
    withheld: Set<CanonicalId>,
    policyOverride: ((LineupChannel) -> PoolPolicy?)? = null,
): LeftoversWalk {
    val day = planned.day
    val steps =
        claimOrderOf(planned)
            .filterNot { it.state == ChannelState.On && it.startsAfter(day) }
            .map {
                val policy = policyOverride?.invoke(it) ?: KidStatus.policyOf(it, planned.lineup, day)
                LeftoversStep(policy, ChannelCeilings.of(it, planned.catalog), it.state == ChannelState.On)
            }
    return LeftoversWalk(steps, withheld)
}

/** The leftovers channels of [planned] that claim, in claim order: ceilinged first, then by number and ID. */
internal fun claimOrderOf(planned: PlannedLineup): List<LineupChannel> {
    val ceilinged = { c: LineupChannel -> ChannelCeilings.of(c, planned.catalog) == null }
    val order = compareBy<LineupChannel>(ceilinged).thenBy { it.number }.thenBy { it.id.value }
    return planned.lineup.channels
        .filter { it.source is ChannelSource.Leftovers && it.state != ChannelState.Shelf }
        .sortedWith(order)
}

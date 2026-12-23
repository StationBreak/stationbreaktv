// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.ScheduleItem

/**
 * What the household's [list] takes out of the rest of today (#1611): a title it hides, by the title's own ID or its
 * series'. A title the list does not name is never taken out, whatever a channel would say of it now: that is what
 * keeps the rest of the day as it was.
 */
internal class Removal(
    private val list: HouseholdOverrideList,
) {
    val isEmpty: Boolean get() = list.isEmpty

    /** Whether [item], of [series], leaves today's schedule. */
    fun removes(
        item: CanonicalId,
        series: CanonicalId?,
    ): Boolean = touching(item, series).any { it.hides }

    /** The items of [pool] no fill may pick: those the list takes out. */
    fun barred(pool: List<ScheduleItem>): Set<CanonicalId> =
        if (isEmpty) {
            emptySet()
        } else {
            pool.filter { removes(it.id, it.seriesId) }.mapTo(HashSet()) { it.id }
        }

    // The rows of the list on [item] itself and on its series.
    private fun touching(
        item: CanonicalId,
        series: CanonicalId?,
    ) = listOfNotNull(list.overrides[item], series?.let(list.overrides::get))

    companion object {
        /** Nothing is taken out: a household with no list. */
        val NONE = Removal(HouseholdOverrideList.EMPTY)
    }
}

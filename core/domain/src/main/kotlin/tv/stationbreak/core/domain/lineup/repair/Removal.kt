// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.lineup.HouseholdOverrideList
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.TitleOverride
import tv.stationbreak.core.model.schedule.ScheduleItem

/**
 * What the household's [list] takes out of the rest of today (#1611), by the title's own ID or its series':
 * - a title it hides, from every channel;
 * - a title it moves or marks explicit, from the channels whose rules keep it out now ([now], which reads the library
 *   through the list). Where the rules still let it in it stays, wherever the curation would home it from tomorrow; and
 *   a placement the engine ignores (its hard limit) takes nothing out. With no playable libraries this is not known,
 *   and nothing is taken out for a placement.
 *
 * A title the list does not name is never taken out, whatever a channel would say of it now: that is what keeps the
 * rest of the day as it was.
 */
internal class Removal(
    private val list: HouseholdOverrideList,
    private val now: AdmittedNow?,
) {
    val isEmpty: Boolean get() = list.isEmpty

    /** Whether the list names [item], by its own ID or its series': a title a rebuild of the rest of today judges. */
    fun names(item: ScheduleItem): Boolean = touching(item.id, item.seriesId).isNotEmpty()

    /** Whether [item], of [series], leaves [channel]'s schedule today. */
    suspend fun removes(
        channel: ChannelId,
        item: CanonicalId,
        series: CanonicalId?,
    ): Boolean {
        val touching = touching(item, series)
        return touching.any { it.hides } || (touching.isNotEmpty() && now?.allowed()?.refuses(channel, item) == true)
    }

    /**
     * The items of [pool] no fill of [channel] may pick: those hidden, and those moved or marked that its rules are not
     * known to let in.
     */
    suspend fun barred(
        channel: ChannelId,
        pool: List<ScheduleItem>,
    ): Set<CanonicalId> {
        if (isEmpty) return emptySet()
        val out = HashSet<CanonicalId>()
        for (item in pool) {
            val touching = touching(item.id, item.seriesId)
            if (touching.isEmpty()) continue
            if (touching.any { it.hides } || now?.allowed()?.allows(channel, item.id) != true) out += item.id
        }
        return out
    }

    // The rows of the list on [item] itself and on its series.
    private fun touching(
        item: CanonicalId,
        series: CanonicalId?,
    ): List<TitleOverride> = listOfNotNull(list.overrides[item], series?.let(list.overrides::get))

    companion object {
        /** Nothing is taken out: a household with no list. */
        val NONE = Removal(HouseholdOverrideList.EMPTY, null)
    }
}

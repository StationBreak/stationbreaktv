// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.schedule.ScheduleItem
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.time.Instant

/** A show or film the On Demand list offers ([id] is the show's or the film's own), newest [addedAtMs] first. */
data class OnDemandTitle(
    val id: CanonicalId,
    val kind: ScheduleItemKind,
    val addedAtMs: Long,
    val year: Int?,
)

/** A channel's titles for the On Demand list, in the order the list shows them. */
data class OnDemandChannel(
    val id: ChannelId,
    val number: Int,
    val name: String,
    val recipeKey: String?,
    val titles: List<OnDemandTitle>,
)

/** What the On Demand area lists (ADR-0041): the channels in dial order, and every title once, newest first. */
data class OnDemandCatalog(
    val channels: List<OnDemandChannel>,
    val recentlyAdded: List<OnDemandTitle>,
)

/** Reads the On Demand list for the signed-in account; main-safe; null while nobody is signed in. */
interface OnDemandCatalogReader {
    /** The list at [at], with only the titles [allowed] (the one place the audience and hide rules apply). */
    suspend fun read(
        at: Instant,
        allowed: (CanonicalId) -> Boolean,
    ): OnDemandCatalog?
}

/** The rule for a channel's On Demand titles (ADR-0041), kept in one place. */
object OnDemandTitles {
    /**
     * The titles of [pool]: a show once (its episodes' newest creation time) and a film once, newest first then by
     * id, keeping only those [allowed].
     */
    fun of(
        pool: List<ScheduleItem>,
        allowed: (CanonicalId) -> Boolean,
    ): List<OnDemandTitle> =
        pool
            .groupBy { it.groupId }
            .filterKeys(allowed)
            .map { (id, items) ->
                val first = items.first()
                OnDemandTitle(
                    id,
                    if (first.seriesId == null) first.kind else ScheduleItemKind.Episode,
                    items.maxOf { it.createdAtMs },
                    items.firstNotNullOfOrNull { it.productionYear },
                )
            }.sortedWith(compareByDescending<OnDemandTitle> { it.addedAtMs }.thenBy { it.id.value })

    /** Every title of [channels] once, newest first: the Recently added row. */
    fun recentlyAdded(channels: List<OnDemandChannel>): List<OnDemandTitle> =
        channels
            .flatMap { it.titles }
            .distinctBy { it.id }
            .sortedWith(compareByDescending<OnDemandTitle> { it.addedAtMs }.thenBy { it.id.value })
}

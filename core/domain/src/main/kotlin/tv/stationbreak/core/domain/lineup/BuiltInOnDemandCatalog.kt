// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.model.CanonicalId
import kotlin.time.Instant

/**
 * The [OnDemandCatalogReader] built into the app (ADR-0041): each switched-on, visible channel's day pool as titles, in
 * dial order. It reads the days [source] already holds and writes nothing. A channel with no allowed title is left out.
 */
class BuiltInOnDemandCatalog(
    private val source: BuiltInScheduleSource,
    private val library: LibraryRepository,
    private val dispatcher: CoroutineDispatcher,
) : OnDemandCatalogReader {
    override suspend fun read(
        at: Instant,
        allowed: (CanonicalId) -> Boolean,
    ): OnDemandCatalog? =
        withContext(dispatcher) {
            val account = library.activeAccount().first() ?: return@withContext null
            val atMs = at.toEpochMilliseconds()
            val channels =
                source
                    .chosenDays(account, at)
                    .second
                    .filter { it.hiddenAt(atMs) == null }
                    .filter { it.channel.number != null }
                    .sortedBy { it.channel.number }
                    .map { day ->
                        OnDemandChannel(
                            day.channel.id,
                            checkNotNull(day.channel.number),
                            day.name,
                            day.channel.source.recipeKey(),
                            OnDemandTitles.of(day.pool, allowed),
                        )
                    }.filter { it.titles.isNotEmpty() }
            OnDemandCatalog(channels, OnDemandTitles.recentlyAdded(channels))
        }
}

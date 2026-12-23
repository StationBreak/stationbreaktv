// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.Admitted
import tv.stationbreak.core.domain.lineup.LineupDays
import tv.stationbreak.core.domain.lineup.Revisioned
import tv.stationbreak.core.domain.lineup.snapshotsOf
import tv.stationbreak.core.model.ItemId

/**
 * What the channels of [held]'s lineup admit of the [playable] libraries now, for one check of today at [atMs]
 * (ADR-0025): the snapshots are read once per cut-off, on first use, and shared by the lost blocks' fixes and the
 * household's. With no [playable] libraries (the selection is gone) nothing is read and nothing is known.
 */
@Suppress("LongParameterList") // The reads it makes, then whose, from which libraries, and when.
internal class AdmittedNow(
    private val days: LineupDays,
    private val library: LibraryRepository,
    private val account: LibraryAccount,
    private val held: Revisioned,
    private val playable: Set<ItemId>?,
    private val atMs: Long,
) {
    private var admitted: Admitted? = null

    /** What each channel admits now; null with no playable libraries. */
    suspend fun get(): Admitted? = admitted ?: playable?.let { read(it) }?.also { admitted = it }

    private suspend fun read(libraries: Set<ItemId>): Admitted {
        val scheduled = days.scheduled(held.lineup, atMs, held.meta.extrasFromMs, held.moveMarkerMs)
        val (plain, filtered) = snapshotsOf(library, account, libraries, scheduled.map { it.cut }.distinct())
        return days.admitted(held.lineup, scheduled, plain, filtered, libraries)
    }
}

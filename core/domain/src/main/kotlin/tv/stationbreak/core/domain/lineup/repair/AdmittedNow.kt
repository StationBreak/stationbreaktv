// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.LibraryRepository
import tv.stationbreak.core.domain.lineup.Admitted
import tv.stationbreak.core.domain.lineup.Allowed
import tv.stationbreak.core.domain.lineup.LineupDays
import tv.stationbreak.core.domain.lineup.Revisioned
import tv.stationbreak.core.domain.lineup.Scheduled
import tv.stationbreak.core.domain.lineup.snapshotsOf
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.RuleSnapshot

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
    // The snapshots of the days on air, once read.
    private class Read(
        val libraries: Set<ItemId>,
        val scheduled: List<Scheduled>,
        val plain: Map<Long, RuleSnapshot>,
        val filtered: Map<Long, RuleSnapshot>,
    )

    private var read: Read? = null
    private var admitted: Admitted? = null
    private var allowed: Allowed? = null

    /** What each channel admits now; null with no playable libraries. */
    suspend fun admitted(): Admitted? =
        admitted ?: snapshots()
            ?.let { days.admitted(held.lineup, it.scheduled, it.plain, it.filtered, it.libraries) }
            ?.also { admitted = it }

    /** What each channel's rules let it air now; null with no playable libraries. */
    suspend fun allowed(): Allowed? =
        allowed ?: snapshots()
            ?.let { days.allowed(held.lineup, it.scheduled, it.plain, it.filtered) }
            ?.also { allowed = it }

    private suspend fun snapshots(): Read? {
        val libraries = playable
        if (libraries == null || read != null) return read
        val scheduled =
            days.scheduled(held.lineup, atMs, held.meta.extrasFromMs, held.moveMarkerMs, held.fillers, held.watched)
        val (plain, filtered) = snapshotsOf(library, account, libraries, scheduled.map { it.cut }.distinct())
        return Read(libraries, scheduled, plain, filtered).also { read = it }
    }
}

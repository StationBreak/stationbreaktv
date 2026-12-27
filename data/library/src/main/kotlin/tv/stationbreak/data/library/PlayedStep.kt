// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.watched.PlayedIds
import tv.stationbreak.core.domain.watched.PlayedSink
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.Session

/**
 * The played-list step of a stay-current run (#95): for an account with a watched policy ([PlayedSink.wantsPlayed]),
 * lists the titles the viewer played in each chosen library the server lists, and keeps them. Any page that fails
 * leaves the last list as it was, never a part of one, so a failed read cannot turn into a wrong skip. Plex is left out
 * until its filter is checked on a real server. Reports names only, never an ID.
 */
internal class PlayedStep(
    private val server: MediaServer,
    private val sink: PlayedSink,
    private val report: (String) -> Unit,
) {
    /** Runs the step; false when it did not store a list. */
    @Suppress("ReturnCount") // Each early return is a reason the step did not run or did not finish.
    suspend fun step(
        session: Session,
        account: LibraryAccount,
        playing: Set<ItemId>,
        listed: ServerResult<List<Library>>?,
    ): Boolean {
        val libraries = (listed as? ServerResult.Success)?.value?.filter { it.id in playing }
        val skipped =
            when {
                session.server.kind == ServerKind.Plex -> "Plex"
                libraries == null -> "NoListing"
                !sink.wantsPlayed(account) -> "NoPolicy"
                else -> null
            }
        if (skipped != null || libraries == null) {
            report("PlayedSkipped reason=${skipped ?: "NoListing"}")
            return false
        }
        val ids = ArrayList<CanonicalId>()
        for (library in libraries) {
            if (!read(session, library, ids)) {
                report("PlayedFailed")
                return false
            }
        }
        report("PlayedRead count=${ids.size}")
        return sink.setPlayed(account, PlayedIds.of(ids))
    }

    private suspend fun read(
        session: Session,
        library: Library,
        into: MutableList<CanonicalId>,
    ): Boolean {
        var start = 0
        // The total count comes with the first page only.
        var total: Int? = null
        while (true) {
            val read = server.playedItemIds(session, library, start, MediaServer.MAX_PAGE_SIZE)
            val page = (read as? ServerResult.Success)?.value ?: return false
            if (start == 0) total = page.totalCount
            into += page.ids.mapNotNull { CanonicalId.parseOrNull(it.value) }
            start += page.ids.size
            if (page.ids.isEmpty() || start >= (total ?: Int.MAX_VALUE)) return true
        }
    }
}

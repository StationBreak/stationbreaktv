// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

// The pure plans of the series history (spec 10): they read and write nothing; [SeriesDao] holds the SQL.

/**
 * What a page does to its series, worked out by [planSeriesPage] and written by the caller (see [PagePlan]).
 */
internal class SeriesPlan(
    val toInsert: List<SeriesEntity>,
    val toUpdate: List<SeriesEntity>,
    val versions: List<SeriesVersionEntity>,
    val unchanged: Int,
)

/** What [planSeriesRevival] works out: the [versions] to keep, and the [revived] rows to write back. */
internal class SeriesRevival(
    val versions: List<SeriesVersionEntity>,
    val revived: List<SeriesEntity>,
)

/**
 * Works out what writing [incoming] over the rows the database holds ([existing]) does. The change test compares
 * the rating, the ordered genres, tags and studios, the tombstone, the name (spec 23, D8) and the provider ids, and
 * nothing else: not the library (Vimes L2). A series listed in two ticked libraries keeps one row whose library
 * flips with each
 * write, by an unversioned update (Vimes L-1; items behave so too). A row that clears a tombstone is a change by
 * the last of those. The stamp of a changed row is `max(nowMs, old.seenFromMs + 1)`. This reads and writes nothing.
 */
internal fun planSeriesPage(
    incoming: Map<String, SeriesEntity>,
    existing: Map<String, SeriesEntity>,
    nowMs: Long,
): SeriesPlan {
    val toInsert = mutableListOf<SeriesEntity>()
    val toUpdate = mutableListOf<SeriesEntity>()
    val versions = mutableListOf<SeriesVersionEntity>()
    var unchanged = 0
    for ((id, answer) in incoming) {
        val old = existing[id]
        if (old == null) {
            toInsert += answer.copy(seenFromMs = nowMs, firstSeenMs = nowMs)
            continue
        }
        val row = answer.copy(providerIds = idsToKeep(old, answer))
        val kept = row.copy(seenFromMs = old.seenFromMs, firstSeenMs = old.firstSeenMs)
        when {
            !old.sameVersionedFields(row) -> {
                val stamp = nextStamp(old.seenFromMs, nowMs)
                versions += old.toVersion(stamp)
                toUpdate += row.copy(seenFromMs = stamp, firstSeenMs = old.firstSeenMs)
            }

            // Only the library differs: stored, but it is no new version.
            old != kept -> {
                toUpdate += kept
            }

            else -> {
                unchanged++
            }
        }
    }
    return SeriesPlan(toInsert, toUpdate, versions, unchanged)
}

// An answer with none of the ids the engine reads, for a series that has some, is taken as a glitch (the client
// reads an odd answer as no ids): the old ids stay, with no version. A stale id can only keep a listed series in
// family, the safe direction. A change from one set of engine ids to another still wins.
private fun idsToKeep(
    old: SeriesEntity,
    answer: SeriesEntity,
): String =
    if (ProviderIdsCodec.engineProjection(answer.providerIds).isEmpty() &&
        ProviderIdsCodec.engineProjection(old.providerIds).isNotEmpty()
    ) {
        old.providerIds
    } else {
        answer.providerIds
    }

/**
 * Works out the revival of the tombstoned [rows] at [nowMs]: each is copied as a version first, ending at the new
 * stamp, so a day built from before the revival still sees the deletion. This reads and writes nothing.
 */
internal fun planSeriesRevival(
    rows: List<SeriesEntity>,
    nowMs: Long,
): SeriesRevival {
    val stamps = rows.associate { it.seriesId to nextStamp(it.seenFromMs, nowMs) }
    val versions = rows.map { it.toVersion(stamps.getValue(it.seriesId)) }
    val revived = rows.map { it.copy(deletedAtMs = null, seenFromMs = stamps.getValue(it.seriesId)) }
    return SeriesRevival(versions, revived)
}

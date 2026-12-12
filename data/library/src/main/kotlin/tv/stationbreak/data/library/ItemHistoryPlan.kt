// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.library

// The pure plans of the item history (spec 09): they read and write nothing; [ItemHistoryDao] holds the SQL.

/**
 * What a page does to its items, worked out by [planItemPage] and written by the caller: [toInsert] are new,
 * [toUpdate] differ from the row held, [versions] are the old rows kept for the updates that changed a field the
 * scheduler reads, and [unchanged] were left alone.
 */
internal class PagePlan(
    val toInsert: List<ItemEntity>,
    val toUpdate: List<ItemEntity>,
    val versions: List<ItemVersionEntity>,
    val unchanged: Int,
)

/** What [planItemRevival] works out: the [versions] to keep, and the [revived] rows to write back. */
internal class RevivalPlan(
    val versions: List<ItemVersionEntity>,
    val revived: List<ItemEntity>,
)

/** What [planItemMove] works out: the [versions] to keep, and the [moved] rows to write back. */
internal class MovePlan(
    val versions: List<ItemVersionEntity>,
    val moved: List<ItemEntity>,
)

/**
 * Works out what writing [items] over the rows the database holds ([existing], with their [old] genres, tags and
 * studios) does. The caller reads the old lists inside its transaction and before they are deleted, so a version
 * can hold them and an edit to one list alone is seen as a change (Vimes H3; studios since spec 18). A row that
 * clears a tombstone is a change too, even when no field differs (Vimes H2). This reads and writes nothing.
 */
internal fun planItemPage(
    items: Map<String, ItemRows>,
    existing: Map<String, ItemEntity>,
    old: SideNames,
    nowMs: Long,
): PagePlan {
    val toInsert = mutableListOf<ItemEntity>()
    val toUpdate = mutableListOf<ItemEntity>()
    val versions = mutableListOf<ItemVersionEntity>()
    var unchanged = 0
    for ((id, rows) in items) {
        val held = existing[id]
        if (held == null) {
            toInsert += rows.item.copy(seenFromMs = nowMs, firstSeenMs = nowMs)
            continue
        }
        val genres = old.genres[id].orEmpty()
        val tags = old.tags[id].orEmpty()
        val studios = old.studios[id].orEmpty()
        val changed =
            !held.sameScheduleFields(rows.item) ||
                genres != rows.genres.map { it.name } ||
                tags != rows.tags.map { it.name } ||
                studios != rows.studios.map { it.name }
        val revived = held.deletedAtMs != null && rows.item.deletedAtMs == null
        val kept = rows.item.copy(seenFromMs = held.seenFromMs, firstSeenMs = held.firstSeenMs)
        when {
            changed || revived -> {
                val stamp = nextStamp(held, nowMs)
                versions += held.toVersion(stamp, genres, tags, studios)
                toUpdate += rows.item.copy(seenFromMs = stamp, firstSeenMs = held.firstSeenMs)
            }

            // Only the parent (or another unversioned field) differs: stored, but it is no new version.
            held != kept -> {
                toUpdate += kept
            }

            else -> {
                unchanged++
            }
        }
    }
    return PagePlan(toInsert, toUpdate, versions, unchanged)
}

/**
 * Works out the revival of the tombstoned [rows] at [nowMs]. Each is copied as a version first, ending at the new
 * stamp (Vimes H2), so a day built from before the revival still sees the deletion. This reads and writes nothing.
 */
internal fun planItemRevival(
    rows: List<ItemEntity>,
    names: SideNames,
    nowMs: Long,
): RevivalPlan {
    val stamps = rows.associate { it.itemId to nextStamp(it, nowMs) }
    val versions =
        rows.map {
            val id = it.itemId
            val genres = names.genres[id].orEmpty()
            val tags = names.tags[id].orEmpty()
            val studios = names.studios[id].orEmpty()
            it.toVersion(stamps.getValue(id), genres, tags, studios)
        }
    return RevivalPlan(versions, rows.map { it.copy(deletedAtMs = null, seenFromMs = stamps.getValue(it.itemId)) })
}

/**
 * Works out the move of [rows] to the libraries [to] names (spec 26, schema 11) at [nowMs], live or tombstoned
 * alike: each is copied as a version first, with its genres, tags and studios ([names]), ending at the new stamp,
 * so a day built from before the move still finds it in its old library. This reads and writes nothing.
 */
internal fun planItemMove(
    rows: List<ItemEntity>,
    to: Map<String, String>,
    names: SideNames,
    nowMs: Long,
): MovePlan {
    val versions = ArrayList<ItemVersionEntity>(rows.size)
    val moved = ArrayList<ItemEntity>(rows.size)
    for (row in rows) {
        val target = to[row.itemId] ?: continue
        val id = row.itemId
        val stamp = nextStamp(row, nowMs)
        val genres = names.genres[id].orEmpty()
        val tags = names.tags[id].orEmpty()
        val studios = names.studios[id].orEmpty()
        versions += row.toVersion(stamp, genres, tags, studios)
        moved += row.copy(libraryId = target, seenFromMs = stamp)
    }
    return MovePlan(versions, moved)
}

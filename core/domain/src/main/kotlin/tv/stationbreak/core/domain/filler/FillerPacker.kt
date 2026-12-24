// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.engine.lineup.Band
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ordering.fnv1a64
import tv.stationbreak.core.model.ordering.splitmix64

/** One filler candidate: its [runtimeMs] and the [tier] the caller worked out for it (ADR-0028). */
internal data class FillerItem(
    val id: CanonicalId,
    val runtimeMs: Long,
    val tier: RatingTier,
)

/** One filler item aired in `[startMs, endMs)`. */
internal data class FillerPiece(
    val id: CanonicalId,
    val startMs: Long,
    val endMs: Long,
)

/**
 * A packed gap: the [pieces] laid end to end from the gap's start, and the [slate] for what is left, or null when the
 * pieces end exactly at the gap's end.
 */
internal data class PackedGap(
    val pieces: List<FillerPiece>,
    val slate: LongRange?,
)

/**
 * Deterministic filler packing (ADR-0037, proposed; #91). Pure and wired to nothing: no lineup reads it yet.
 *
 * Every choice comes from the channel's rules `seed`: `base = splitmix64(seed + slotStartMs)` and
 * `key(item) = splitmix64(base xor fnv1a64(id))`. Eligible items sorted by key ascending (unsigned), ties by id, are
 * the walk order; the order of the pool never matters.
 */
internal object FillerPacker {
    // The engine's own band ranges, so no copy of 34, 67 or 100 lives here.
    private val familyFrom = Band.Family.numbers.first
    private val teenFrom = Band.Teen.numbers.first
    private val adultFrom = Band.General.numbers.first

    /**
     * Whether a channel numbered [channelNumber] may air a [tier] as filler: no Adult below 100, no Teen below 67, no
     * Family below 34. Explicit never airs as filler. A number below 1 is held to the narrowest band.
     */
    fun admits(
        channelNumber: Int,
        tier: RatingTier,
    ): Boolean =
        when (tier) {
            RatingTier.Kids -> true
            RatingTier.Family -> channelNumber >= familyFrom
            RatingTier.Teen -> channelNumber >= teenFrom
            RatingTier.Adult -> channelNumber >= adultFrom
            RatingTier.Explicit -> false
        }

    /**
     * Packs the gap `[startMs, endMs)` (padToGrid). Passes run over the walk order, each taking every item that fits
     * what is left; passes repeat while one takes something, so an item may repeat across passes, never twice in one.
     * The time left is the [PackedGap.slate]; no exact fit is searched for.
     */
    fun packGap(
        seed: ULong,
        channelNumber: Int,
        pool: List<FillerItem>,
        startMs: Long,
        endMs: Long,
    ): PackedGap {
        val walk = walkOrder(seed, channelNumber, pool, startMs)
        val pieces = ArrayList<FillerPiece>()
        var cursor = startMs
        do {
            var tookAny = false
            for (item in walk) {
                if (item.runtimeMs <= endMs - cursor) {
                    pieces += FillerPiece(item.id, cursor, cursor + item.runtimeMs)
                    cursor += item.runtimeMs
                    tookAny = true
                }
            }
        } while (tookAny && cursor < endMs)
        return PackedGap(pieces, if (cursor < endMs) cursor until endMs else null)
    }

    /**
     * The one filler item for a slot at [startMs] with [roomMs] to spare (betweenEveryN): the first item of the
     * walk order that fits, or null when none does (the caller leaves the time to a slate).
     */
    fun pickOne(
        seed: ULong,
        channelNumber: Int,
        pool: List<FillerItem>,
        startMs: Long,
        roomMs: Long,
    ): FillerItem? = walkOrder(seed, channelNumber, pool, startMs).firstOrNull { it.runtimeMs <= roomMs }

    private fun walkOrder(
        seed: ULong,
        channelNumber: Int,
        pool: List<FillerItem>,
        startMs: Long,
    ): List<FillerItem> {
        val base = splitmix64(seed + startMs.toULong())
        return pool
            .filter { it.runtimeMs > 0L && admits(channelNumber, it.tier) }
            .distinctBy { it.id }
            .map { splitmix64(base xor fnv1a64(it.id)) to it }
            .sortedWith(compareBy<Pair<ULong, FillerItem>> { it.first }.thenBy { it.second.id.value })
            .map { it.second }
    }
}

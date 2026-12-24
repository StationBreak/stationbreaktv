// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.filler

import tv.stationbreak.core.engine.RatingTier
import tv.stationbreak.core.model.CanonicalId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Golden vectors for [FillerPacker]. The expected values were worked out with a separate implementation written from
 * ADR-0037's text, not with this code: `src/test/resources/filler/reference.py` reproduces every value below.
 */
class FillerPackerTest {
    private val minute = 60_000L
    private val start = 1_760_000_000_000L
    private val seed = 7uL

    private fun id(n: Int) = CanonicalId.parse(n.toString(16).padStart(32, '0'))

    private fun item(
        n: Int,
        minutes: Long,
        tier: RatingTier = RatingTier.Kids,
    ) = FillerItem(id(n), minutes * minute, tier)

    private val poolA = listOf(item(1, 1), item(2, 2), item(3, 3), item(4, 5), item(5, 10))
    private val poolB = listOf(item(2, 2), item(3, 3), item(4, 5), item(5, 10))

    /** (item, from minute, to minute) of a packed gap. */
    private fun at(ms: Long) = (ms - start) / minute

    private fun PackedGap.shape() = pieces.map { Triple(it.id, at(it.startMs), at(it.endMs)) }

    private fun pack(
        pool: List<FillerItem>,
        gapMinutes: Long,
        number: Int = 100,
    ) = FillerPacker.packGap(seed, number, pool, start, start + gapMinutes * minute)

    @Test
    fun vectorA_exactFillWithRepeats() {
        assertEquals(
            listOf(Triple(id(1), 0L, 1L), Triple(id(3), 1L, 4L), Triple(id(2), 4L, 6L), Triple(id(1), 6L, 7L)),
            pack(poolA, 7).shape(),
        )
        assertNull(pack(poolA, 7).slate)
        assertEquals(
            listOf(Triple(id(5), 0L, 10L), Triple(id(1), 10L, 11L), Triple(id(2), 11L, 13L)),
            pack(poolA, 13).shape(),
        )
    }

    @Test
    fun vectorB_remainderIsASlate() {
        val none = pack(poolB, 1)
        assertTrue(none.pieces.isEmpty())
        assertEquals(start until start + minute, none.slate)

        val four = pack(poolB, 4)
        assertEquals(listOf(Triple(id(3), 0L, 3L)), four.shape())
        assertEquals(start + 3 * minute until start + 4 * minute, four.slate)

        assertEquals(listOf(Triple(id(3), 0L, 3L), Triple(id(4), 3L, 8L)), pack(poolB, 9).shape())
        assertEquals(
            listOf(Triple(id(5), 0L, 10L), Triple(id(3), 10L, 13L), Triple(id(2), 13L, 15L), Triple(id(2), 15L, 17L)),
            pack(poolB, 17).shape(),
        )
        assertNull(pack(poolB, 17).slate)
    }

    @Test
    fun walkOrderChangesWithTheSlotStart() {
        val later = FillerPacker.packGap(seed, 100, poolA, start + 30 * minute, start + 40 * minute)
        // Worked out for slot start + 30 minutes: walk order 1, 5, 2, 4, 3.
        assertEquals(id(1), later.pieces.first().id)
    }

    @Test
    fun poolOrderNeverMatters() {
        assertEquals(pack(poolB, 17), pack(poolB.reversed(), 17))
        assertEquals(pack(poolA, 29), pack(poolA.shuffled(Random(3)), 29))
    }

    @Test
    fun pickOne_firstOfTheWalkThatFits() {
        fun pick(room: Long) = FillerPacker.pickOne(seed, 100, poolB, start, room * minute)?.id
        assertNull(pick(1))
        assertEquals(id(2), pick(2))
        assertEquals(id(3), pick(3))
        assertEquals(id(3), pick(6))
        assertEquals(id(5), pick(60))
    }

    @Test
    fun band_followsTheNumber() {
        val all = RatingTier.entries

        fun allowed(n: Int) = all.filter { FillerPacker.admits(n, it) }
        assertEquals(listOf(RatingTier.Kids), allowed(33))
        assertEquals(listOf(RatingTier.Kids, RatingTier.Family), allowed(34))
        assertEquals(listOf(RatingTier.Kids, RatingTier.Family), allowed(66))
        assertEquals(listOf(RatingTier.Kids, RatingTier.Family, RatingTier.Teen), allowed(67))
        assertEquals(listOf(RatingTier.Kids, RatingTier.Family, RatingTier.Teen), allowed(99))
        assertEquals(listOf(RatingTier.Kids, RatingTier.Family, RatingTier.Teen, RatingTier.Adult), allowed(100))
        assertEquals(listOf(RatingTier.Kids), allowed(0))
    }

    @Test
    fun heldOutItemsNeverAirAndNeverShiftTheRest() {
        val mixed = poolB + item(6, 1, RatingTier.Adult) + item(7, 1, RatingTier.Teen) + item(8, 1, RatingTier.Explicit)
        // On a Tots channel only Kids items count, so the result equals the Kids-only pool's.
        assertEquals(pack(poolB, 17, number = 20), pack(mixed, 17, number = 20))
        // Adult airs from 100 and changes the walk, but Explicit never does.
        assertTrue(pack(mixed, 17, number = 150).pieces.none { it.id == id(8) })
    }

    @Test
    fun zeroRuntimeAndDuplicateItemsAreIgnored() {
        val noisy = poolB + item(9, 0) + item(2, 2)
        assertEquals(pack(poolB, 17), pack(noisy, 17))
    }
}

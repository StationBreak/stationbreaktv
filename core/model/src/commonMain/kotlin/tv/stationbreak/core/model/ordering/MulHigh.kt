// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.model.ordering

private const val LOW_MASK = 0xFFFFFFFFuL
private const val HALF_BITS = 32

/**
 * The high 64 bits of the exact 128-bit product of two unsigned 64-bit numbers: `floor(a * b / 2^64)`
 * (docs/rules-format.md, "Primitives", `mulHigh`). It does not wrap, and `mulHigh(key, n)` is always below `n`. Built
 * from 32-bit limbs, so a port without 64-bit integers can follow the same steps.
 */
fun mulHigh(
    a: ULong,
    b: ULong,
): ULong {
    val aLow = a and LOW_MASK
    val aHigh = a shr HALF_BITS
    val bLow = b and LOW_MASK
    val bHigh = b shr HALF_BITS
    val p0 = aLow * bLow
    val p1 = aHigh * bLow
    val p2 = aLow * bHigh
    val p3 = aHigh * bHigh
    val mid = (p0 shr HALF_BITS) + (p1 and LOW_MASK) + (p2 and LOW_MASK)
    return p3 + (p1 shr HALF_BITS) + (p2 shr HALF_BITS) + (mid shr HALF_BITS)
}

// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

/** How much of each card of a long gap shows, and how far the slate has risen into place (0 to 1). */
internal data class IdLayers(
    val ident: Float,
    val slate: Float,
    val slateRise: Float,
)

/**
 * Which card a gap shows and when (Look's locked spec). A gap under [LONG_GAP_MS] is the short ident for all of it. A
 * longer one opens with [IDENT_MS] of the ident and then cross-fades to the "COMING UP" slate: the ident out over
 * [OUT_MS], the slate in over [IN_MS] with a short rise, the ground and the corner bug steady throughout. A pure
 * function of the time since the gap began.
 */
internal object StationIdSequence {
    /** A gap this long or longer gets the slate after the ident. A default, in one place. */
    const val LONG_GAP_MS = 20_000L

    /** How long a long gap holds the ident before the cross-fade ends. */
    const val IDENT_MS = 8_000L

    const val OUT_MS = 300L
    const val IN_MS = 500L

    fun hasSlate(gapMs: Long): Boolean = gapMs >= LONG_GAP_MS

    /** The cards' share at [elapsedMs] into a gap of [gapMs]. */
    fun layersAt(
        elapsedMs: Long,
        gapMs: Long,
    ): IdLayers {
        if (!hasSlate(gapMs)) return IdLayers(ident = 1f, slate = 0f, slateRise = 0f)
        val from = IDENT_MS - OUT_MS
        val out = ((elapsedMs - from).toFloat() / OUT_MS).coerceIn(0f, 1f)
        val into = ((elapsedMs - from).toFloat() / IN_MS).coerceIn(0f, 1f)
        return IdLayers(ident = 1f - out, slate = into, slateRise = into)
    }
}

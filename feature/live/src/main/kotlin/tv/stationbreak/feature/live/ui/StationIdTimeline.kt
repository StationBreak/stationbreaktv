// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

import kotlin.math.PI
import kotlin.math.sin

/**
 * What every part of the station-ID bumper looks like at one moment, each as a 0 to 1 progress: how far it has come
 * in (opacity, and the rise or scale that goes with it), so the drawing only maps these to pixels. [content] is the
 * share of the bumper still showing once it starts to leave, and [ground] how far the ground has gone to ink.
 */
internal data class IdFrame(
    val rule: Float,
    val eyebrow: Float,
    val mark: Float,
    val name: Float,
    val chip: Float,
    val bug: Float,
    val kicker: Float,
    val progress: Float,
    val fill: Float,
    val content: Float,
    val ground: Float,
    /** Beat 1 (the next show) stays at 1 until the mid-break swap takes it out, 0 after. */
    val first: Float = 1f,
    /** Beat 2 (the later show, or who is on) comes in at the swap. 0 until then, and always when there is no swap. */
    val second: Float = 0f,
    /** The "UP NEXT" dot's breath, 0 to 1, a sine of the time; 1 when still. */
    val dot: Float = 1f,
    /** Where the ambient highlight is along its rule, 0 to 1; negative when it is not running. */
    val traveler: Float = NO_TRAVELER,
)

/** [IdFrame.traveler] when the highlight is not running. */
internal const val NO_TRAVELER = -1f

/**
 * The staged animation of the bumper (Look's locked spec) as a pure function of the time since it began, so a test can
 * read any moment and the drawing needs no animation state of its own. One clock drives all of it.
 *
 * [durationMs] is how long the bumper holds the screen. A slot under [SHORT_BELOW_MS] shortens the intro to 0.9 s and
 * drops the progress line. [reduced] (the viewer's "Remove animations") fades in and out in 300 ms, with no wipe, rise
 * or scale and no progress line. [closing] is false for a bumper that hands over to the slate: nothing leaves, the
 * cross-fade does it.
 */
internal class StationIdTimeline(
    private val durationMs: Long,
    private val reduced: Boolean,
    private val closing: Boolean = true,
) {
    private val short = durationMs < SHORT_BELOW_MS

    /** True when the bumper swaps its beat in the middle: a full-length, closing bumper with motion. */
    val swaps: Boolean = !reduced && !short && closing
    private val intro = if (short) SHORT_INTRO_MS else INTRO_MS
    private val speed = INTRO_MS.toFloat() / intro

    /** The look at [elapsedMs] from the start. */
    fun at(elapsedMs: Long): IdFrame {
        val t = elapsedMs.coerceAtLeast(0L)
        return if (reduced) reducedAt(t) else stagedAt(t)
    }

    private fun stagedAt(t: Long): IdFrame {
        val s = t * speed
        val showProgress = !short && closing
        val leaves = if (closing) leaving(t) else NONE
        return IdFrame(
            rule = window(s, RULE),
            eyebrow = window(s, EYEBROW),
            mark = window(s, MARK),
            name = window(s, NAME),
            chip = window(s, CHIP),
            bug = window(s, CHIP),
            kicker = window(s, KICKER),
            progress = if (showProgress) window(s, PROGRESS) else 0f,
            fill = if (showProgress) fillAt(t) else 0f,
            content = 1f - leaves.first,
            ground = leaves.second,
            first = if (swaps) 1f - window(t.toFloat(), SWAP_OUT) else 1f,
            second = if (swaps) window(t.toFloat(), SWAP_IN) else 0f,
            dot = dotPulse(t),
            traveler = travelerAt(t),
        )
    }

    private fun reducedAt(t: Long): IdFrame {
        val inward = (t.toFloat() / FADE_MS).coerceIn(0f, 1f)
        val outward = if (closing) ((t - (durationMs - FADE_MS)).toFloat() / FADE_MS).coerceIn(0f, 1f) else 0f
        return IdFrame(inward, inward, inward, inward, inward, inward, inward, 0f, 0f, 1f - outward, 0f)
    }

    // The content fades out linearly over the last 1.3 s up to the last 0.3 s, which takes the ground to ink.
    private fun leaving(t: Long): Pair<Float, Float> {
        val contentFrom = durationMs - LEAVE_MS
        val groundFrom = durationMs - GROUND_MS
        val content = ((t - contentFrom).toFloat() / (groundFrom - contentFrom)).coerceIn(0f, 1f)
        val ground = ((t - groundFrom).toFloat() / GROUND_MS).coerceIn(0f, 1f)
        return content to ground
    }

    // The progress line fills linearly across the hold: from when it is in to when the content starts to leave.
    private fun fillAt(t: Long): Float {
        val from = PROGRESS.first
        val to = durationMs - LEAVE_MS
        return if (to <= from) 1f else ((t - from).toFloat() / (to - from)).coerceIn(0f, 1f)
    }

    private fun window(
        s: Float,
        w: Pair<Long, Long>,
    ): Float = ((s - w.first) / (w.second - w.first)).coerceIn(0f, 1f)

    companion object {
        /** A slot under this many milliseconds gets the short intro and no progress line. */
        const val SHORT_BELOW_MS = 8_000L
        const val SHORT_INTRO_MS = 900L
        const val INTRO_MS = 2_100L
        const val FADE_MS = 300L
        const val LEAVE_MS = 1_300L
        const val GROUND_MS = 300L

        const val DOT_PERIOD_MS = 1_600L
        private const val HALF = 0.5
        const val TRAVEL_LOOP_MS = 5_000L

        // The mid-break swap: beat 1 leaves over 0.3 s, then beat 2 comes in over 0.45 s.
        private val SWAP_OUT = 6_700L to 7_000L
        private val SWAP_IN = 7_000L to 7_450L

        // The ambient life (the highlight along the rule and the dot's breath) runs from the end of the entrance to
        // the start of the exit.
        private const val AMBIENT_FROM_MS = 2_200L
        private const val AMBIENT_TO_MS = 13_400L

        /** The "UP NEXT" dot's breath at [t] ms: a sine from 0 to 1 over [DOT_PERIOD_MS], 1 outside the ambient run. */
        fun dotPulse(t: Long): Float =
            if (t !in AMBIENT_FROM_MS until AMBIENT_TO_MS) {
                1f
            } else {
                val phase = (t - AMBIENT_FROM_MS).toDouble() / DOT_PERIOD_MS
                (HALF + HALF * sin((PI + PI) * phase)).toFloat()
            }

        /** How far along its rule the highlight is at [t] ms: a lap each [TRAVEL_LOOP_MS], else [NO_TRAVELER]. */
        fun travelerAt(t: Long): Float =
            if (t !in AMBIENT_FROM_MS until AMBIENT_TO_MS) {
                NO_TRAVELER
            } else {
                (t - AMBIENT_FROM_MS) % TRAVEL_LOOP_MS / TRAVEL_LOOP_MS.toFloat()
            }

        // Start and end of each part, in milliseconds of the full intro.
        private val RULE = 0L to 450L
        private val EYEBROW = 250L to 750L
        private val MARK = 350L to 1_050L
        private val NAME = 600L to 1_200L
        private val CHIP = 800L to 1_400L
        private val KICKER = 1_400L to 2_100L
        private val PROGRESS = 2_100L to 2_600L
        private val NONE = 0f to 0f
    }
}

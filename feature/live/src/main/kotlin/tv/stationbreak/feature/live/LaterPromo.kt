// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.CancellationException
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelOnAir
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import java.util.Calendar
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** When in the day a promoted show airs, which words its station-ID card uses ("TONIGHT", "THIS AFTERNOON"). */
enum class PromoBucket { Morning, Afternoon, Tonight, LateTonight, Generic }

/**
 * A show later today that a station-ID card promotes: its [title], its start ([startMs], in the time the clock shows),
 * its [bucket], and a [key] that names the airing (the item and its start) so it is not promoted twice running.
 */
data class LaterPromo(
    val title: String,
    val startMs: Long,
    val bucket: PromoBucket,
    val key: String,
)

/**
 * The moment a promo is picked at: [nowMs], [endMs] (the end of today's broadcast day), [startMinute] (the minute of
 * the local day it starts) and [minuteOfDay], the local clock.
 */
internal class PromoDay(
    val nowMs: Long,
    val endMs: Long,
    val startMinute: Int,
    val minuteOfDay: (Long) -> Int,
)

/** Which station-ID break this is on the channel ([breakIndex], from 0) and the [lastKey] it promoted, if any. */
internal class PromoTurn(
    val breakIndex: Int,
    val lastKey: String?,
)

/** What a sitting remembers between its station-ID breaks, in memory only. */
internal class PromoLog {
    var breaks = 0
    var lastKey: String? = null
}

private const val PROMO_EVERY = 3
private const val MINUTES_PER_HOUR = 60
private const val PRIME_FROM = 19 * MINUTES_PER_HOUR
private const val PRIME_UNTIL = 22 * MINUTES_PER_HOUR
private const val NOON = 12 * MINUTES_PER_HOUR
private const val EVENING = 17 * MINUTES_PER_HOUR
private const val LATE = 23 * MINUTES_PER_HOUR
private const val HALF_HOUR = 30
private const val SCORE_PRIME = 4
private const val SCORE_FEATURE = 3
private const val SCORE_ROUND = 1
private const val SCORE_SOON = 1
private const val LATER_WINDOW = 96
private val FAR = 90.minutes
private val FAR_LATE = 45.minutes
private val FAR_BUCKET = 60.minutes
private val FEATURE = 75.minutes
private val SOON = 6.hours

/** True for every third station-ID break on a channel (the third, sixth, ...): the ones that promote a later show. */
internal fun promoBreak(breakIndex: Int): Boolean = breakIndex % PROMO_EVERY == PROMO_EVERY - 1

/**
 * The show a station-ID card promotes from the blocks [after] the next show (ADR-0037): one that airs today, at least
 * 90 minutes on (45 when nothing else is late in the day), by a score (prime time, features, round times, soon), the
 * ties turned by [PromoTurn.breakIndex], and not the one promoted last time unless it is the only one. Null when
 * nothing qualifies. Pure and deterministic: no network and no clock.
 */
internal fun laterPromo(
    after: List<AiringBlock>,
    day: PromoDay,
    turn: PromoTurn,
): LaterPromo? {
    val today = after.mapNotNull { Candidate.of(it) }.filter { it.block.startMs < day.endMs }
    val pool =
        today.filter { it.leadMs(day) >= FAR.inWholeMilliseconds }.ifEmpty {
            today.filter { it.leadMs(day) >= FAR_LATE.inWholeMilliseconds }
        }
    val ranked = pool.sortedWith(compareByDescending<Candidate> { it.score(day) }.thenBy { it.block.startMs })
    val best = ranked.firstOrNull()?.score(day) ?: return null
    val tied = ranked.takeWhile { it.score(day) == best }
    val pick = tied[turn.breakIndex % tied.size].takeUnless { it.key == turn.lastKey && ranked.size > 1 }
    val chosen = pick ?: ranked.first { it.key != turn.lastKey }
    return LaterPromo(chosen.title, chosen.block.startMs, chosen.bucket(day), chosen.key)
}

private class Candidate(
    val block: AiringBlock,
    val title: String,
    val kind: ScheduleItemKind,
    val key: String,
) {
    fun leadMs(day: PromoDay): Long = block.startMs - day.nowMs

    fun score(day: PromoDay): Int {
        val start = day.minuteOfDay(block.startMs)
        val early = day.minuteOfDay(day.nowMs) < PRIME_FROM
        val feature = kind == ScheduleItemKind.Movie || (block.endMs - block.startMs) >= FEATURE.inWholeMilliseconds
        return (if (early && start in PRIME_FROM until PRIME_UNTIL) SCORE_PRIME else 0) +
            (if (feature) SCORE_FEATURE else 0) +
            (if (start % HALF_HOUR == 0) SCORE_ROUND else 0) +
            (if (leadMs(day) <= SOON.inWholeMilliseconds) SCORE_SOON else 0)
    }

    fun bucket(day: PromoDay): PromoBucket {
        val start = day.minuteOfDay(block.startMs)
        val kind =
            when {
                start >= LATE || start < day.startMinute -> PromoBucket.LateTonight
                start < NOON -> PromoBucket.Morning
                start < EVENING -> PromoBucket.Afternoon
                else -> PromoBucket.Tonight
            }
        val far = if (kind == PromoBucket.Morning) FAR_LATE else FAR_BUCKET
        return if (leadMs(day) >= far.inWholeMilliseconds) kind else PromoBucket.Generic
    }

    companion object {
        /** A candidate is a named program that starts here (not the rest of one already playing). */
        fun of(block: AiringBlock): Candidate? {
            val program = block.airing as? Airing.Program
            val info = program?.info?.takeIf { program.mediaStartMs == 0L }
            val key = "${program?.itemId}@${block.startMs}"
            return info?.let { Candidate(block, titleOf(it) ?: it.title, it.kind, key) }
        }
    }
}

/**
 * The show to promote on this sitting's next station-ID break, or null: only every third break promotes, and only a
 * show that airs after [ChannelOnAir]'s next one and before its broadcast day ends. It reads a wide look at the day,
 * and a failed read promotes nothing. Remembers the pick so the break after does not repeat it.
 */
internal suspend fun Sitting.laterPromoFor(onAir: ChannelOnAir): LaterPromo? {
    val index = promos.breaks++
    val first = if (promoBreak(index)) upNextBlock(onAir) else null
    val now = vnowMs()
    val wide = first?.let { wideLook(now) }?.filter { it.startMs > first.startMs }
    val epoch = onAir.channel.epochStart.toEpochMilliseconds()
    val day = PromoDay(now, epoch + (onAir.builtUntilMs - epoch) / 2, minuteOfDay(epoch), ::minuteOfDay)
    val pick = wide?.let { laterPromo(it, day, PromoTurn(index, promos.lastKey)) }
    if (wide != null) promos.lastKey = pick?.key
    return pick?.copy(startMs = pick.startMs - driftMs)
}

// The blocks from [nowMs] on, a day's worth; null when the read fails.
private suspend fun Sitting.wideLook(nowMs: Long): List<AiringBlock>? =
    try {
        schedule.onAir(channel, Instant.fromEpochMilliseconds(nowMs), LATER_WINDOW)?.next
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
    ) {
        null
    }

/** The minute of the local day at [ms] (0 to 1439), in the device's time zone. */
private fun minuteOfDay(ms: Long): Int {
    val at = Calendar.getInstance().apply { timeInMillis = ms }
    return at.get(Calendar.HOUR_OF_DAY) * MINUTES_PER_HOUR + at.get(Calendar.MINUTE)
}

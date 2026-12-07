// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.toSchedulerSettings
import tv.stationbreak.core.rules.ChannelRules

// The move marker (ADR-0035, ADR-0034 for the move to 6): when a channel the planner never re-resolves reads as rules
// format 7. The marker is the instant of the first start of the release that writes 7 on this TV: kept outside the
// lineup (the service entry holds it), so it is a parameter here, never a field of the lineup. Null: no marker known,
// so nothing moves.

/**
 * [rules] of a channel the planner never re-resolves (a custom channel, an edited starter) as it airs on the day that
 * starts at [dayStartMs] (ADR-0035, the move marker): at format 7 for a day that starts after [moveMarkerMs]
 * when they pass the move test, else as they are. A pure function of the stored rules, the marker and the day; no
 * marker moves nothing.
 */
fun movedFor(
    moveMarkerMs: Long?,
    rules: ChannelRules,
    dayStartMs: Long,
): ChannelRules {
    val marker = moveMarkerMs
    return if (marker != null && dayStartMs > marker) rules.atFormat7 else rules
}

/**
 * The rules [source] airs on the day that starts at [dayStartMs]: a starter's for that day (`rulesFor`; an edited one
 * is also moved, [movedFor]), a custom channel's own (moved), none for a leftovers or unusable channel.
 */
fun rulesAt(
    moveMarkerMs: Long?,
    source: ChannelSource,
    dayStartMs: Long,
): ChannelRules? =
    when (source) {
        is ChannelSource.Starter -> edited(moveMarkerMs, source, dayStartMs)
        is ChannelSource.Custom -> movedFor(moveMarkerMs, source.rules, dayStartMs)
        is ChannelSource.Leftovers, is ChannelSource.Unusable -> null
    }

// The format 7 move (ADR-0035): a custom channel, or an edited starter, at 1 to 6 that passes the move test, once the
// day it is on has started after the marker. The day is the channel's own (its rules' timing).
internal fun LineupChannel.movedSource(
    nowMs: Long,
    marker: Long,
    target: (ChannelRules) -> ChannelRules = ChannelRules::atFormat7,
): ChannelSource {
    val source = source
    val rules =
        when (source) {
            is ChannelSource.Custom -> source.rules
            is ChannelSource.Starter -> source.rules.takeIf { source.edited }
            is ChannelSource.Leftovers, is ChannelSource.Unusable -> null
        }
    val started = rules?.let { dayStartOrNull(it, nowMs) }
    if (rules == null || started == null || started <= marker) return source
    val moved = target(rules)
    return when {
        moved === rules -> source
        source is ChannelSource.Starter -> source.copy(rules = moved)
        else -> ChannelSource.Custom(moved)
    }
}

// The start of the day of [rules] that holds [nowMs], or null for settings the scheduler refuses.
private fun dayStartOrNull(
    rules: ChannelRules,
    nowMs: Long,
): Long? =
    try {
        val settings = rules.toSchedulerSettings()
        // `Epochs.epochStart(epochNumber(t))` written out: the engine does not depend on the scheduler (a domain test
        // checks the two agree).
        nowMs - (nowMs + settings.offsetMs - settings.startMs).mod(settings.epochMs)
    } catch (_: IllegalArgumentException) {
        null
    }

// An edited starter follows the custom rule: its rules for the day, moved by the marker.
private fun edited(
    moveMarkerMs: Long?,
    source: ChannelSource.Starter,
    dayStartMs: Long,
): ChannelRules = source.rulesFor(dayStartMs).let { if (source.edited) movedFor(moveMarkerMs, it, dayStartMs) else it }

/**
 * This lineup with the move to format 6 that the build before format 7 made (ADR-0034, the legacy marker
 * [legacyMarkerMs]) applied to the day that holds [nowMs]: a custom channel or edited starter at 1 to 5 that build read
 * as 6 on the day of the update, but whose roll it had not saved. Without it such a channel would read as 1 to 5 until
 * the marker of 7 and its day would be laid out again mid-programme. This very instance when nothing moves or there is
 * no legacy marker.
 */
fun Lineup.movedToSix(
    nowMs: Long,
    legacyMarkerMs: Long?,
): Lineup {
    if (legacyMarkerMs == null) return this
    val moved =
        channels.map { c ->
            val source = c.movedSource(nowMs, legacyMarkerMs, ChannelRules::atFormat6)
            if (source === c.source) c else c.copy(source = source)
        }
    return if (moved.indices.all { moved[it] === channels[it] }) this else copy(channels = moved)
}

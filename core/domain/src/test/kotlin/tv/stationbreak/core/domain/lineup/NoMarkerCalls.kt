// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import tv.stationbreak.core.engine.lineup.Lineup
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.engine.lineup.rolled
import tv.stationbreak.core.model.ChannelId

// The calls as tests made them before the move marker (ADR-0034): production passes the marker everywhere and has no
// default, so these say "no marker" for a test that is not about it.

internal fun Lineup.rolled(nowMs: Long): Lineup = rolled(nowMs, null)

internal fun LineupDays.scheduled(
    lineup: Lineup,
    atMs: Long,
    extrasFromMs: Long?,
): List<Scheduled> = scheduled(lineup, atMs, extrasFromMs, null)

internal fun LineupDays.inputsOf(
    lineup: Lineup,
    extrasFromMs: Long?,
): String = inputsOf(lineup, extrasFromMs, null)

internal fun LineupDays.inputsJsonOf(
    lineup: Lineup,
    extrasFromMs: Long?,
) = inputsJsonOf(lineup, extrasFromMs, null)

internal fun LineupDays.playKeyOf(
    channel: LineupChannel,
    lineup: Lineup,
    atMs: Long,
): PlayKey = playKeyOf(channel, lineup, atMs, null)

internal fun LineupDays.playKeysOf(
    lineup: Lineup,
    atMs: Long,
): Map<ChannelId, PlayKey> = playKeysOf(lineup, atMs, null)

internal fun LineupDays.dayInputsOf(
    lineup: Lineup,
    scheduled: List<Scheduled>,
    atMs: Long,
    records: Map<ChannelId, String> = emptyMap(),
): Map<ChannelId, LineupDays.DayInput> = dayInputsOf(lineup, scheduled, atMs, null, records)

internal fun switchedToday(
    before: Lineup,
    after: Lineup,
    nowMs: Long,
): Set<ChannelId> = switchedToday(before, after, nowMs, null)

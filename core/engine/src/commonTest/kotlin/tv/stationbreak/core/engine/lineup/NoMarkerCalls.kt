// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

// `rolled` as tests made it before the move marker (ADR-0034): production passes the marker; "no marker" for a test
// that is not about it.
internal fun Lineup.rolled(nowMs: Long): Lineup = rolled(nowMs, null)

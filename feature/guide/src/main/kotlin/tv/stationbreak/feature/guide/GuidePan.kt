// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import kotlin.time.Duration

/**
 * The start of the visible range after Right on a cell that runs past its right edge (SPEC D-pad rules): one slot
 * (30 minutes) later, so a long programme is panned along until its end shows, with the focus unmoved. Null when the
 * cell ends inside the range, or the range already reaches the end of the grid (the +6 h limit): Right then moves to
 * the next cell as usual, or stays on the last one.
 */
internal fun panForwardFrom(
    focus: GuideFocus,
    model: GuideModel,
    viewportStartMs: Long,
    viewportSpan: Duration = GUIDE_VIEWPORT_SPAN,
): Long? {
    val cellEnd = model.indexOf(focus)?.let { (r, c) -> model.rows[r].cells[c].endMs } ?: return null
    val viewportEnd = viewportStartMs + viewportSpan.inWholeMilliseconds
    return (viewportStartMs + SLOT_MS).takeIf { viewportEnd < minOf(cellEnd, model.endMs) }
}

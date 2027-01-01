// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live.ui

/**
 * Where the parts of a slate's text block sit, as stage baselines and tops (stage units: half a dp at 960 x 540 dp).
 * [headline] is the first headline baseline; [title] is null when the show title was dropped to make the block fit.
 */
internal data class SlateFlow(
    val headline: Double,
    val rule: Double,
    val status: Double,
    val title: Double?,
    val blocksTop: Double,
    val top: Double,
    val bottom: Double,
)

private const val RULE_GAP = 24.0 // 12 dp between the headline and the squiggle
private const val RULE_HALF = 10.0 // the squiggle bends 20 units either side of its line
private const val STATUS_GAP = 28.0 // 14 dp between the squiggle and the first status line
private const val TITLE_GAP = 12.0 // 6 dp between the last status line and the show title
private const val BLOCKS_GAP = 28.0 // 14 dp between the title and the loader blocks
private const val HEADLINE_CAP = 92.0
private const val STATUS_CAP = 32.0
private const val TITLE_CAP = 25.0
private const val BLOCKS_HEIGHT = 30.0
private const val LOWER_CLEAR = 48.0 // 24 dp kept clear above the opening's lower edge
internal const val FLOW_HEADLINE_STEP = 125.0
internal const val FLOW_STATUS_STEP = 52.0

/**
 * One flowing column (SPEC Q18): headline, 12 dp, squiggle, 14 dp, status line 1, status line 2 when [statusLines] is
 * 2 (no extra gap), 6 dp, show title, 14 dp, loader blocks. Centred on the opening's centre line, between [openingTop]
 * and [openingBottom]; it ends at least 24 dp above the lower edge, and when it would not, the title goes first.
 */
internal fun slateFlow(
    headlineLines: Int,
    statusLines: Int,
    hasTitle: Boolean,
    openingTop: Double,
    openingBottom: Double,
): SlateFlow {
    val full = flowAt(0.0, headlineLines, statusLines, hasTitle)
    val centre = (openingTop + openingBottom) / 2
    val placed = full.shiftedBy(centre - (full.top + full.bottom) / 2)
    if (!hasTitle || placed.bottom <= openingBottom - LOWER_CLEAR) return placed
    val bare = flowAt(0.0, headlineLines, statusLines, false)
    return bare.shiftedBy(centre - (bare.top + bare.bottom) / 2)
}

private fun flowAt(
    headline: Double,
    headlineLines: Int,
    statusLines: Int,
    hasTitle: Boolean,
): SlateFlow {
    val last = headline + (headlineLines - 1) * FLOW_HEADLINE_STEP
    val rule = last + RULE_GAP + RULE_HALF
    val status = rule + RULE_HALF + STATUS_GAP + STATUS_CAP
    val lastStatus = status + (statusLines - 1) * FLOW_STATUS_STEP
    val title = if (hasTitle) lastStatus + TITLE_GAP + TITLE_CAP else null
    val blocksTop = (title ?: lastStatus) + BLOCKS_GAP
    return SlateFlow(headline, rule, status, title, blocksTop, headline - HEADLINE_CAP, blocksTop + BLOCKS_HEIGHT)
}

private fun SlateFlow.shiftedBy(dy: Double) =
    SlateFlow(headline + dy, rule + dy, status + dy, title?.plus(dy), blocksTop + dy, top + dy, bottom + dy)

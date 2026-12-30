// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.guide

import androidx.compose.runtime.Immutable
import tv.stationbreak.core.domain.filler.FILLER_SLOT_MAX_MS
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.PlayingAiring
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.domain.lineup.ScheduleWindow
import tv.stationbreak.core.domain.lineup.bandOf
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.time.Duration.Companion.minutes

// The model classes are @Immutable, a Compose runtime annotation and the one Compose import here: ProgramInfo comes
// from a module the Compose compiler does not see, so without it every cell would count as unstable, and a minute tick
// that rebuilds an equal model would recompose every cell on the grid.

/**
 * What a guide cell shows: a program (or a stand-in for one), a slate (nothing to play), a station break ([Break]:
 * leftover time spread between programmes, rules-format v5), or a program whose item left the library ([Unavailable]:
 * an `Airing.Program` with no info; it keeps its item id and is labelled, not blank).
 */
internal enum class CellKind { Program, Slate, Break, Unavailable }

/**
 * One cell of a guide row, half-open `[startMs, endMs)` in milliseconds since 1970. The first cell of a row may start
 * before [GuideModel.originMs]. [title] is derived from [info], the display title: the series name for an episode of a
 * known series, else the item's own title. It and [info] are null for a slate, a break and an [CellKind.Unavailable]
 * program (no longer in the library); [itemId] is null for a slate and a break. [upNextMs] is set on a break only: the
 * start of the program its row goes on to past any breaks, for "Up next at" (null when a slate or nothing follows), and
 * [upNextTitle] that program's title (null with it, and for an unavailable program).
 * Whether it is too narrow for a title is the screen's call (`CellPlace`).
 */
@Immutable
internal data class GuideCell(
    val startMs: Long,
    val endMs: Long,
    val kind: CellKind,
    val title: String?,
    val info: ProgramInfo?,
    val itemId: CanonicalId?,
    val upNextMs: Long? = null,
    val upNextTitle: String? = null,
)

/**
 * One channel's row, in channel-number order. [markKey] is the recipe key of a starter or leftovers channel (its logo's
 * name), null for any other; [initials] are the channel mark's letters, worked out over the whole model. [band] is the
 * number band of [number], worked out once with the row, for the tile's stripe and the panel's flag.
 */
@Immutable
internal data class GuideRow(
    val channel: ChannelId,
    val number: Int,
    val name: String,
    val cells: List<GuideCell>,
    val markKey: String? = null,
    val initials: String = "",
) {
    val band: NumberBand? = bandOf(number)
}

/**
 * The grid the guide draws (spec 17): [rows] from [originMs] (the current half hour) to [endMs] (the end of the last
 * cell). [complete] is false when the schedule behind it is not all built yet.
 */
@Immutable
internal data class GuideModel(
    val rows: List<GuideRow>,
    val originMs: Long,
    val endMs: Long,
    val complete: Boolean,
)

internal val SLOT_MS: Long = 30.minutes.inWholeMilliseconds

/** Lays [window] out as cells from the half hour that holds [nowMs]; blocks that ended before it are left out. */
internal fun buildGuideModel(
    window: ScheduleWindow,
    nowMs: Long,
): GuideModel {
    val origin = nowMs - nowMs.mod(SLOT_MS)
    // Initials are assigned once over every row, so two channels never share a pair they could be told apart by.
    val initials =
        assignInitials(window.rows.map { MarkChannel(it.channel.id, it.channel.number, it.channel.name) })
    val rows =
        window.rows.map { row ->
            GuideRow(
                row.channel.id,
                row.channel.number,
                row.channel.name,
                mergeContinuations(row.blocks)
                    .let { if (row.channel.fillerOn) it.fillerGapsAsBreaks() else it }
                    .filter { it.endMs > origin }
                    .map(::cellOf)
                    .withUpNext(),
                markKey = row.channel.recipeKey,
                initials = initials[row.channel.id] ?: "?",
            )
        }
    val end = rows.maxOfOrNull { r -> r.cells.lastOrNull()?.endMs ?: origin } ?: origin
    return GuideModel(rows, origin, maxOf(end, origin), window.complete)
}

/**
 * Joins a program that carries on into the next block. The window does not say where a broadcast day ends, so a
 * continuation is recognised by what it is: the next block starts exactly where this one ends, airs the same item, and
 * picks the media up where this one left off (`mediaStartMs` plus the block's length). A repeat restarts the item at
 * its own start offset, so it never matches and stays a cell of its own; neither does a block after a gap. A station
 * break is never a program, so it is never merged, and never joins the programmes either side of it.
 *
 * The v1 built-in scheduler never produces split blocks (`mediaStartOffsetMs` is always 0 and days are never split), so
 * this only covers future sources that do.
 */
private fun mergeContinuations(blocks: List<AiringBlock>): List<AiringBlock> {
    val merged = ArrayList<AiringBlock>(blocks.size)
    for (block in blocks) {
        val last = merged.lastOrNull()
        if (last != null && continues(last, block)) {
            merged[merged.lastIndex] = last.copy(endMs = block.endMs)
        } else {
            merged += block
        }
    }
    return merged
}

/**
 * The slates a channel with filler fills, as station breaks (#1916): a slate with a block after it that is no longer
 * than one filler slot ([FILLER_SLOT_MAX_MS]), the gap the live picture shows the station-ID card for. A slate that
 * ends the schedule, or one longer than a slot (the close of a broadcast day), stays a slate: "Off the air".
 */
private fun List<AiringBlock>.fillerGapsAsBreaks(): List<AiringBlock> =
    mapIndexed { i, block ->
        val gap = block.airing == Airing.Slate && i < lastIndex && block.endMs - block.startMs <= FILLER_SLOT_MAX_MS
        if (gap) block.copy(airing = Airing.Break) else block
    }

private fun continues(
    first: AiringBlock,
    second: AiringBlock,
): Boolean {
    val a = first.airing as? Airing.Program
    val b = second.airing as? Airing.Program
    return a != null &&
        b != null &&
        second.startMs == first.endMs &&
        a.itemId == b.itemId &&
        b.mediaStartMs == a.mediaStartMs + (first.endMs - first.startMs)
}

private fun cellOf(block: AiringBlock): GuideCell {
    val (kind, info, itemId) =
        when (val airing = block.airing) {
            is Airing.Program -> {
                Triple(if (airing.info == null) CellKind.Unavailable else CellKind.Program, airing.info, airing.itemId)
            }

            is Airing.StandIn -> {
                Triple(CellKind.Program, airing.info, airing.itemId)
            }

            Airing.Slate -> {
                Triple(CellKind.Slate, null, null)
            }

            Airing.Break -> {
                Triple(CellKind.Break, null, null)
            }
        }
    return GuideCell(block.startMs, block.endMs, kind, info?.let(::displayTitle), info, itemId)
}

// Each break cell with the start and title of the program past the breaks that follow it; other cells as they are.
private fun List<GuideCell>.withUpNext(): List<GuideCell> =
    mapIndexed { i, cell ->
        if (cell.kind != CellKind.Break) return@mapIndexed cell
        val next = subList(i + 1, size).firstOrNull { it.kind != CellKind.Break }
        val program = next?.takeIf { it.kind == CellKind.Program || it.kind == CellKind.Unavailable }
        cell.copy(upNextMs = program?.startMs, upNextTitle = program?.title)
    }

private fun displayTitle(info: ProgramInfo): String {
    val series = info.seriesName
    return if (info.kind == ScheduleItemKind.Episode && series != null) series else info.title
}

/**
 * [this] window with the item live TV is playing ([held]) kept as the playing channel's block: the schedule stays
 * stateless, so after an edit it may say another item is on, while the picture plays on to the held item's end (spec
 * 22, ruling 16). The channel's other blocks keep the schedule's, the one before the held block ending where it
 * starts and the one after it starting where it ends. Other channels, a null [held], and a [held] that has ended by
 * [nowMs] are left as they are.
 */
internal fun ScheduleWindow.holding(
    held: PlayingAiring?,
    nowMs: Long,
): ScheduleWindow {
    // Once the held item has ended the schedule says what is on, as it does for every other channel.
    if (held == null || nowMs >= held.block.endMs) return this
    return copy(
        rows =
            rows.map { row ->
                if (row.channel.id == held.channel) row.copy(blocks = held.over(row.blocks)) else row
            },
    )
}

private fun PlayingAiring.over(blocks: List<AiringBlock>): List<AiringBlock> {
    val before = blocks.filter { it.startMs < block.startMs }.map { it.copy(endMs = minOf(it.endMs, block.startMs)) }
    val after = blocks.filter { it.endMs > block.endMs }.map { it.startingAt(block.endMs) }
    return before + block + after
}

// [this] from [atMs] on: a program that has been playing since its start joins its media where that has reached.
private fun AiringBlock.startingAt(atMs: Long): AiringBlock {
    if (startMs >= atMs) return this
    val was = airing
    val now = if (was is Airing.Program) was.copy(mediaStartMs = was.mediaStartMs + (atMs - startMs)) else was
    return copy(startMs = atMs, airing = now)
}

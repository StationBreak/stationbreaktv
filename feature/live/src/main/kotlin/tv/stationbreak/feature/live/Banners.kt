// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.ChannelAiring
import tv.stationbreak.core.domain.lineup.ChannelOnAir
import tv.stationbreak.core.domain.lineup.ProgramInfo
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.schedule.ScheduleItemKind
import kotlin.time.Instant

/**
 * The banner for [block] on [channel], made from the schedule's own answer (design goal 7): the channel's number and
 * name, the show's names, the block's slot, and [joinedMs] (how far into the media the viewer joined; null for a cut at
 * the start and for "up next"). [driftMs] is how far the sitting runs ahead of the clock: the block's times move back
 * by it, so the slot is the one the clock shows (design goal 6: the banner shows what is actually on).
 */
@Suppress("LongParameterList") // The channel, the block, how it is shown and what follows it.
internal fun bannerFor(
    channel: ChannelAiring,
    block: AiringBlock,
    label: BannerLabel,
    joinedMs: Long?,
    driftMs: Long = 0,
    next: AiringBlock? = null,
): Banner {
    val info =
        when (val airing = block.airing) {
            is Airing.Program -> airing.info
            is Airing.StandIn -> airing.info
            Airing.Slate, Airing.Break -> null
        }
    val start = block.startMs - driftMs
    val after = next?.let { nextOf(it, driftMs) }
    val end = block.endMs - driftMs
    return Banner(
        channel.number,
        channel.name,
        label,
        titleOf(info),
        info,
        start,
        end,
        joinedMs,
        after,
        recipeKey = channel.recipeKey,
    )
}

/** [block] as the banner's "Next" line, titled as [bannerFor] titles it; null for a block with no name to show. */
internal fun nextOf(
    block: AiringBlock,
    driftMs: Long,
): NextProgram? {
    val info = (block.airing as? Airing.Program)?.info
    return titleOf(info)?.let { NextProgram(it, block.startMs - driftMs) }
}

/** The item a block plays, for the details lookup; null for a slate or a station break. */
internal fun Airing.itemId(): CanonicalId? =
    when (this) {
        is Airing.Program -> itemId
        is Airing.StandIn -> itemId
        Airing.Slate, Airing.Break -> null
    }

/**
 * A movie shows its title. An episode of a known series shows the series name; its "S2 E5 · episode title" line is made
 * on the screen from [Banner.info] (`BannerText.episodeLine`), so all copy lives in resources.
 */
internal fun titleOf(info: ProgramInfo?): String? =
    when {
        info == null -> null
        info.kind == ScheduleItemKind.Episode && info.seriesName != null -> info.seriesName
        else -> info.title
    }

/** How many following blocks to look through for the next program on the ident card: a day of half hours. */
private const val UP_NEXT_WINDOW = 48

/**
 * The next program after [onAir]'s block as an "up next" banner, looking on across the day boundary if the blocks it
 * already holds are all slates or station breaks. It looks no further than the end of the next day
 * ([ChannelOnAir.builtUntilMs]); null if no program starts before that (the card then shows the channel only).
 */
internal suspend fun Sitting.upNext(onAir: ChannelOnAir): Banner? =
    upNextBlock(onAir)?.let { bannerFor(onAir.channel, it, BannerLabel.UpNext, null, driftMs) }

/** The block [upNext] names: the first program after [onAir]'s, within [UP_NEXT_WINDOW] blocks; null if none. */
internal suspend fun Sitting.upNextBlock(onAir: ChannelOnAir): AiringBlock? {
    val near = onAir.next.firstProgramBefore(onAir.builtUntilMs)
    if (near == null) widenedNext?.takeIf { it.first == onAir.now.startMs }?.let { return it.second }
    val reached = (onAir.next.lastOrNull() ?: onAir.now).endMs
    val wider =
        if (near == null && onAir.next.size < UP_NEXT_WINDOW && reached < onAir.builtUntilMs) {
            val at = Instant.fromEpochMilliseconds(vnowMs())
            schedule.onAir(channel, at, UP_NEXT_WINDOW)?.let { it.next.firstProgramBefore(it.builtUntilMs) }
        } else {
            null
        }
    if (near == null && wider != null) widenedNext = onAir.now.startMs to wider
    return near ?: wider
}

/**
 * The program after [ChannelOnAir.now] among the blocks already read, for the banner's "Next" line. It never reads the
 * schedule again: the tune must not wait for a line of text, so a channel whose next blocks are all slates shows none.
 */
internal fun ChannelOnAir.nextProgram(): AiringBlock? = next.firstProgramBefore(builtUntilMs)

/** The first program with a name to show: one the library no longer has (no info) would hide the one after it. */
private fun List<AiringBlock>.firstProgramBefore(limitMs: Long): AiringBlock? =
    firstOrNull { (it.airing as? Airing.Program)?.info != null && it.startMs < limitMs }

/** What a card without an "up next" says: the channel's number and name. */
internal fun ChannelOnAir.tag() = ChannelTag(channel.number, channel.name, channel.recipeKey)

/**
 * The wider look for the banner's "Next" ([upNextBlock]), made once the picture is up. It fills the line in only if
 * [playing] is still what is on, so a result that arrives after a tune, a cut or a flip is dropped. A failed read
 * leaves the line out.
 */
internal fun Sitting.widenNext(
    scope: CoroutineScope,
    onAir: ChannelOnAir,
    playing: Playing,
) {
    scope.launch {
        val block =
            try {
                upNextBlock(onAir)
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
            ) {
                null
            }
        block?.let { nextOf(it, driftMs) }?.let { state.widenNext(playing, it) }
    }
}

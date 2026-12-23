// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.AiringBlock
import tv.stationbreak.core.domain.lineup.InMemoryHouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.LIBRARIES
import tv.stationbreak.core.domain.lineup.MemoryDayStore
import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.engine.lineup.LineupChannel
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.model.schedule.ScheduleBlock
import tv.stationbreak.core.model.schedule.ScheduleContent
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the tests of the household's fixes share (#1611): a TV whose library is read through the household's list. */
internal open class HouseholdRepairTestBase : RepairTestBase() {
    /** A TV of [channels] and [items] whose days are built, with a days disk and an empty household list. */
    protected fun household(
        items: List<RuleItem>,
        vararg channels: LineupChannel,
        repairs: TodayRepairs = TodayRepairs.NONE,
        successors: Successors = Successors.None,
        config: RepairConfig = RepairConfig(),
    ): Rig {
        val list = InMemoryHouseholdOverrideStore()
        val disk = MemoryDayStore()
        val lineup = lineupOf(*channels)
        val rig = Rig(lineup, items, setOf(libA), repairs, successors, disk = disk, overrides = list, config = config)
        rig.days()
        return rig
    }

    protected fun Rig.hide(id: CanonicalId) = runBlocking { household.hide(ACCOUNT, id) }

    /** What the refresher does on a change: the lineup is planned again, then the check runs. Its fixes. */
    protected fun Rig.checked(at: Long = atMs): Int = lost(setOf(libA), at)

    protected fun Rig.replanned() = runBlocking { service.refresh(ACCOUNT, LIBRARIES) }

    protected fun ScheduleBlock.itemId(): CanonicalId? = (content as? ScheduleContent.Program)?.itemId

    /** The blocks of [channel]'s day that have not ended at [at]. */
    protected fun Rig.ahead(
        channel: ChannelId,
        at: Long = atMs,
    ): List<ScheduleBlock> = day(channel, at).day.blocks.filter { it.endMs > at }

    /** The rest of [channel]'s day as a viewer sees it from [at], named by the source. */
    protected fun Rig.shown(
        channel: ChannelId,
        at: Long = atMs,
    ): List<AiringBlock> = window(channel, at, hours = 24).filter { it.startMs < day(channel, at).epochEndMs }

    protected fun AiringBlock.itemId(): CanonicalId? = (airing as? Airing.Program)?.itemId

    /** No block ahead of [at] names one of [ids], nor does anything the viewer is shown. */
    protected fun Rig.assertGone(
        channel: ChannelId,
        ids: Set<CanonicalId>,
        at: Long = atMs,
    ) {
        assertTrue(ahead(channel, at).none { it.itemId() in ids }, "a block ahead names what was taken out")
        assertTrue(shown(channel, at).none { it.itemId() in ids }, "the guide shows what was taken out")
    }

    /** [fix] covers its whole block, end to end. */
    protected fun assertCovers(fix: LostFix) {
        var cursor = fix.blockStartMs
        for (piece in fix.pieces) {
            assertEquals(cursor, piece.startMs, "end to end")
            cursor = piece.endMs
        }
        assertEquals(fix.blockEndMs, cursor, "to the block's end")
    }
}

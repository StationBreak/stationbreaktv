// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.domain.lineup.starter
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The explicit rebuild of the rest of today (#1634, ADR-0025 trigger e): the programmes on air stay pinned, the
 * titles the household's list names are judged against what each channel admits now, and no other title is.
 */
internal class TodayRepairerRebuildTest : HouseholdRepairTestBase() {
    private val movies = (0 until 6).map { film(400 + it, "Comedy", rating = "PG-13") }
    private val moved = movies.take(3).map { it.item.id }.toSet()
    private val teens = starter("frights", 70, ChannelState.On, rules("Teens", Source.Genre("Comedy")))
    private val kids = starter("rockets", 40, ChannelState.On, rules("Kids", Source.Genre("Comedy")))
    private val mine = custom("custom-mine", 601, rules("Mine", Source.Genre("Comedy")))
    private val young = (0 until 4).map { film(450 + it, "Comedy", rating = "PG") }

    private fun Rig.move(
        ids: Set<CanonicalId>,
        band: NumberBand,
    ) = runBlocking { for (id in ids) household.moveToBand(ACCOUNT, id, band) }

    private fun Rig.rebuild(
        at: Long = atMs,
        save: Boolean = true,
    ): RepairOutcome<SelectionRepaired> =
        runBlocking {
            repairer.rebuildRestOfToday(ACCOUNT, at, atLeast = 0L) { seq ->
                if (save) applied = seq
                save
            }
        }

    private fun Rig.airsAhead(
        channel: ChannelId,
        ids: Set<CanonicalId>,
    ): Set<CanonicalId> = ahead(channel).mapNotNullTo(HashSet()) { it.itemId() }.intersect(ids)

    @Test
    fun theProgrammeOnAir_staysPinned_onEveryChannel() {
        val rig = household(movies + young, teens, kids, mine)
        rig.move(moved, NumberBand.Kids)
        val onAir = listOf(teens, kids, mine).associate { it.id to rig.day(it.id).blockAt(atMs) }

        assertIs<RepairOutcome.Saved<SelectionRepaired>>(rig.rebuild())

        for ((channel, block) in onAir) assertEquals(block, rig.day(channel).blockAt(atMs), "on air on $channel")
        assertEquals(setOf(teens.id, kids.id, mine.id), rig.record().selection.mapTo(HashSet()) { it.channel })
    }

    @Test
    fun titlesMovedDown_startAiringOnTheYoungerChannelToday_andLeaveTheOlderOne() {
        val rig = household(movies + young, teens, kids)
        rig.move(moved, NumberBand.Kids)
        assertEquals(emptySet(), rig.airsAhead(kids.id, moved), "an edit alone gives them to Kids from tomorrow")

        assertIs<RepairOutcome.Saved<SelectionRepaired>>(rig.rebuild())
        rig.checked()

        assertTrue(rig.airsAhead(kids.id, moved).isNotEmpty(), "Kids airs a moved title today")
        assertEquals(emptySet(), rig.airsAhead(teens.id, moved), "Teens has none of them")
        assertTrue(rig.airsAhead(teens.id, ids(movies)).isNotEmpty(), "the others stay on Teens")
    }

    @Test
    fun aMovedTitleTheOldChannelsRulesStillAdmit_staysThere() {
        val rig = household(movies, teens, mine)
        rig.move(moved, NumberBand.Adults)
        val before = rig.airsAhead(mine.id, moved)
        assertTrue(before.isNotEmpty())

        rig.rebuild()
        rig.checked()

        assertEquals(emptySet(), rig.airsAhead(teens.id, moved))
        assertTrue(rig.airsAhead(mine.id, moved).isNotEmpty(), "a channel that still takes it keeps it")
    }

    @Test
    fun aHiddenTitle_doesNotComeBack() {
        val rig = household(movies + young, teens, kids, mine)
        val hidden = movies[5].item.id
        rig.hide(hidden)
        rig.move(moved, NumberBand.Kids)

        rig.rebuild()
        rig.checked()

        for (channel in listOf(teens, kids, mine)) rig.assertGone(channel.id, setOf(hidden))
    }

    @Test
    fun aTitleTheListDoesNotName_staysWhereItWas() {
        val rig = household(movies + young, teens, kids)
        val others = ids(movies) - moved
        val rerated = movies[4].item.id
        rig.move(moved, NumberBand.Kids)
        // The channel would no longer take it now; the list does not name it, so a rebuild leaves it be.
        rig.library.rerated[rerated] = "R"
        val before = rig.ahead(teens.id).filter { it.itemId() == rerated }.map { it.startMs }
        assertTrue(before.isNotEmpty())

        rig.rebuild()

        assertTrue(rig.airsAhead(teens.id, others).isNotEmpty())
        assertTrue(rig.ahead(teens.id).any { it.itemId() == rerated }, "judged by nobody, so still airing")
    }

    @Test
    fun theRebuild_takesTheNextSeq_andALaterCheckKeepsThePlacement() {
        val rig = household(movies + young, teens, kids)
        rig.move(moved, NumberBand.Kids)
        val seqBefore = rig.applied

        val outcome = rig.rebuild() as RepairOutcome.Saved<SelectionRepaired>

        assertEquals(rig.applied, outcome.result.seq)
        assertTrue(outcome.result.seq > seqBefore)
        assertEquals(outcome.result.seq, rig.record().latestSeq())
        val tails = rig.record().selection.associate { it.channel to it.tailIds() }
        assertTrue(tails.isNotEmpty())
        rig.checked()
        assertEquals(0, rig.checked(), "the check after a rebuild finds nothing left to take out")
        assertEquals(tails, rig.record().selection.associate { it.channel to it.tailIds() }, "the placement stays")
    }

    @Test
    fun aSecondRebuild_afterANewMove_laysOutTheRepairedDayAgain() {
        val rig = household(movies + young, teens, kids)
        rig.move(setOf(movies[0].item.id), NumberBand.Kids)
        rig.rebuild()
        rig.move(setOf(movies[1].item.id), NumberBand.Kids)

        assertIs<RepairOutcome.Saved<SelectionRepaired>>(rig.rebuild())
        rig.checked()

        val both = setOf(movies[0].item.id, movies[1].item.id)
        assertEquals(emptySet(), rig.airsAhead(teens.id, both))
        assertTrue(rig.airsAhead(kids.id, both).isNotEmpty(), "Kids airs them on the repaired day too")
    }

    @Test
    fun aSaveThatFails_undoesTheRebuild() {
        val rig = household(movies + young, teens, kids)
        rig.move(moved, NumberBand.Kids)
        val record = rig.record()

        assertEquals(RepairOutcome.Unsaved, rig.rebuild(save = false))

        assertEquals(record, rig.record())
    }

    @Test
    fun aRebuildFromInsideATurn_isRefused() {
        val rig = household(movies, teens)
        val record = rig.record()
        val seq = rig.applied
        assertFailsWith<IllegalStateException> {
            runBlocking {
                rig.repairer.rebuildRestOfToday(ACCOUNT, atMs, 0L) {
                    rig.repairer.rebuildRestOfToday(ACCOUNT, atMs, 0L) { true }
                    true
                }
            }
        }
        assertEquals(record, rig.record(), "a refused call changes nothing")
        assertEquals(seq, rig.applied)
    }

    @Test
    fun withNoLineup_theRebuildIsNoLineup() {
        val rig = household(movies, teens)
        val other = LibraryAccount(ServerId("elsewhere"), UserId("nobody"))
        val outcome = runBlocking { rig.repairer.rebuildRestOfToday(other, atMs, 0L) { true } }
        assertEquals(RepairOutcome.NoLineup, outcome)
    }
}

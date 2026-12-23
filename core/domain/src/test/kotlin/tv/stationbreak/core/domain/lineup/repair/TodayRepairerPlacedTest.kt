// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.domain.lineup.starter
import tv.stationbreak.core.engine.lineup.ChannelState
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A title the household moves to another band, or marks explicit, leaves today's schedule on the channels whose rules
 * keep it out now, and stays on every other (#1611).
 */
internal class TodayRepairerPlacedTest : HouseholdRepairTestBase() {
    private val movies = (0 until 4).map { film(400 + it, "Comedy", rating = "PG-13") }
    private val moved = movies[0].item.id

    // A built-in channel of the Teens band, capped at PG-13; an adult built-in; and a household's own with no limit.
    private val teens = starter("frights", 70, ChannelState.On, rules("Teens", Source.Genre("Comedy")))
    private val mine = custom("custom-mine", 601, rules("Mine", Source.Genre("Comedy")))

    private fun Rig.move(
        id: CanonicalId,
        band: NumberBand,
    ) = runBlocking { household.moveToBand(ACCOUNT, id, band) }

    private fun Rig.markExplicit(id: CanonicalId) = runBlocking { household.markExplicit(ACCOUNT, id) }

    private fun Rig.airs(
        channel: ChannelId,
        id: CanonicalId,
    ): Boolean = ahead(channel).any { it.itemId() == id }

    private fun rig(): Rig {
        val rig = household(movies, teens, mine)
        for (channel in listOf(teens, mine)) assertTrue(rig.airs(channel.id, moved), "it airs on ${channel.id}")
        return rig
    }

    @Test
    fun aFilmMovedToAdults_leavesTheTeensChannelNow_andStaysWhereItIsStillLetIn() {
        val rig = rig()
        val teensBefore = rig.day(teens.id).day.blocks
        val mineBefore = rig.day(mine.id).day.blocks

        rig.move(moved, NumberBand.Adults)
        assertTrue(rig.checked() > 0)

        rig.assertGone(teens.id, setOf(moved))
        assertEquals(mineBefore, rig.day(mine.id).day.blocks, "a channel that still takes it is as it was")
        val slots = teensBefore.filter { it.endMs > atMs && it.itemId() == moved }
        val after = rig.day(teens.id).day.blocks
        assertEquals(teensBefore - slots.toSet(), after.filter { it in teensBefore }, "no other block changed")
        assertTrue(rig.record().fixes.all { it.channel == teens.id })
        rig.record().fixes.forEach(::assertCovers)
    }

    @Test
    fun theMoveOfAWholeSeries_reachesItsEpisodes() {
        val show = CanonicalId.parse("5".repeat(32))
        val episodes =
            (1..4).map { n -> episode(800 + n, show, n, libA, listOf("Comedy")).copy(officialRating = "TV-PG") }
        val rig = household(episodes + movies, teens)
        assertTrue(rig.ahead(teens.id).any { it.itemId() in ids(episodes) })

        rig.move(show, NumberBand.Adults)
        rig.checked()

        rig.assertGone(teens.id, ids(episodes))
    }

    @Test
    fun aFilmMarkedExplicit_leavesTheTeensChannel_andStaysOnAChannelOfTheHouseholdsOwn() {
        val rig = rig()
        rig.markExplicit(moved)
        rig.checked()

        rig.assertGone(teens.id, setOf(moved))
        assertTrue(rig.airs(mine.id, moved))
    }

    @Test
    fun aFilmMovedDown_leavesTheTeensChannel_andIsNotAddedElsewhereToday() {
        val kids = starter("rockets", 40, ChannelState.On, rules("Kids", Source.Genre("Comedy")))
        val young = film(450, "Comedy", rating = "PG")
        val rig = household(movies + young, teens, kids)
        val kidsBefore = rig.day(kids.id).day.blocks

        rig.move(moved, NumberBand.Kids)
        rig.checked()

        rig.assertGone(teens.id, setOf(moved))
        assertEquals(kidsBefore, rig.day(kids.id).day.blocks, "the younger band gets it from tomorrow")
    }

    @Test
    fun aPlacementTheEngineIgnores_takesNothingOut() {
        // R is never lowered: the title keeps its natural place.
        val rig = household(comedies, laughs)
        val before = rig.day(laughs.id).day.blocks
        rig.move(comedies[0].item.id, NumberBand.Teens)

        assertEquals(0, rig.checked())
        assertEquals(before, rig.day(laughs.id).day.blocks)
    }

    @Test
    fun aPlacementThatChangesNothing_takesNothingOut() {
        val rig = household(comedies, laughs)
        val before = rig.day(laughs.id).day.blocks
        rig.move(comedies[0].item.id, NumberBand.Adults)

        assertEquals(0, rig.checked())
        assertEquals(before, rig.day(laughs.id).day.blocks)
    }

    // The scope guard: another title the channel would no longer take is not this list's to remove.
    @Test
    fun aTitleTheListDoesNotName_stays_howeverTheChannelJudgesItNow() {
        val rig = rig()
        // The library's rating of another film of the channel is read again as R: its rules keep it out now.
        val rerated = movies[1].item.id
        rig.library.rerated[rerated] = "R"
        val before = rig.ahead(teens.id).filter { it.itemId() == rerated }
        assertTrue(before.isNotEmpty())

        rig.move(moved, NumberBand.Adults)
        assertTrue(rig.checked() > 0)

        val after = rig.ahead(teens.id).filter { it.startMs in before.map { b -> b.startMs } }
        assertEquals(before, after, "it airs where it did")
        assertTrue(rig.record().fixes.all { it.gone == moved })
    }

    @Test
    fun noFill_ofALostBlock_picksAMovedTitle() {
        val rig = household(movies.take(3), teens)
        val lost = movies[1].item.id
        rig.move(moved, NumberBand.Adults)
        rig.gone(lost)
        rig.checked()

        rig.assertGone(teens.id, setOf(moved, lost))
        val pieces =
            rig
                .record()
                .fixes
                .flatMap { it.pieces }
                .filter { it.endMs > atMs }
        assertTrue(pieces.none { it.programId() == moved || it.programId() == lost })
    }

    @Test
    fun withNoPlayableLibraries_aMoveWaits_andAHideDoesNot() {
        val rig = rig()
        val hidden = movies[1].item.id
        rig.move(moved, NumberBand.Adults)
        rig.hide(hidden)
        rig.lost(playable = null)

        assertTrue(rig.airs(teens.id, moved), "what the channel lets in is not known")
        rig.assertGone(teens.id, setOf(hidden))
        val pieces =
            rig
                .record()
                .fixes
                .flatMap { it.pieces }
                .filter { it.endMs > atMs }
        assertTrue(pieces.none { it.programId() == moved }, "but no fill picks it")
    }

    @Test
    fun aSelectionChangeAfterAMove_doesNotBringItBack() {
        val rig = rig()
        rig.move(moved, NumberBand.Adults)
        rig.checked()

        // A selection change lays the tail out again from the day's own pool; the check after it takes the title out.
        assertNotNull(rig.change(before = setOf(libA), after = setOf(libA, libB)))
        rig.lost(setOf(libA, libB))

        rig.assertGone(teens.id, setOf(moved))
    }

    @Test
    fun theTeensChannelsOnlyFilm_leavesASlate_andSoAfterARestart() {
        val rig = household(movies.take(1), teens)
        rig.move(moved, NumberBand.Adults)
        rig.checked()

        val shown = rig.shown(teens.id)
        assertTrue(shown.all { it.airing == Airing.Slate })
        assertEquals(shown, rig.restarted(lineupOf(teens)).shown(teens.id))
    }
}

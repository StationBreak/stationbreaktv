// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup.repair

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.lineup.ACCOUNT
import tv.stationbreak.core.domain.lineup.Airing
import tv.stationbreak.core.domain.lineup.InMemoryHouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.LineupCodec
import tv.stationbreak.core.domain.lineup.LineupEvent
import tv.stationbreak.core.domain.lineup.lineupOf
import tv.stationbreak.core.domain.lineup.rules
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.model.RuleItem
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** A title the household hides leaves the rest of today's schedule at once, and nothing else changes (#1611). */
internal class TodayRepairerHouseholdTest : HouseholdRepairTestBase() {
    // Two-hour films and two short ones: a fill of a two-hour slot by the short ones alone would leave 40 minutes.
    private val shorts = listOf(film(150, "Comedy", minutes = 50), film(151, "Comedy", minutes = 30))
    private val mixed = comedies.take(4) + shorts

    private fun Rig.laterFilm(): CanonicalId {
        val block = ahead(laughs.id).first { it.startMs > atMs && it.endMs - it.startMs == 2 * hour }
        return assertNotNull(block.itemId())
    }

    @Test
    fun aHiddenFilm_leavesTheRestOfTheDay_andEveryOtherBlockStays() {
        val rig = household(mixed, laughs, whodunit)
        val before = rig.day(laughs.id).day.blocks
        val hidden = rig.laterFilm()

        rig.hide(hidden)
        val fixed = rig.checked()

        val slots = before.filter { it.endMs > atMs && it.itemId() == hidden }
        assertEquals(slots.map { it.startMs to it.endMs }, rig.record().fixes.map { it.blockStartMs to it.blockEndMs })
        assertEquals(slots.size, fixed)
        assertTrue(rig.record().fixes.all { it.channel == laughs.id && it.seq == 0L && it.household })
        rig.assertGone(laughs.id, setOf(hidden))
        val after = rig.day(laughs.id).day.blocks
        assertEquals(before - slots.toSet(), after.filter { it in before }, "every other block is as it was")
        rig.record().fixes.forEach(::assertCovers)
    }

    @Test
    fun theTimeAFillLeaves_isASlate_neverTheHiddenFilm_andSoAfterARestart() {
        // The hidden film's slots can only be filled by the shorts: 80 minutes of 120.
        val rig = household(comedies.take(1) + shorts, laughs)
        val hidden = comedies[0].item.id
        rig.hide(hidden)

        assertTrue(rig.checked(noonMs - hour) > 0)

        val fixes = rig.record().fixes
        assertTrue(fixes.any { it.pieces.size > 1 && it.pieces.last().content == KeptContent.Slate }, "a padded fill")
        fixes.forEach(::assertCovers)
        rig.assertGone(laughs.id, setOf(hidden))
        val shown = rig.shown(laughs.id)
        assertTrue(shown.any { it.airing == Airing.Slate }, "the rest is the card")

        val cold = rig.restarted(lineupOf(laughs))
        assertEquals(shown, cold.shown(laughs.id), "the same after a restart")
        assertEquals(0, cold.checked(), "and nothing more to take out")
    }

    @Test
    fun aHiddenFilmOnAir_endsNow_andWhatAiredOfItStays() {
        val rig = household(mixed, laughs)
        val now = rig.day(laughs.id).blockAt(atMs)
        val hidden = assertNotNull(now.itemId())
        val aired = kept(now).content
        rig.hide(hidden)
        rig.checked()

        val fix = rig.record().fixes.first { it.covers(atMs) }
        assertEquals(KeptBlock(now.startMs, atMs, aired), fix.pieces.first(), "what aired is in the guide as it was")
        assertCovers(fix)
        rig.assertGone(laughs.id, setOf(hidden))
        val shown = assertNotNull(rig.onAir(laughs.id, atMs)).now
        assertEquals(atMs, shown.startMs, "the fill starts now")
        assertFalse(shown.itemId() == hidden)
        assertEquals(hidden, assertNotNull(rig.onAir(laughs.id, atMs - 1)).now.itemId())
    }

    @Test
    fun aHiddenSeries_leavesEveryChannel_andNoFillPicksAnotherEpisodeOfIt() {
        val show = CanonicalId.parse("5".repeat(32))
        val other = CanonicalId.parse("6".repeat(32))
        val episodes = (1..8).map { episode(800 + it, show, it, libA, listOf("Comedy", "Crime")) }
        val others = (1..3).map { episode(820 + it, other, it, libA, listOf("Comedy", "Crime")) }
        // A custom channel shares its titles with the others, so the series is on two channels.
        val mine = custom("custom-mine", 601, rules("Mine", Source.Genre("Crime")))
        val rig = household(episodes + others + comedies.take(1), laughs, mine)
        val ids = ids(episodes)
        val shownOn = listOf(laughs.id, mine.id)
        for (channel in shownOn) assertTrue(rig.ahead(channel).any { it.itemId() in ids }, "it airs on $channel")

        rig.hide(show)
        rig.checked()

        for (channel in shownOn) rig.assertGone(channel, ids)
        assertTrue(rig.record().fixes.all { fix -> fix.pieces.none { it.programId() in ids && it.endMs > atMs } })
    }

    @Test
    fun aHiddenEpisode_leavesItsSeriesOn() {
        val show = CanonicalId.parse("5".repeat(32))
        val episodes = (1..4).map { episode(800 + it, show, it, libA, listOf("Comedy")) }
        val rig = household(episodes, laughs)
        rig.hide(episodes[0].item.id)
        rig.checked()

        rig.assertGone(laughs.id, setOf(episodes[0].item.id))
        assertTrue(rig.ahead(laughs.id).any { it.itemId() == episodes[1].item.id })
    }

    @Test
    fun theOnlyTitleOfAChannel_leavesASlate() {
        val rig = household(comedies.take(1), laughs)
        rig.hide(comedies[0].item.id)
        rig.checked()

        val later = rig.record().fixes.filter { it.blockStartMs > atMs }
        assertTrue(later.isNotEmpty())
        for (fix in later) {
            assertEquals(listOf(KeptBlock(fix.blockStartMs, fix.blockEndMs, KeptContent.Slate)), fix.pieces)
        }
        assertTrue(rig.shown(laughs.id).all { it.airing == Airing.Slate })
    }

    @Test
    fun theCheckAgain_changesNothing_norDoesTheUnhide_andHidingAgainWorks() {
        val rig = household(mixed, laughs)
        val hidden = rig.laterFilm()
        rig.hide(hidden)
        rig.checked()
        val record = rig.record()
        val saves = rig.store.calls.count { it == "save" }

        assertEquals(0, rig.checked())
        assertEquals(record, rig.record())
        assertEquals(0, rig.restarted(lineupOf(laughs)).checked(), "a restart checks once and finds nothing")
        assertEquals(saves, rig.store.calls.count { it == "save" }, "and nothing is written")

        val shown = rig.shown(laughs.id)
        runBlocking { rig.household.unhide(ACCOUNT, hidden) }
        assertEquals(0, rig.checked())
        assertEquals(shown, rig.shown(laughs.id), "today keeps the change after an undo")

        val second = rig.laterFilm()
        rig.hide(second)
        rig.hide(hidden)
        assertTrue(rig.checked() > 0)
        rig.assertGone(laughs.id, setOf(hidden, second))
    }

    @Test
    fun theReplanAHideAsksFor_keepsTodaysDays() {
        val rig = household(mixed, laughs, whodunit)
        rig.replanned()
        val before = rig.days().associate { it.channel.id to it.day.blocks }
        val hidden = rig.laterFilm()

        rig.hide(hidden)
        rig.replanned()

        for ((channel, blocks) in before) assertEquals(blocks, rig.day(channel).day.blocks, "today is not built again")
        rig.checked()
        rig.assertGone(laughs.id, setOf(hidden))
    }

    @Test
    fun aHideOfATitleNoChannelAirs_fixesNothing() {
        val rig = household(mixed + horrorFilm, laughs)
        val before = rig.day(laughs.id).day.blocks
        rig.hide(horrorFilm.item.id)

        assertEquals(0, rig.checked())
        assertEquals(before, rig.day(laughs.id).day.blocks)
    }

    @Test
    fun aHiddenPieceOfARecordedFix_isReplacedInItsPlace() {
        // The block's film leaves the library, and the two shorts fill it with 40 minutes to spare.
        val rig = household(comedies.take(1) + shorts, laughs)
        rig.gone(comedies[0].item.id)
        assertTrue(rig.checked() > 0)
        val fix = rig.record().fixes.first { it.blockStartMs > atMs && it.pieces.size == 2 }
        val (first, second) = fix.pieces

        rig.hide(assertNotNull(second.programId()))
        rig.checked()

        val now = rig.record().fixes.single { it.blockStartMs == fix.blockStartMs && it.blockEndMs == fix.blockEndMs }
        assertTrue(now.household, "a household's refill of a lost fix makes it the household's")
        assertEquals(
            listOf(first, KeptBlock(second.startMs, second.endMs, KeptContent.Slate)),
            now.pieces,
            "the other piece stays, and the rest of the lost film is not this change's to fill",
        )
        rig.assertGone(laughs.id, setOf(second.programId()!!))
    }

    @Test
    fun theOnAirPieceOfARecordedFix_isCut() {
        val rig = household(comedies.take(1) + shorts, laughs)
        rig.gone(comedies[0].item.id)
        rig.checked()
        val fix = rig.record().fixes.first { it.blockStartMs > atMs && it.pieces.size == 2 }
        val first = fix.pieces.first()
        val during = first.startMs + 5 * minute

        rig.hide(assertNotNull(first.programId()))
        rig.checked(during)

        val now = rig.record().fixes.single { it.blockStartMs == fix.blockStartMs && it.blockEndMs == fix.blockEndMs }
        assertEquals(KeptBlock(first.startMs, during, first.content), now.pieces.first())
        assertEquals(fix.pieces[1], now.pieces.last())
        rig.assertGone(laughs.id, setOf(first.programId()!!), during)
    }

    @Test
    fun aBlockBothGoneAndHidden_hasOneFix_theHouseholds() {
        val rig = lostRig(overrides = InMemoryHouseholdOverrideStore())
        rig.hide(lost.item.id)

        assertEquals(1, rig.checked())

        val fix = rig.record().fixes.single()
        assertTrue(fix.isOfTheLostBlock())
        assertTrue(fix.household)
        assertCovers(fix)
    }

    @Test
    fun aHiddenTitle_isNeverMatchedToASuccessor() {
        // The library has the film twice, and would name the second as where the first came back.
        val again = film(702, "Comedy", minutes = 119)
        val successors = Successors { _, _, gone -> gone.associateWith { again.item.id } }
        val longer = film(703, "Comedy", minutes = 120)
        val rig = household(listOf(comedies[0], again, longer), laughs, successors = successors)
        val hidden = comedies[0].item.id
        rig.hide(hidden)
        rig.checked()

        for (fix in rig.record().fixes.filter { it.blockStartMs > atMs }) {
            assertEquals(listOf(longer.item.id), fix.pieces.mapNotNull { it.programId() }, "the fill's own pick")
        }
    }

    @Test
    fun onARepairedDay_theHiddenTailTitleGoes_andAColdStartReadsTheSame() {
        val rig = lostRig(overrides = InMemoryHouseholdOverrideStore())
        rig.hide(shortTail.item.id)
        rig.checked()

        rig.assertGone(laughs.id, setOf(shortTail.item.id))
        val shown = rig.shown(laughs.id)
        assertEquals(shown, rig.restarted(lineupOf(laughs)).shown(laughs.id))
    }

    @Test
    fun aSelectionChangeAfterAHide_doesNotBringItBack() {
        val rig = household(mixed + comediesB, laughs)
        val onAir = assertNotNull(rig.day(laughs.id).blockAt(atMs).itemId())
        val later = rig.laterFilm()
        rig.hide(onAir)
        rig.hide(later)
        rig.checked()

        assertNotNull(rig.change(before = setOf(libA), after = setOf(libA, libB)))

        rig.assertGone(laughs.id, setOf(onAir, later))
        rig.lost(setOf(libA, libB))
        rig.assertGone(laughs.id, setOf(onAir, later))
    }

    @Test
    fun aHiddenTitle_isNoStandIn_andNoFillAtLookup() {
        val rig = household(mixed, laughs)
        val block = rig.window(laughs.id, atMs).first { it.startMs > atMs }
        val hidden = shorts.map { it.item.id }
        hidden.forEach { rig.hide(it) }

        val standIns = runBlocking { rig.source.standIns(laughs.id, block, setOf(assertNotNull(block.itemId()))) }

        assertTrue(standIns.isNotEmpty())
        assertTrue(standIns.none { assertIs<Airing.StandIn>(it.airing).itemId in hidden })
        // The films go too: nothing but the hidden shorts is left to fill their blocks at lookup, so nothing does.
        comedies.take(4).forEach { rig.gone(it.item.id) }
        val own = rig.ahead(laughs.id).filter { it.itemId() in hidden }.map { it.startMs }
        val named = rig.shown(laughs.id).filter { (it.airing as? Airing.Program)?.info != null }
        assertEquals(own, named.map { it.startMs }, "only the shorts' own blocks, which the check has yet to take out")
    }

    @Test
    fun aSeriesThatFillsManyChannels_isTakenOutWhole_andTheFileReads() {
        val show = CanonicalId.parse("5".repeat(32))
        val episodes = (1..60).map { short(1000 + it, show, it) }
        val channels = (1..8).map { custom("custom-m$it", 600 + it, rules("M$it", Source.Genre("Comedy"))) }
        val rig = household(episodes + comedies.take(1), *channels.toTypedArray())
        rig.hide(show)

        val fixed = rig.checked()

        assertTrue(fixed > 256, "more fixes than the old cap kept ($fixed)")
        for (channel in channels) rig.assertGone(channel.id, ids(episodes))
        assertFalse(LineupEvent.LostRepairNotSaved in rig.events)
        val stored = LineupCodec.decode(checkNotNull(rig.store.inner.peek(ACCOUNT)))
        assertEquals(rig.record().fixes, assertIs<LineupCodec.Decoded.Loaded>(stored).repairs.fixes)
    }

    // A 22-minute episode: about 65 fill a day.
    private fun short(
        n: Int,
        series: CanonicalId,
        number: Int,
    ): RuleItem {
        val hourLong = episode(n, series, number, libA, listOf("Comedy"))
        return hourLong.copy(item = hourLong.item.copy(runtimeMs = 22 * minute))
    }
}

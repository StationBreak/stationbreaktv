// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.SeededGen
import tv.stationbreak.core.engine.forAllCases
import tv.stationbreak.core.engine.rules
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.model.OrderingMode
import tv.stationbreak.core.model.Seed
import tv.stationbreak.core.rules.AdultMark
import tv.stationbreak.core.rules.Ordering
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LineupEditsTest {
    // A real kid key: KidStatus reads StarterCatalog.EVER_KID_SAFE_KEYS, not the catalog passed to the edits.
    private val kidKey = StarterCatalog.EVER_KID_SAFE_KEYS.first()

    private val catalog =
        TestCatalog(
            listOf(
                recipeOf("western", 310),
                recipeOf("mystery", 205),
                recipeOf("spicy", 330, optIn = true),
            ),
            retiredNumbers = setOf(301),
        )

    private val someRules = rules(listOf(Source.Genre("drama")))

    private fun starter(
        key: String,
        number: Int?,
        state: ChannelState = ChannelState.On,
        override: Int? = null,
        id: ChannelId = LineupIds.starter(key),
    ) = LineupChannel(id, number, override, null, state, ChannelSource.Starter(key, false, someRules), 5L)

    private fun custom(
        name: String,
        number: Int?,
        state: ChannelState = ChannelState.Shelf,
    ) = LineupChannel(ChannelId("custom:$name"), null, number, null, state, ChannelSource.Custom(someRules), 5L)

    private fun lineupOf(vararg channels: LineupChannel) = Lineup(SERVER, USER, 1, 0, true, channels.toList())

    private fun apply(
        lineup: Lineup,
        edit: LineupEdit,
    ): EditOutcome = LineupEdits.apply(lineup, edit, 99L, 99L + DAY_MS, catalog)

    private fun applied(
        lineup: Lineup,
        edit: LineupEdit,
    ): Lineup = assertIs<EditOutcome.Applied>(apply(lineup, edit)).lineup

    private fun refusal(
        lineup: Lineup,
        edit: LineupEdit,
    ): EditRefusal = assertIs<EditOutcome.Refused>(apply(lineup, edit)).refusal

    private fun Lineup.byId(id: ChannelId) = channels.first { it.id == id }

    private val western = LineupIds.starter("western")
    private val mystery = LineupIds.starter("mystery")

    @Test
    fun switchOnTurnsAShelfOrHiddenChannelOnAndStampsTheTime() {
        val lineup =
            lineupOf(starter("western", 310, ChannelState.Shelf), starter("mystery", 205, ChannelState.UserHidden))
        val after = applied(applied(lineup, LineupEdit.SwitchOn(western)), LineupEdit.SwitchOn(mystery))
        for (id in listOf(western, mystery)) {
            assertEquals(ChannelState.On, after.byId(id).state)
            assertEquals(99L, after.byId(id).onSinceMs)
        }
    }

    @Test
    fun switchOnAnOnChannelChangesNothing() {
        val lineup = lineupOf(starter("western", 310))
        assertEquals(lineup, applied(lineup, LineupEdit.SwitchOn(western)))
    }

    @Test
    fun switchOnGivesANumberlessKidChannelTheLowestFreeKidsNumber() {
        val kid = starter(kidKey, null, ChannelState.Shelf)
        val lineup = lineupOf(starter("western", 310), starter("mystery", 1), starter("other", null, override = 2), kid)
        val after = applied(lineup, LineupEdit.SwitchOn(kid.id))
        assertEquals(3, after.byId(kid.id).numberOverride)
        assertNull(after.byId(kid.id).defaultNumber)
    }

    @Test
    fun switchOnGivesAStarterTheLowestFreeNumberInItsRecipeBand() {
        val lineup = lineupOf(starter("western", null, ChannelState.Shelf), starter("other", 300), custom("x", 303))
        assertEquals(302, applied(lineup, LineupEdit.SwitchOn(western)).byId(western).number)
    }

    @Test
    fun switchOnSkipsDefaultAndRetiredNumbers() {
        // 300 is another channel's default (although overridden away), 301 is retired.
        val lineup = lineupOf(starter("western", null, ChannelState.Shelf), starter("other", 300, override = 700))
        val after = applied(lineup, LineupEdit.SwitchOn(western))
        assertEquals(302, after.byId(western).numberOverride)
    }

    @Test
    fun switchOnGivesGrownUpLeftoversTheGeneralBandAndACustomChannelItsOwnBand() {
        val odds =
            LineupChannel(
                LineupIds.leftovers("odds"),
                null,
                null,
                null,
                ChannelState.Shelf,
                ChannelSource.Leftovers("odds", null),
                0L,
            )
        val mine = custom("mine", null)
        val after = applied(applied(lineupOf(odds, mine), LineupEdit.SwitchOn(odds.id)), LineupEdit.SwitchOn(mine.id))
        assertEquals(100, after.byId(odds.id).number)
        assertEquals(LineupDefaults.CUSTOM_NUMBERS.first, after.byId(mine.id).number)
    }

    @Test
    fun switchOnFallsBackToTheLowestFreeNumberFrom100() {
        // A starter whose recipe has left the catalog has no band.
        val orphan = starter("gone", null, ChannelState.Shelf)
        val lineup = lineupOf(orphan, starter("other", 100), starter("more", 101))
        assertEquals(102, applied(lineup, LineupEdit.SwitchOn(orphan.id)).byId(orphan.id).number)
    }

    @Test
    fun switchOnWithNoFreeNumberIsRefused() {
        val full = (1..99).map { starter("k$it", it) }
        val kid = starter(kidKey, null, ChannelState.Shelf)
        val lineup = lineupOf(kid, *full.toTypedArray())
        assertEquals(EditRefusal.NoFreeNumber, refusal(lineup, LineupEdit.SwitchOn(kid.id)))
    }

    @Test
    fun switchOnIsNeverRefusedForAFullLineup() {
        // A full lineup: the planner's picks and two more channels. The switch-on is never refused, however full.
        // What it costs at the boundary is the seat rule's (`LineupPlannerSeatRuleTest`), not an edit's.
        val on = (0 until LineupDefaults.PLANNER_PICKS + 2).map { starter("k$it", 300 + it) }
        val lineup = lineupOf(starter("western", null, ChannelState.Shelf, id = western), *on.toTypedArray())
        val after = applied(lineup, LineupEdit.SwitchOn(western))
        assertEquals(LineupDefaults.PLANNER_PICKS + 3, after.channels.count { it.state == ChannelState.On })
    }

    @Test
    fun switchOnRefusesAnUnusableChannel() {
        val bad = LineupChannel(ChannelId("bad"), 5, null, null, ChannelState.Shelf, ChannelSource.Unusable("{}"), 0L)
        assertEquals(EditRefusal.NotSwitchable, refusal(lineupOf(bad), LineupEdit.SwitchOn(bad.id)))
    }

    @Test
    fun switchOnRefusesAnOptInStarterUnconfirmed() {
        val spicy = LineupIds.starter("spicy")
        val lineup = lineupOf(starter("spicy", 330, ChannelState.Shelf))
        assertEquals(EditRefusal.OptInNotConfirmed, refusal(lineup, LineupEdit.SwitchOn(spicy)))
        val confirmed = applied(lineup, LineupEdit.SwitchOn(spicy, confirmedOptIn = true))
        assertEquals(ChannelState.On, confirmed.byId(spicy).state)
    }

    @Test
    fun anEditOfAnUnknownChannelIsRefused() {
        val lineup = lineupOf(starter("western", 310))
        val ghost = ChannelId("ghost")
        val edits =
            listOf(
                LineupEdit.SwitchOn(ghost),
                LineupEdit.SwitchOff(ghost),
                LineupEdit.SetNumber(ghost, 5),
                LineupEdit.ClearNumber(ghost),
            )
        for (edit in edits) assertEquals(EditRefusal.UnknownChannel, refusal(lineup, edit), "$edit")
    }

    @Test
    fun switchOffHidesAnOnOrShelvedChannel() {
        val other = LineupIds.starter("other")
        val shelved = starter("other", 300, ChannelState.Shelf)
        val lineup = lineupOf(starter("western", 310), starter("mystery", 205), shelved)
        val after = applied(applied(lineup, LineupEdit.SwitchOff(western)), LineupEdit.SwitchOff(other))
        assertEquals(ChannelState.UserHidden, after.byId(western).state)
        assertEquals(ChannelState.UserHidden, after.byId(other).state)
        assertEquals(ChannelState.On, after.byId(mystery).state)
    }

    @Test
    fun switchOffRefusesTheLastOnChannel() {
        val lineup = lineupOf(starter("western", 310), starter("mystery", 205, ChannelState.Shelf))
        assertEquals(EditRefusal.LastOn, refusal(lineup, LineupEdit.SwitchOff(western)))
    }

    // #1147: a channel set to leave at the boundary does not count as On for the last-on rule, or switching off the
    // other one would leave no channel On after the boundary.
    @Test
    fun switchOffRefusesTheLastChannelThatStaysWhenTheOtherOneIsLeaving() {
        val leaving = starter("mystery", 205).copy(leavesAtMs = 99L + DAY_MS)
        val lineup = lineupOf(starter("western", 310), leaving)
        assertEquals(EditRefusal.LastOn, refusal(lineup, LineupEdit.SwitchOff(western)))
    }

    @Test
    fun switchOffOfALeavingChannelIsAllowedWhileAnotherStays() {
        val leaving = starter("mystery", 205).copy(leavesAtMs = 99L + DAY_MS)
        val lineup = lineupOf(starter("western", 310), leaving)
        assertEquals(ChannelState.UserHidden, applied(lineup, LineupEdit.SwitchOff(mystery)).byId(mystery).state)
    }

    // PR 5 final round, item 6: a channel the planner switched on for the boundary is not on the air yet, so switching
    // it off takes nothing off the air: it goes back on the shelf even when it is the only channel switched on.
    @Test
    fun switchOffOfAChannelStartingAtTheBoundaryIsAllowedWhenItIsTheOnlyOneOn() {
        val starting = starter("western", 310).copy(onSinceMs = 99L + DAY_MS)
        val lineup = lineupOf(starting, starter("mystery", 205, ChannelState.Shelf))

        val after = applied(lineup, LineupEdit.SwitchOff(western))

        assertEquals(ChannelState.Shelf, after.byId(western).state)
        // One already on the air is still the last one on.
        assertEquals(EditRefusal.LastOn, refusal(lineupOf(starter("western", 310)), LineupEdit.SwitchOff(western)))
    }

    // A viewer's SwitchOn of a channel the planner switched on for the boundary puts it on the air now, as the
    // viewer's choice.
    @Test
    fun switchOnOfAChannelStartingAtTheBoundaryAirsItNow() {
        val starting = starter("western", 310).copy(onSinceMs = 99L + DAY_MS)
        val lineup = lineupOf(starting, starter("mystery", 205))

        val western = applied(lineup, LineupEdit.SwitchOn(this.western)).byId(this.western)

        assertEquals(ChannelState.On, western.state)
        assertEquals(99L, western.onSinceMs)
        assertTrue(western.chosenByViewer)
        assertFalse(western.startsAfter(LineupDay.endingAt(99L + DAY_MS)))
    }

    // The consent gate comes first: an opt-in channel starting at the boundary is not put on the air without it.
    @Test
    fun switchOnOfAnOptInChannelStartingAtTheBoundaryStillNeedsTheConfirmation() {
        val starting = starter("spicy", 330).copy(onSinceMs = 99L + DAY_MS)
        val lineup = lineupOf(starting, starter("mystery", 205))
        val spicy = LineupIds.starter("spicy")

        assertEquals(EditRefusal.OptInNotConfirmed, refusal(lineup, LineupEdit.SwitchOn(spicy)))
        assertEquals(99L, applied(lineup, LineupEdit.SwitchOn(spicy, confirmedOptIn = true)).byId(spicy).onSinceMs)
    }

    @Test
    fun setNumberRefusesZeroAnd1000() {
        val lineup = lineupOf(starter("western", 310))
        assertEquals(EditRefusal.OutOfRange, refusal(lineup, LineupEdit.SetNumber(western, 0)))
        assertEquals(EditRefusal.OutOfRange, refusal(lineup, LineupEdit.SetNumber(western, 1000)))
        assertEquals(999, applied(lineup, LineupEdit.SetNumber(western, 999)).byId(western).number)
    }

    @Test
    fun setNumberRefusesTheKidsBandForAGrownUpStarter() {
        // "western" is no kid key and sits at 310, outside the Kids band.
        val lineup = lineupOf(starter("western", 310))
        assertEquals(EditRefusal.KidsBandOnly, refusal(lineup, LineupEdit.SetNumber(western, 20)))
    }

    // #1052: a migrated kid channel is Custom but keeps its kid key in its ID, so it is a kid channel at any number.
    private fun migratedKid(number: Int) =
        LineupChannel(
            LineupIds.starter(kidKey),
            number,
            null,
            null,
            ChannelState.On,
            ChannelSource.Custom(someRules),
            5L,
        )

    @Test
    fun aMigratedKidChannelMovesIntoTheKidsBandAndOutToTheGeneralBandStillKid() {
        val id = LineupIds.starter(kidKey)
        val out = lineupOf(migratedKid(150))
        assertEquals(20, applied(out, LineupEdit.SetNumber(id, 20)).byId(id).number)
        val inside = lineupOf(migratedKid(20))
        val moved = applied(inside, LineupEdit.SetNumber(id, 150)).byId(id)
        assertEquals(150, moved.number)
        assertTrue(KidStatus.isKidChannel(moved))
    }

    @Test
    fun aMigratedKidChannelSwapsNumbersWithAKidChannelAsMoverOrHolder() {
        val id = LineupIds.starter(kidKey)
        val other = migratedOther(20)
        val lineup = lineupOf(migratedKid(150), other)
        val asMover = applied(lineup, LineupEdit.SetNumber(id, 20, swapWith = other.id))
        assertEquals(20, asMover.byId(id).number)
        assertEquals(150, asMover.byId(other.id).number)
        val asHolder = applied(lineup, LineupEdit.SetNumber(other.id, 150, swapWith = id))
        assertEquals(20, asHolder.byId(id).number)
        assertEquals(150, asHolder.byId(other.id).number)
    }

    // A second kid key, so a swap has two kid channels in play.
    private fun migratedOther(number: Int): LineupChannel {
        val key =
            StarterCatalog.EVER_KID_SAFE_KEYS.first { it != kidKey && it !in StarterCatalog.KIDS_KEYS_NOW_FAMILY }
        return LineupChannel(
            LineupIds.starter(key),
            number,
            null,
            null,
            ChannelState.On,
            ChannelSource.Custom(someRules),
            5L,
        )
    }

    // #1078: the young bands promise their audience by number, so After Hours never moves below 100.
    @Test
    fun afterHoursCannotMoveBelow100ByANumberOrASwap() {
        val afterHours = LineupIds.starter(AdultMark.AFTER_HOURS_KEY)
        val lineup = lineupOf(starter(AdultMark.AFTER_HOURS_KEY, 504), starter("western", 310), custom("low", 60))
        val below = EditRefusal.BelowBand(Band.General)
        for (number in listOf(40, 60, 80, 99)) {
            assertEquals(below, refusal(lineup, LineupEdit.SetNumber(afterHours, number)), "$number")
        }
        // Into the Kids band it is refused as not a kid channel, as any grown-up channel is.
        assertEquals(EditRefusal.KidsBandOnly, refusal(lineup, LineupEdit.SetNumber(afterHours, 1)))
        assertEquals(100, applied(lineup, LineupEdit.SetNumber(afterHours, 100)).byId(afterHours).number)
        // The channel at 60 asking for 504 would send After Hours to 60.
        val swap = LineupEdit.SetNumber(ChannelId("custom:low"), 504, swapWith = afterHours)
        assertEquals(EditRefusal.BelowBand(Band.General), refusal(lineup, swap))
        // A grown-up built-in cannot move into 34 to 99 either (#1097): its floor is its band's.
        assertEquals(EditRefusal.BelowBand(Band.General), refusal(lineup, LineupEdit.SetNumber(western, 50)))
    }

    // The same guard through ClearNumber and ReplaceCustom, each with a swap (#1088).
    @Test
    fun afterHoursCannotBeSwappedBelow100ThroughClearNumberOrReplaceCustom() {
        val afterHours = LineupIds.starter(AdultMark.AFTER_HOURS_KEY)
        // Western sits at 60 though its default is 310; After Hours holds 310. Clearing it would give After Hours 60.
        val cleared =
            lineupOf(starter("western", 310, override = 60), starter(AdultMark.AFTER_HOURS_KEY, 504, override = 310))
        val below = EditRefusal.BelowBand(Band.General)
        assertEquals(below, refusal(cleared, LineupEdit.ClearNumber(western, swapWith = afterHours)))
        // A custom channel at 60 saved at 504, After Hours' number, would send After Hours to 60.
        val mine = custom("low", 60)
        val replaced = lineupOf(starter(AdultMark.AFTER_HOURS_KEY, 504), mine)
        val replace = LineupEdit.ReplaceCustom(mine.id, someRules, 504, swapWith = afterHours, band = null)
        assertEquals(below, refusal(replaced, replace))
        // Both stay refused with the swap named or not, and a swap at or above 100 still works.
        val high = custom("high", 700)
        val ok = LineupEdit.ReplaceCustom(high.id, someRules, 504, swapWith = afterHours, band = null)
        assertEquals(700, applied(lineupOf(starter(AdultMark.AFTER_HOURS_KEY, 504), high), ok).byId(afterHours).number)
    }

    @Test
    fun setNumberAllowsAKidChannelAbove99() {
        val kid = starter(kidKey, 5)
        val after = applied(lineupOf(kid, starter("western", 310)), LineupEdit.SetNumber(kid.id, 450))
        assertEquals(450, after.byId(kid.id).number)
    }

    @Test
    fun setNumberAllowsAKidChannelInsideTheKidsBand() {
        val kid = starter(kidKey, 5)
        assertEquals(40, applied(lineupOf(kid), LineupEdit.SetNumber(kid.id, 40)).byId(kid.id).number)
    }

    @Test
    fun setNumberReportsTheHolderWithoutSwap() {
        val lineup = lineupOf(starter("western", 310), starter("mystery", 205))
        assertEquals(EditRefusal.NumberTaken(mystery), refusal(lineup, LineupEdit.SetNumber(western, 205)))
    }

    @Test
    fun setNumberChecksRangeAndKidsBandBeforeTaken() {
        val lineup = lineupOf(starter("western", 310), starter("mystery", 20))
        assertEquals(EditRefusal.KidsBandOnly, refusal(lineup, LineupEdit.SetNumber(western, 20)))
    }

    @Test
    fun setNumberWithTheMatchingSwapTradesNumbers() {
        val lineup = lineupOf(starter("western", 310), starter("mystery", 205))
        val after = applied(lineup, LineupEdit.SetNumber(western, 205, swapWith = mystery))
        assertEquals(205, after.byId(western).number)
        assertEquals(310, after.byId(mystery).number)
    }

    @Test
    fun everyViewerEditMarksTheChannel() {
        val edits =
            listOf(
                starter("western", 310, ChannelState.Shelf) to { id: ChannelId -> LineupEdit.SwitchOn(id) },
                starter("western", 310) to { id: ChannelId -> LineupEdit.SwitchOff(id) },
                starter("western", 310) to { id: ChannelId -> LineupEdit.SetNumber(id, 350) },
                starter("western", 310, override = 350) to { id: ChannelId -> LineupEdit.ClearNumber(id) },
            )
        for ((channel, edit) in edits) {
            val lineup = lineupOf(channel, starter("mystery", 205))
            assertTrue(!lineup.byId(western).chosenByViewer)

            val after = applied(lineup, edit(western))

            assertTrue(after.byId(western).chosenByViewer, "${edit(western)} marks the channel")
            assertTrue(!after.byId(mystery).chosenByViewer, "${edit(western)} leaves the others")
        }
    }

    @Test
    fun aSwapMarksBothChannels() {
        val lineup = lineupOf(starter("western", 310), starter("mystery", 205), starter("other", 300))

        val after = applied(lineup, LineupEdit.SetNumber(western, 205, swapWith = mystery))

        assertTrue(after.byId(western).chosenByViewer)
        assertTrue(after.byId(mystery).chosenByViewer)
        assertTrue(!after.byId(LineupIds.starter("other")).chosenByViewer)
    }

    @Test
    fun replaceCustomWithASwapMarksTheSwapHolder() {
        val mine = custom("mine", 650, ChannelState.On)
        val lineup = lineupOf(mine, custom("other", 651, ChannelState.On), starter("western", 310))
        val edit = LineupEdit.ReplaceCustom(mine.id, someRules, 651, swapWith = ChannelId("custom:other"), band = null)

        val after = applied(lineup, edit)

        assertEquals(650, after.byId(ChannelId("custom:other")).number)
        assertTrue(after.byId(ChannelId("custom:other")).chosenByViewer)
        assertTrue(!after.byId(western).chosenByViewer)
    }

    @Test
    fun useMyCollectionsSetsTheFlagAndTheBasis() {
        val lineup = lineupOf(starter("western", 310), starter("mystery", 205))
        val after = applied(lineup, LineupEdit.UseMyCollections(false))

        assertEquals(false, after.useMyCollections)
        assertEquals(CurationBasis(99L + DAY_MS, emptySet(), household = true), after.curationBasis)
        assertEquals(true, after.householdFor(99L + DAY_MS - 1))
        assertEquals(false, after.householdFor(99L + DAY_MS))
        assertEquals(lineup.channels, after.channels, "no channel changes, and none is marked as chosen")
        val back = applied(after, LineupEdit.UseMyCollections(true))
        assertEquals(true, back.useMyCollections)
        assertEquals(after.curationBasis, back.curationBasis, "the pending basis is kept, so today is not changed")
    }

    @Test
    fun theSameValueChangesNothing() {
        val lineup = lineupOf(starter("western", 310))
        assertEquals(lineup, applied(lineup, LineupEdit.UseMyCollections(true)))
    }

    @Test
    fun removingACustomChannelPrunesTheCurationBasis() {
        val mine = custom("mine", 650, ChannelState.On)
        val base = lineupOf(mine, starter("western", 310))
        val lineup = base.copy(curationBasis = CurationBasis(5L, setOf(mine.id, western), household = false))

        val after = applied(lineup, LineupEdit.RemoveCustom(mine.id))

        assertEquals(setOf(western), after.curationBasis?.on)
    }

    @Test
    fun onlyAStarterHoldsAShelfReasonAndOnlyAStarterOrCustomLeaves() {
        assertEquals(1L, custom("a", 650).copy(leavesAtMs = 1L).leavesAtMs) // a retired starter kept as custom
        assertFailsWith<IllegalArgumentException> { custom("a", 650).copy(shelfReason = ShelfReason.Empty) }
        assertEquals(1L, starter("western", 310).copy(leavesAtMs = 1L).leavesAtMs)
    }

    @Test
    fun rewritingOrReshufflingARetiredStarterThatIsLeavingKeepsItOn() {
        val shuffle = someRules.copy(formatVersion = 2, ordering = Ordering(OrderingMode.Shuffle))
        val leaving =
            LineupChannel(
                ChannelId("custom:starter:gone"),
                null,
                650,
                null,
                ChannelState.On,
                ChannelSource.Custom(shuffle),
                5L,
                leavesAtMs = 1_000L,
            )
        val lineup = lineupOf(leaving)
        val edits =
            listOf(
                LineupEdit.ReplaceCustom(leaving.id, shuffle, null, band = null),
                LineupEdit.Reseed(leaving.id, Seed(7uL)),
            )
        for (edit in edits) {
            val after = applied(lineup, edit).byId(leaving.id)
            assertNull(after.leavesAtMs, "$edit")
            assertEquals(ViewerChoice.Touched, after.viewerChoice, "$edit")
            assertEquals(ChannelState.On, after.state)
        }
    }

    @Test
    fun swapWithAChannelThatNoLongerHoldsTheNumberIsRefused() {
        val lineup = lineupOf(starter("western", 310), starter("mystery", 205), starter("other", 300))
        val other = LineupIds.starter("other")
        val edit = LineupEdit.SetNumber(western, 205, swapWith = other)
        assertEquals(EditRefusal.NumberTaken(mystery), refusal(lineup, edit))
    }

    @Test
    fun swapRefusesSendingAGrownUpChannelIntoTheKidsBand() {
        val kid = starter(kidKey, 5)
        val lineup = lineupOf(kid, starter("western", 310))
        val edit = LineupEdit.SetNumber(kid.id, 310, swapWith = western)
        assertEquals(EditRefusal.KidsBandOnly, refusal(lineup, edit))
    }

    @Test
    fun swapGivesTheHolderANumberWhenTheEditedChannelHadNone() {
        val shelved = starter("western", null, ChannelState.Shelf)
        val lineup = lineupOf(shelved, starter("mystery", 205))
        val after = applied(lineup, LineupEdit.SetNumber(western, 205, swapWith = mystery))
        assertEquals(205, after.byId(western).number)
        // 205 is now held, so the holder takes the next free number in its band.
        assertEquals(200, after.byId(mystery).number)
    }

    @Test
    fun settingAChannelToItsOwnNumberChangesNothing() {
        val lineup = lineupOf(starter("western", 310, override = 700))
        assertEquals(lineup, applied(lineup, LineupEdit.SetNumber(western, 700)))
    }

    @Test
    fun anOverrideEqualToTheDefaultIsStoredAsNull() {
        val lineup = lineupOf(starter("western", 310, override = 700))
        assertNull(applied(lineup, LineupEdit.SetNumber(western, 310)).byId(western).numberOverride)
        val moved = applied(lineupOf(starter("western", 310)), LineupEdit.SetNumber(western, 320))
        assertEquals(320, moved.byId(western).numberOverride)
    }

    @Test
    fun clearNumberGoesBackToTheDefault() {
        val lineup = lineupOf(starter("western", 310, override = 700))
        val after = applied(lineup, LineupEdit.ClearNumber(western))
        assertNull(after.byId(western).numberOverride)
        assertEquals(310, after.byId(western).number)
    }

    @Test
    fun clearNumberWithoutADefaultChangesNothing() {
        val lineup = lineupOf(custom("mine", 700))
        assertEquals(lineup, applied(lineup, LineupEdit.ClearNumber(ChannelId("custom:mine"))))
    }

    @Test
    fun clearNumberReportsTheHolderOfTheDefault() {
        val lineup = lineupOf(starter("western", 310, override = 700), starter("mystery", 205, override = 310))
        assertEquals(EditRefusal.NumberTaken(mystery), refusal(lineup, LineupEdit.ClearNumber(western)))
    }

    @Test
    fun clearNumberWithSwapTradesNumbers() {
        val lineup = lineupOf(starter("western", 310, override = 700), starter("mystery", 205, override = 310))
        val after = applied(lineup, LineupEdit.ClearNumber(western, swapWith = mystery))
        assertEquals(310, after.byId(western).number)
        assertEquals(700, after.byId(mystery).number)
    }

    @Test
    fun everyAppliedLineupKeepsTheInvariants() {
        var applied = 0
        var refused = 0
        forAllCases("lineup-edits", 0x45444954uL, CASES) { gen ->
            var lineup = randomLineup(gen)
            repeat(EDITS) {
                val edit = randomEdit(gen, lineup)
                when (val outcome = LineupEdits.apply(lineup, edit, 7L, 7L + DAY_MS, catalog)) {
                    is EditOutcome.Applied -> {
                        // Building a Lineup checks the invariants; this also checks nothing else was lost.
                        val ids = lineup.channels.map { c -> c.id }
                        val after = outcome.lineup.channels.map { c -> c.id }
                        when (edit) {
                            is LineupEdit.AddCustom -> assertEquals(ids + edit.id, after, "$edit")
                            is LineupEdit.RemoveCustom -> assertEquals(ids - edit.id, after, "$edit")
                            else -> assertEquals(ids, after, "$edit")
                        }
                        assertCustomEdit(lineup, edit, outcome.lineup)
                        lineup = outcome.lineup
                        applied++
                    }

                    is EditOutcome.Refused -> {
                        refused++
                    }
                }
            }
        }
        assertTrue(applied > 1_000, "applied: $applied")
        assertTrue(refused > 1_000, "refused: $refused")
    }

    private fun randomLineup(gen: SeededGen): Lineup {
        val count = gen.nextInt(2..8)
        val numbers = (listOf(1, 2, 3, 150, 205, 310, 311, 320, 700, 701) + (4..12)).distinct()
        val picked = mutableSetOf<Int>()
        val channels =
            List(count) { i ->
                val number = numbers[gen.nextInt(numbers.size)].takeIf { gen.chance(80) && picked.add(it) }
                val state = if (number == null) ChannelState.Shelf else gen.pick(ChannelState.entries)
                when (gen.nextInt(3)) {
                    0 -> starter(if (i == 0) kidKey else "k$i", number, state, id = ChannelId("c$i"))
                    1 -> custom("c$i", number, state).let { it.copy(id = ChannelId("c$i")) }
                    else -> starter("western", number, state, id = ChannelId("c$i"))
                }
            }
        return Lineup(SERVER, USER, 1, 0, true, channels)
    }

    private fun randomEdit(
        gen: SeededGen,
        lineup: Lineup,
    ): LineupEdit.ChannelEdit {
        val ids = lineup.channels.map { it.id } + ChannelId("ghost")
        val id = gen.pick(ids)
        val holders = lineup.channels.filter { it.number != null }
        val number = if (holders.isNotEmpty() && gen.chance(60)) gen.pick(holders).number!! else gen.nextInt(0..1001)
        val swap = if (gen.chance(50)) gen.pick(ids) else null
        val fresh = ChannelId("n${gen.nextInt(0..3)}")
        val newRules = someRules.copy(seed = Seed(gen.nextInt(0..99).toULong()))
        return when (gen.nextInt(8)) {
            0 -> {
                LineupEdit.SwitchOn(id, confirmedOptIn = gen.chance(50))
            }

            1 -> {
                LineupEdit.SwitchOff(id)
            }

            2 -> {
                LineupEdit.SetNumber(id, number, swap)
            }

            3 -> {
                LineupEdit.ClearNumber(id, swap)
            }

            4 -> {
                val given = if (gen.chance(50)) null else number
                LineupEdit.AddCustom(fresh, newRules, given, Band.Kids.takeIf { gen.chance(30) }, customLimit = null)
            }

            5 -> {
                LineupEdit.ReplaceCustom(
                    id,
                    newRules,
                    number.takeIf { gen.chance(50) },
                    swap,
                    band = Band.Kids.takeIf { gen.chance(30) },
                )
            }

            6 -> {
                LineupEdit.Reseed(id, newRules.seed)
            }

            else -> {
                LineupEdit.RemoveCustom(id)
            }
        }
    }

    // Kids off is only the owner's switch: a channel other than the edited one never stops being a kid channel, and
    // the edited one only by a replace without the kids flag.
    private fun assertKidStatusKept(
        before: Lineup,
        edit: LineupEdit.ChannelEdit,
        after: Lineup,
    ) {
        val lost =
            before.channels.filter { old ->
                val new = after.channels.firstOrNull { it.id == old.id }
                new != null && KidStatus.isKidChannel(old) && !KidStatus.isKidChannel(new)
            }
        for (old in lost) {
            val allowed = old.id == edit.id && edit is LineupEdit.ReplaceCustom && edit.band != Band.Kids
            assertTrue(allowed, "${old.id} stopped being a kid channel by $edit")
        }
    }

    // What an applied custom edit must have kept: the stored seed through a replace, only the seed through a reseed.
    private fun assertCustomEdit(
        before: Lineup,
        edit: LineupEdit.ChannelEdit,
        after: Lineup,
    ) {
        val old = before.channels.firstOrNull { it.id == edit.id }
        val new = after.channels.firstOrNull { it.id == edit.id }
        val oldRules = (old?.source as? ChannelSource.Custom)?.rules
        val newRules = (new?.source as? ChannelSource.Custom)?.rules
        assertKidStatusKept(before, edit, after)
        when (edit) {
            is LineupEdit.ReplaceCustom -> {
                assertEquals(oldRules?.seed, newRules?.seed, "$edit")
                assertEquals(old?.state, new?.state, "$edit")
            }

            is LineupEdit.Reseed -> {
                assertEquals(oldRules?.copy(seed = edit.seed), newRules, "$edit")
                assertEquals(old?.copy(source = new!!.source), new, "$edit")
            }

            is LineupEdit.AddCustom -> {
                assertEquals(ChannelState.On, new?.state, "$edit")
                if (edit.band == Band.Kids) assertTrue(KidStatus.isKidChannel(new!!), "$edit")
            }

            else -> {
                Unit
            }
        }
    }

    private companion object {
        const val CASES = 300
        const val EDITS = 12
    }
}

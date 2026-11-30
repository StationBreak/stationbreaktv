// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

import tv.stationbreak.core.engine.rules
import tv.stationbreak.core.model.ChannelId
import tv.stationbreak.core.rules.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Number edits on a retired former-kid channel: Custom, but its ID keeps the kid key (#1052).
class MigratedKidEditsTest {
    private val kidKey = StarterCatalog.EVER_KID_SAFE_KEYS.first()

    private val catalog = TestCatalog(emptyList())

    private val someRules = rules(listOf(Source.Genre("drama")))

    private fun lineupOf(vararg channels: LineupChannel) = Lineup(SERVER, USER, 1, 0, true, channels.toList())

    private fun applied(
        lineup: Lineup,
        edit: LineupEdit,
    ): Lineup = assertIs<EditOutcome.Applied>(LineupEdits.apply(lineup, edit, 99L, 99L + DAY_MS, catalog)).lineup

    private fun Lineup.byId(id: ChannelId) = channels.first { it.id == id }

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

    // ClearNumber takes a migrated kid channel back to its default number: out of the Kids band, still a kid channel.
    @Test
    fun clearNumberTakesAMigratedKidChannelBackToItsDefaultAndItStaysKid() {
        val id = LineupIds.starter(kidKey)
        val moved = migratedKid(150).copy(numberOverride = 20)
        val after = applied(lineupOf(moved), LineupEdit.ClearNumber(id)).byId(id)
        assertEquals(150, after.number)
        assertNull(after.numberOverride)
        assertTrue(KidStatus.isKidChannel(after))
    }

    @Test
    fun clearNumberSwapsAMigratedKidChannelWithTheHolderOfItsDefault() {
        val id = LineupIds.starter(kidKey)
        val holder = migratedOther(150)
        val lineup = lineupOf(migratedKid(150).copy(numberOverride = 20), holder)
        val after = applied(lineup, LineupEdit.ClearNumber(id, swapWith = holder.id))
        assertEquals(150, after.byId(id).number)
        assertEquals(20, after.byId(holder.id).number)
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
}

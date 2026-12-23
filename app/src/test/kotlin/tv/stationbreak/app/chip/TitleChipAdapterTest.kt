// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.stationbreak.core.domain.FakeProEntitlement
import tv.stationbreak.core.domain.LibraryAccount
import tv.stationbreak.core.domain.kids.FakeKidsLock
import tv.stationbreak.core.domain.kids.MonotonicClock
import tv.stationbreak.core.domain.lineup.InMemoryHouseholdOverrideStore
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.chip.ChipPin
import tv.stationbreak.core.domain.lineup.chip.PinGrace
import tv.stationbreak.core.domain.lineup.chip.TitleChip
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.UserId
import tv.stationbreak.core.ui.chip.ChipBand
import tv.stationbreak.core.ui.chip.ChipDo
import tv.stationbreak.core.ui.chip.ChipReply
import tv.stationbreak.core.ui.chip.ChipRow
import tv.stationbreak.core.ui.chip.ChipScope
import tv.stationbreak.core.ui.chip.ChipState
import tv.stationbreak.core.ui.chip.ChipSubject
import tv.stationbreak.core.ui.chip.LineupChangesPort
import tv.stationbreak.core.domain.lineup.chip.ChipRow as DomainRow
import tv.stationbreak.core.domain.lineup.chip.ChipScope as DomainScope
import tv.stationbreak.core.domain.lineup.chip.ChipState as DomainState

/** The port the screens use, over the real chip: the mirrored types map by name, and a bad ID is refused. */
class TitleChipAdapterTest {
    private val account = LibraryAccount(ServerId("s"), UserId("u"))
    private val lock = FakeKidsLock()
    private val chip =
        TitleChip(
            InMemoryHouseholdOverrideStore(),
            MutableStateFlow<LibraryAccount?>(account),
            ChipPin(lock, PinGrace(MonotonicClock { 0L })),
            FakeProEntitlement(initial = true),
            MutableStateFlow(true),
        )
    private val port = TitleChipAdapter(chip, LineupChangesPort.None)
    private val movie = ChipSubject("1".repeat(32), null, "A Movie", null, rating = "PG", factsKnown = true)

    @Test
    fun everyMirroredNameIsInTheDomain() {
        DomainRow.entries.forEach { ChipRow.valueOf(it.name) }
        DomainState.entries.forEach { ChipState.valueOf(it.name) }
        DomainScope.entries.forEach { ChipScope.valueOf(it.name) }
        NumberBand.entries.forEach { ChipBand.valueOf(it.name) }
        assertEquals(DomainRow.entries.size, ChipRow.entries.size)
        assertEquals(DomainState.entries.size, ChipState.entries.size)
        assertEquals(DomainScope.entries.size, ChipScope.entries.size)
        assertEquals(NumberBand.entries.size, ChipBand.entries.size)
    }

    @Test
    fun theOfferCarriesTheMenuAndOnlyTheBandsTheLimitAllows() =
        runBlocking {
            val offer = checkNotNull(port.offer(movie.copy(rating = "R")))
            val menu = offer.menus.getValue(ChipScope.Item)
            assertEquals(listOf(ChipBand.Adults), menu.bands)
            assertEquals(true, ChipRow.MoveToBand in menu.rows)
        }

    @Test
    fun aSavedChangeShowsAsAMarkByItemId() =
        runBlocking {
            assertEquals(ChipReply.Saved, port.apply(movie, ChipScope.Item, ChipDo.MoveTo(ChipBand.Teens), null))
            val mark = port.marks.first().getValue(movie.itemId)
            assertEquals(ChipState.Moved, mark.state)
            assertEquals(ChipBand.Teens, mark.placedOn)
        }

    @Test
    fun theSeriesRatingReachesTheHardLimit() =
        runBlocking {
            val episode = ChipSubject("2".repeat(32), "3".repeat(32), "Ep", "Series", null, emptyList(), true, "TV-MA")
            val offer = checkNotNull(port.offer(episode))
            assertEquals(listOf(ChipBand.Adults), offer.menus.getValue(ChipScope.Item).bands)
        }

    @Test
    fun aMoveOntoAYoungBandForAnAdultTitleIsRefused() =
        runBlocking {
            val adult = movie.copy(rating = "R")
            assertEquals(ChipReply.Refused, port.apply(adult, ChipScope.Item, ChipDo.MoveTo(ChipBand.Kids), null))
        }

    @Test
    fun withAPinTheReplyAsksForItThenTakesIt() =
        runBlocking {
            lock.pin = "1234"
            lock.current.value = lock.current.value.copy(pinSet = true)
            assertEquals(ChipReply.NeedsPin, port.apply(movie, ChipScope.Item, ChipDo.Hide, null))
            assertEquals(ChipReply.Wrong(triesLeft = 1), port.apply(movie, ChipScope.Item, ChipDo.Hide, "0000"))
            assertEquals(ChipReply.Saved, port.apply(movie, ChipScope.Item, ChipDo.Hide, "1234"))
        }

    @Test
    fun anIdThatIsNotACanonicalIdIsRefusedNotGuessedAt() =
        runBlocking {
            val bad = movie.copy(itemId = "not-an-id")
            assertNull(port.offer(bad))
            assertEquals(ChipReply.Refused, port.apply(bad, ChipScope.Item, ChipDo.Hide, null))
            val badSeries = movie.copy(seriesId = "nope")
            assertEquals(ChipReply.Refused, port.apply(badSeries, ChipScope.Series, ChipDo.Hide, null))
        }
}
